package com.kana.lyrics

enum class LyricsSource(val label: String) {
    LOCAL_LRC("File .LRC"),
    EMBEDDED("Tag USLT / Audio"),
    LRCLIB_SYNCED("LRCLIB (Sinkron)"),
    LRCLIB_PLAIN("LRCLIB (Teks)"),
    NONE("Tidak Ada Lirik")
}

data class LyricsData(
    val isSynced: Boolean = false,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null,
    val translatedPlainLyrics: String? = null,
    val source: LyricsSource = LyricsSource.NONE,
    val trackName: String? = null,
    val artistName: String? = null,
    val timeOffsetMs: Long = 0L
)

data class LyricsSearchResult(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String? = null,
    val durationSeconds: Int = 0,
    val isSynced: Boolean = false,
    val syncedLyrics: String? = null,
    val plainLyrics: String? = null
)
