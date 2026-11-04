package com.kana.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect

object Glassmorphism {
    /**
     * Authentic iOS / Apple Music Frosted Glass style:
     * - Deep optical gaussian blur (36dp)
     * - Subtle micro-grain noise (0.10f) to mimic etched physical glass and prevent banding
     * - +35% color saturation boost (iOS UIVisualEffectView vibrancy)
     * - Pure crystal translucent tinting (milky white in light mode, smoky obsidian in dark mode)
     */
    fun iosFrostedGlass(
        isLight: Boolean,
        accentColor: Color = Color.Unspecified,
        blurRadius: Dp = 36.dp,
        noiseFactor: Float = 0.10f,
    ): HazeBlurStyle = HazeBlurStyle {
        blurRadius(blurRadius)
        noiseFactor(noiseFactor)
        colorEffects(
            buildList {
                // 1. Signature iOS Saturation Boost: makes colors beneath the glass vivid and juicy
                add(
                    HazeColorEffect.colorFilter(
                        ColorFilter.colorMatrix(
                            ColorMatrix().apply {
                                setToSaturation(1.35f)
                            }
                        )
                    )
                )

                // 2. Base Translucent Glass Tint
                if (isLight) {
                    add(
                        HazeColorEffect.tint(
                            Color.White.copy(alpha = 0.45f)
                        )
                    )
                } else {
                    add(
                        HazeColorEffect.tint(
                            Color(0xFF141724).copy(alpha = 0.38f)
                        )
                    )
                }

                // 3. Subtle chromatic refraction matching song accent
                if (accentColor.isSpecified && accentColor != Color.Transparent) {
                    add(
                        HazeColorEffect.tint(
                            accentColor.copy(alpha = if (isLight) 0.06f else 0.08f)
                        )
                    )
                }
            }
        )
    }
}
