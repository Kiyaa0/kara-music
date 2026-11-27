package com.kana.ui.nowplaying

import android.media.AudioManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.lyrics.LyricsUiState
import com.kana.playback.PlayerUiState
import com.kana.ui.components.KanaSlider
import com.kana.ui.components.TransportButton
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.KawaiiColors
import com.kana.ui.theme.stickerOutline
import com.kana.util.ColorUtils
import com.kana.util.TimeFormat
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Top header containing drag handle pill and active playlist/album subtitle.
 */
@Composable
fun NowPlayingHeader(
    activePlaylistName: String?,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    fullCoverArtEnabled: Boolean,
    animatedSongAccent: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBerryPop = KanaTheme.isKawaiiPop
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Drag Handle (Click or swipe down to dismiss)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isBerryPop && fullCoverArtEnabled) 24.dp else 18.dp)
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            if (isBerryPop && fullCoverArtEnabled) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(BerryPopTokens.RadiusPill))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(BerryPopTokens.Paper.copy(alpha = 0.92f))
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            when {
                                isBerryPop -> BerryPopTokens.Ink.copy(alpha = 0.30f)
                                fullCoverArtEnabled -> Color.White.copy(alpha = 0.65f)
                                isGlassEnabled -> animatedSongAccent.copy(alpha = if (isLight) 0.50f else 0.40f)
                                else -> KanaTheme.colors.onBackground.copy(alpha = 0.28f)
                            }
                        )
                )
            }
        }

        // Subtitle under top drag handle
        if (activePlaylistName != null) {
            val subtitleTint = when {
                isBerryPop && fullCoverArtEnabled -> BerryPopTokens.Paper.copy(alpha = 0.95f)
                isBerryPop -> BerryPopTokens.Ink
                fullCoverArtEnabled -> Color.White.copy(alpha = 0.92f)
                isGlassEnabled -> animatedSongAccent
                else -> KanaTheme.colors.accent
            }
            Row(
                modifier = Modifier
                    .padding(top = 1.dp, bottom = 4.dp)
                    .then(
                        if (isBerryPop && fullCoverArtEnabled) {
                            Modifier
                                .clip(RoundedCornerShape(BerryPopTokens.RadiusPill))
                                .background(Color.Black.copy(alpha = 0.24f))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        } else Modifier
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_playlist),
                    contentDescription = null,
                    tint = subtitleTint,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = activePlaylistName,
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 0.4.sp
                    ),
                    color = subtitleTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Track title, artist name, favorite button, and audio details button.
 */
@Composable
fun NowPlayingTrackInfo(
    title: String?,
    artist: String?,
    isFavorited: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenSongInfo: () -> Unit,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    titleModifier: Modifier = Modifier,
    artistModifier: Modifier = Modifier,
    isTextVisible: Boolean = true,
    enableMarquee: Boolean = isTextVisible,
    actionsAlpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isBerryPop = KanaTheme.isKawaiiPop

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(titleModifier)
                    .graphicsLayer { alpha = if (isTextVisible) 1f else 0f }
            ) {
                Text(
                    text = title ?: "Tidak Ada Lagu",
                    style = KanaTheme.typography.titleNowPlaying,
                    color = if (isBerryPop) BerryPopTokens.Ink else KanaTheme.colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (enableMarquee) Modifier.basicMarquee() else Modifier)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(artistModifier)
                    .graphicsLayer { alpha = if (isTextVisible) 1f else 0f }
            ) {
                Text(
                    text = artist ?: "Pilih lagu untuk diputar",
                    style = KanaTheme.typography.artistNowPlaying,
                    color = if (isBerryPop) BerryPopTokens.InkSoft else KanaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (enableMarquee) Modifier.basicMarquee() else Modifier)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            modifier = Modifier.graphicsLayer { alpha = actionsAlpha },
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quick Favorite Button (Individual song) - minimum 48dp di Berry Pop
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleFavorite()
                },
                modifier = Modifier.size(if (isBerryPop) 48.dp else 40.dp)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isFavorited) R.drawable.ic_favorite else R.drawable.ic_favorite_border
                    ),
                    contentDescription = if (isFavorited) "Hapus dari Favorit" else "Tambah ke Favorit",
                    tint = when {
                        isFavorited -> if (isBerryPop) KawaiiColors.Red else Color(0xFFEF4444)
                        isBerryPop -> BerryPopTokens.InkSoft
                        else -> KanaTheme.colors.onBackground
                    },
                    modifier = Modifier.size(24.dp)
                )
            }

            if (!isBerryPop) Spacer(modifier = Modifier.width(4.dp))

            // Song Details / Audio Info button (3-dots button)
            IconButton(
                onClick = onOpenSongInfo,
                modifier = Modifier.size(if (isBerryPop) 48.dp else 40.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_more_vert),
                    contentDescription = "Song Details and Audio Info",
                    tint = if (isBerryPop) BerryPopTokens.InkSoft else KanaTheme.colors.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Seek bar and duration counters.
 * Berry Pop uses a single dashed/dotted waveform seekbar with time labels beside it (no solid bar).
 */
@Composable
fun NowPlayingScrubber(
    currentPositionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    abLoopPointA: Long? = null,
    abLoopPointB: Long? = null,
    audioVisualizerEnabled: Boolean = true,
    isPlaying: Boolean = false,
    spectrumBins: List<Float> = emptyList(),
    onToggleAbLoop: () -> Unit = {},
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    modifier: Modifier = Modifier
) {
    if (KanaTheme.isKawaiiPop) {
        var isUserScrubbing by remember { mutableStateOf(false) }
        var scrubPositionMs by remember { mutableFloatStateOf(0f) }

        val totalDurationMs = durationMs.coerceAtLeast(1L)
        val currentPos = if (isUserScrubbing) scrubPositionMs.toLong() else currentPositionMs
        val remainingMs = (totalDurationMs - currentPos).coerceAtLeast(0L)
        val progressFraction = (currentPos.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)

        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TimeFormat.formatMs(currentPos),
                    style = KanaTheme.typography.timeLabel,
                    color = BerryPopTokens.Ink
                )

                BerryPopWaveformSeekbar(
                    progressFraction = progressFraction,
                    isPlaying = isPlaying,
                    spectrumBins = spectrumBins,
                    onScrubStartOrMove = { fraction ->
                        isUserScrubbing = true
                        scrubPositionMs = fraction * totalDurationMs.toFloat()
                    },
                    onScrubFinished = { fraction ->
                        val targetMs = (fraction * totalDurationMs.toFloat()).toLong()
                        scrubPositionMs = targetMs.toFloat()
                        onSeekTo(targetMs)
                        isUserScrubbing = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                )

                Text(
                    text = TimeFormat.formatMsRemaining(remainingMs),
                    style = KanaTheme.typography.timeLabel,
                    color = BerryPopTokens.Ink
                )
            }

            if (abLoopPointA != null) {
                val aStr = TimeFormat.formatMs(abLoopPointA)
                val bStr = if (abLoopPointB != null) TimeFormat.formatMs(abLoopPointB) else "..."
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(BerryPopTokens.RadiusPill))
                        .background(BerryPopTokens.Accent.copy(alpha = 0.16f))
                        .clickable(onClick = onToggleAbLoop)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Loop A-B ($aStr - $bStr)",
                        style = KanaTheme.typography.caption.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = BerryPopTokens.Ink
                    )
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        var isUserScrubbing by remember { mutableStateOf(false) }
        var scrubPositionMs by remember { mutableFloatStateOf(0f) }

        val totalDurationMs = durationMs.coerceAtLeast(1L)
        val currentPos = if (isUserScrubbing) {
            scrubPositionMs.toLong()
        } else {
            currentPositionMs
        }

        KanaSlider(
            value = currentPos.toFloat(),
            valueRange = 0f..totalDurationMs.toFloat(),
            activeTrackColor = if (isGlassEnabled) animatedSongAccent else null,
            inactiveTrackColor = if (isGlassEnabled) {
                if (isLight) animatedSongAccent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.18f)
            } else null,
            onValueChange = { newPos ->
                isUserScrubbing = true
                scrubPositionMs = newPos
            },
            onValueChangeFinished = {
                onSeekTo(scrubPositionMs.toLong())
                isUserScrubbing = false
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = TimeFormat.formatMs(currentPos),
                style = KanaTheme.typography.caption,
                color = if (isGlassEnabled) {
                    if (isLight) Color(0xFF3C4257).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.72f)
                } else KanaTheme.colors.onSurfaceVariant
            )

            if (abLoopPointA != null) {
                val aStr = TimeFormat.formatMs(abLoopPointA)
                val bStr = if (abLoopPointB != null) TimeFormat.formatMs(abLoopPointB) else "..."
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(animatedSongAccent.copy(alpha = 0.18f))
                        .clickable(onClick = onToggleAbLoop)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Loop A-B ($aStr - $bStr)",
                        style = KanaTheme.typography.caption.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = animatedSongAccent
                    )
                }
            } else if (audioVisualizerEnabled) {
                com.kana.ui.components.AudioVisualizer(
                    isPlaying = isPlaying,
                    accentColor = animatedSongAccent,
                    spectrumBins = spectrumBins,
                    height = 16.dp,
                    barCount = 22,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp)
                )
            }

            val remainingMs = (totalDurationMs - currentPos).coerceAtLeast(0L)
            Text(
                text = TimeFormat.formatMsRemaining(remainingMs),
                style = KanaTheme.typography.caption,
                color = if (isGlassEnabled) {
                    if (isLight) Color(0xFF3C4257).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.72f)
                } else KanaTheme.colors.onSurfaceVariant
            )
        }
    }
}

