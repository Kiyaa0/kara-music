package com.kana.library

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val mediaUri: Uri,
    val artworkUri: Uri? = null
)
