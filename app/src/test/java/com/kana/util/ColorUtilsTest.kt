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

    @Test
    fun extractFullBleedPalette_nullBitmapDarkFallsBackToThemeColors() {
        val bg = androidx.compose.ui.graphics.Color(0xFF10121A)
        val accent = androidx.compose.ui.graphics.Color(0xFF5B8DEF)
        val palette = ColorUtils.extractFullBleedPalette(
            bitmap = null,
            isLight = false,
            themeBackground = bg,
            fallbackAccent = accent
        )
        assertEquals(bg, palette.edgeColor)
        assertEquals(accent, palette.ambientColor)
        assertEquals(bg, palette.deepColor)
        assertEquals(false, palette.isTopBright)
    }

    @Test
    fun extractFullBleedPalette_nullBitmapLightSetsTopBright() {
        val bg = androidx.compose.ui.graphics.Color(0xFFF6F8FC)
        val accent = androidx.compose.ui.graphics.Color(0xFF2E5BCC)
        val palette = ColorUtils.extractFullBleedPalette(
            bitmap = null,
            isLight = true,
            themeBackground = bg,
            fallbackAccent = accent
        )
        assertEquals(bg, palette.edgeColor)
        assertEquals(accent, palette.ambientColor)
        assertEquals(bg, palette.deepColor)
        assertEquals(true, palette.isTopBright)
    }
}
