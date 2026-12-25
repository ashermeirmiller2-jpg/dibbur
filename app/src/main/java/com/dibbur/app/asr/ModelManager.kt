package com.dibbur.app.asr

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

data class ParakeetModelFiles(
    val encoder: File,
    val decoder: File,
    val joiner: File,
    val tokens: File,
    val totalSizeBytes: Long,
)

sealed class ModelStatus {
    data object NotInstalled : ModelStatus()

    data class Downloading(
        val downloadedBytes: Long,
        val totalBytes: Long,
        val stage: String = "Downloading model…",
    ) : ModelStatus() {
        val progress: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }

    data class Ready(
        val files: ParakeetModelFiles,
        val modelLabel: String,
    ) : ModelStatus()

    data class Error(val message: String) : ModelStatus()
}

/**
 * Manages the on-device Parakeet TDT 0.6B v3 INT8 ONNX model bundle (`encoder*.onnx`,
 * `decoder*.onnx`, `joiner*.onnx`, `tokens.txt`):
 * - Downloads from default or custom URL (e.g. your fine-tuned Yeshivish Parakeet B1.0 ONNX bundle)
 * - Extracts `.tar.bz2`, `.tar.gz`, or `.zip` archives with live MB progress
 * - Imports local `.zip` / `.tar.bz2` bundles picked via Android's document picker
 */
class ModelManager(private val context: Context) {
    private val modelsRoot: File
        get() = File(context.filesDir, "models/parakeet").apply { mkdirs() }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _status = MutableStateFlow<ModelStatus>(ModelStatus.NotInstalled)
    val status: StateFlow<ModelStatus> = _status.asStateFlow()

    @Volatile
    private var activeDownloadJob: Job? = null

    fun refreshStatus(modelLabel: String = "Parakeet TDT 0.6B v3 (INT8)"): ParakeetModelFiles? {
        val found = findModelFiles(modelsRoot)
        _status.value = if (found != null) {
            ModelStatus.Ready(found, modelLabel)
        } else {
            ModelStatus.NotInstalled
        }
        return found
    }

    fun getReadyFiles(): ParakeetModelFiles? = findModelFiles(modelsRoot)