/**
 * Interactive dashed/dotted waveform seekbar for Berry Pop.
 * Played bars use `accent` (#8E5BD0), unplayed bars use `accent-dim` (#C9B8EE).
 */
@Composable
private fun BerryPopWaveformSeekbar(
    progressFraction: Float,
    isPlaying: Boolean,
    spectrumBins: List<Float>,
    onScrubStartOrMove: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentOnScrubMove by rememberUpdatedState(onScrubStartOrMove)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val barCount = 28
    val staticHeights = remember(barCount) {
        FloatArray(barCount) { i ->
            val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val env = sin(Math.PI * norm).toFloat().coerceAtLeast(0.22f)
            val ripple = (sin(i * 1.35) * 0.25 + sin(i * 2.4) * 0.15 + 0.65).toFloat()
            (env * ripple).coerceIn(0.24f, 1f)
        }
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    var lastFrac = (down.position.x / width).coerceIn(0f, 1f)
                    currentOnScrubMove(lastFrac)

                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.changedToUp()) {
                            change.consume()
                            lastFrac = (change.position.x / width).coerceIn(0f, 1f)
                            break
                        }
                        if (change.positionChange() != Offset.Zero) {
                            change.consume()
                            lastFrac = (change.position.x / width).coerceIn(0f, 1f)
                            currentOnScrubMove(lastFrac)
                        }
                    }
                    currentOnScrubFinished(lastFrac)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        ) {
            val slot = size.width / barCount
            val barWidth = (slot * 0.52f).coerceIn(2.2.dp.toPx(), 4.dp.toPx())
            val maxBarH = size.height
            val minBarH = 4.dp.toPx()
            val hasLiveSpectrum = isPlaying && spectrumBins.isNotEmpty() && spectrumBins.any { it > 0.015f }

            for (i in 0 until barCount) {
                val centerFrac = (i + 0.5f) / barCount
                val baseAmp = staticHeights[i]
                val liveAmp = if (hasLiveSpectrum) {
                    val idx = ((i.toFloat() / (barCount - 1)) * (spectrumBins.size - 1))
                        .toInt()
                        .coerceIn(0, spectrumBins.lastIndex)
                    (baseAmp * 0.68f + spectrumBins[idx] * 0.42f).coerceIn(0.24f, 1f)
                } else {
                    baseAmp
                }
                val barH = (maxBarH * liveAmp).coerceAtLeast(minBarH)
                val x = i * slot + (slot - barWidth) * 0.5f
                val y = (size.height - barH) * 0.5f
                val isPlayed = centerFrac <= progressFraction
                drawRoundRect(
                    color = if (isPlayed) BerryPopTokens.Accent else BerryPopTokens.AccentDim,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }
    }
}

