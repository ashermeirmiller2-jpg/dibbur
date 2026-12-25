package com.dibbur.app.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class KeyboardState(
    val isVisible: Boolean = false,
    val topPx: Int = 0,
    val heightPx: Int = 0,
)

/**
 * Shared in-process bridge connecting [DibburAccessibilityService] (keyboard geometry + cursor text
 * injection) with [FloatingOverlayService] and the Settings UI.
 */
object KeyboardStateBridge {
    private val _accessibilityConnected = MutableStateFlow(false)
    val accessibilityConnected: StateFlow<Boolean> = _accessibilityConnected.asStateFlow()

    private val _keyboardState = MutableStateFlow(KeyboardState())
    val keyboardState: StateFlow<KeyboardState> = _keyboardState.asStateFlow()

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _dibburInForeground = MutableStateFlow(false)
    val dibburInForeground: StateFlow<Boolean> = _dibburInForeground.asStateFlow()

    @Volatile
    private var injector: ((String) -> Boolean)? = null

    fun setDibburInForeground(inForeground: Boolean) {
        _dibburInForeground.value = inForeground
    }

    fun onAccessibilityConnected(textInjector: (String) -> Boolean) {
        injector = textInjector
        _accessibilityConnected.value = true
    }

    fun onAccessibilityDisconnected() {
        injector = null
        _accessibilityConnected.value = false
        _keyboardState.value = KeyboardState(isVisible = false)
    }

    fun updateKeyboard(visible: Boolean, topPx: Int, heightPx: Int) {
        val current = _keyboardState.value
        if (current.isVisible != visible || current.topPx != topPx || current.heightPx != heightPx) {
            _keyboardState.value = KeyboardState(
                isVisible = visible,
                topPx = topPx,
                heightPx = heightPx,
            )
        }
    }

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
    }

    fun injectText(text: String): Boolean {
        return injector?.invoke(text) ?: false
    }
}
