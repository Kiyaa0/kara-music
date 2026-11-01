package com.kana.audio

import android.content.Context
import android.net.Uri
import com.kana.settings.ReplayGainMode
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.Locale
import java.util.regex.Pattern
import kotlin.math.pow

data class ReplayGainInfo(
    val trackGainDb: Float? = null,
    val trackPeak: Float? = null,
    val albumGainDb: Float? = null,
    val albumPeak: Float? = null
) {
    val hasReplayGain: Boolean
        get() = trackGainDb != null || albumGainDb != null

    /**
     * Menghitung faktor skala linear volume (0.05f s/d 2.0f) berdasarkan mode (Track / Album),
     * pre-amp dalam dB, serta pembatas puncak (peak limiter) agar terhindar dari distorsi digital (clipping).
     */
    fun computeVolumeScale(
        mode: ReplayGainMode,
        preAmpDb: Float = 0.0f,
        preventClipping: Boolean = true
    ): Float {
        val gainDb = when (mode) {
            ReplayGainMode.ALBUM -> albumGainDb ?: trackGainDb ?: 0.0f
            ReplayGainMode.TRACK -> trackGainDb ?: albumGainDb ?: 0.0f
        }
        val peak = when (mode) {
            ReplayGainMode.ALBUM -> albumPeak ?: trackPeak ?: 1.0f
            ReplayGainMode.TRACK -> trackPeak ?: albumPeak ?: 1.0f
        }

        val totalGainDb = gainDb + preAmpDb
        var scale = 10.0.pow(totalGainDb / 20.0).toFloat()

        if (preventClipping && peak > 0.0f) {
            val maxAllowedScale = 1.0f / peak
            if (scale > maxAllowedScale) {
                scale = maxAllowedScale
            }
        }

        return scale.coerceIn(0.05f, 2.0f)
    }
}

object ReplayGainExtractor {

    private const val MAX_HEADER_READ_BYTES = 65536 // 64 KB is ample for FLAC/ID3/Vorbis headers

    private val TRACK_GAIN_REGEX = Pattern.compile(
        """(?:replaygain_track_gain|r128_track_gain)[\s:=]+([+-]?[0-9]*\.?[0-9]+)""",
        Pattern.CASE_INSENSITIVE
    )
    private val TRACK_PEAK_REGEX = Pattern.compile(
        """(?:replaygain_track_peak)[\s:=]+([0-9]*\.?[0-9]+)""",
        Pattern.CASE_INSENSITIVE
    )
    private val ALBUM_GAIN_REGEX = Pattern.compile(
        """(?:replaygain_album_gain|r128_album_gain)[\s:=]+([+-]?[0-9]*\.?[0-9]+)""",
        Pattern.CASE_INSENSITIVE
    )
    private val ALBUM_PEAK_REGEX = Pattern.compile(
        """(?:replaygain_album_peak)[\s:=]+([0-9]*\.?[0-9]+)""",
        Pattern.CASE_INSENSITIVE
    )

    fun extract(context: Context, uri: Uri): ReplayGainInfo {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                extract(stream)
            } ?: ReplayGainInfo()
        } catch (_: Exception) {
            ReplayGainInfo()
        }
    }

    fun extract(bytes: ByteArray): ReplayGainInfo {
        return extract(ByteArrayInputStream(bytes))
    }

    fun extract(inputStream: InputStream): ReplayGainInfo {
        val buffer = ByteArray(MAX_HEADER_READ_BYTES)
        var totalRead = 0
        while (totalRead < buffer.size) {
            val bytesRead = inputStream.read(buffer, totalRead, buffer.size - totalRead)
            if (bytesRead == -1) break
            totalRead += bytesRead
        }

        if (totalRead < 16) {
            return ReplayGainInfo()
        }

        return parseFromBuffer(buffer, totalRead)
    }

    fun parseFromBuffer(buffer: ByteArray, length: Int): ReplayGainInfo {
        // Convert header to ISO-8859-1 string which preserves raw 8-bit bytes 1:1
        val headerString = String(buffer, 0, length, Charsets.ISO_8859_1)

        var trackGain: Float? = null
        var trackPeak: Float? = null
        var albumGain: Float? = null
        var albumPeak: Float? = null

        val trackGainMatcher = TRACK_GAIN_REGEX.matcher(headerString)
        if (trackGainMatcher.find()) {
            trackGain = trackGainMatcher.group(1)?.toFloatOrNull()
        }

        val trackPeakMatcher = TRACK_PEAK_REGEX.matcher(headerString)
        if (trackPeakMatcher.find()) {
            trackPeak = trackPeakMatcher.group(1)?.toFloatOrNull()
        }

        val albumGainMatcher = ALBUM_GAIN_REGEX.matcher(headerString)
        if (albumGainMatcher.find()) {
            albumGain = albumGainMatcher.group(1)?.toFloatOrNull()
        }

        val albumPeakMatcher = ALBUM_PEAK_REGEX.matcher(headerString)
        if (albumPeakMatcher.find()) {
            albumPeak = albumPeakMatcher.group(1)?.toFloatOrNull()
        }

        return ReplayGainInfo(
            trackGainDb = trackGain,
            trackPeak = trackPeak,
            albumGainDb = albumGain,
            albumPeak = albumPeak
        )
    }
}
