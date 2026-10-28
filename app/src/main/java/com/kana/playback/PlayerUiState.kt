package com.kana.playback

import android.net.Uri

data class PlayerUiState(
    val currentItemTitle: String? = null,
    val currentItemArtist: String? = null,
    val isPlaying: Boolean = false,
    val mediaUri: Uri? = null,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleModeEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val errorMessage: String? = null,
    val sleepTimerRemainingSeconds: Long? = null,
    val sleepTimerTotalMinutes: Int? = null
)
