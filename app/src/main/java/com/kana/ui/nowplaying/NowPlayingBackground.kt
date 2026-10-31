package com.kana.ui.nowplaying

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.kana.ui.theme.ADAPTIVE_BLUR_DP
import com.kana.ui.theme.KanaTheme

/**
 * Background layer for NowPlayingScreen supporting both Glassmorphism and Standard/Classic themes.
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
    modifier: Modifier = Modifier
) {
    val backgroundBrushModifier = if (isGlassEnabled) {
        val baseTop = if (isLight) Color(0xFFF7F8FD) else Color(0xFF10121D)
        val baseBottom = if (isLight) Color(0xFFE9EDF5) else Color(0xFF06070B)
        Modifier
            .background(Brush.verticalGradient(listOf(baseTop, baseBottom)))
            // Upper accent bloom (glow through frosted glass)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        animatedSongAccent.copy(alpha = if (isLight) 0.22f else 0.32f),
                        animatedSongAccent.copy(alpha = if (isLight) 0.06f else 0.10f),
                        Color.Transparent
                    ),
                    radius = screenWidthPx * 1.35f,
                    center = Offset(screenWidthPx * 0.70f, screenHeightPx * 0.28f)
                )
            )
            // Lower accent ambient counter-glow (caustics behind controls)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        animatedSongAccent.copy(alpha = if (isLight) 0.14f else 0.22f),
                        animatedSongAccent.copy(alpha = if (isLight) 0.04f else 0.06f),
                        Color.Transparent
                    ),
                    radius = screenWidthPx * 1.1f,
                    center = Offset(screenWidthPx * 0.25f, screenHeightPx * 0.78f)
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
        // Vibrant Blurred Album Art Background (when not in full cover art mode)
        if (!fullCoverArtEnabled) {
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
                                scaleX = 1.35f
                                scaleY = 1.35f
                                alpha = if (isGlassEnabled) 0.45f else 0.98f
                            }
                            .blur(if (isGlassEnabled) 36.dp else ADAPTIVE_BLUR_DP)
                    )
                }
            }

            // Scrim overlay to ensure readability
            val scrimColors = if (isGlassEnabled) {
                if (isLight) {
                    listOf(
                        Color.White.copy(alpha = 0.50f),
                        Color.White.copy(alpha = 0.72f)
                    )
                } else {
                    listOf(
                        Color.Black.copy(alpha = 0.30f),
                        Color.Black.copy(alpha = 0.55f)
                    )
                }
            } else {
                if (isLight) {
                    listOf(
                        Color.White.copy(alpha = 0.38f),
                        Color.White.copy(alpha = 0.58f)
                    )
                } else {
                    listOf(
                        Color.Black.copy(alpha = (baseScrim - 0.05f).coerceAtLeast(0.15f)),
                        Color.Black.copy(alpha = (baseScrim + 0.10f).coerceAtMost(0.48f))
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = scrimColors))
            )
        }

        // Authentic Frosted Glass Diagonal Specular Sheen & Glare Overlay
        if (isGlassEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = if (isLight) 0.24f else 0.09f),
                                0.18f to Color.White.copy(alpha = if (isLight) 0.12f else 0.04f),
                                0.42f to Color.Transparent,
                                0.68f to Color.White.copy(alpha = if (isLight) 0.06f else 0.02f),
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
                                Color.White.copy(alpha = if (isLight) 0.85f else 0.35f),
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
                0.00f to Color.White.copy(alpha = if (isLight) 0.90f else 0.45f),
                0.08f to Color.White.copy(alpha = if (isLight) 0.40f else 0.15f),
                0.30f to Color.Transparent,
                1.00f to Color.Transparent
            )
        ),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    )
} else {
    this
}
