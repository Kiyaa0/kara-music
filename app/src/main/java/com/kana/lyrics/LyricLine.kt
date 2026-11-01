package com.kana.lyrics

data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val translation: String? = null,
    val romaji: String? = null
)