/**
 * Transport controls: Shuffle, Skip Previous, Play/Pause, Skip Next, Repeat.
 */
@Composable
fun NowPlayingTransportControls(
    playerUiState: PlayerUiState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: (force: Boolean) -> Unit,
    onShuffleToggle: () -> Unit,
    onRepeatToggle: () -> Unit,
    onToggleAbLoop: () -> Unit = {},
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    modifier: Modifier = Modifier
) {
    if (KanaTheme.isKawaiiPop) {
        val haptic = LocalHapticFeedback.current
        val isShuffleActive = playerUiState.shuffleModeEnabled
        val isRepeatActive = playerUiState.repeatMode != 0
        val isRepeatOne = playerUiState.repeatMode == 1
        val isAbActive = playerUiState.isAbLoopActive || playerUiState.abLoopPointA != null

        val prevInteraction = remember { MutableInteractionSource() }
        val isPrevPressed by prevInteraction.collectIsPressedAsState()
        val playInteraction = remember { MutableInteractionSource() }
        val isPlayPressed by playInteraction.collectIsPressedAsState()
        val nextInteraction = remember { MutableInteractionSource() }
        val isNextPressed by nextInteraction.collectIsPressedAsState()

        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            // Shuffle: ikon saja, tanpa lingkaran/outline. Aktif = accent.
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onShuffleToggle()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_shuffle),
                    contentDescription = "Shuffle",
                    tint = if (isShuffleActive) BerryPopTokens.Accent else BerryPopTokens.InkSoft,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Previous: lingkaran 56dp, isi blush, stroke + bayangan solid
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .stickerOutline(
                        shape = CircleShape,
                        fill = BerryPopTokens.Blush,
                        strokeWidth = BerryPopTokens.StrokeWidth,
                        shadowOffset = BerryPopTokens.ShadowOffset,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink,
                        isPressed = isPrevPressed
                    )
                    .clickable(
                        interactionSource = prevInteraction,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrevious(false)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_previous),
                    contentDescription = "Previous",
                    tint = BerryPopTokens.Ink,
                    modifier = Modifier.size(30.dp)
                )
            }

            // Play / Pause: lingkaran 72dp, isi ink, ikon paper, bayangan solid ink berjarak 4dp
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .stickerOutline(
                        shape = CircleShape,
                        fill = BerryPopTokens.Ink,
                        strokeWidth = BerryPopTokens.StrokeWidth,
                        shadowOffset = BerryPopTokens.ShadowOffset,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink,
                        shadowGap = BerryPopTokens.PlayShadowGap,
                        isPressed = isPlayPressed
                    )
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPlayPause()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = if (playerUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                    ),
                    contentDescription = if (playerUiState.isPlaying) "Pause" else "Play",
                    tint = BerryPopTokens.Paper,
                    modifier = Modifier.size(40.dp)
                )
            }

            // Next: lingkaran 56dp, isi blush, stroke + bayangan solid
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .stickerOutline(
                        shape = CircleShape,
                        fill = BerryPopTokens.Blush,
                        strokeWidth = BerryPopTokens.StrokeWidth,
                        shadowOffset = BerryPopTokens.ShadowOffset,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink,
                        isPressed = isNextPressed
                    )
                    .clickable(
                        interactionSource = nextInteraction,
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_next),
                    contentDescription = "Next",
                    tint = BerryPopTokens.Ink,
                    modifier = Modifier.size(30.dp)
                )
            }

            // Repeat: ikon saja, tanpa lingkaran/outline. Aktif = accent.
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRepeatToggle()
                        },
                        onLongClick = onToggleAbLoop
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
                    ),
                    contentDescription = "Repeat (Tahan untuk Loop A-B)",
                    tint = if (isRepeatActive || isAbActive) BerryPopTokens.Accent else BerryPopTokens.InkSoft,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        return
    }

    val accentColor = KanaTheme.colors.accent
    val shuffleRepeatInactiveTint = if (isLight) Color(0xFF5E6278) else Color.White.copy(alpha = 0.55f)
    val isShuffleActive = playerUiState.shuffleModeEnabled

    val sideBtnBrush = remember(isGlassEnabled, isLight, animatedSongAccent) {
        if (isGlassEnabled) {
            if (isLight) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        animatedSongAccent.copy(alpha = 0.12f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.18f),
                        animatedSongAccent.copy(alpha = 0.14f)
                    )
                )
            }
        } else null
    }

    val sideBtnBorder = remember(isGlassEnabled, isLight, animatedSongAccent) {
        if (isGlassEnabled) {
            BorderStroke(
                1.2.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.95f else 0.42f),
                        animatedSongAccent.copy(alpha = if (isLight) 0.35f else 0.28f)
                    )
                )
            )
        } else null
    }

    val sideBtnContent = remember(isGlassEnabled, isLight, animatedSongAccent, accentColor) {
        if (isGlassEnabled) {
            if (isLight) animatedSongAccent else Color.White
        } else {
            accentColor
        }
    }

    val playBtnContainer = if (isGlassEnabled) animatedSongAccent else accentColor
    val (playBtnBrush, playBtnBorder, playBtnContent) = remember(isGlassEnabled, isLight, animatedSongAccent, accentColor) {
        val playBtnLum = ColorUtils.calculateLuminance(
            (playBtnContainer.red * 255).roundToInt(),
            (playBtnContainer.green * 255).roundToInt(),
            (playBtnContainer.blue * 255).roundToInt()
        )
        val content = if (playBtnLum > 0.42) Color(0xFF10121D) else Color.White

        val brush = if (isGlassEnabled) {
            Brush.verticalGradient(
                listOf(
                    playBtnContainer.copy(alpha = 0.95f),
                    playBtnContainer
                )
            )
        } else null

        val border = if (isGlassEnabled) {
            BorderStroke(
                1.5.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.90f else 0.65f),
                        Color.White.copy(alpha = if (isLight) 0.35f else 0.18f)
                    )
                )
            )
        } else null

        Triple(brush, border, content)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        // Shuffle
        IconButton(
            onClick = onShuffleToggle,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .then(
                    if (isGlassEnabled && isShuffleActive) {
                        Modifier.border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isLight) 0.70f else 0.35f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                    } else Modifier
                )
                .background(
                    if (isShuffleActive) {
                        if (isGlassEnabled) {
                            Brush.verticalGradient(
                                listOf(
                                    animatedSongAccent.copy(alpha = if (isLight) 0.22f else 0.28f),
                                    animatedSongAccent.copy(alpha = if (isLight) 0.10f else 0.14f)
                                )
                            )
                        } else {
                            Brush.linearGradient(listOf(animatedSongAccent.copy(alpha = 0.18f), animatedSongAccent.copy(alpha = 0.18f)))
                        }
                    } else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                )
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_shuffle),
                contentDescription = "Shuffle",
                tint = if (isShuffleActive) animatedSongAccent else shuffleRepeatInactiveTint,
                modifier = Modifier.size(22.dp)
            )
        }

        // Previous
        TransportButton(
            iconRes = R.drawable.ic_skip_previous,
            onClick = { onPrevious(false) },
            targetSize = 56.dp,
            iconSize = 32.dp,
            hasCircularDisc = true,
            isPrimary = false,
            containerBrush = sideBtnBrush,
            containerColor = if (!isGlassEnabled) KanaTheme.colors.surfaceElevated else null,
            glassBorder = sideBtnBorder,
            elevation = if (isGlassEnabled) (if (isLight) 4.dp else 2.dp) else null,
            spotColor = if (isGlassEnabled) {
                if (isLight) animatedSongAccent.copy(alpha = 0.18f) else animatedSongAccent.copy(alpha = 0.30f)
            } else {
                if (isLight) Color.Black.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.35f)
            },
            contentColor = sideBtnContent,
            contentDescription = "Previous"
        )

        // Play / Pause
        TransportButton(
            iconRes = if (playerUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            onClick = onPlayPause,
            targetSize = 72.dp,
            iconSize = 44.dp,
            hasCircularDisc = true,
            isPrimary = true,
            containerBrush = playBtnBrush,
            containerColor = if (!isGlassEnabled) playBtnContainer else null,
            glassBorder = playBtnBorder,
            elevation = if (isGlassEnabled) 12.dp else 6.dp,
            spotColor = if (isGlassEnabled) animatedSongAccent.copy(alpha = 0.50f) else Color.Black,
            contentColor = playBtnContent,
            contentDescription = if (playerUiState.isPlaying) "Pause" else "Play"
        )

        // Next
        TransportButton(
            iconRes = R.drawable.ic_skip_next,
            onClick = onNext,
            targetSize = 56.dp,
            iconSize = 32.dp,
            hasCircularDisc = true,
            isPrimary = false,
            containerBrush = sideBtnBrush,
            containerColor = if (!isGlassEnabled) KanaTheme.colors.surfaceElevated else null,
            glassBorder = sideBtnBorder,
            elevation = if (isGlassEnabled) (if (isLight) 4.dp else 2.dp) else null,
            spotColor = if (isGlassEnabled) {
                if (isLight) animatedSongAccent.copy(alpha = 0.18f) else animatedSongAccent.copy(alpha = 0.30f)
            } else {
                if (isLight) Color.Black.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.35f)
            },
            contentColor = sideBtnContent,
            contentDescription = "Next"
        )

        // Repeat
        val isRepeatActive = playerUiState.repeatMode != 0
        val isRepeatOne = playerUiState.repeatMode == 1
        val isAbActive = playerUiState.isAbLoopActive || playerUiState.abLoopPointA != null
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .then(
                    if (isGlassEnabled && (isRepeatActive || isAbActive)) {
                        Modifier.border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isLight) 0.70f else 0.35f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                    } else Modifier
                )
                .background(
                    if (isRepeatActive || isAbActive) {
                        if (isGlassEnabled) {
                            Brush.verticalGradient(
                                listOf(
                                    animatedSongAccent.copy(alpha = if (isLight) 0.22f else 0.28f),
                                    animatedSongAccent.copy(alpha = if (isLight) 0.10f else 0.14f)
                                )
                            )
                        } else {
                            Brush.linearGradient(listOf(animatedSongAccent.copy(alpha = 0.18f), animatedSongAccent.copy(alpha = 0.18f)))
                        }
                    } else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                )
                .combinedClickable(
                    onClick = onRepeatToggle,
                    onLongClick = onToggleAbLoop
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    id = if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
                ),
                contentDescription = "Repeat (Tahan untuk Loop A-B)",
                tint = if (isRepeatActive || isAbActive) animatedSongAccent else shuffleRepeatInactiveTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private val AudioBadgeShape = RoundedCornerShape(100.dp)

