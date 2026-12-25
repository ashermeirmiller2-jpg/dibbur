package com.dibbur.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dibbur.app.asr.TextPostProcessor
import com.dibbur.app.data.DibburSettings
import com.dibbur.app.data.DictionaryEntryEntity
import com.dibbur.app.data.TranscriptEntity
import com.dibbur.app.overlay.FloatingOverlayService
import com.dibbur.app.overlay.KeyboardStateBridge
import com.dibbur.app.overlay.PillState
import com.dibbur.app.overlay.PillStateReducer
import com.dibbur.app.ui.history.HistoryScreen
import com.dibbur.app.ui.onboarding.OnboardingScreen
import com.dibbur.app.ui.settings.SettingsScreen
import com.dibbur.app.ui.theme.DibburTheme
import com.dibbur.app.update.UpdateStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Automatically adapt status & nav bar icons to Light Parchment vs Dark Charcoal Paper mode
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        val app = application as DibburApplication
        setContent {
            DibburTheme {
                DibburRootApp(app = app, activity = this)
            }
        }
    }
}

@Composable
private fun DibburRootApp(
    app: DibburApplication,
    activity: ComponentActivity,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val settings by app.settingsStore.settingsFlow.collectAsState(initial = DibburSettings())
    val modelStatus by app.modelManager.status.collectAsState()
    val updateStatus by app.appUpdater.status.collectAsState()
    val dictionary by app.database.dictionaryDao().observeAll().collectAsState(initial = emptyList())
    val isAccessibilityEnabled by KeyboardStateBridge.accessibilityConnected.collectAsState()
    val isOverlayRunning by KeyboardStateBridge.overlayRunning.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    val transcripts by remember(searchQuery) {
        if (searchQuery.isBlank()) {
            app.database.transcriptDao().observeAll()
        } else {
            app.database.transcriptDao().search(searchQuery)
        }
    }.collectAsState(initial = emptyList())

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(activity, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasOverlayPermission by remember {
        mutableStateOf(Settings.canDrawOverlays(activity))
    }

    // Track Dibbur foreground state so the system overlay never covers Onboarding/History/Settings
    DisposableEffect(lifecycleOwner, settings.onboardingCompleted, settings.overlayEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    KeyboardStateBridge.setDibburInForeground(true)
                    hasMicPermission = ContextCompat.checkSelfPermission(
                        activity,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    hasOverlayPermission = Settings.canDrawOverlays(activity)
                    app.modelManager.refreshStatus(settings.activeModelLabel)
                    if (settings.onboardingCompleted && hasOverlayPermission && settings.overlayEnabled) {
                        FloatingOverlayService.start(activity)
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    KeyboardStateBridge.setDibburInForeground(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            KeyboardStateBridge.setDibburInForeground(false)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Permissions & document picker launchers
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasMicPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(activity, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    val localModelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val name = queryDisplayName(activity, uri) ?: "custom-parakeet-model"
            scope.launch {
                val res = app.modelManager.importLocalArchive(uri, name)
                if (res.isSuccess) {
                    app.settingsStore.setActiveModelLabel(name.substringBeforeLast("."))
                    app.parakeetEngine.reload()
                    Toast.makeText(activity, "Parakeet model imported!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        activity,
                        res.exceptionOrNull()?.message ?: "Failed to import model",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    val localApkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = app.appUpdater.prepareLocalApk(uri)
                val apkFile = res.getOrNull()
                if (apkFile != null) {
                    val launched = app.appUpdater.launchApkInstaller(apkFile)
                    if (!launched) {
                        Toast.makeText(
                            activity,
                            "Allow \"Install unknown apps\" for dibbur, then tap Install Now",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
            }
        }
    }

    // In-app dictation pill state (for the bottom button on the History screen)
    var inAppPillState by remember { mutableStateOf<PillState>(PillState.Idle) }
    var inAppAmpJob by remember { mutableStateOf<Job?>(null) }
    var inAppResetJob by remember { mutableStateOf<Job?>(null) }

    fun requestMicAndNotificationPermissions() {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        micPermissionLauncher.launch(perms.toTypedArray())
    }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${activity.packageName}"),
        )
        activity.startActivity(intent)
    }

    fun openAccessibilitySettings() {
        Toast.makeText(
            activity,
            "Enable \"dibbur Voice Dictation\" under Installed Apps",
            Toast.LENGTH_LONG,
        ).show()
        activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openAppInfoSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${activity.packageName}"),
        )
        activity.startActivity(intent)
    }

    fun startModelDownload(url: String) {
        scope.launch {
            app.settingsStore.setModelDownloadUrl(url)
            val res = app.modelManager.downloadModel(url, settings.activeModelLabel)
            if (res.isSuccess) {
                app.parakeetEngine.reload()
                Toast.makeText(activity, "Parakeet model ready offline!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun handleInAppLogoTap() {
        inAppResetJob?.cancel()
        val next = PillStateReducer.onLogoClicked(
            current = inAppPillState,
            hasMicPermission = hasMicPermission,
            isModelReady = app.parakeetEngine.isModelAvailable(),
        )
        if (next is PillState.MicDenied) {
            inAppPillState = next
            Toast.makeText(activity, next.reason, Toast.LENGTH_SHORT).show()
            inAppResetJob = scope.launch {
                delay(2800L)
                inAppPillState = PillState.Idle
            }
            return
        }
        if (next is PillState.Recording) {
            if (!app.audioCapture.start(scope)) {
                inAppPillState = PillState.MicDenied("Microphone busy")
                return
            }
            inAppPillState = next
            inAppAmpJob?.cancel()
            inAppAmpJob = scope.launch {
                combine(app.audioCapture.amplitude, app.audioCapture.elapsedMs) { amp, ms ->
                    amp to ms
                }.collect { (amp, ms) ->
                    if (inAppPillState is PillState.Recording) {
                        inAppPillState = PillState.Recording(amplitude = amp, elapsedMs = ms)
                    }
                }
            }
        }
    }

    fun handleInAppCheckTap() {
        if (inAppPillState !is PillState.Recording) return
        inAppAmpJob?.cancel()
        val (samples, durationMs) = app.audioCapture.stopAndCollect()
        inAppPillState = PillStateReducer.onCheckClicked(inAppPillState) // -> "tran"

        scope.launch {
            val result = app.parakeetEngine.transcribe(samples)
            val raw = result.getOrElse { err ->
                inAppPillState = PillStateReducer.onTranscriptionError(
                    inAppPillState,
                    err.message ?: "Transcription failed",
                )
                inAppResetJob = scope.launch {
                    delay(2600L)
                    inAppPillState = PillState.Idle
                }
                return@launch
            }

            val currentSettings = app.settingsStore.settingsFlow.first()
            val dict = withContext(Dispatchers.IO) { app.database.dictionaryDao().getAllSnapshot() }
            val finalText = TextPostProcessor.process(
                rawText = raw,
                dictionary = dict,
                languageMode = currentSettings.languageMode,
                autoPunctuation = currentSettings.autoPunctuation,
            )

            if (finalText.isBlank()) {
                inAppPillState = PillState.Idle
                return@launch
            }

            withContext(Dispatchers.IO) {
                var audioPath: String? = null
                if (currentSettings.saveAudioClips && samples.isNotEmpty()) {
                    val file = File(activity.filesDir, "audio/dibbur_${System.currentTimeMillis()}.wav")
                    if (app.audioCapture.writeWavFile(samples, file)) {
                        audioPath = file.absolutePath
                    }
                }
                app.database.transcriptDao().insert(
                    TranscriptEntity(
                        text = finalText,
                        languageMode = currentSettings.languageMode.name,
                        durationMs = durationMs,
                        audioFilePath = audioPath,
                    ),
                )
            }

            inAppPillState = PillStateReducer.onTranscriptionSuccess(inAppPillState)
            inAppResetJob = scope.launch {
                delay(1150L)
                inAppPillState = PillState.Idle
            }
        }
    }

    fun handleInAppCancelTap() {
        inAppAmpJob?.cancel()
        app.audioCapture.cancel()
        inAppPillState = PillState.Idle
    }

    // Automatically check GitHub Releases in the background on app launch
    LaunchedEffect(Unit) {
        val current = app.settingsStore.settingsFlow.first()
        app.appUpdater.checkSilently(current.updateUrl)
    }

    val startDestination = remember { "onboarding" }
    LaunchedEffect(settings.onboardingCompleted) {
        if (settings.onboardingCompleted && navController.currentDestination?.route == "onboarding") {
            navController.navigate("history") {
                popUpTo("onboarding") { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable("onboarding") {
            OnboardingScreen(
                hasMicPermission = hasMicPermission,
                hasOverlayPermission = hasOverlayPermission,
                isAccessibilityEnabled = isAccessibilityEnabled,
                modelStatus = modelStatus,
                onRequestMic = { requestMicAndNotificationPermissions() },
                onConfigureKeyboardOverlay = {
                    if (!hasOverlayPermission) {
                        openOverlayPermissionSettings()
                    } else {
                        openAccessibilitySettings()
                    }
                },
                onDownloadModel = { startModelDownload(settings.modelDownloadUrl) },
                onImportLocalModel = { localModelPicker.launch(arrayOf("*/*")) },
                onContinue = {
                    scope.launch {
                        app.settingsStore.setOnboardingCompleted(true)
                        if (hasOverlayPermission && settings.overlayEnabled) {
                            FloatingOverlayService.start(activity)
                        }
                        navController.navigate("history") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                },
            )
        }

        composable("history") {
            HistoryScreen(
                transcripts = transcripts,
                searchQuery = searchQuery,
                pillState = inAppPillState,
                updateStatus = updateStatus,
                hasOverlayPermission = hasOverlayPermission,
                isAccessibilityEnabled = isAccessibilityEnabled,
                onSearchQueryChange = { searchQuery = it },
                onOpenSettings = { navController.navigate("settings") },
                onUpdateBannerClick = {
                    when (val st = updateStatus) {
                        is UpdateStatus.UpdateAvailable -> {
                            scope.launch {
                                val res = app.appUpdater.downloadRelease(st.release)
                                res.getOrNull()?.let { apk ->
                                    if (!app.appUpdater.launchApkInstaller(apk)) {
                                        Toast.makeText(
                                            activity,
                                            "Allow \"Install unknown apps\" for dibbur, then tap the banner again",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                }
                            }
                        }
                        is UpdateStatus.ReadyToInstall -> {
                            if (!app.appUpdater.launchApkInstaller(st.apkFile)) {
                                Toast.makeText(
                                    activity,
                                    "Allow \"Install unknown apps\" for dibbur, then tap Install",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                        else -> navController.navigate("settings")
                    }
                },
                onCopyTranscript = { item ->
                    val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(
                        ClipData.newPlainText("dibbur", TextPostProcessor.formatLtrBiDi(item.text)),
                    )
                    Toast.makeText(activity, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                },
                onDeleteTranscript = { item ->
                    scope.launch(Dispatchers.IO) {
                        app.database.transcriptDao().deleteById(item.id)
                    }
                },
                onPillLogoTap = { handleInAppLogoTap() },
                onPillCheckTap = { handleInAppCheckTap() },
                onPillCancelTap = { handleInAppCancelTap() },
                onPillErrorTap = {
                    val err = inAppPillState as? PillState.MicDenied
                    inAppPillState = PillState.Idle
                    if (err?.isModelIssue == true) {
                        navController.navigate("settings")
                    } else {
                        requestMicAndNotificationPermissions()
                    }
                },
            )
        }

        composable("settings") {
            SettingsScreen(
                settings = settings,
                dictionary = dictionary,
                modelStatus = modelStatus,
                updateStatus = updateStatus,
                hasOverlayPermission = hasOverlayPermission,
                isAccessibilityEnabled = isAccessibilityEnabled,
                isOverlayRunning = isOverlayRunning,
                onBack = { navController.popBackStack() },
                onLanguageModeChange = { mode ->
                    scope.launch { app.settingsStore.setLanguageMode(mode) }
                },
                onAutoPunctuationChange = { enabled ->
                    scope.launch { app.settingsStore.setAutoPunctuation(enabled) }
                },
                onHapticFeedbackChange = { enabled ->
                    scope.launch { app.settingsStore.setHapticFeedback(enabled) }
                },
                onAddDictionaryEntry = { spoken, replacement ->
                    scope.launch(Dispatchers.IO) {
                        app.database.dictionaryDao().insert(
                            DictionaryEntryEntity(spokenForm = spoken, replacementForm = replacement),
                        )
                    }
                },
                onDeleteDictionaryEntry = { id ->
                    scope.launch(Dispatchers.IO) {
                        app.database.dictionaryDao().deleteById(id)
                    }
                },
                onDownloadModelFromUrl = { url -> startModelDownload(url) },
                onImportLocalModel = { localModelPicker.launch(arrayOf("*/*")) },
                onDeleteModel = {
                    scope.launch {
                        app.parakeetEngine.release()
                        app.modelManager.clearModel()
                    }
                },
                onToggleOverlayEnabled = { enabled ->
                    scope.launch {
                        app.settingsStore.setOverlayEnabled(enabled)
                        if (enabled) {
                            if (Settings.canDrawOverlays(activity)) {
                                FloatingOverlayService.start(activity)
                            } else {
                                openOverlayPermissionSettings()
                            }
                        } else {
                            FloatingOverlayService.stop(activity)
                        }
                    }
                },
                onToggleShowOnlyWithKeyboard = { onlyWithKb ->
                    scope.launch { app.settingsStore.setShowOnlyWithKeyboard(onlyWithKb) }
                },
                onOpenOverlayPermission = { openOverlayPermissionSettings() },
                onOpenAccessibilitySettings = { openAccessibilitySettings() },
                onOpenAppInfo = { openAppInfoSettings() },
                onOpenDriveUpdatesFolder = { app.appUpdater.openDriveFolder() },
                onCheckUpdateFromUrl = { url ->
                    scope.launch {
                        app.settingsStore.setUpdateUrl(url)
                        val res = app.appUpdater.checkAndDownloadFromUrl(url)
                        val file = res.getOrNull()
                        if (file != null) {
                            val launched = app.appUpdater.launchApkInstaller(file)
                            if (!launched) {
                                Toast.makeText(
                                    activity,
                                    "Allow \"Install unknown apps\" for dibbur, then tap Install Now",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }
                },
                onInstallLocalApk = {
                    localApkPicker.launch(
                        arrayOf("application/vnd.android.package-archive", "*/*"),
                    )
                },
                onInstallReadyApk = {
                    val ready = updateStatus as? UpdateStatus.ReadyToInstall
                    if (ready != null) {
                        val launched = app.appUpdater.launchApkInstaller(ready.apkFile)
                        if (!launched) {
                            Toast.makeText(
                                activity,
                                "Allow \"Install unknown apps\" for dibbur, then tap Install Now",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                onResetUpdateStatus = { app.appUpdater.reset() },
                onToggleSaveAudio = { save ->
                    scope.launch { app.settingsStore.setSaveAudioClips(save) }
                },
                onExportPlainText = {
                    scope.launch { exportTranscripts(activity, app, markdown = false) }
                },
                onExportMarkdown = {
                    scope.launch { exportTranscripts(activity, app, markdown = true) }
                },
                onClearHistory = {
                    scope.launch(Dispatchers.IO) {
                        app.database.transcriptDao().clearAll()
                    }
                    Toast.makeText(activity, "History cleared", Toast.LENGTH_SHORT).show()
                },
            )
        }
    }
}

private suspend fun exportTranscripts(
    context: Context,
    app: DibburApplication,
    markdown: Boolean,
) {
    val all = withContext(Dispatchers.IO) { app.database.transcriptDao().getAllSnapshot() }
    if (all.isEmpty()) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, "No transcripts to export yet", Toast.LENGTH_SHORT).show()
        }
        return
    }

    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val content = buildString {
        if (markdown) appendLine("# dibbur Transcripts\n")
        for (t in all) {
            val ts = fmt.format(Date(t.createdAtMillis))
            if (markdown) {
                appendLine("### $ts")
                appendLine(t.text)
                appendLine()
            } else {
                appendLine("[$ts] ${t.text}")
            }
        }
    }

    val ext = if (markdown) "md" else "txt"
    val mime = if (markdown) "text/markdown" else "text/plain"
    val outFile = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        File(dir, "dibbur_transcripts.$ext").apply { writeText(content, Charsets.UTF_8) }
    }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(Intent.createChooser(shareIntent, "Export dibbur transcripts"))
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
