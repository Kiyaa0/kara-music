package com.kana.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorUtilsTest {

    @Test
    fun calculateLuminance_blackIsZero() {
        val lum = ColorUtils.calculateLuminance(0, 0, 0)
        assertEquals(0.0, lum, 0.0001)
    }

    @Test
    fun calculateLuminance_whiteIsOne() {
        val lum = ColorUtils.calculateLuminance(255, 255, 255)
        assertEquals(1.0, lum, 0.0001)
    }

    @Test
    fun calculateContrastRatio_whiteOnBlackIsMax() {
        val contrast = ColorUtils.calculateContrastRatio(1.0, 0.0)
        assertEquals(21.0, contrast, 0.01)
    }

    @Test
    fun calculateContrastRatio_identicalColorsIsOne() {
        val contrast = ColorUtils.calculateContrastRatio(0.5, 0.5)
        assertEquals(1.0, contrast, 0.0001)
    }

    @Test
    fun ensureContrast_darkImageUsesMinimumScrim() {
        val darkLuminances = DoubleArray(1024) { 0.0 }
        val scrim = ColorUtils.ensureContrastFromLuminances(darkLuminances)
        assertEquals(0.30f, scrim, 0.0001f)
    }

    @Test
    fun ensureContrast_pureWhiteImageFallsBackToMaxScrim() {
        // DESIGN.md §5.3: Bila tidak ada nilai yang memenuhi, pakai 0.65.
        val brightLuminances = DoubleArray(1024) { 1.0 }
        val scrim = ColorUtils.ensureContrastFromLuminances(brightLuminances)
        assertEquals(0.65f, scrim, 0.0001f)
    }

    @Test
    fun ensureContrast_moderateLuminanceProducesAtLeast45Contrast() {
        val moderateLuminances = DoubleArray(1024) { 0.25 }
        val scrim = ColorUtils.ensureContrastFromLuminances(moderateLuminances)
        val bgLum = 0.25 * (1.0 - scrim)
        val textLum = 0.70 * 1.0 + 0.30 * bgLum
        val contrast = ColorUtils.calculateContrastRatio(textLum, bgLum)
        assertTrue("Contrast $contrast should be >= 4.5", contrast >= 4.5)
    }
}
