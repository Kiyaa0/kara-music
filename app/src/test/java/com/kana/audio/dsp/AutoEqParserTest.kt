package com.kana.audio.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoEqParserTest {

    @Test
    fun parseWaveletGraphicEqTxt_extractsTenInterpolatedBands() {
        val content = """
            # Sample Wavelet AutoEq export
            GraphicEQ: 25 -2.4; 40 -1.8; 63 -0.5; 100 0.8; 160 1.4; 250 1.0; 400 0.0; 630 -0.8; 1000 0.2; 1600 1.8; 2500 2.5; 4000 0.5; 6300 -1.5; 10000 -2.0; 16000 0.4
        """.trimIndent()

        val result = AutoEqParser.parseAutoEqText("Moondrop Blessing 3.txt", content)
        assertTrue(result.isSuccess)
        val model = result.getOrThrow()

        assertEquals("Moondrop Blessing 3", model.name)
        assertEquals("Wavelet GraphicEQ", model.target)
        assertEquals(10, model.curve10Band.size)
        assertTrue(model.isCustomImported)
        assertTrue(model.parametricBands.isEmpty())
        // 31.25 Hz lies between 25 Hz (-2.4) and 40 Hz (-1.8)
        assertTrue(model.curve10Band[0] in -2.45f..-1.75f)
        // 1 kHz exact anchor
        assertEquals(0.2f, model.curve10Band[5], 0.05f)
    }

    @Test
    fun parseEqualizerApoTxt_extractsPreampAndTypedFilters() {
        val content = """
            Preamp: -4.2 dB
            Filter 1: ON LS Fc 105 Hz Gain 3.8 dB Q 0.70
            Filter 2: ON PK Fc 1850 Hz Gain -2.5 dB Q 1.90
            Filter 3: OFF PK Fc 3500 Hz Gain 6.0 dB Q 2.00
            Filter 4: ON HS Fc 9500 Hz Gain 2.1 dB Q 0.71
        """.trimIndent()

        val result = AutoEqParser.parseAutoEqText("Sennheiser_HD600_APO.txt", content)
        assertTrue(result.isSuccess)
        val model = result.getOrThrow()

        assertEquals("Sennheiser_HD600_APO", model.name)
        assertEquals(-4.2f, model.preampDb, 0.01f)
        // OFF filter must be skipped
        assertEquals(3, model.parametricBands.size)
        assertEquals(PeqFilterType.LOW_SHELF, model.parametricBands[0].type)
        assertEquals(105f, model.parametricBands[0].freqHz, 0.1f)
        assertEquals(PeqFilterType.PEAKING, model.parametricBands[1].type)
        assertEquals(-2.5f, model.parametricBands[1].gainDb, 0.01f)
        assertEquals(PeqFilterType.HIGH_SHELF, model.parametricBands[2].type)
        assertEquals(10, model.curve10Band.size)
    }

    @Test
    fun parseEmptyOrUnsupportedTxt_returnsFailure() {
        val emptyRes = AutoEqParser.parseAutoEqText("empty.txt", "   \n# comment only")
        assertTrue(emptyRes.isFailure)

        val invalidRes = AutoEqParser.parseAutoEqText("random.txt", "Some random text without EQ values")
        assertTrue(invalidRes.isFailure)
    }
}
