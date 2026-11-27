package com.kana.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Brush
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
     * Authentic iOS / Apple Music Liquid & Frosted Glass style:
     * - Deep optical gaussian blur (40dp default)
     * - Fine micro-grain noise (0.07f) for physical etched glass depth without muddiness
     * - +42% color saturation boost (iOS UIVisualEffectView vibrancy)
     * - Calibrated translucent tinting so foreground icons/text stay legible even over bright UI underneath
     */
    fun iosFrostedGlass(
        isLight: Boolean,
        accentColor: Color = Color.Unspecified,
        blurRadius: Dp = 40.dp,
        noiseFactor: Float = 0.07f,
        tintAlphaOverride: Float? = null,
    ): HazeBlurStyle = HazeBlurStyle {
        blurRadius(blurRadius)
        noiseFactor(noiseFactor)
        colorEffects(
            buildList {
                // 1. Signature iOS Saturation Boost: makes colors beneath the glass vivid and luminous
                add(
                    HazeColorEffect.colorFilter(
                        ColorFilter.colorMatrix(
                            ColorMatrix().apply {
                                setToSaturation(if (isLight) 1.38f else 1.44f)
                            }
                        )
                    )
                )

                // 2. Calibrated iOS Material Translucent Tint (prevents harsh color bleed-through)
                if (isLight) {
                    add(
                        HazeColorEffect.tint(
                            Color(0xFFF7F8FC).copy(alpha = tintAlphaOverride ?: 0.66f)
                        )
                    )
                } else {
                    add(
                        HazeColorEffect.tint(
                            Color(0xFF101320).copy(alpha = tintAlphaOverride ?: 0.62f)
                        )
                    )
                }

                // 3. Subtle chromatic refraction matching song accent
                if (accentColor.isSpecified && accentColor != Color.Transparent) {
                    add(
                        HazeColorEffect.tint(
                            accentColor.copy(alpha = if (isLight) 0.05f else 0.07f)
                        )
                    )
                }
            }
        )
    }

    /**
     * Standard frosted card fill brush for screens layered over the Glass wallpaper.
     */
    fun cardFillBrush(
        isLight: Boolean,
        accentColor: Color = Color.Unspecified
    ): Brush {
        return if (isLight) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.68f),
                    Color(0xFFF3F6FC).copy(alpha = 0.56f)
                )
            )
        } else {
            val baseTop = Color(0xFF1A1E2E).copy(alpha = 0.60f)
            val baseBottom = if (accentColor.isSpecified && accentColor != Color.Transparent) {
                Color(0xFF111420).copy(alpha = 0.54f)
            } else {
                Color(0xFF10131F).copy(alpha = 0.54f)
            }
            Brush.verticalGradient(listOf(baseTop, baseBottom))
        }
    }

    /**
     * Subtle specular top-lit border characteristic of iPhone / iOS Liquid Glass surfaces.
     */
    fun specularBorder(
        isLight: Boolean,
        accentColor: Color = Color.Unspecified,
        width: Dp = 1.dp
    ): BorderStroke {
        val midStop = if (accentColor.isSpecified && accentColor != Color.Transparent) {
            accentColor.copy(alpha = if (isLight) 0.18f else 0.22f)
        } else {
            Color.White.copy(alpha = if (isLight) 0.40f else 0.14f)
        }
        return BorderStroke(
            width = width,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (isLight) 0.92f else 0.34f),
                    midStop,
                    Color.White.copy(alpha = if (isLight) 0.28f else 0.07f)
                )
            )
        )
    }
}
