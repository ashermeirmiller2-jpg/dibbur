package com.dibbur.app.overlay

/**
 * State machine for the Wispr Flow-style floating Dibbur dictation pill.
 *
 * Transitions:
 * - [Idle] -> tap logo -> [Recording] (or [MicDenied] if permission/model missing)
 * - [Recording] -> tap Check (✓) -> [Transcribing] (shows "tran...")
 * - [Recording] -> tap nib/cancel -> [Idle]
 * - [Transcribing] -> text ready & inserted -> [Inserted] (shows gold ✓ circle) -> auto [Idle]
 * - [Transcribing] -> failure -> [MicDenied] -> auto [Idle]
 */
sealed class PillState {
    data object Idle : PillState()

    data class Recording(
        val amplitude: Float = 0f,
        val elapsedMs: Long = 0L,
    ) : PillState()

    data class Transcribing(
        val label: String = "tran",
    ) : PillState()

    data object Inserted : PillState()

    data class MicDenied(
        val reason: String = "Mic denied",
        val isModelIssue: Boolean = false,
    ) : PillState()
}

object PillStateReducer {
    fun onLogoClicked(
        current: PillState,
        hasMicPermission: Boolean,
        isModelReady: Boolean,
    ): PillState = when (current) {
        is PillState.Idle -> when {
            !hasMicPermission -> PillState.MicDenied("Mic permission needed", isModelIssue = false)
            !isModelReady -> PillState.MicDenied("Model not downloaded", isModelIssue = true)
            else -> PillState.Recording(amplitude = 0.08f, elapsedMs = 0L)
        }
        is PillState.Recording -> PillState.Idle // tapping logo while recording cancels
        is PillState.Transcribing -> current
        is PillState.Inserted -> PillState.Idle
        is PillState.MicDenied -> PillState.Idle
    }

    fun onCheckClicked(current: PillState): PillState = when (current) {
        is PillState.Recording -> PillState.Transcribing(label = "tran")
        else -> current
    }

    fun onTranscriptionSuccess(current: PillState): PillState = when (current) {
        is PillState.Transcribing -> PillState.Inserted
        else -> current
    }

    fun onTranscriptionError(current: PillState, reason: String): PillState =
        PillState.MicDenied(reason = reason, isModelIssue = false)
}
