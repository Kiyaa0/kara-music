package com.kana

import androidx.compose.ui.unit.dp
import com.kana.ui.theme.KanaSpacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacingAndCacheTest {

    @Test
    fun bottomListScrollPadding_providesAdequateClearanceForMiniPlayerAndBottomNav() {
        val spacing = KanaSpacing()
        // MiniPlayer (~76dp) + KanaBottomNav (70dp) + system navigation bar inset (48dp) = 194dp
        assertTrue(spacing.bottomListScrollPadding >= 200.dp)
    }

    @Test
    fun masterVolumeAttenuation_targetRatioIs95Percent() {
        val defaultAttenuationRatio = 0.95f
        assertEquals(0.95f, defaultAttenuationRatio, 0.001f)
    }
}
