package com.dibbur.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PillStateReducerTest {

    @Test
    fun idleToRecordingToTranToInsertedFullCycle() {
        // 1. Idle -> Tap Logo -> Recording (waveform opens)
        val s1 = PillStateReducer.onLogoClicked(
            current = PillState.Idle,
            hasMicPermission = true,
            isModelReady = true,
        )
        assertTrue(s1 is PillState.Recording)

        // 2. Recording -> Tap Check -> Transcribing ("Transcribing")
        val s2 = PillStateReducer.onCheckClicked(s1)
        assertEquals(PillState.Transcribing(label = "Transcribing"), s2)

        // 3. Transcribing -> Success -> Inserted (gold checkmark circle)
        val s3 = PillStateReducer.onTranscriptionSuccess(s2)
        assertEquals(PillState.Inserted, s3)
    }

    @Test
    fun idleWithoutMicPermissionShowsMicDenied() {
        val next = PillStateReducer.onLogoClicked(
            current = PillState.Idle,
            hasMicPermission = false,
            isModelReady = true,
        )
        assertTrue(next is PillState.MicDenied)
        assertEquals(false, (next as PillState.MicDenied).isModelIssue)
    }

    @Test
    fun idleWithoutModelShowsModelMissingError() {
        val next = PillStateReducer.onLogoClicked(
            current = PillState.Idle,
            hasMicPermission = true,
            isModelReady = false,
        )
        assertTrue(next is PillState.MicDenied)
        assertEquals(true, (next as PillState.MicDenied).isModelIssue)
    }

    @Test
    fun tapLogoDuringRecordingCancelsBackToIdle() {
        val next = PillStateReducer.onLogoClicked(
            current = PillState.Recording(amplitude = 0.5f, elapsedMs = 1200L),
            hasMicPermission = true,
            isModelReady = true,
        )
        assertEquals(PillState.Idle, next)
    }
}
