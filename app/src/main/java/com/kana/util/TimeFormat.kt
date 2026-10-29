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

    fun formatAlbumDuration(ms: Long, isIndonesian: Boolean = false): String {
        if (ms <= 0) return ""
        val totalSec = ms / 1000
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        val seconds = totalSec % 60
        return if (hours > 0) {
            if (isIndonesian) {
                if (minutes > 0) "${hours} jam ${minutes} mnt" else "${hours} jam"
            } else {
                if (minutes > 0) "${hours} hr ${minutes} min" else "${hours} hr"
            }
        } else {
            if (isIndonesian) {
                if (seconds > 0) "${minutes} mnt ${seconds} dtk" else "${minutes} mnt"
            } else {
                if (seconds > 0) "${minutes} min ${seconds} sec" else "${minutes} min"
            }
        }
    }
}
