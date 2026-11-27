package com.kana.ui.nowplaying

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.kana.ui.theme.ADAPTIVE_BLUR_DP
import com.kana.ui.theme.KanaTheme
import com.kana.util.ColorUtils
import kotlin.math.cos
import kotlin.math.sin

/**
 * Background layer for NowPlayingScreen supporting both Glassmorphism and Standard/Classic themes.
 * Featuring living chromatic aurora caustics, adaptive light/dark frosted scrims,
 * seamless full-bleed color-matched canvas, and Apple Music-grade specular refraction sheens.
 */
@Composable
fun NowPlayingBackground(
    isGlassEnabled: Boolean,
    isLight: Boolean,
    fullCoverArtEnabled: Boolean,
    coverBitmap: Bitmap?,
    animatedSongAccent: Color,
    baseScrim: Float,
    screenWidthPx: Float,
    screenHeightPx: Float,
    fullBleedPalette: ColorUtils.FullBleedPalette? = null,
    modifier: Modifier = Modifier
) {
    if (com.kana.ui.theme.KanaTheme.isKawaiiPop) {
        Box(modifier = modifier.fillMaxSize()) {
            com.kana.ui.theme.KawaiiBackground(modifier = Modifier.fillMaxSize()) {}
            if (fullCoverArtEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.35f to com.kana.ui.theme.KawaiiColors.Cream.copy(alpha = 0.35f),
                                0.55f to com.kana.ui.theme.KawaiiColors.Cream.copy(alpha = 0.86f),
                                1.00f to com.kana.ui.theme.KawaiiColors.Cream.copy(alpha = 0.96f)
                            )
                        )
                )
            }
        }
        return
    }

    // Living Aurora Caustics Animation: continuous organic fluid motion
    val infiniteTransition = rememberInfiniteTransition(label = "NowPlayingGlassAuroraTransition")

    val causticsAngle1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CausticsAngle1"
    )

    val causticsAngle2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "CausticsAngle2"
    )

    val causticsPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "CausticsPulse"
    )

    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ShimmerPhase"
    )

    // Chromatic harmonic color (36° hue shift) creates multi-tone Apple Music / visionOS liquid aurora
    val harmonicAccent = remember(animatedSongAccent) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(animatedSongAccent.toArgb(), hsv)
        hsv[0] = (hsv[0] + 36f) % 360f
        Color(android.graphics.Color.HSVToColor(hsv))
    }

    val orb1Center = remember(causticsAngle1, screenWidthPx, screenHeightPx) {
        Offset(
            x = screenWidthPx * (0.66f + 0.12f * cos(causticsAngle1)),
            y = screenHeightPx * (0.24f + 0.08f * sin(causticsAngle1))
        )
    }
    val orb2Center = remember(causticsAngle2, screenWidthPx, screenHeightPx) {
        Offset(
            x = screenWidthPx * (0.30f + 0.12f * sin(causticsAngle2)),
            y = screenHeightPx * (0.78f + 0.06f * cos(causticsAngle2))
        )
    }
    val orb3Center = remember(causticsAngle1, causticsAngle2, screenWidthPx, screenHeightPx) {
        Offset(
            x = screenWidthPx * (0.20f + 0.10f * cos(causticsAngle2)),
            y = screenHeightPx * (0.48f + 0.10f * sin(causticsAngle1))
        )
    }

    val matchedEdge = fullBleedPalette?.edgeColor ?: KanaTheme.colors.background
    val matchedAmbient = fullBleedPalette?.ambientColor ?: animatedSongAccent
    val matchedDeep = fullBleedPalette?.deepColor ?: KanaTheme.colors.background

    val backgroundBrushModifier = if (isGlassEnabled) {
        val baseTop = if (fullCoverArtEnabled) {
            matchedEdge
        } else {
            if (isLight) Color(0xFFFAFBFD) else Color(0xFF0F111B)
        }
        val baseMid = if (fullCoverArtEnabled) matchedAmbient else baseTop
        val baseBottom = if (fullCoverArtEnabled) {
            matchedDeep
        } else {
            if (isLight) Color(0xFFEFF2F8) else Color(0xFF06070B)
        }
        Modifier
            .background(
                if (fullCoverArtEnabled) {
                    Brush.verticalGradient(
                        0.00f to baseTop,
                        0.45f to baseTop,
                        0.72f to baseMid,
                        1.00f to baseBottom
                    )
                } else {
                    Brush.verticalGradient(listOf(baseTop, baseBottom))
                }
            )
            // Upper accent bloom (pulsing & drifting living caustics through frosted glass)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        animatedSongAccent.copy(alpha = if (isLight) 0.34f else 0.40f),
                        animatedSongAccent.copy(alpha = if (isLight) 0.12f else 0.16f),
                        Color.Transparent
                    ),
                    radius = screenWidthPx * 1.35f * causticsPulse,
                    center = orb1Center
                )
            )
            // Harmonic chromatic bloom (creates authentic Apple Music multi-tone aurora)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        harmonicAccent.copy(alpha = if (isLight) 0.22f else 0.28f),
                        harmonicAccent.copy(alpha = if (isLight) 0.07f else 0.10f),
                        Color.Transparent
                    ),
                    radius = screenWidthPx * 1.15f,
                    center = orb3Center
                )
            )
            // Lower accent ambient counter-glow (caustics behind controls & dock)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        (if (fullCoverArtEnabled) matchedAmbient else animatedSongAccent).copy(alpha = if (isLight) 0.26f else 0.34f),
                        animatedSongAccent.copy(alpha = if (isLight) 0.09f else 0.12f),
                        Color.Transparent
                    ),
                    radius = screenWidthPx * 1.25f * (2.25f - causticsPulse),
                    center = orb2Center
                )
            )
    } else if (fullCoverArtEnabled) {
        // Non-Glass Full-Bleed: latar belakang menyatu dengan warna tepi bawah & ambient cover
        Modifier
            .background(
                Brush.verticalGradient(
                    0.00f to matchedEdge,
                    0.46f to matchedEdge,
                    0.74f to matchedAmbient,
                    1.00f to matchedDeep
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        animatedSongAccent.copy(alpha = if (isLight) 0.16f else 0.20f),
                        Color.Transparent
                    ),
                    radius = screenWidthPx * 1.25f,
                    center = orb2Center
                )
            )
    } else {
        Modifier.background(KanaTheme.colors.background)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backgroundBrushModifier)
    ) {
        // Vibrant Blurred Album Art Background (pada Full-Bleed dipakai halus di bawah agar warna & tekstur menyambung mulus)
        Crossfade(
            targetState = coverBitmap,
            animationSpec = tween(durationMillis = 600),
            label = "AlbumArtBackgroundCrossfade",
            modifier = Modifier.fillMaxSize()
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.45f
                            scaleY = 1.45f
                            alpha = when {
                                fullCoverArtEnabled && isGlassEnabled -> if (isLight) 0.26f else 0.44f
                                fullCoverArtEnabled -> if (isLight) 0.18f else 0.36f
                                isGlassEnabled -> 0.88f
                                else -> 0.98f
                            }
                        }
                        .blur(if (isGlassEnabled || fullCoverArtEnabled) 60.dp else ADAPTIVE_BLUR_DP)
                )
            }
        }

        // Scrim overlay adaptif agar kontrol, judul, dan lirik tetap kontras tinggi tanpa garis potong
        val scrimColors = when {
            fullCoverArtEnabled && isGlassEnabled -> {
                if (isLight) {
                    listOf(
                        matchedEdge.copy(alpha = 0.42f),
                        Color(0xFFF6F8FC).copy(alpha = 0.64f),
                        matchedDeep.copy(alpha = 0.82f)
                    )
                } else {
                    listOf(
                        matchedEdge.copy(alpha = 0.34f),
                        matchedAmbient.copy(alpha = 0.46f),
                        Color(0xFF06070D).copy(alpha = 0.62f)
                    )
                }
            }
            fullCoverArtEnabled -> {
                if (isLight) {
                    listOf(
                        matchedEdge.copy(alpha = 0.46f),
                        matchedEdge.copy(alpha = 0.68f),
                        matchedDeep.copy(alpha = 0.84f)
                    )
                } else {
                    listOf(
                        matchedEdge.copy(alpha = 0.36f),
                        matchedDeep.copy(alpha = 0.62f),
                        KanaTheme.colors.background.copy(alpha = 0.78f)
                    )
                }
            }
            isGlassEnabled -> {
                if (isLight) {
                    listOf(
                        Color(0xFFF8FAFE).copy(alpha = 0.62f),
                        Color(0xFFF1F4FA).copy(alpha = 0.80f)
                    )
                } else {
                    listOf(
                        Color(0xFF0A0C14).copy(alpha = 0.36f),
                        Color(0xFF06070D).copy(alpha = 0.62f)
                    )
                }
            }
            else -> {
                if (isLight) {
                    listOf(
                        Color.White.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.72f)
                    )
                } else {
                    listOf(
                        Color.Black.copy(alpha = (baseScrim - 0.05f).coerceAtLeast(0.15f)),
                        Color.Black.copy(alpha = (baseScrim + 0.10f).coerceAtMost(0.48f))
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colors = scrimColors))
        )

        // Authentic Frosted Glass Diagonal Specular Sheen & Glare Overlay
        if (isGlassEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = (if (isLight) 0.28f else 0.10f) * shimmerPhase),
                                0.18f to Color.White.copy(alpha = (if (isLight) 0.14f else 0.05f) * shimmerPhase),
                                0.42f to Color.Transparent,
                                0.68f to Color.White.copy(alpha = (if (isLight) 0.08f else 0.03f) * shimmerPhase),
                                1.00f to Color.Transparent
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(screenWidthPx * 1.2f, screenHeightPx * 0.85f)
                        )
                    )
            )

            // Top Refractive Highlight Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 28.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = (if (isLight) 0.95f else 0.40f) * shimmerPhase),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Creates the sheet glass top border modifier when Glass theme is active.
 */
fun Modifier.nowPlayingSheetBorder(isGlassEnabled: Boolean, isLight: Boolean): Modifier = if (isGlassEnabled) {
    this.border(
        width = 1.2.dp,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = if (isLight) 0.95f else 0.45f),
                0.08f to Color.White.copy(alpha = if (isLight) 0.45f else 0.15f),
                0.30f to Color.Transparent,
                1.00f to Color.Transparent
            )
        ),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    )
} else {
    this
}