/**
 * Audio Quality badge displaying DAC, Hi-Res, FLAC or format details.
 */
@Composable
fun NowPlayingAudioBadge(
    audioBadgeText: String?,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    if (audioBadgeText.isNullOrBlank()) return

    if (KanaTheme.isKawaiiPop) {
        val pillShape = RoundedCornerShape(BerryPopTokens.RadiusPill)
        Box(
            modifier = modifier
                .padding(bottom = BerryPopTokens.PillShadowOffset)
                .stickerOutline(
                    shape = pillShape,
                    fill = BerryPopTokens.Blush,
                    strokeWidth = BerryPopTokens.PillStrokeWidth,
                    shadowOffset = BerryPopTokens.PillShadowOffset,
                    outlineColor = BerryPopTokens.Ink,
                    shadowColor = BerryPopTokens.Ink
                )
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_equalizer),
                    contentDescription = null,
                    tint = BerryPopTokens.Ink,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = audioBadgeText,
                    style = KanaTheme.typography.caption,
                    color = BerryPopTokens.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    val badgeGlassBorder = remember(isGlassEnabled, isLight) {
        if (isGlassEnabled) {
            Modifier.border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.95f else 0.40f),
                        Color.White.copy(alpha = if (isLight) 0.30f else 0.10f)
                    )
                ),
                shape = AudioBadgeShape
            )
        } else {
            Modifier
        }
    }

    val badgeHazeModifier = if (isGlassEnabled && hazeState != null) {
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = Glassmorphism.iosFrostedGlass(
                isLight = isLight,
                accentColor = animatedSongAccent,
                blurRadius = 24.dp,
                noiseFactor = 0.08f
            )
        )
    } else Modifier

    val badgeBackground = remember(isGlassEnabled, isLight, animatedSongAccent, hazeState != null) {
        if (isGlassEnabled) {
            if (hazeState != null) {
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
                            Color.White.copy(alpha = 0.82f),
                            animatedSongAccent.copy(alpha = 0.12f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            animatedSongAccent.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        } else {
            val flatColor = if (isLight) Color.Black.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.12f)
            Brush.linearGradient(listOf(flatColor, flatColor))
        }
    }

    Box(
        modifier = modifier
            .widthIn(min = 185.dp)
            .shadow(
                elevation = if (isGlassEnabled) 3.dp else 0.dp,
                shape = AudioBadgeShape,
                spotColor = if (isGlassEnabled) {
                    if (isLight) animatedSongAccent.copy(alpha = 0.15f) else animatedSongAccent.copy(alpha = 0.25f)
                } else {
                    Color.Black.copy(alpha = if (isLight) 0.08f else 0.20f)
                }
            )
            .clip(AudioBadgeShape)
            .then(badgeHazeModifier)
            .then(badgeGlassBorder)
            .background(badgeBackground)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_equalizer),
                contentDescription = null,
                tint = if (isGlassEnabled) {
                    if (isLight) animatedSongAccent else animatedSongAccent.copy(alpha = 0.92f)
                } else {
                    animatedSongAccent
                },
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = audioBadgeText,
                style = KanaTheme.typography.caption.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp,
                    shadow = null
                ),
                color = if (isGlassEnabled) {
                    if (isLight) animatedSongAccent else Color.White.copy(alpha = 0.92f)
                } else {
                    if (isLight) Color(0xFF222533).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.85f)
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Volume slider synchronized with device volume keys.
 */
