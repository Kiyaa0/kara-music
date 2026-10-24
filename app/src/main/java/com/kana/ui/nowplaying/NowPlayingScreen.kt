package com.kana.ui.nowplaying

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.kana.R
import com.kana.audio.OutputState
import com.kana.library.ThumbnailLoader
import com.kana.lyrics.LyricsRepository
import com.kana.lyrics.LyricsUiState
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
import kotlin.math.abs
import kotlin.math.roundToInt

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
    onOpenSongInfo: () -> Unit = {},
    onOpenLyrics: () -> Unit = {},
    lyricsRepository: LyricsRepository? = null,
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentVolume by remember {
        mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }
    val maxVolume = remember {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }

    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }

    LaunchedEffect(Unit) {
        offsetY.snapTo(0f)
    }

    val performDismiss: () -> Unit = {
        coroutineScope.launch {
            offsetY.animateTo(
                targetValue = screenHeightPx,
                animationSpec = tween(
                    durationMillis = 220,
                    easing = FastOutLinearInEasing
                )
            )
            onClose()
            offsetY.snapTo(0f)
        }
    }

    // Intercept hardware/gesture back button to cleanly slide down Now Playing
    BackHandler(onBack = performDismiss)

    var lyricsState by remember { mutableStateOf<LyricsUiState>(LyricsUiState.Idle) }
    LaunchedEffect(lyricsRepository) {
        lyricsRepository?.lyricsState?.collect {
            lyricsState = it
        }
    }

    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "HorizontalSwipeOffset"
    )

    LaunchedEffect(playerUiState.mediaUri) {
        val uri = playerUiState.mediaUri
        coverBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
        } else {
            null
        }
    }

    val coverScale by animateFloatAsState(
        targetValue = if (playerUiState.isPlaying) 1.0f else 0.88f,
        animationSpec = spring(
            dampingRatio = 0.8f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "CoverSpringScale"
    )

    val isLight = appearanceMode == AppearanceMode.LIGHT
    val baseScrim = remember(coverBitmap) {
        if (coverBitmap != null) {
            (ColorUtils.ensureContrast(coverBitmap!!) * 0.65f).coerceIn(0.15f, 0.45f)
        } else {
            0.20f
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .shadow(
                elevation = if (offsetY.value > 0f) 24.dp else 0.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            )
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(KanaTheme.colors.background)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        val shouldDismiss = offsetY.value > dismissThresholdPx
                        coroutineScope.launch {
                            if (shouldDismiss) {
                                offsetY.animateTo(
                                    targetValue = screenHeightPx,
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = FastOutLinearInEasing
                                    )
                                )
                                onClose()
                                offsetY.snapTo(0f)
                            } else {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            offsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (dragAmount > 0f || offsetY.value > 0f) {
                            change.consume()
                            val nextOffset = (offsetY.value + dragAmount).coerceAtLeast(0f)
                            coroutineScope.launch {
                                offsetY.snapTo(nextOffset)
                            }
                        }
                    }
                )
            }
    ) {
        // --- Layer 1 & 2: Vibrant Blurred Album Art Background ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KanaTheme.colors.background)
        ) {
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
                                alpha = 0.90f
                            }
                            .blur(ADAPTIVE_BLUR_DP)
                    )
                }
            }

            // Scrim overlay
            val scrimColors = if (isLight) {
                listOf(
                    Color.White.copy(alpha = 0.60f),
                    Color.White.copy(alpha = 0.82f)
                )
            } else {
                listOf(
                    Color.Black.copy(alpha = baseScrim),
                    Color.Black.copy(alpha = (baseScrim + 0.15f).coerceAtMost(0.55f))
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors = scrimColors))
            )
        }

        // --- Foreground Content ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Clean Top Drag Handle (Click or swipe down to dismiss)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clickable(onClick = performDismiss),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(KanaTheme.colors.onBackground.copy(alpha = 0.30f))
                )
            }

            // 2. Cover Art Container (Supports Horizontal Swipe Gesture Left/Right)
            Box(
                modifier = Modifier
                    .weight(1.0f, fill = true)
                    .fillMaxWidth()
                    .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragOffsetX < -100f) {
                                    onNext()
                                } else if (dragOffsetX > 100f) {
                                    onPrevious()
                                }
                                dragOffsetX = 0f
                            },
                            onDragCancel = {
                                dragOffsetX = 0f
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetX += dragAmount
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                CoverArt(
                    artworkUri = playerUiState.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 20.dp,
                    shadowElevation = 18.dp,
                    sizeDp = 320,
                    modifier = Modifier
                        .fillMaxHeight(0.88f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = coverScale
                            scaleY = coverScale
                        }
                )
            }

            // 3. Track Title & Artist Info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playerUiState.currentItemTitle ?: "No Track Playing",
                        style = KanaTheme.typography.titleNowPlaying,
                        color = KanaTheme.colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = playerUiState.currentItemArtist ?: "Unknown Artist",
                        style = KanaTheme.typography.artistNowPlaying,
                        color = KanaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Song Profile / Audio Info circular button (3-dots button)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.onBackground.copy(alpha = 0.15f))
                        .clickable { onOpenSongInfo() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_more_vert),
                        contentDescription = "Song Profile and Audio Info",
                        tint = KanaTheme.colors.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 4. Seek Bar / Scrubber
            Column(modifier = Modifier.fillMaxWidth()) {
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
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                    val remainingMs = (totalDurationMs - currentPos).coerceAtLeast(0L)
                    Text(
                        text = TimeFormat.formatMsRemaining(remainingMs),
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
            }

            // 5. Transport Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(
                    onClick = onShuffleToggle,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (playerUiState.shuffleModeEnabled) KanaTheme.colors.accent.copy(alpha = 0.18f)
                            else Color.Transparent
                        )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_shuffle),
                        contentDescription = "Shuffle",
                        tint = if (playerUiState.shuffleModeEnabled) {
                            KanaTheme.colors.accent
                        } else {
                            KanaTheme.colors.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                TransportButton(
                    iconRes = R.drawable.ic_skip_previous,
                    onClick = onPrevious,
                    targetSize = 56.dp,
                    iconSize = 32.dp,
                    hasCircularDisc = true,
                    isPrimary = false,
                    contentDescription = "Previous"
                )

                TransportButton(
                    iconRes = if (playerUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                    onClick = onPlayPause,
                    targetSize = 72.dp,
                    iconSize = 44.dp,
                    hasCircularDisc = true,
                    isPrimary = true,
                    contentDescription = if (playerUiState.isPlaying) "Pause" else "Play"
                )

                TransportButton(
                    iconRes = R.drawable.ic_skip_next,
                    onClick = onNext,
                    targetSize = 56.dp,
                    iconSize = 32.dp,
                    hasCircularDisc = true,
                    isPrimary = false,
                    contentDescription = "Next"
                )

                val isRepeatActive = playerUiState.repeatMode != 0
                val isRepeatOne = playerUiState.repeatMode == 1
                IconButton(
                    onClick = onRepeatToggle,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRepeatActive) KanaTheme.colors.accent.copy(alpha = 0.18f)
                            else Color.Transparent
                        )
                ) {
                    Icon(
                        painter = painterResource(
                            id = if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
                        ),
                        contentDescription = "Repeat",
                        tint = if (isRepeatActive) {
                            KanaTheme.colors.accent
                        } else {
                            KanaTheme.colors.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // 6. Volume Slider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_volume_down),
                    contentDescription = "Volume Down",
                    tint = KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                KanaSlider(
                    value = currentVolume.toFloat(),
                    valueRange = 0f..maxVolume.toFloat(),
                    onValueChange = { newVol ->
                        currentVolume = newVol.roundToInt()
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, currentVolume, 0)
                    },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Icon(
                    painter = painterResource(id = R.drawable.ic_volume_up),
                    contentDescription = "Volume Up",
                    tint = KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            // 6. Status Chip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                StatusChip(
                    outputState = outputState,
                    onClick = onOpenOutput
                )
            }

            // 7. Bottom Action Bar (Lyrics, Output Device, Queue)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isLight) KanaTheme.colors.surface.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.40f)
                    )
                    .padding(horizontal = 20.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLyricsSynced = (lyricsState as? LyricsUiState.Success)?.lyrics?.isSynced == true
                    IconButton(onClick = onOpenLyrics) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_lyrics),
                            contentDescription = "Lyrics and Info",
                            tint = if (isLyricsSynced) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }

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
                                KanaTheme.colors.onBackground
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(onClick = onOpenQueue) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_queue),
                            contentDescription = "Queue",
                            tint = KanaTheme.colors.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
