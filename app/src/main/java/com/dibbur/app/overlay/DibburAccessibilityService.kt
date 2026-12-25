package com.dibbur.app.overlay

import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Monitors when any Android soft keyboard (Gboard, Samsung Keyboard, SwiftKey, etc.) is visible,
 * reports its exact screen top coordinate so the floating Dibbur pill hovers cleanly right above
 * the keyboard, and injects transcribed Yeshivish/Hebrew/English text directly into the focused
 * text field at the cursor position.
 */
class DibburAccessibilityService : AccessibilityService() {
    companion object {
        private const val TAG = "DibburA11yService"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastFocusedEditable: AccessibilityNodeInfo? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "Dibbur Accessibility Service connected")
        KeyboardStateBridge.onAccessibilityConnected(::insertTextIntoActiveField)
        inspectKeyboardWindows()
        if (Settings.canDrawOverlays(this)) {
            FloatingOverlayService.start(this)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        // Track active editable field whenever focus/click/selection changes
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED
        ) {
            event.source?.let { source ->
                if (source.isEditable) {
                    lastFocusedEditable = source
                }
            }
        }

        inspectKeyboardWindows()
    }

    override fun onInterrupt() {
        Log.w(TAG, "Dibbur Accessibility Service interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        lastFocusedEditable = null
        KeyboardStateBridge.onAccessibilityDisconnected()
    }

    private fun inspectKeyboardWindows() {
        val allWindows = runCatching { windows }.getOrNull().orEmpty()
        var imeRect: Rect? = null

        for (win in allWindows) {
            if (win.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                val r = Rect()
                win.getBoundsInScreen(r)
                if (r.height() > 100 && r.width() > 100) {
                    imeRect = r
                    break
                }
            }
        }

        if (imeRect != null) {
            KeyboardStateBridge.updateKeyboard(
                visible = true,
                topPx = imeRect.top,
                heightPx = imeRect.height(),
            )
            if (Settings.canDrawOverlays(this) && !KeyboardStateBridge.overlayRunning.value) {
                FloatingOverlayService.start(this)
            }
        } else {
            KeyboardStateBridge.updateKeyboard(visible = false, topPx = 0, heightPx = 0)
        }
    }

    /**
     * Inserts [text] directly into the currently focused editable field at the active cursor/selection.
     * Uses ACTION_SET_TEXT first (preserving existing text around cursor), falling back to
     * clipboard-preserving ACTION_PASTE for WebViews or custom editors.
     */
    private fun insertTextIntoActiveField(text: String): Boolean {
        if (text.isBlank()) return false

        val target = resolveEditableNode()
        if (target == null) {
            Log.w(TAG, "No focused editable node; copying transcript to clipboard")
            copyToClipboard(text)
            return false
        }

        // Attempt 1: Clean cursor-aware ACTION_SET_TEXT
        val setTextSucceeded = trySetTextAtCursor(target, text)
        if (setTextSucceeded) {
            return true
        }

        // Attempt 2: Clipboard-preserving ACTION_PASTE fallback (works in WebViews / rich editors)
        val pasteSucceeded = tryPastePreservingClipboard(target, text)
        if (pasteSucceeded) {
            return true
        }

        // Last resort: leave on clipboard so the user never loses their dictation
        copyToClipboard(text)
        return false
    }

    private fun resolveEditableNode(): AccessibilityNodeInfo? {
        val focused = runCatching { findFocus(AccessibilityNodeInfo.FOCUS_INPUT) }.getOrNull()
        if (focused != null && focused.isEditable) {
            lastFocusedEditable = focused
            return focused
        }
        val cached = lastFocusedEditable
        if (cached != null) {
            val refreshed = runCatching { cached.refresh() }.getOrDefault(false)
            if (refreshed && cached.isEditable) {
                return cached
            }
        }
        // Scan active application window for a focused editable field
        val root = runCatching { rootInActiveWindow }.getOrNull()
        return root?.let { findEditableDescendant(it) }
    }

    private fun findEditableDescendant(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable && node.isFocused) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findEditableDescendant(child)
            if (match != null) return match
        }
        return null
    }

    private fun trySetTextAtCursor(node: AccessibilityNodeInfo, insert: String): Boolean {
        return runCatching {
            val showingHint = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && node.isShowingHintText
            val existing = if (showingHint) "" else (node.text?.toString() ?: "")

            val selStart = node.textSelectionStart.takeIf { it in 0..existing.length } ?: existing.length
            val selEnd = node.textSelectionEnd.takeIf { it in selStart..existing.length } ?: selStart

            val prefix = existing.substring(0, selStart)
            val suffix = existing.substring(selEnd)
            val needsLeadingSpace = prefix.isNotEmpty() && !prefix.last().isWhitespace() &&
                insert.firstOrNull()?.let { it !in listOf('.', ',', '!', '?', ';', ':') } == true
            val needsTrailingSpace = suffix.isNotEmpty() && !suffix.first().isWhitespace()

            val piece = buildString {
                if (needsLeadingSpace) append(' ')
                append(insert)
                if (needsTrailingSpace) append(' ')
            }
            val updated = prefix + piece + suffix
            val newCursor = (prefix.length + piece.length).coerceAtMost(updated.length)

            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated)
            }
            val ok = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            if (ok) {
                val selArgs = Bundle().apply {
                    putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, newCursor)
                    putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, newCursor)
                }
                node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selArgs)
            }
            ok
        }.getOrDefault(false)
    }

    private fun tryPastePreservingClipboard(node: AccessibilityNodeInfo, text: String): Boolean {
        return runCatching {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val previousClip = clipboard.primaryClip
            clipboard.setPrimaryClip(ClipData.newPlainText("dibbur", text))
            val pasted = node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
            if (pasted && previousClip != null) {
                mainHandler.postDelayed({
                    runCatching { clipboard.setPrimaryClip(previousClip) }
                }, 450L)
            }
            pasted
        }.getOrDefault(false)
    }

    private fun copyToClipboard(text: String) {
        runCatching {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("dibbur", text))
        }
    }
}