@Composable
fun NowPlayingVolumeBar(
    currentVolume: Int,
    maxVolume: Int,
    safeVolumeEnabled: Boolean,
    safeLimit: Int,
    audioManager: AudioManager,
    onVolumeChanged: (Int) -> Unit,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    modifier: Modifier = Modifier
) {
    if (KanaTheme.isKawaiiPop) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_volume_down),
                    contentDescription = "Volume Down",
                    tint = BerryPopTokens.InkSoft,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            BerryPopVolumeSlider(
                value = currentVolume.toFloat(),
                maxValue = maxVolume.toFloat().coerceAtLeast(1f),
                onValueChange = { newVol ->
                    val requested = newVol.roundToInt()
                    val bounded = if (safeVolumeEnabled && requested > safeLimit) safeLimit else requested
                    onVolumeChanged(bounded)
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, bounded, 0)
                },
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_volume_up),
                    contentDescription = "Volume Up",
                    tint = BerryPopTokens.InkSoft,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        return
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val volumeIconTint = if (isGlassEnabled) {
            if (isLight) Color(0xFF3C4257).copy(alpha = 0.82f) else Color.White.copy(alpha = 0.72f)
        } else {
            if (isLight) Color(0xFF383D50) else animatedSongAccent
        }

        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_volume_down),
                contentDescription = "Volume Down",
                tint = volumeIconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        KanaSlider(
            value = currentVolume.toFloat(),
            valueRange = 0f..maxVolume.toFloat(),
            activeTrackColor = if (isGlassEnabled) animatedSongAccent else null,
            inactiveTrackColor = if (isGlassEnabled) {
                if (isLight) animatedSongAccent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.22f)
            } else null,
            onValueChange = { newVol ->
                val requested = newVol.roundToInt()
                val bounded = if (safeVolumeEnabled && requested > safeLimit) safeLimit else requested
                onVolumeChanged(bounded)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, bounded, 0)
            },
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_volume_up),
                contentDescription = "Volume Up",
                tint = volumeIconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Slim 4dp volume slider with circular `paper` thumb and `ink` outline for Berry Pop.
 */
