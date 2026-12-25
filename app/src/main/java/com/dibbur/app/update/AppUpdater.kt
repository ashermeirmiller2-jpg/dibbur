package com.dibbur.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.dibbur.app.BuildConfig
import com.dibbur.app.data.DibburSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AvailableRelease(
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String = "",
)

sealed class UpdateStatus {
    data object Idle : UpdateStatus()
    data object Checking : UpdateStatus()
    data class UpdateAvailable(val release: AvailableRelease) : UpdateStatus()
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : UpdateStatus() {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class UpToDate(val currentVersion: String) : UpdateStatus()
    data class ReadyToInstall(val apkFile: File, val versionLabel: String) : UpdateStatus()
    data class Error(val message: String) : UpdateStatus()
}

/**
 * Automatic GitHub Releases updater for dibbur:
 * - Silently checks `ashermeirmiller2-jpg/dibbur` GitHub Releases on launch
 * - Surfaces a 1-tap update banner when a newer semver APK is available
 * - Downloads the signed APK with live MB progress and triggers Android's in-place installer
 *   (preserving local transcripts, custom dictionary, and the downloaded Parakeet Epoch 1.5 model)
 */
class AppUpdater(private val context: Context) {
    companion object {
        const val DRIVE_FOLDER_URL =
            "https://drive.google.com/drive/folders/1BjoLVaME9zJCYoDPD-NU2ObMLbkCFbhF"
        const val GITHUB_RELEASES_API_URL = DibburSettings.DEFAULT_GITHUB_RELEASES_URL
        private const val APK_MIME = "application/vnd.android.package-archive"

        /**
         * Returns true iff [remoteVersion] is strictly newer than [currentVersion] (e.g. 1.0.3 > 1.0.2).
         */
        fun isRemoteNewer(remoteVersion: String, currentVersion: String): Boolean {
            val r = parseSemver(remoteVersion)
            val c = parseSemver(currentVersion)
            val maxLen = maxOf(r.size, c.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0 }
                val cv = c.getOrElse(i) { 0 }
                if (rv != cv) return rv > cv
            }
            return false
        }

        private fun parseSemver(raw: String): List<Int> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return cleaned.split(".").map { it.toIntOrNull() ?: 0 }
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _status = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val status: StateFlow<UpdateStatus> = _status.asStateFlow()

    fun reset() {
        _status.value = UpdateStatus.Idle
    }

    /**
     * Silent background check on app startup — only updates status if a newer GitHub Release exists.
     */
    suspend fun checkSilently(url: String = GITHUB_RELEASES_API_URL): AvailableRelease? =
        withContext(Dispatchers.IO) {
            runCatching {
                val release = fetchAvailableRelease(url.ifBlank { GITHUB_RELEASES_API_URL })
                if (release != null) {
                    _status.value = UpdateStatus.UpdateAvailable(release)
                }
                release
            }.getOrNull()
        }

