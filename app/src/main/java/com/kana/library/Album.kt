package com.kana.library

import android.net.Uri

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val songs: List<Song>,
    val artworkUri: Uri? = null
)
