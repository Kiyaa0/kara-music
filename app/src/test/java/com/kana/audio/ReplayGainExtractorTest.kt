package com.kana.audio

import com.kana.settings.ReplayGainMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplayGainExtractorTest {

    @Test
    fun replayGainInfo_computeVolumeScale_trackModeWithoutClipping() {
        val info = ReplayGainInfo(
            trackGainDb = -6.0f,
            trackPeak = 0.5f,
            albumGainDb = -3.0f,
            albumPeak = 0.8f
        )
        // -6 dB gives scale ~ 0.501187
        val scale = info.computeVolumeScale(
            mode = ReplayGainMode.TRACK,
            preAmpDb = 0.0f,
            preventClipping = true
        )
        assertEquals(0.501f, scale, 0.01f)
    }

    @Test
    fun replayGainInfo_computeVolumeScale_albumMode() {
        val info = ReplayGainInfo(
            trackGainDb = -6.0f,
            trackPeak = 0.5f,
            albumGainDb = 0.0f,
            albumPeak = 0.9f
        )
        // 0 dB gives scale = 1.0
        val scale = info.computeVolumeScale(
            mode = ReplayGainMode.ALBUM,
            preAmpDb = 0.0f,
            preventClipping = true
        )
        assertEquals(1.0f, scale, 0.01f)
    }

    @Test
    fun replayGainInfo_computeVolumeScale_preAmpGainApplied() {
        val info = ReplayGainInfo(
            trackGainDb = -3.0f,
            trackPeak = 0.5f
        )
        // -3 dB + 3 dB pre-amp = 0 dB -> scale = 1.0
        val scale = info.computeVolumeScale(
            mode = ReplayGainMode.TRACK,
            preAmpDb = 3.0f,
            preventClipping = false
        )
        assertEquals(1.0f, scale, 0.01f)
    }

    @Test
    fun replayGainInfo_computeVolumeScale_preventClipping_limitsScale() {
        val info = ReplayGainInfo(
            trackGainDb = 6.0f,
            trackPeak = 0.95f // max allowed scale = 1 / 0.95 ~ 1.0526
        )
        // 6 dB would normally be ~1.995, but peak is 0.95 so peak limiter limits scale to <= 1.053
        val scale = info.computeVolumeScale(
            mode = ReplayGainMode.TRACK,
            preAmpDb = 0.0f,
            preventClipping = true
        )
        assertTrue("Scale must be clamped by peak limiter", scale <= 1.053f)
        assertEquals(1.0526f, scale, 0.01f)
    }

    @Test
    fun parseFromBuffer_extractsFlacVorbisComments() {
        val sampleVorbisHeader = """
            VENDOR=reference libFLAC 1.4.2
            TITLE=Night Sky
            ARTIST=Kana
            REPLAYGAIN_TRACK_GAIN=-4.20 dB
            REPLAYGAIN_TRACK_PEAK=0.985210
            REPLAYGAIN_ALBUM_GAIN=-5.10 dB
            REPLAYGAIN_ALBUM_PEAK=1.002300
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val info = ReplayGainExtractor.parseFromBuffer(sampleVorbisHeader, sampleVorbisHeader.size)

        assertTrue(info.hasReplayGain)
        assertEquals(-4.20f, info.trackGainDb ?: 0f, 0.001f)
        assertEquals(0.985210f, info.trackPeak ?: 0f, 0.00001f)
        assertEquals(-5.10f, info.albumGainDb ?: 0f, 0.001f)
        assertEquals(1.002300f, info.albumPeak ?: 0f, 0.00001f)
    }

    @Test
    fun parseFromBuffer_extractsR128OpusTags() {
        val sampleOpusHeader = """
            OpusTags
            ENCODER=opusenc from opus-tools 0.2
            R128_TRACK_GAIN=-2.50
            R128_ALBUM_GAIN=-3.00
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val info = ReplayGainExtractor.parseFromBuffer(sampleOpusHeader, sampleOpusHeader.size)

        assertTrue(info.hasReplayGain)
        assertEquals(-2.50f, info.trackGainDb ?: 0f, 0.001f)
        assertEquals(-3.00f, info.albumGainDb ?: 0f, 0.001f)
    }

    @Test
    fun parseFromBuffer_emptyHeader_returnsNullGain() {
        val emptyBytes = ByteArray(32)
        val info = ReplayGainExtractor.parseFromBuffer(emptyBytes, emptyBytes.size)

        assertFalse(info.hasReplayGain)
        assertNull(info.trackGainDb)
        assertNull(info.albumGainDb)
    }
}