@Composable
private fun BerryPopVolumeSlider(
    value: Float,
    maxValue: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentMax by rememberUpdatedState(maxValue)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val fraction = (value / maxValue.coerceAtLeast(1f)).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .height(48.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val initFrac = (down.position.x / width).coerceIn(0f, 1f)
                    currentOnValueChange(initFrac * currentMax)

                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.changedToUp()) {
                            change.consume()
                            break
                        }
                        if (change.positionChange() != Offset.Zero) {
                            change.consume()
                            val f = (change.position.x / width).coerceIn(0f, 1f)
                            currentOnValueChange(f * currentMax)
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            val trackH = 4.dp.toPx()
            val thumbR = 8.dp.toPx()
            val strokePx = BerryPopTokens.StrokeWidth.toPx()
            val usableW = (size.width - thumbR * 2f).coerceAtLeast(1f)
            val startX = thumbR
            val centerY = size.height * 0.5f
            val thumbX = startX + usableW * fraction

            // Unfilled track
            drawRoundRect(
                color = BerryPopTokens.AccentDim,
                topLeft = Offset(startX, centerY - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
            // Filled track
            if (thumbX > startX) {
                drawRoundRect(
                    color = BerryPopTokens.Accent,
                    topLeft = Offset(startX, centerY - trackH / 2f),
                    size = Size(thumbX - startX, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
            }
            // Outlined circular thumb (`paper` fill + `ink` 2.5dp border)
            drawCircle(
                color = BerryPopTokens.Paper,
                radius = thumbR - strokePx * 0.5f,
                center = Offset(thumbX, centerY)
            )
            drawCircle(
                color = BerryPopTokens.Ink,
                radius = thumbR - strokePx * 0.5f,
                center = Offset(thumbX, centerY),
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * 1-line real-time lyrics snippet showing current active lyric line synchronized with playback.
 * Tapping it seamlessly opens the full lyrics sheet.
 */
@Composable
fun NowPlayingLiveLyricsSnippet(
    lyricsState: LyricsUiState,
    currentPositionMs: Long,
    animatedSongAccent: Color,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBerryPop = KanaTheme.isKawaiiPop
    val currentLineText = remember(lyricsState, currentPositionMs) {
        if (lyricsState is LyricsUiState.Success) {
            val lyrics = lyricsState.lyrics
            if (lyrics.isSynced && lyrics.lines.isNotEmpty()) {
                val effectivePos = (currentPositionMs + lyrics.timeOffsetMs).coerceAtLeast(0L)
                val idx = lyrics.lines.indexOfLast { effectivePos >= it.timestampMs }
                if (idx in lyrics.lines.indices) {
                    val line = lyrics.lines[idx]
                    val raw = line.text.trim()
                    if (!line.translation.isNullOrBlank()) {
                        "$raw · ${line.translation}"
                    } else if (raw.isNotEmpty()) {
                        raw
                    } else "♫  ♫  ♫"
                } else {
                    "♫  ♫  ♫"
                }
            } else if (!lyrics.plainLyrics.isNullOrBlank()) {
                lyrics.plainLyrics.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: "Lihat Lirik"
            } else {
                null
            }
        } else if (lyricsState is LyricsUiState.Loading) {
            "Memuat lirik..."
        } else {
            null
        }
    }

    val displayText = currentLineText ?: "Ketuk untuk lirik"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_lyrics),
                contentDescription = null,
                tint = if (isBerryPop) {
                    if (currentLineText != null) BerryPopTokens.Accent else BerryPopTokens.InkSoft
                } else {
                    animatedSongAccent.copy(alpha = if (currentLineText != null) 0.90f else 0.50f)
                },
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            AnimatedContent(
                targetState = displayText,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically { it / 2 })
                        .togetherWith(fadeOut(tween(180)) + slideOutVertically { -it / 2 })
                },
                label = "LyricsSnippetTransition"
            ) { targetText ->
                Text(
                    text = targetText,
                    style = if (isBerryPop) {
                        KanaTheme.typography.caption
                    } else {
                        KanaTheme.typography.caption.copy(
                            fontSize = 13.sp,
                            fontWeight = if (currentLineText != null) FontWeight.Medium else FontWeight.Normal,
                            letterSpacing = 0.2.sp
                        )
                    },
                    color = if (isBerryPop) {
                        if (currentLineText != null) BerryPopTokens.Ink else BerryPopTokens.InkSoft
                    } else if (currentLineText != null) {
                        if (isLight) Color(0xFF1E2230) else Color.White.copy(alpha = 0.92f)
                    } else {
                        if (isLight) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.45f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee()
                )
            }
        }
    }
}

