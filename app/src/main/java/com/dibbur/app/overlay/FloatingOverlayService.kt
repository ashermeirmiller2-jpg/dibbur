package com.dibbur.app.overlay

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.dibbur.app.DibburApplication
import com.dibbur.app.MainActivity
import com.dibbur.app.R
import com.dibbur.app.asr.TextPostProcessor
import com.dibbur.app.data.DibburSettings
import com.dibbur.app.data.TranscriptEntity
import com.dibbur.app.ui.theme.DibburTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Foreground service that floats the animated Dibbur voice pill right above the active keyboard
 * (Wispr Flow style) without stealing focus or dismissing the keyboard.
 */
class FloatingOverlayService :
    LifecycleService(),
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    companion object {
        private const val TAG = "FloatingOverlayService"
        private const val CHANNEL_ID = "dibbur_overlay_channel"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.dibbur.app.ACTION_STOP_OVERLAY"

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingOverlayService::class.java))
        }
    }

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore = ViewModelStore()

    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val pillState = MutableStateFlow<PillState>(PillState.Idle)
    private val pillVisible = MutableStateFlow(false)
    private var currentSettings = DibburSettings()

    private var amplitudeJob: Job? = null
    private var resetTimerJob: Job? = null
    private var screenWidthPx: Int = 1080
    private var screenHeightPx: Int = 2400

    private val app: DibburApplication
        get() = application as DibburApplication

    override fun onCreate() {
        savedStateRegistryController.performRestore(null)
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        updateScreenMetrics()

        startAsForeground()
        KeyboardStateBridge.setOverlayRunning(true)

        if (Settings.canDrawOverlays(this)) {
            attachOverlayWindow()
        }

        observeKeyboardAndSettings()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        if (overlayView == null && Settings.canDrawOverlays(this)) {
            attachOverlayWindow()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        amplitudeJob?.cancel()
        resetTimerJob?.cancel()
        app.audioCapture.cancel()
        detachOverlayWindow()
        viewModelStore.clear()
        KeyboardStateBridge.setOverlayRunning(false)
    }

    private fun startAsForeground() {
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            val fgsType = if (hasMic) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            startForeground(NOTIFICATION_ID, notification, fgsType)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            val fgsType = if (hasMic) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
            startForeground(NOTIFICATION_ID, notification, fgsType)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.overlay_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.overlay_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_nib)
            .setContentTitle("dibbur ready above keyboard")
            .setContentText("Tap the floating pen icon to dictate in Yeshivish, Hebrew, or English.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, "Pause Overlay", stopIntent)
            .build()
    }

    private fun updateScreenMetrics() {
        val dm = resources.displayMetrics
        screenWidthPx = dm.widthPixels
        screenHeightPx = dm.heightPixels
    }

    private fun attachOverlayWindow() {
        if (overlayView != null) return
        val density = resources.displayMetrics.density
        val defaultY = (screenHeightPx * 0.55f).roundToInt()

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = (16 * density).roundToInt()
            y = defaultY
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            visibility = android.view.View.GONE
            setViewTreeLifecycleOwner(this@FloatingOverlayService)
            setViewTreeViewModelStoreOwner(this@FloatingOverlayService)
            setViewTreeSavedStateRegistryOwner(this@FloatingOverlayService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                DibburTheme {
                    val state by pillState.collectAsState()
                    val visible by pillVisible.collectAsState()

                    if (visible) {
                        Box(
                            modifier = Modifier
                                .padding(6.dp)
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val lp = this@FloatingOverlayService.layoutParams
                                            ?: return@detectDragGestures
                                        // Gravity.END: moving finger left increases right-margin x
                                        lp.x = (lp.x - dragAmount.x.roundToInt())
                                            .coerceIn(0, (screenWidthPx - 120).coerceAtLeast(0))
                                        lp.y = (lp.y + dragAmount.y.roundToInt())
                                            .coerceIn(80, (screenHeightPx - 140).coerceAtLeast(80))
                                        runCatching { windowManager.updateViewLayout(this@apply, lp) }
                                    }
                                },
                        ) {
                            DibburFloatingPill(
                                state = state,
                                onLogoTap = { handleLogoTap() },
                                onCheckTap = { handleCheckTap() },
                                onCancelTap = { handleCancelTap() },
                                onErrorTap = { openAppForSetup() },
                            )
                        }
                    }
                }
            }
        }

        runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
        }.onFailure { e ->
            Log.e(TAG, "Unable to add overlay view", e)
        }
    }

    private fun detachOverlayWindow() {
        overlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        overlayView = null
        layoutParams = null
    }

    private fun observeKeyboardAndSettings() {
        lifecycleScope.launch {
            combine(
                app.settingsStore.settingsFlow,
                KeyboardStateBridge.keyboardState,
                KeyboardStateBridge.dibburInForeground,
                KeyboardStateBridge.accessibilityConnected,
            ) { settings, kb, inDibburApp, a11yConnected ->
                listOf(settings, kb, inDibburApp, a11yConnected)
            }.collectLatest { tuple ->
                val settings = tuple[0] as DibburSettings
                val kb = tuple[1] as KeyboardState
                val inDibburApp = tuple[2] as Boolean
                val a11yConnected = tuple[3] as Boolean

                currentSettings = settings
                val isBusy = pillState.value is PillState.Recording ||
                    pillState.value is PillState.Transcribing ||
                    pillState.value is PillState.Inserted

                val shouldShow = settings.overlayEnabled &&
                    settings.onboardingCompleted &&
                    !inDibburApp &&
                    when {
                        isBusy -> true
                        !settings.showOnlyWithKeyboard -> true
                        !a11yConnected -> true // Still show above keyboard area until user enables Accessibility
                        else -> kb.isVisible
                    }

                pillVisible.value = shouldShow
                val view = overlayView
                val lp = layoutParams
                if (view != null && lp != null) {
                    val targetVis = if (shouldShow) android.view.View.VISIBLE else android.view.View.GONE
                    var needsLayoutUpdate = view.visibility != targetVis
                    view.visibility = targetVis

                    // Anchor cleanly just above the open soft keyboard
                    if (kb.isVisible && kb.topPx > 140) {
                        val density = resources.displayMetrics.density
                        val pillHeightPx = (72 * density).roundToInt()
                        val clearancePx = (settings.overlayYOffsetDp * density).roundToInt()
                        val targetY = (kb.topPx - pillHeightPx - clearancePx).coerceAtLeast(80)
                        if (kotlin.math.abs(lp.y - targetY) > 6) {
                            lp.y = targetY
                            needsLayoutUpdate = true
                        }
                    }

                    if (needsLayoutUpdate) {
                        runCatching { windowManager.updateViewLayout(view, lp) }
                    }
                }
            }
        }
    }

    private fun updateOverlayY(targetY: Int) {
        val view = overlayView ?: return
        val lp = layoutParams ?: return
        if (kotlin.math.abs(lp.y - targetY) > 6) {
            lp.y = targetY
            runCatching { windowManager.updateViewLayout(view, lp) }
        }
    }

    private fun handleLogoTap() {
        resetTimerJob?.cancel()
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        val modelReady = app.parakeetEngine.isModelAvailable()

        val next = PillStateReducer.onLogoClicked(
            current = pillState.value,
            hasMicPermission = hasMic,
            isModelReady = modelReady,
        )

        if (next is PillState.MicDenied) {
            triggerHaptic(error = true)
            pillState.value = next
            scheduleAutoReset(3000L)
            return
        }

        if (next is PillState.Recording) {
            // Re-affirm foreground microphone type on Android 14+ now that mic permission is verified
            startAsForeground()
            val started = app.audioCapture.start(lifecycleScope)
            if (!started) {
                triggerHaptic(error = true)
                pillState.value = PillState.MicDenied("Microphone busy")
                scheduleAutoReset(2600L)
                return
            }
            triggerHaptic(error = false)
            pillState.value = next
            amplitudeJob?.cancel()
            amplitudeJob = lifecycleScope.launch {
                combine(app.audioCapture.amplitude, app.audioCapture.elapsedMs) { amp, ms ->
                    amp to ms
                }.collectLatest { (amp, ms) ->
                    if (pillState.value is PillState.Recording) {
                        pillState.value = PillState.Recording(amplitude = amp, elapsedMs = ms)
                    }
                }
            }
        }
    }

    private fun handleCancelTap() {
        amplitudeJob?.cancel()
        app.audioCapture.cancel()
        triggerHaptic(error = false)
        pillState.value = PillState.Idle
    }

    private fun handleCheckTap() {
        if (pillState.value !is PillState.Recording) return
        amplitudeJob?.cancel()
        triggerHaptic(error = false)

        val (samples, durationMs) = app.audioCapture.stopAndCollect()
        pillState.value = PillStateReducer.onCheckClicked(pillState.value) // -> "tran"

        lifecycleScope.launch {
            val result = app.parakeetEngine.transcribe(samples)
            val rawText = result.getOrElse { err ->
                Log.e(TAG, "Parakeet transcription error", err)
                triggerHaptic(error = true)
                pillState.value = PillStateReducer.onTranscriptionError(
                    pillState.value,
                    err.message ?: "Transcription failed",
                )
                scheduleAutoReset(2800L)
                return@launch
            }

            val settings = app.settingsStore.settingsFlow.first()
            val dict = withContext(Dispatchers.IO) { app.database.dictionaryDao().getAllSnapshot() }
            val finalText = TextPostProcessor.process(
                rawText = rawText,
                dictionary = dict,
                languageMode = settings.languageMode,
                autoPunctuation = settings.autoPunctuation,
            )

            if (finalText.isBlank()) {
                pillState.value = PillState.Idle
                return@launch
            }

            // Inject directly into active text field above the keyboard (or copy to clipboard if a11y off)
            val injected = withContext(Dispatchers.Main) {
                KeyboardStateBridge.injectText(finalText)
            }
            if (!injected) {
                withContext(Dispatchers.Main) {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("dibbur", finalText))
                    android.widget.Toast.makeText(
                        this@FloatingOverlayService,
                        "Copied — enable dibbur Accessibility for auto-typing",
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }

            // Persist to History (+ optional audio WAV)
            withContext(Dispatchers.IO) {
                var audioPath: String? = null
                if (settings.saveAudioClips && samples.isNotEmpty()) {
                    val audioFile = File(filesDir, "audio/dibbur_${System.currentTimeMillis()}.wav")
                    if (app.audioCapture.writeWavFile(samples, audioFile)) {
                        audioPath = audioFile.absolutePath
                    }
                }
                app.database.transcriptDao().insert(
                    TranscriptEntity(
                        text = finalText,
                        languageMode = settings.languageMode.name,
                        durationMs = durationMs,
                        audioFilePath = audioPath,
                    ),
                )
            }

            // Morph to gold checkmark circle (Inserted) then back to Idle nib logo
            triggerHaptic(error = false, doublePulse = true)
            pillState.value = PillStateReducer.onTranscriptionSuccess(pillState.value)
            scheduleAutoReset(1150L)
        }
    }

    private fun scheduleAutoReset(delayMs: Long) {
        resetTimerJob?.cancel()
        resetTimerJob = lifecycleScope.launch {
            delay(delayMs)
            pillState.value = PillState.Idle
        }
    }

    private fun openAppForSetup() {
        pillState.value = PillState.Idle
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
    }

    @Suppress("DEPRECATION")
    private fun triggerHaptic(error: Boolean, doublePulse: Boolean = false) {
        if (!currentSettings.hapticFeedback) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = when {
                    error -> VibrationEffect.createWaveform(longArrayOf(0, 35, 45, 35), -1)
                    doublePulse -> VibrationEffect.createWaveform(longArrayOf(0, 18, 45, 24), -1)
                    else -> VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(effect)
            } else {
                vibrator.vibrate(if (error) 50L else 18L)
            }
        }
    }
}
