package com.kana.ui.nowplaying

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.audio.OutputState
import com.kana.library.ThumbnailLoader
import com.kana.playback.PlayerUiState
import com.kana.settings.AppearanceMode
import com.kana.ui.components.CoverArt
import com.kana.ui.components.KanaSlider
import com.kana.ui.components.StatusChip
import com.kana.ui.components.TransportButton
import com.kana.ui.theme.ADAPTIVE_BLUR_DP
import com.kana.ui.theme.KanaTheme
import com.kana.util.ColorUtils
import com.kana.util.TimeFormat

@Composable
fun NowPlayingScreen(
    playerUiState: PlayerUiState,
    outputState: OutputState,
    thumbnailLoader: ThumbnailLoader?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit,
    onSeekTo: (Long) -> Unit = {},
    onShuffleToggle: () -> Unit = {},
    onRepeatToggle: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onOpenOutput: () -> Unit = {},
    appearanceMode: AppearanceMode = AppearanceMode.ADAPTIVE,
    modifier: Modifier = Modifier
) {
    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(playerUiState.mediaUri) {
        val uri = playerUiState.mediaUri
        coverBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.loadThumbnail(uri, sizeDp = 256)
        } else {
            null
        }
    }

    val coverScale by animateFloatAsState(
        targetValue = if (playerUiState.isPlaying) 1.0f else 0.86f,
        animationSpec = spring(
            dampingRatio = 0.8f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "CoverSpringScale"
    )

    val isAdaptive = appearanceMode == AppearanceMode.ADAPTIVE
    val scrimAlpha = remember(coverBitmap, isAdaptive) {
        if (isAdaptive && coverBitmap != null) {
            ColorUtils.ensureContrast(coverBitmap)
        } else {
            0.30f
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // --- Layer 1 & 2: Background (Apple Music Adaptive Blur / Solid) ---
        when (appearanceMode) {
            AppearanceMode.LIGHT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KanaTheme.colors.background)
                )
            }
            AppearanceMode.DARK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                )
            }
            AppearanceMode.ADAPTIVE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    Crossfade(
                        targetState = coverBitmap,
                        animationSpec = tween(durationMillis = 600),
                        label = "AdaptiveBackgroundCrossfade",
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
                                        scaleX = 1.25f
                                        scaleY = 1.25f
                                    }
                                    .blur(ADAPTIVE_BLUR_DP)
                            )
                        }
                    }

                    // Scrim gradient overlay (DESIGN.md §5.1)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = scrimAlpha),
                                        Color.Black.copy(alpha = (scrimAlpha + 0.15f).coerceAtMost(0.75f))
                                    )
                                )
                            )
                    )
                }
            }
        }

        // --- Foreground Content (Apple Music Layout + Poweramp Round Controls) ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = KanaTheme.spacing.screenHorizontalNowPlaying),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with Dismiss Handle & Chevron
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                        contentDescription = "Collapse Now Playing",
                        tint = KanaTheme.colors.onBackground.copy(alpha = 0.70f),
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(KanaTheme.colors.onBackground.copy(alpha = 0.24f))
                        .clickable(onClick = onClose)
                )
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s8))

            // Cover Art with Apple Music Spring Scaling & Soft Shadow
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CoverArt(
                    artworkUri = playerUiState.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 20.dp,
                    shadowElevation = 16.dp,
                    sizeDp = 360,
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 364.dp)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = coverScale
                            scaleY = coverScale
                        }
                )
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

            // Track Title & Artist (Apple Music Left-Aligned Typography)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = playerUiState.currentItemTitle ?: "No Track Playing",
                    style = KanaTheme.typography.titleNowPlaying,
                    color = KanaTheme.colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(KanaTheme.spacing.s4))
                Text(
                    text = playerUiState.currentItemArtist ?: "Unknown Artist",
                    style = KanaTheme.typography.artistNowPlaying,
                    color = if (isAdaptive) Color.White.copy(alpha = 0.70f) else KanaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s16))

            // Scrubber / Seek Bar (DESIGN.md §4.6)
            var isUserScrubbing by remember { mutableStateOf(false) }
            var scrubPositionMs by remember { mutableFloatStateOf(0f) }

            val totalDurationMs = playerUiState.durationMs.coerceAtLeast(1L)
            val currentPos = if (isUserScrubbing) {
                scrubPositionMs.toLong()
            } else {
                playerUiState.currentPositionMs
            }

            KanaSlider(
                value = currentPos.toFloat(),
                valueRange = 0f..totalDurationMs.toFloat(),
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = TimeFormat.formatMs(currentPos),
                    style = KanaTheme.typography.caption,
                    color = if (isAdaptive) Color.White.copy(alpha = 0.70f) else KanaTheme.colors.onSurfaceVariant
                )
                val remainingMs = (totalDurationMs - currentPos).coerceAtLeast(0L)
                Text(
                    text = TimeFormat.formatMsRemaining(remainingMs),
                    style = KanaTheme.typography.caption,
                    color = if (isAdaptive) Color.White.copy(alpha = 0.70f) else KanaTheme.colors.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

            // Transport Controls (Apple Music Layout + Poweramp Circular Transport)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Shuffle
                IconButton(
                    onClick = onShuffleToggle,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_shuffle),
                        contentDescription = "Shuffle",
                        tint = if (playerUiState.shuffleModeEnabled) {
                            KanaTheme.colors.accent
                        } else {
                            if (isAdaptive) Color.White.copy(alpha = 0.50f) else KanaTheme.colors.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Previous
                TransportButton(
                    iconRes = R.drawable.ic_skip_previous,
                    onClick = onPrevious,
                    targetSize = 56.dp,
                    iconSize = 30.dp,
                    hasCircularDisc = true,
                    isPrimary = false,
                    contentDescription = "Previous"
                )

                // Play / Pause
                TransportButton(
                    iconRes = if (playerUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                    onClick = onPlayPause,
                    targetSize = 72.dp,
                    iconSize = 42.dp,
                    hasCircularDisc = true,
                    isPrimary = true,
                    contentDescription = if (playerUiState.isPlaying) "Pause" else "Play"
                )

                // Next
                TransportButton(
                    iconRes = R.drawable.ic_skip_next,
                    onClick = onNext,
                    targetSize = 56.dp,
                    iconSize = 30.dp,
                    hasCircularDisc = true,
                    isPrimary = false,
                    contentDescription = "Next"
                )

                // Repeat
                val isRepeatActive = playerUiState.repeatMode != 0
                val isRepeatOne = playerUiState.repeatMode == 1
                IconButton(
                    onClick = onRepeatToggle,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
                        ),
                        contentDescription = "Repeat",
                        tint = if (isRepeatActive) {
                            KanaTheme.colors.accent
                        } else {
                            if (isAdaptive) Color.White.copy(alpha = 0.50f) else KanaTheme.colors.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

            // Status Chip (Bit-Perfect / DAC Indicator)
            StatusChip(
                outputState = outputState,
                onClick = onOpenOutput
            )

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s8))

            // Format Info Subtitle
            Text(
                text = when (outputState) {
                    is OutputState.BitPerfectActive -> "FLAC · Bit-perfect Output"
                    is OutputState.DacStandard -> "USB DAC · Standard Output"
                    is OutputState.NoDac -> "Device Speaker / Headphone"
                },
                style = KanaTheme.typography.caption,
                color = if (isAdaptive) Color.White.copy(alpha = 0.70f) else KanaTheme.colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.weight(1f, fill = false))
            Spacer(modifier = Modifier.height(KanaTheme.spacing.s16))

            // Bottom Action Bar (Lyrics/Info + Output Device + Queue)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Lyrics / Info
                IconButton(onClick = {}) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lyrics),
                        contentDescription = "Lyrics and Info",
                        tint = if (isAdaptive) Color.White.copy(alpha = 0.70f) else KanaTheme.colors.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Middle: Output Device
                IconButton(onClick = onOpenOutput) {
                    Icon(
                        painter = painterResource(
                            id = if (outputState is OutputState.BitPerfectActive || outputState is OutputState.DacStandard) {
                                R.drawable.ic_usb
                            } else {
                                R.drawable.ic_speaker
                            }
                        ),
                        contentDescription = "Output Device",
                        tint = if (outputState is OutputState.BitPerfectActive) {
                            KanaTheme.colors.accent
                        } else {
                            if (isAdaptive) Color.White.copy(alpha = 0.70f) else KanaTheme.colors.onBackground
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Right: Queue (Up Next)
                IconButton(onClick = onOpenQueue) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_queue),
                        contentDescription = "Queue",
                        tint = if (isAdaptive) Color.White.copy(alpha = 0.70f) else KanaTheme.colors.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s16))
        }
    }
}
