package com.kana.ui.nowplaying

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.kana.R
import com.kana.audio.OutputState
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.lyrics.LyricsRepository
import com.kana.lyrics.LyricsUiState
import com.kana.playback.PlayerUiState
import androidx.media3.common.Player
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
    queue: List<Song> = emptyList(),
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: (force: Boolean) -> Unit = {},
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
    activePlaylistName: String? = null,
    safeVolumeEnabled: Boolean = true,
    fullCoverArtEnabled: Boolean = false,
    isGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentVolume by remember {
        mutableIntStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    }
    var maxVolume by remember {
        mutableIntStateOf(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1))
    }

    val safeLimit = remember(maxVolume, safeVolumeEnabled) {
        if (safeVolumeEnabled) (maxVolume * 0.75f).roundToInt().coerceAtLeast(1) else maxVolume
    }

    // Seamless volume synchronization: reacts immediately when physical volume buttons are clicked
    DisposableEffect(context, audioManager, safeVolumeEnabled, safeLimit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                    val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                    if (streamType == AudioManager.STREAM_MUSIC || streamType == -1) {
                        val streamVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        if (safeVolumeEnabled && streamVol > safeLimit) {
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, safeLimit, 0)
                            currentVolume = safeLimit
                        } else {
                            currentVolume = streamVol
                        }
                    }
                }
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        context.registerReceiver(receiver, filter)
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val dismissThresholdPx = with(density) { 120.dp.toPx() }

    LaunchedEffect(Unit) {
        offsetY.snapTo(0f)
    }

    val performDismiss: () -> Unit = {
        coroutineScope.launch {
            offsetY.animateTo(
                targetValue = screenHeightPx,
                animationSpec = tween(
                    durationMillis = 200,
                    easing = FastOutLinearInEasing
                )
            )
            onClose()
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

    // Identify current, previous, and next song from the active queue
    val currentIndex = remember(queue, playerUiState.mediaUri) {
        if (playerUiState.mediaUri == null) -1
        else queue.indexOfFirst { it.mediaUri == playerUiState.mediaUri }
    }

    val currentSong = remember(queue, currentIndex, playerUiState.mediaUri) {
        if (currentIndex in queue.indices) queue[currentIndex]
        else if (playerUiState.mediaUri != null) {
            Song(
                id = -1L,
                title = playerUiState.currentItemTitle ?: "",
                artist = playerUiState.currentItemArtist ?: "",
                album = "",
                mediaUri = playerUiState.mediaUri,
                albumId = -1L,
                durationMs = playerUiState.durationMs
            )
        } else null
    }

    val prevSong = remember(queue, currentIndex, playerUiState.repeatMode) {
        if (queue.isEmpty() || currentIndex == -1) null
        else if (currentIndex > 0) queue[currentIndex - 1]
        else if (playerUiState.repeatMode == Player.REPEAT_MODE_ALL && queue.size > 1) queue.last()
        else null
    }

    val nextSong = remember(queue, currentIndex, playerUiState.repeatMode) {
        if (queue.isEmpty() || currentIndex == -1) null
        else if (currentIndex < queue.lastIndex) queue[currentIndex + 1]
        else if (playerUiState.repeatMode == Player.REPEAT_MODE_ALL && queue.size > 1) queue.first()
        else null
    }

    // Preload cover art for all 3 cards so adjacent images are visible during slide without pop-in
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var prevBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var nextBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(currentSong?.mediaUri) {
        val uri = currentSong?.mediaUri
        currentBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
        } else null
        coverBitmap = currentBitmap
    }

    LaunchedEffect(prevSong?.mediaUri) {
        val uri = prevSong?.mediaUri
        prevBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
        } else null
    }

    LaunchedEffect(nextSong?.mediaUri) {
        val uri = nextSong?.mediaUri
        nextBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
        } else null
    }

    // Interactive Drag and Smooth Slide Animations
    val dragOffsetX = remember { Animatable(0f) }
    var isUserDragging by remember { mutableStateOf(false) }

    var lastMediaUri by remember { mutableStateOf(playerUiState.mediaUri) }
    var outgoingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val autoSlideOffset = remember { Animatable(0f) }
    var isAutoTransitioning by remember { mutableStateOf(false) }
    var autoSlideDirection by remember { mutableIntStateOf(1) } // 1 for next, -1 for prev
    var isManualSwipeTransition by remember { mutableStateOf(false) }

    // When a song finishes naturally or track changes, trigger the auto-slide transition
    LaunchedEffect(playerUiState.mediaUri) {
        val newUri = playerUiState.mediaUri
        val oldUri = lastMediaUri

        if (isManualSwipeTransition) {
            dragOffsetX.snapTo(0f)
            isManualSwipeTransition = false
            lastMediaUri = newUri
            return@LaunchedEffect
        }

        if (newUri != null && oldUri != null && newUri != oldUri && !isUserDragging) {
            val oldIdx = queue.indexOfFirst { it.mediaUri == oldUri }
            val newIdx = queue.indexOfFirst { it.mediaUri == newUri }
            val isNext = if (oldIdx != -1 && newIdx != -1) {
                if (oldIdx == queue.lastIndex && newIdx == 0) true
                else if (oldIdx == 0 && newIdx == queue.lastIndex) false
                else newIdx > oldIdx
            } else true

            val dir = if (isNext) 1 else -1
            autoSlideDirection = dir
            outgoingBitmap = currentBitmap
            isAutoTransitioning = true

            val slideDist = screenWidthPx
            val startVal = if (dir == 1) slideDist else -slideDist
            autoSlideOffset.snapTo(startVal)
            autoSlideOffset.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 340,
                    easing = CubicBezierEasing(0.15f, 0.85f, 0.35f, 1.0f)
                )
            )
            isAutoTransitioning = false
            outgoingBitmap = null
        }

        lastMediaUri = newUri
    }

    // Eliminate pop-up spring bounce: keep scale stable (1.0f) during slide/transitions,
    // and use a gentle 240ms cubic-bezier transition when paused/resumed
    val coverScale by animateFloatAsState(
        targetValue = if (playerUiState.isPlaying || isUserDragging || isAutoTransitioning || isManualSwipeTransition) 1.0f else 0.88f,
        animationSpec = tween(
            durationMillis = 240,
            easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
        ),
        label = "CoverScale"
    )

    val isLight = appearanceMode == AppearanceMode.LIGHT
    val defaultAccent = KanaTheme.colors.accent
    val songAccent = remember(coverBitmap) {
        if (coverBitmap != null) {
            ColorUtils.extractAccentColor(coverBitmap, defaultAccent)
        } else {
            defaultAccent
        }
    }
    val animatedSongAccent by animateColorAsState(
        targetValue = if (isGlassEnabled) songAccent else defaultAccent,
        animationSpec = tween(durationMillis = 350),
        label = "NowPlayingSongAccent"
    )

    val baseScrim = remember(coverBitmap) {
        if (coverBitmap != null) {
            (ColorUtils.ensureContrast(coverBitmap!!) * 0.65f).coerceIn(0.15f, 0.45f)
        } else {
            0.20f
        }
    }

    val nowPlayingBackgroundModifier = if (isGlassEnabled) {
        val baseTop = if (isLight) Color(0xFFF7F8FD) else Color(0xFF10121D)
        val baseBottom = if (isLight) Color(0xFFE9EDF5) else Color(0xFF06070B)
        Modifier
            .background(Brush.verticalGradient(listOf(baseTop, baseBottom)))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        animatedSongAccent.copy(alpha = if (isLight) 0.18f else 0.28f),
                        animatedSongAccent.copy(alpha = if (isLight) 0.05f else 0.08f),
                        Color.Transparent
                    ),
                    radius = screenWidthPx * 1.3f,
                    center = Offset(screenWidthPx * 0.5f, screenHeightPx * 0.35f)
                )
            )
    } else {
        Modifier.background(KanaTheme.colors.background)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .shadow(
                elevation = 24.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            )
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .then(nowPlayingBackgroundModifier)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        val shouldDismiss = offsetY.value > dismissThresholdPx
                        coroutineScope.launch {
                            if (shouldDismiss) {
                                offsetY.animateTo(
                                    targetValue = screenHeightPx,
                                    animationSpec = tween(
                                        durationMillis = 180,
                                        easing = FastOutLinearInEasing
                                    )
                                )
                                onClose()
                            } else {
                                offsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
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
        // --- Layer 1 & 2: Background ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(nowPlayingBackgroundModifier)
        ) {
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

                // Scrim overlay
                val scrimColors = if (isGlassEnabled) {
                    if (isLight) {
                        listOf(
                            Color.White.copy(alpha = 0.50f),
                            Color.White.copy(alpha = 0.72f)
                        )
                    } else {
                        listOf(
                            Color.Black.copy(alpha = 0.30f),
                            Color.Black.copy(alpha = 0.65f)
                        )
                    }
                } else if (isLight) {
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

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(colors = scrimColors))
                )
            }
        }

        // Shared Cover Carousel Composable (Used in both full-bleed background & standard card mode)
        @Composable
        fun CoverCarouselContent(isFullBleed: Boolean, carouselModifier: Modifier = Modifier) {
            BoxWithConstraints(
                modifier = carouselModifier,
                contentAlignment = Alignment.TopCenter
            ) {
                val containerWidthPx = constraints.maxWidth.toFloat()
                val spacingPx = with(LocalDensity.current) { 24.dp.toPx() }
                val slideDist = containerWidthPx + spacingPx

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentSong, prevSong, nextSong, slideDist) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isUserDragging = true
                                },
                                onDragEnd = {
                                    val threshold = slideDist * 0.18f
                                    val currentVal = dragOffsetX.value
                                    coroutineScope.launch {
                                        if (currentVal < -threshold && nextSong != null) {
                                            isManualSwipeTransition = true
                                            onNext()
                                            dragOffsetX.animateTo(
                                                targetValue = -slideDist,
                                                animationSpec = tween(
                                                    durationMillis = 160,
                                                    easing = CubicBezierEasing(0.15f, 0.85f, 0.35f, 1.0f)
                                                )
                                            )
                                            dragOffsetX.snapTo(0f)
                                            isManualSwipeTransition = false
                                        } else if (currentVal > threshold && prevSong != null) {
                                            isManualSwipeTransition = true
                                            onPrevious(true)
                                            dragOffsetX.animateTo(
                                                targetValue = slideDist,
                                                animationSpec = tween(
                                                    durationMillis = 160,
                                                    easing = CubicBezierEasing(0.15f, 0.85f, 0.35f, 1.0f)
                                                )
                                            )
                                            dragOffsetX.snapTo(0f)
                                            isManualSwipeTransition = false
                                        } else {
                                            dragOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                                    stiffness = Spring.StiffnessMedium
                                                )
                                            )
                                        }
                                        isUserDragging = false
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch {
                                        dragOffsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.9f,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                        isUserDragging = false
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    val currentVal = dragOffsetX.value
                                    val newVal = currentVal + dragAmount
                                    val boundedVal = when {
                                        newVal < 0 && nextSong == null -> currentVal + dragAmount * 0.25f
                                        newVal > 0 && prevSong == null -> currentVal + dragAmount * 0.25f
                                        else -> newVal
                                    }
                                    coroutineScope.launch {
                                        dragOffsetX.snapTo(boundedVal)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isAutoTransitioning) {
                        NowPlayingCoverCard(
                            bitmap = currentBitmap,
                            translationX = autoSlideOffset.value,
                            scale = coverScale,
                            isFullBleed = isFullBleed
                        )
                        val outgoingOffset = if (autoSlideDirection == 1) {
                            autoSlideOffset.value - slideDist
                        } else {
                            autoSlideOffset.value + slideDist
                        }
                        NowPlayingCoverCard(
                            bitmap = outgoingBitmap,
                            translationX = outgoingOffset,
                            scale = coverScale,
                            isFullBleed = isFullBleed
                        )
                    } else {
                        val activeOffset = dragOffsetX.value

                        if (nextSong != null || activeOffset < 0f) {
                            NowPlayingCoverCard(
                                bitmap = nextBitmap,
                                translationX = activeOffset + slideDist,
                                scale = coverScale,
                                isFullBleed = isFullBleed
                            )
                        }

                        if (prevSong != null || activeOffset > 0f) {
                            NowPlayingCoverCard(
                                bitmap = prevBitmap,
                                translationX = activeOffset - slideDist,
                                scale = coverScale,
                                isFullBleed = isFullBleed
                            )
                        }

                        NowPlayingCoverCard(
                            bitmap = currentBitmap,
                            translationX = activeOffset,
                            scale = coverScale,
                            isFullBleed = isFullBleed
                        )
                    }
                }
            }
        }

        // --- FULL COVER ART WITH FADE (Edge-to-Edge at Top) ---
        if (fullCoverArtEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.96f)
                    .align(Alignment.TopCenter)
            ) {
                CoverCarouselContent(
                    isFullBleed = true,
                    carouselModifier = Modifier.fillMaxSize()
                )

                // Smooth vertical fade into background color
                val fadeBottomColor = if (isGlassEnabled) {
                    if (isLight) Color(0xFFE9EDF5) else Color(0xFF06070B)
                } else {
                    KanaTheme.colors.background
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Transparent,
                                    0.32f to Color.Transparent,
                                    0.58f to fadeBottomColor.copy(alpha = 0.38f),
                                    0.78f to fadeBottomColor.copy(alpha = 0.78f),
                                    0.92f to fadeBottomColor.copy(alpha = 0.96f),
                                    1.00f to fadeBottomColor
                                )
                            )
                        )
                )

                if (isGlassEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Transparent,
                                        0.55f to Color.Transparent,
                                        0.80f to animatedSongAccent.copy(alpha = if (isLight) 0.08f else 0.14f),
                                        1.00f to animatedSongAccent.copy(alpha = if (isLight) 0.16f else 0.24f)
                                    )
                                )
                            )
                    )
                }

                // Top scrim behind status bar and top drag handle for crystal-clear readability
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.40f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
        }

        // --- Foreground Content ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Clean Top Drag Handle (Click or swipe down to dismiss)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .clickable(onClick = performDismiss),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (fullCoverArtEnabled) Color.White.copy(alpha = 0.45f)
                            else KanaTheme.colors.onBackground.copy(alpha = 0.28f)
                        )
                )
            }

            // Subtitle under top drag handle
            val headerText = activePlaylistName ?: if (fullCoverArtEnabled) "Playing from Local Music" else null
            if (headerText != null) {
                Row(
                    modifier = Modifier.padding(top = 1.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activePlaylistName != null) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_playlist),
                            contentDescription = null,
                            tint = if (fullCoverArtEnabled) Color.White.copy(alpha = 0.85f) else KanaTheme.colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = headerText,
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = if (fullCoverArtEnabled) Color.White.copy(alpha = 0.85f) else KanaTheme.colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!fullCoverArtEnabled) {
                // 2. Cover Art Carousel (Standard Card Mode)
                CoverCarouselContent(
                    isFullBleed = false,
                    carouselModifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                // Bring Title & Artist close to the Album Cover
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                // Full Cover Mode: Artwork is at the top with fade; push controls to the fade boundary
                val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                Spacer(modifier = Modifier.height((screenWidth - 100.dp).coerceAtLeast(140.dp)))
            }

            // 3. Middle Controls Group (Centered with balanced breathing room between Title, Seek Bar, and Player)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 3a. Track Title & Artist Info (Tetap dari kiri)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start
                    ) {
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

                    // Song Details / Audio Info circular button (3-dots button)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(KanaTheme.colors.accent.copy(alpha = 0.15f))
                            .clickable { onOpenSongInfo() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_more_vert),
                            contentDescription = "Song Details and Audio Info",
                            tint = KanaTheme.colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 3b. Seek Bar / Scrubber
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TimeFormat.formatMs(currentPos),
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                        if (fullCoverArtEnabled) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_equalizer),
                                    contentDescription = null,
                                    tint = KanaTheme.colors.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Hi-Res Lossless",
                                    style = KanaTheme.typography.caption.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = KanaTheme.colors.accent
                                )
                            }
                        }
                        val remainingMs = (totalDurationMs - currentPos).coerceAtLeast(0L)
                        Text(
                            text = TimeFormat.formatMsRemaining(remainingMs),
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }
                }

                // 3c. Transport Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = onShuffleToggle,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (playerUiState.shuffleModeEnabled) animatedSongAccent.copy(alpha = 0.18f)
                                else Color.Transparent
                            )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_shuffle),
                            contentDescription = "Shuffle",
                            tint = if (playerUiState.shuffleModeEnabled) {
                                animatedSongAccent
                            } else {
                                animatedSongAccent.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    TransportButton(
                        iconRes = R.drawable.ic_skip_previous,
                        onClick = { onPrevious(false) },
                        targetSize = 56.dp,
                        iconSize = 32.dp,
                        hasCircularDisc = true,
                        isPrimary = false,
                        containerColor = if (isGlassEnabled) animatedSongAccent.copy(alpha = 0.16f) else null,
                        contentColor = if (isGlassEnabled) animatedSongAccent else null,
                        contentDescription = "Previous"
                    )

                    TransportButton(
                        iconRes = if (playerUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                        onClick = onPlayPause,
                        targetSize = 72.dp,
                        iconSize = 44.dp,
                        hasCircularDisc = true,
                        isPrimary = true,
                        containerColor = if (isGlassEnabled) animatedSongAccent else null,
                        contentColor = if (isGlassEnabled) Color.White else null,
                        contentDescription = if (playerUiState.isPlaying) "Pause" else "Play"
                    )

                    TransportButton(
                        iconRes = R.drawable.ic_skip_next,
                        onClick = onNext,
                        targetSize = 56.dp,
                        iconSize = 32.dp,
                        hasCircularDisc = true,
                        isPrimary = false,
                        containerColor = if (isGlassEnabled) animatedSongAccent.copy(alpha = 0.16f) else null,
                        contentColor = if (isGlassEnabled) animatedSongAccent else null,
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
                                if (isRepeatActive) animatedSongAccent.copy(alpha = 0.18f)
                                else Color.Transparent
                            )
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
                            ),
                            contentDescription = "Repeat",
                            tint = if (isRepeatActive) {
                                animatedSongAccent
                            } else {
                                animatedSongAccent.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 4. Volume Slider (Seamless sync with physical phone volume keys, positioned at bottom above dock)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_volume_down),
                    contentDescription = "Volume Down",
                    tint = animatedSongAccent,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                KanaSlider(
                    value = currentVolume.toFloat(),
                    valueRange = 0f..maxVolume.toFloat(),
                    onValueChange = { newVol ->
                        val requested = newVol.roundToInt()
                        val bounded = if (safeVolumeEnabled && requested > safeLimit) safeLimit else requested
                        currentVolume = bounded
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, bounded, 0)
                    },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Icon(
                    painter = painterResource(id = R.drawable.ic_volume_up),
                    contentDescription = "Volume Up",
                    tint = animatedSongAccent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Bottom Action Bar (Lyrics, Dedicated Output Device Route, Queue)
            // DPI & sizing matched with Poweramp's bottom dock (Height 54dp, Corner 26dp, Icon 24dp)
            val dockShape = RoundedCornerShape(26.dp)
            val dockGlassBorder = if (isGlassEnabled) {
                Modifier.border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isLight) 0.85f else 0.28f),
                            animatedSongAccent.copy(alpha = 0.38f),
                            Color.White.copy(alpha = if (isLight) 0.25f else 0.08f)
                        )
                    ),
                    shape = dockShape
                )
            } else {
                Modifier
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(dockShape)
                    .then(dockGlassBorder)
                    .background(
                        if (isGlassEnabled) {
                            if (isLight) Color.White.copy(alpha = 0.72f) else Color(0xFF141624).copy(alpha = 0.65f)
                        } else {
                            if (isLight) KanaTheme.colors.surface.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.40f)
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isLyricsSynced = (lyricsState as? LyricsUiState.Success)?.lyrics?.isSynced == true
                    IconButton(
                        onClick = onOpenLyrics,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_lyrics),
                            contentDescription = "Lyrics and Info",
                            tint = if (isLyricsSynced) animatedSongAccent else animatedSongAccent.copy(alpha = 0.70f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenOutput,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (outputState is OutputState.BitPerfectActive || outputState is OutputState.DacStandard) {
                                    R.drawable.ic_usb
                                } else {
                                    R.drawable.ic_speaker
                                }
                            ),
                            contentDescription = "Output Device Route",
                            tint = if (outputState is OutputState.BitPerfectActive || outputState is OutputState.DacStandard) {
                                animatedSongAccent
                            } else {
                                animatedSongAccent.copy(alpha = 0.70f)
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenQueue,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_queue),
                            contentDescription = "Queue",
                            tint = animatedSongAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingCoverCard(
    bitmap: Bitmap?,
    translationX: Float,
    scale: Float,
    isFullBleed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cardModifier = if (isFullBleed) {
        modifier
            .fillMaxSize()
            .graphicsLayer {
                this.translationX = translationX
                this.scaleX = scale
                this.scaleY = scale
            }
            .background(KanaTheme.colors.background)
    } else {
        modifier
            .fillMaxSize()
            .graphicsLayer {
                this.translationX = translationX
                this.scaleX = scale
                this.scaleY = scale
            }
            .shadow(18.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(KanaTheme.colors.surfaceElevated)
    }

    Box(
        modifier = cardModifier,
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Cover Art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_music_note),
                contentDescription = "Cover Art Placeholder",
                tint = KanaTheme.colors.accent.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxSize(0.4f)
            )
        }
    }
}

