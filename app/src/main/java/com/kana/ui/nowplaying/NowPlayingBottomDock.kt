package com.kana.ui.nowplaying

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.audio.OutputState
import com.kana.lyrics.LyricsUiState
import com.kana.playback.PlayerUiState
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Bottom action bar / dock containing Lyrics, Output Device, Sleep Timer, and Queue.
 * Supports Glassmorphism with interactive radiant reflection waves ("Gelombang Pantulan Kaca")
 * and Standard theme solid/translucent surfaces.
 */
@Composable
fun NowPlayingBottomDock(
    playerUiState: PlayerUiState,
    outputState: OutputState,
    lyricsState: LyricsUiState,
    onOpenLyrics: () -> Unit,
    onOpenOutput: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenQueue: () -> Unit,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    if (KanaTheme.isKawaiiPop) {
        val pillShape = RoundedCornerShape(BerryPopTokens.RadiusPill)
        val isLyricsSynced = (lyricsState as? LyricsUiState.Success)?.lyrics?.isSynced == true
        val isOutputDac = outputState is OutputState.BitPerfectActive || outputState is OutputState.DacStandard
        val isSleepTimerActive = (playerUiState.sleepTimerRemainingSeconds ?: 0L) > 0L || playerUiState.sleepTimerRemainingSeconds == -1L
        val inactiveTint = BerryPopTokens.InkSoft
        val activeTint = BerryPopTokens.Accent

        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = BerryPopTokens.ShadowOffset)
                .stickerOutline(
                    shape = pillShape,
                    fill = BerryPopTokens.Paper,
                    strokeWidth = BerryPopTokens.StrokeWidth,
                    shadowOffset = BerryPopTokens.ShadowOffset,
                    outlineColor = BerryPopTokens.Ink,
                    shadowColor = BerryPopTokens.Ink
                )
                .padding(horizontal = 14.dp, vertical = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Lirik (ikon custom outline 2.5dp)
                IconButton(
                    onClick = onOpenLyrics,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_berry_lyrics),
                        contentDescription = "Lyrics and Info",
                        tint = if (isLyricsSynced) activeTint else inactiveTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // 2. Output Audio (ikon custom outline 2.5dp)
                IconButton(
                    onClick = onOpenOutput,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isOutputDac) R.drawable.ic_berry_usb else R.drawable.ic_berry_speaker
                        ),
                        contentDescription = "Output Device Route",
                        tint = if (isOutputDac) activeTint else inactiveTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // 3. Sleep Timer (ikon custom outline 2.5dp)
                IconButton(
                    onClick = onOpenSleepTimer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_berry_timer),
                            contentDescription = "Pengatur Waktu Tidur",
                            tint = if (isSleepTimerActive) activeTint else inactiveTint,
                            modifier = Modifier.size(24.dp)
                        )
                        if (isSleepTimerActive) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(activeTint)
                            )
                        }
                    }
                }

                // 4. Antrean (ikon custom outline 2.5dp)
                IconButton(
                    onClick = onOpenQueue,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_berry_queue),
                        contentDescription = "Queue",
                        tint = inactiveTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        return
    }

    val coroutineScope = rememberCoroutineScope()
    val dockShape = RoundedCornerShape(26.dp)

    val dockGlassBorder = if (isGlassEnabled) {
        Modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (isLight) 0.95f else 0.45f),
                    animatedSongAccent.copy(alpha = if (isLight) 0.28f else 0.30f),
                    Color.White.copy(alpha = if (isLight) 0.25f else 0.08f)
                )
            ),
            shape = dockShape
        )
    } else {
        Modifier
    }

    val dockHazeModifier = if (isGlassEnabled && hazeState != null) {
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = Glassmorphism.iosFrostedGlass(
                isLight = isLight,
                accentColor = animatedSongAccent,
                blurRadius = 40.dp,
                noiseFactor = 0.08f,
                tintAlphaOverride = if (isLight) 0.68f else 0.64f
            )
        )
    } else Modifier

    val dockBackground = if (isGlassEnabled) {
        if (hazeState != null) {
            // Subtle specular gradient sheen over the frosted blur
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (isLight) 0.22f else 0.08f),
                    Color.Transparent
                )
            )
        } else {
            if (isLight) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.88f),
                        Color(0xFFF2F5FB).copy(alpha = 0.72f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1B1E2E).copy(alpha = 0.82f),
                        Color(0xFF0D0F18).copy(alpha = 0.68f)
                    )
                )
            }
        }
    } else {
        val flatColor = if (isLight) KanaTheme.colors.surface.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.40f)
        Brush.linearGradient(listOf(flatColor, flatColor))
    }

    var waveOriginX by remember { mutableFloatStateOf(0.5f) }
    val waveProgress = remember { Animatable(0f) }
    val waveAlpha = remember { Animatable(0f) }

    val triggerGlassWave: (Float) -> Unit = { originFraction ->
        waveOriginX = originFraction
        coroutineScope.launch {
            waveProgress.snapTo(0f)
            waveAlpha.snapTo(1f)
            launch {
                waveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 550,
                        easing = CubicBezierEasing(0.10f, 0.90f, 0.20f, 1.0f)
                    )
                )
            }
            launch {
                delay(100)
                waveAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = 450,
                        easing = FastOutLinearInEasing
                    )
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isGlassEnabled) 12.dp else (if (isLight) 6.dp else 0.dp),
                shape = dockShape,
                ambientColor = if (isGlassEnabled) animatedSongAccent.copy(alpha = if (isLight) 0.12f else 0.20f) else Color.Black,
                spotColor = if (isGlassEnabled) {
                    if (isLight) animatedSongAccent.copy(alpha = 0.20f) else animatedSongAccent.copy(alpha = 0.25f)
                } else {
                    if (isLight) Color.Black.copy(alpha = 0.08f) else Color.Transparent
                }
            )
            .clip(dockShape)
            .then(dockHazeModifier)
            .then(dockGlassBorder)
            .background(dockBackground)
            .padding(horizontal = 16.dp, vertical = 2.dp)
    ) {
        // Glass Specular Refraction Top Highlight Line
        if (isGlassEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 24.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isLight) 0.95f else 0.40f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Interactive Glass Reflection Wave ("Gelombang Pantulan Kaca") on click
        if (isGlassEnabled && waveAlpha.value > 0.01f) {
            NowPlayingGlassReflectionWave(
                waveOriginX = waveOriginX,
                waveProgress = waveProgress.value,
                waveAlpha = waveAlpha.value,
                animatedSongAccent = animatedSongAccent,
                isLight = isLight,
                dockShape = dockShape
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isLyricsSynced = (lyricsState as? LyricsUiState.Success)?.lyrics?.isSynced == true
            val isOutputDac = outputState is OutputState.BitPerfectActive || outputState is OutputState.DacStandard
            val isSleepTimerActive = (playerUiState.sleepTimerRemainingSeconds ?: 0L) > 0L || playerUiState.sleepTimerRemainingSeconds == -1L
            val dockInactiveTint = if (isGlassEnabled) {
                if (isLight) Color(0xFF3C4257).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.74f)
            } else {
                if (isLight) Color(0xFF4C5065) else Color.White.copy(alpha = 0.70f)
            }

            // 1. Lyrics
            IconButton(
                onClick = {
                    if (isGlassEnabled) triggerGlassWave(0.12f)
                    onOpenLyrics()
                },
                modifier = Modifier.size(46.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_lyrics),
                    contentDescription = "Lyrics and Info",
                    tint = if (isLyricsSynced) animatedSongAccent else dockInactiveTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            // 2. Output Device
            IconButton(
                onClick = {
                    if (isGlassEnabled) triggerGlassWave(0.38f)
                    onOpenOutput()
                },
                modifier = Modifier.size(46.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isOutputDac) R.drawable.ic_usb else R.drawable.ic_speaker
                    ),
                    contentDescription = "Output Device Route",
                    tint = if (isOutputDac) animatedSongAccent else dockInactiveTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            // 3. Sleep Timer
            IconButton(
                onClick = {
                    if (isGlassEnabled) triggerGlassWave(0.62f)
                    onOpenSleepTimer()
                },
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_timer),
                        contentDescription = "Pengatur Waktu Tidur",
                        tint = if (isSleepTimerActive) animatedSongAccent else dockInactiveTint,
                        modifier = Modifier.size(24.dp)
                    )
                    if (isSleepTimerActive) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(animatedSongAccent)
                        )
                    }
                }
            }

            // 4. Queue
            IconButton(
                onClick = {
                    if (isGlassEnabled) triggerGlassWave(0.88f)
                    onOpenQueue()
                },
                modifier = Modifier.size(46.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_queue),
                    contentDescription = "Queue",
                    tint = if (isGlassEnabled) dockInactiveTint else animatedSongAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Animated Canvas drawing the concentric glass ripples, caustics, and specular flashes.
 */
@Composable
fun NowPlayingGlassReflectionWave(
    waveOriginX: Float,
    waveProgress: Float,
    waveAlpha: Float,
    animatedSongAccent: Color,
    isLight: Boolean,
    dockShape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clip(dockShape)
    ) {
        val w = size.width
        val h = size.height
        val centerX = w * waveOriginX
        val centerY = h * 0.5f
        val maxRadius = w * 0.95f
        val currentRadius = maxRadius * waveProgress
        val alpha = waveAlpha

        if (currentRadius > 1f) {
            // 1. Concentric luminous glass reflection wave ring
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.75f to animatedSongAccent.copy(alpha = (if (isLight) 0.35f else 0.45f) * alpha),
                        0.88f to Color.White.copy(alpha = (if (isLight) 0.90f else 0.75f) * alpha),
                        0.95f to Color.White.copy(alpha = (if (isLight) 0.60f else 0.50f) * alpha),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(centerX, centerY),
                    radius = currentRadius
                ),
                center = Offset(centerX, centerY),
                radius = currentRadius
            )

            // 2. Inner caustic tint fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedSongAccent.copy(alpha = (if (isLight) 0.22f else 0.28f) * alpha),
                        Color.Transparent
                    ),
                    center = Offset(centerX, centerY),
                    radius = currentRadius * 0.65f
                ),
                center = Offset(centerX, centerY),
                radius = currentRadius * 0.65f
            )
        }

        // 3. Specular Bevel Flash along the top reflection rim
        val sweepOffset = (waveProgress * 2f - 1f) * (w * 0.4f)
        val sweepX = centerX + sweepOffset
        val sweepWidth = w * 0.35f
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = (if (isLight) 0.95f else 0.70f) * alpha),
                    Color.Transparent
                ),
                startX = (sweepX - sweepWidth * 0.5f).coerceAtLeast(0f),
                endX = (sweepX + sweepWidth * 0.5f).coerceAtMost(w)
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, 2.5f)
        )
    }
}