    suspend fun downloadModel(
        url: String,
        modelLabel: String = "Parakeet Epoch 1.5 (Yeshivish/HE/EN)",
    ): Result<ParakeetModelFiles> = withContext(Dispatchers.IO) {
        runCatching {
            _status.value = ModelStatus.Downloading(0L, 500L * 1024 * 1024, "Connecting…")

            val tempArchive = File(context.cacheDir, "parakeet_download.tmp")
            if (tempArchive.exists()) tempArchive.delete()

            val trimmedUrl = url.trim()
            var effectiveLabel = modelLabel
            var archiveHint = trimmedUrl

            if (trimmedUrl.lowercase().endsWith(".json")) {
                val manifestReq = Request.Builder().url(trimmedUrl).build()
                val manifestJson = client.newCall(manifestReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Manifest download failed (HTTP ${resp.code})")
                    }
                    org.json.JSONObject(resp.body?.string().orEmpty())
                }
                effectiveLabel = manifestJson.optString("name", modelLabel)
                archiveHint = manifestJson.optString("archiveName", "model.tar.bz2")
                val totalBytes = manifestJson.optLong("totalBytes", 500L * 1024 * 1024)
                val partsArr = manifestJson.getJSONArray("parts")
                var downloaded = 0L
                var lastEmit = 0L

                FileOutputStream(tempArchive).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    for (i in 0 until partsArr.length()) {
                        val partUrl = partsArr.getString(i)
                        val partReq = Request.Builder().url(partUrl).build()
                        client.newCall(partReq).execute().use { response ->
                            if (!response.isSuccessful) {
                                throw IllegalStateException("Part ${i + 1} failed (HTTP ${response.code})")
                            }
                            val body = response.body ?: throw IllegalStateException("Empty part ${i + 1}")
                            body.byteStream().use { input ->
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    output.write(buffer, 0, read)
                                    downloaded += read
                                    val now = System.currentTimeMillis()
                                    if (now - lastEmit >= 120L || downloaded >= totalBytes) {
                                        _status.value = ModelStatus.Downloading(
                                            downloadedBytes = downloaded,
                                            totalBytes = totalBytes.coerceAtLeast(downloaded),
                                            stage = "Downloading Parakeet Epoch 1.5…",
                                        )
                                        lastEmit = now
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val request = Request.Builder().url(trimmedUrl).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${response.code})")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty download body")
                    val totalBytes = body.contentLength().takeIf { it > 0L } ?: (465L * 1024 * 1024)
                    var downloaded = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempArchive).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var lastEmit = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmit >= 120L || downloaded >= totalBytes) {
                                    _status.value = ModelStatus.Downloading(
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        stage = "Downloading model…",
                                    )
                                    lastEmit = now
                                }
                            }
                        }
                    }
                }
            }

            _status.value = ModelStatus.Downloading(1L, 1L, "Extracting Parakeet weights…")
            extractArchiveIntoModels(tempArchive, archiveHint)
            tempArchive.delete()

            val files = findModelFiles(modelsRoot)
                ?: throw IllegalStateException(
                    "Archive extracted, but missing encoder*.onnx, decoder*.onnx, joiner*.onnx, or tokens.txt",
                )
            _status.value = ModelStatus.Ready(files, effectiveLabel)
            files
        }.onFailure { err ->
            _status.value = ModelStatus.Error(err.message ?: "Model download failed")
        }
    }

    suspend fun importLocalArchive(
        uri: Uri,
        displayName: String,
    ): Result<ParakeetModelFiles> = withContext(Dispatchers.IO) {
        runCatching {
            _status.value = ModelStatus.Downloading(0L, 1L, "Reading $displayName…")
            val tempFile = File(context.cacheDir, "parakeet_import.tmp")
            if (tempFile.exists()) tempFile.delete()

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Cannot open selected file")

            _status.value = ModelStatus.Downloading(1L, 1L, "Extracting Parakeet weights…")
            extractArchiveIntoModels(tempFile, displayName)
            tempFile.delete()

            val files = findModelFiles(modelsRoot)
                ?: throw IllegalStateException(
                    "Imported bundle must contain encoder*.onnx, decoder*.onnx, joiner*.onnx, and tokens.txt",
                )
            val label = displayName.substringBeforeLast(".").ifBlank { "Custom Parakeet Model" }
            _status.value = ModelStatus.Ready(files, label)
            files
        }.onFailure { err ->
            _status.value = ModelStatus.Error(err.message ?: "Model import failed")
        }
    }

    suspend fun clearModel() = withContext(Dispatchers.IO) {
        modelsRoot.deleteRecursively()
        modelsRoot.mkdirs()
        _status.value = ModelStatus.NotInstalled
    }

    private fun extractArchiveIntoModels(archiveFile: File, hintName: String) {
        val staging = File(context.filesDir, "models/parakeet_staging").apply {
            deleteRecursively()
            mkdirs()
        }

        val lower = hintName.lowercase()
        val magic = ByteArray(4).also { buf ->
            FileInputStream(archiveFile).use { it.read(buf) }
        }
        val isZip = (magic[0] == 0x50.toByte() && magic[1] == 0x4B.toByte()) || lower.endsWith(".zip")
        val isBzip2 = (magic[0] == 0x42.toByte() && magic[1] == 0x5A.toByte()) || lower.endsWith(".bz2")
        val isGzip = (magic[0] == 0x1F.toByte() && magic[1] == 0x8B.toByte()) ||
            lower.endsWith(".gz") || lower.endsWith(".tgz")

        when {
            isZip -> extractZip(archiveFile, staging)
            isBzip2 -> FileInputStream(archiveFile).use { fis ->
                BZip2CompressorInputStream(BufferedInputStream(fis)).use { bz ->
                    extractTarStream(bz, staging)
                }
            }
            isGzip -> FileInputStream(archiveFile).use { fis ->
                GzipCompressorInputStream(BufferedInputStream(fis)).use { gz ->
                    extractTarStream(gz, staging)
                }
            }
            else -> FileInputStream(archiveFile).use { fis ->
                extractTarStream(BufferedInputStream(fis), staging)
            }
        }

        // Verify before replacing existing model directory
        if (findModelFiles(staging) == null) {
            staging.deleteRecursively()
            throw IllegalStateException("Archive does not contain a valid Parakeet TDT ONNX model")
        }

        modelsRoot.deleteRecursively()
        if (!staging.renameTo(modelsRoot)) {
            staging.copyRecursively(modelsRoot, overwrite = true)
            staging.deleteRecursively()
        }
    }

    private fun extractZip(zipFile: File, destDir: File) {
        val destCanonical = destDir.canonicalPath
        ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val outFile = File(destDir, entry.name)
                if (!outFile.canonicalPath.startsWith(destCanonical)) {
                    throw SecurityException("Blocked unsafe zip path: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zis.copyTo(fos, bufferSize = 64 * 1024)
                    }
                }
                zis.closeEntry()
            }
        }
    }

    private fun extractTarStream(input: InputStream, destDir: File) {
        val destCanonical = destDir.canonicalPath
        TarArchiveInputStream(input).use { tis ->
            while (true) {
                val entry = tis.nextEntry ?: break
                val outFile = File(destDir, entry.name)
                if (!outFile.canonicalPath.startsWith(destCanonical)) {
                    throw SecurityException("Blocked unsafe tar path: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else if (entry.isFile) {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        tis.copyTo(fos, bufferSize = 64 * 1024)
                    }
                }
            }
        }
    }

    private fun findModelFiles(dir: File): ParakeetModelFiles? {
        if (!dir.exists()) return null
        val allFiles = dir.walkTopDown().filter { it.isFile }.toList()
        val encoder = allFiles.firstOrNull {
            it.name.contains("encoder", ignoreCase = true) && it.name.endsWith(".onnx", ignoreCase = true)
        } ?: return null
        val decoder = allFiles.firstOrNull {
            it.name.contains("decoder", ignoreCase = true) && it.name.endsWith(".onnx", ignoreCase = true)
        } ?: return null
        val joiner = allFiles.firstOrNull {
            it.name.contains("joiner", ignoreCase = true) && it.name.endsWith(".onnx", ignoreCase = true)
        } ?: return null
        val tokens = allFiles.firstOrNull {
            it.name.equals("tokens.txt", ignoreCase = true)
        } ?: return null

        val totalSize = allFiles.sumOf { it.length() }
        return ParakeetModelFiles(
            encoder = encoder,
            decoder = decoder,
            joiner = joiner,
            tokens = tokens,
            totalSizeBytes = totalSize,
        )
    }
}
