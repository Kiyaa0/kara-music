package com.kana.playback

import android.net.Uri
import androidx.media3.common.C
import java.util.Locale

data class AudioTrackFormat(
    val sampleRate: Int = -1,
    val pcmEncoding: Int = -1,
    val bitsPerSample: Int = -1,
    val sampleMimeType: String? = null,
    val containerMimeType: String? = null,
    val averageBitrate: Int = -1,
    val bitrate: Int = -1
) {
    fun formatBadgeText(uri: Uri?, isUsbDac: Boolean): String? {
        if (sampleRate <= 0 && averageBitrate <= 0 && bitrate <= 0 && sampleMimeType == null && containerMimeType == null) {
            return null
        }

        val mime = (sampleMimeType ?: containerMimeType ?: "").lowercase(Locale.US)
        val ext = uri?.path?.substringAfterLast('.', "")?.lowercase(Locale.US) ?: ""

        val (formatName, isLossless) = when {
            mime.contains("flac") || ext == "flac" -> "FLAC" to true
            mime.contains("alac") || ext == "alac" -> "ALAC" to true
            mime.contains("wav") || mime.contains("wave") || ext == "wav" -> "WAV" to true
            mime.contains("aiff") || ext == "aif" || ext == "aiff" -> "AIFF" to true
            mime.contains("dsd") || mime.contains("dsf") || ext == "dsf" || ext == "dff" -> "DSD" to true
            mime.contains("mpeg") || mime.contains("mp3") || ext == "mp3" -> "MP3" to false
            mime.contains("aac") || mime.contains("mp4a") || ext == "aac" || ext == "m4a" -> "AAC" to false
            mime.contains("ogg") || mime.contains("vorbis") || ext == "ogg" -> "OGG" to false
            mime.contains("opus") || ext == "opus" -> "OPUS" to false
            mime.contains("wma") || ext == "wma" -> "WMA" to false
            else -> {
                if (ext.isNotBlank()) ext.uppercase(Locale.US) to false
                else (sampleMimeType?.substringAfterLast('/')?.uppercase(Locale.US) ?: "") to false
            }
        }

        if (formatName.isBlank()) return null

        fun formatSampleRateKhz(hz: Int): String {
            val khz = hz / 1000.0
            return if (khz % 1.0 == 0.0) {
                khz.toLong().toString()
            } else {
                String.format(Locale.US, "%.3f", khz).trimEnd('0').trimEnd('.')
            }
        }

        val baseText = if (isLossless) {
            val bitDepth = when {
                bitsPerSample > 0 -> bitsPerSample
                pcmEncoding == C.ENCODING_PCM_24BIT -> 24
                pcmEncoding == C.ENCODING_PCM_32BIT || pcmEncoding == C.ENCODING_PCM_FLOAT -> 32
                pcmEncoding == C.ENCODING_PCM_8BIT -> 8
                pcmEncoding == C.ENCODING_PCM_16BIT -> 16
                sampleRate >= 88200 -> 24
                else -> 16
            }
            if (sampleRate > 0) {
                "$formatName · ${bitDepth}-bit / ${formatSampleRateKhz(sampleRate)} kHz"
            } else {
                "$formatName · ${bitDepth}-bit"
            }
        } else {
            val rawBitrate = if (averageBitrate > 0) averageBitrate else bitrate
            val bitrateKbps = if (rawBitrate > 1000) (rawBitrate + 500) / 1000 else if (rawBitrate > 0) rawBitrate else 0
            if (bitrateKbps > 0) {
                "$formatName · ${bitrateKbps} kbps"
            } else if (sampleRate > 0) {
                "$formatName · ${formatSampleRateKhz(sampleRate)} kHz"
            } else {
                formatName
            }
        }

        return if (isUsbDac) {
            "$baseText · USB DAC"
        } else {
            baseText
        }
    }
}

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
    val sleepTimerTotalMinutes: Int? = null,
    val audioFormat: AudioTrackFormat? = null,
    val isUsbDacConnected: Boolean = false,
    val nextMediaUri: Uri? = null,
    val prevMediaUri: Uri? = null,
    val abLoopPointA: Long? = null,
    val abLoopPointB: Long? = null,
    val isAbLoopActive: Boolean = false
)