    /**
     * Interactive check from Settings — updates status to UpdateAvailable, UpToDate, or Error.
     */
    suspend fun checkForUpdate(url: String = GITHUB_RELEASES_API_URL): Result<AvailableRelease?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val target = url.trim().ifBlank { GITHUB_RELEASES_API_URL }
                _status.value = UpdateStatus.Checking
                if (target.lowercase().endsWith(".apk")) {
                    val direct = AvailableRelease(
                        versionName = "latest",
                        apkUrl = target,
                        releaseNotes = "Direct APK download",
                    )
                    _status.value = UpdateStatus.UpdateAvailable(direct)
                    return@runCatching direct
                }
                val release = fetchAvailableRelease(target)
                if (release != null) {
                    _status.value = UpdateStatus.UpdateAvailable(release)
                } else {
                    _status.value = UpdateStatus.UpToDate(BuildConfig.VERSION_NAME)
                }
                release
            }.onFailure { err ->
                _status.value = UpdateStatus.Error(err.message ?: "Update check failed")
            }
        }

    /**
     * Downloads the APK for [release] (or checks and immediately downloads from [url]) and prepares installation.
     */
    suspend fun downloadRelease(release: AvailableRelease): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val apkFile = downloadApk(release.apkUrl)
            _status.value = UpdateStatus.ReadyToInstall(apkFile, "v${release.versionName}")
            apkFile
        }.onFailure { err ->
            _status.value = UpdateStatus.Error(err.message ?: "APK download failed")
        }
    }

    suspend fun checkAndDownloadFromUrl(url: String): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val target = url.trim().ifBlank { GITHUB_RELEASES_API_URL }
            _status.value = UpdateStatus.Checking
            val release = if (target.lowercase().endsWith(".apk")) {
                AvailableRelease(versionName = "update", apkUrl = target)
            } else {
                fetchAvailableRelease(target)
                    ?: run {
                        _status.value = UpdateStatus.UpToDate(BuildConfig.VERSION_NAME)
                        return@runCatching null
                    }
            }
            val apkFile = downloadApk(release.apkUrl)
            _status.value = UpdateStatus.ReadyToInstall(apkFile, "v${release.versionName}")
            apkFile
        }.onFailure { err ->
            _status.value = UpdateStatus.Error(err.message ?: "Update failed")
        }
    }

    suspend fun prepareLocalApk(uri: Uri): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            _status.value = UpdateStatus.Downloading(0L, 1L)
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "dibbur-update.apk")
            if (outFile.exists()) outFile.delete()

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Cannot read selected APK file")

            if (outFile.length() < 100_000L) {
                throw IllegalStateException("Selected file does not appear to be a valid APK")
            }
            _status.value = UpdateStatus.ReadyToInstall(outFile, "Local APK")
            outFile
        }.onFailure { err ->
            _status.value = UpdateStatus.Error(err.message ?: "Failed to read APK")
        }
    }

    fun launchApkInstaller(apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return false
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
        return true
    }

    fun openDriveFolder() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DRIVE_FOLDER_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun fetchAvailableRelease(manifestUrl: String): AvailableRelease? {
        val req = Request.Builder()
            .url(manifestUrl)
            .header("Accept", "application/vnd.github+json, application/json")
            .header("User-Agent", "dibbur-android/${BuildConfig.VERSION_NAME}")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub returned HTTP ${resp.code}")
            }
            val contentType = resp.header("Content-Type").orEmpty().lowercase()
            if (contentType.contains("android.package-archive") || contentType.contains("octet-stream")) {
                return AvailableRelease(versionName = "latest", apkUrl = manifestUrl)
            }

            val bodyText = resp.body?.string()?.trim().orEmpty()
            val json = JSONObject(bodyText)

            // Format A: Simple JSON manifest { "versionCode": 4, "versionName": "1.0.3", "apkUrl": "..." }
            if (json.has("apkUrl")) {
                val remoteCode = json.optInt("versionCode", BuildConfig.VERSION_CODE + 1)
                val remoteName = json.optString("versionName", "latest")
                if (remoteCode <= BuildConfig.VERSION_CODE) return null
                return AvailableRelease(
                    versionName = remoteName,
                    apkUrl = json.getString("apkUrl"),
                    releaseNotes = json.optString("releaseNotes", ""),
                )
            }

            // Format B: GitHub Releases API JSON
            val tag = json.optString("tag_name", "").removePrefix("v").removePrefix("V")
            val bodyNotes = json.optString("body", "")
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        val downloadUrl = asset.getString("browser_download_url")
                        if (tag.isNotBlank() && !isRemoteNewer(tag, BuildConfig.VERSION_NAME)) {
                            return null
                        }
                        return AvailableRelease(
                            versionName = tag.ifBlank { name },
                            apkUrl = downloadUrl,
                            releaseNotes = bodyNotes,
                        )
                    }
                }
            }
            throw IllegalStateException("No .apk asset found in GitHub release")
        }
    }

    private fun downloadApk(apkUrl: String): File {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(updatesDir, "dibbur-update.apk")
        if (outFile.exists()) outFile.delete()

        val req = Request.Builder()
            .url(apkUrl)
            .header("User-Agent", "dibbur-android/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("APK download failed (HTTP ${resp.code})")
            }
            val body = resp.body ?: throw IllegalStateException("Empty APK response")
            val total = body.contentLength().takeIf { it > 0L } ?: (40L * 1024 * 1024)
            var downloaded = 0L

            body.byteStream().use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(64 * 1024)
                    var lastEmit = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastEmit >= 100L || downloaded >= total) {
                            _status.value = UpdateStatus.Downloading(downloaded, total)
                            lastEmit = now
                        }
                    }
                }
            }
        }
        return outFile
    }
}
