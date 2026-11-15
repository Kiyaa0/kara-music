package com.kana.playback

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerUiStateTest {

    @Test
    fun defaultState_hasExpectedDefaults() {
        val state = PlayerUiState()

        assertNull(state.currentItemTitle)
        assertNull(state.currentItemArtist)
        assertNull(state.mediaUri)
        assertFalse(state.isPlaying)
        assertEquals(0L, state.currentPositionMs)
        assertEquals(0L, state.durationMs)
        assertFalse(state.shuffleModeEnabled)
        assertEquals(0, state.repeatMode)
        assertFalse(state.hasNext)
        assertFalse(state.hasPrevious)
        assertNull(state.errorMessage)
    }

    @Test
    fun copyState_withError_updatesErrorMessageProperly() {
        val state = PlayerUiState(isPlaying = true)
        val errorState = state.copy(errorMessage = "Gagal memutar: Track 1", isPlaying = false)

        assertFalse(errorState.isPlaying)
        assertEquals("Gagal memutar: Track 1", errorState.errorMessage)
    }

    @Test
    fun copyState_withQueueNavigation_updatesHasNextAndHasPrevious() {
        val state = PlayerUiState().copy(
            hasNext = true,
            hasPrevious = false
        )

        assertTrue(state.hasNext)
        assertFalse(state.hasPrevious)

        val middleState = state.copy(
            hasNext = true,
            hasPrevious = true
        )
        assertTrue(middleState.hasNext)
        assertTrue(middleState.hasPrevious)

        val endState = state.copy(
            hasNext = false,
            hasPrevious = true
        )
        assertFalse(endState.hasNext)
        assertTrue(endState.hasPrevious)
    }

    @Test
    fun progressFraction_calculation_safeAgainstZeroDuration() {
        val state = PlayerUiState(currentPositionMs = 0L, durationMs = 0L)
        val progress = if (state.durationMs > 0) {
            state.currentPositionMs.toFloat() / state.durationMs
        } else {
            0f
        }
        assertEquals(0f, progress, 0.001f)

        val activeState = PlayerUiState(currentPositionMs = 30_000L, durationMs = 60_000L)
        val activeProgress = if (activeState.durationMs > 0) {
            activeState.currentPositionMs.toFloat() / activeState.durationMs
        } else {
            0f
        }
        assertEquals(0.5f, activeProgress, 0.001f)
    }

    @Test
    fun repeatMode_cyclesAccurately() {
        val modeOff = 0
        val modeOne = 1
        val modeAll = 2

        var state = PlayerUiState(repeatMode = modeOff)
        assertEquals(0, state.repeatMode)

        state = state.copy(repeatMode = modeOne)
        assertEquals(1, state.repeatMode)

        state = state.copy(repeatMode = modeAll)
        assertEquals(2, state.repeatMode)
    }

    @Test
    fun seekDuration_preservesPlayingState() {
        val playingState = PlayerUiState(isPlaying = true, currentPositionMs = 10_000L, durationMs = 180_000L)
        val seekState = playingState.copy(currentPositionMs = 55_000L)

        assertTrue("Playback must not be paused when jumping duration", seekState.isPlaying)
        assertEquals(55_000L, seekState.currentPositionMs)
    }

    @Test
    fun abLoopState_togglesAndClearsCorrectly() {
        val initial = PlayerUiState()
        assertFalse(initial.isAbLoopActive)
        assertNull(initial.abLoopPointA)
        assertNull(initial.abLoopPointB)

        val loopActive = initial.copy(
            isAbLoopActive = true,
            abLoopPointA = 10_000L,
            abLoopPointB = 25_000L
        )
        assertTrue(loopActive.isAbLoopActive)
        assertEquals(10_000L, loopActive.abLoopPointA)
        assertEquals(25_000L, loopActive.abLoopPointB)

        val cleared = loopActive.copy(
            isAbLoopActive = false,
            abLoopPointA = null,
            abLoopPointB = null
        )
        assertFalse(cleared.isAbLoopActive)
        assertNull(cleared.abLoopPointA)
        assertNull(cleared.abLoopPointB)
    }
}
