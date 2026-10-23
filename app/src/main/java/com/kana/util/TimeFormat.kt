package com.kana.util

import java.util.Locale

object TimeFormat {
    fun formatMs(ms: Long): String {
        if (ms <= 0) return "0:00"
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    fun formatMsRemaining(ms: Long): String {
        return "-${formatMs(ms)}"
    }
}
