package com.kana.ui.nowplaying

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.kana.ui.settings.SleepTimerModalSheet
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
    onCoverClick: () -> Unit = onClose,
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
    isFavorited: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onSetSleepTimer: (Int) -> Unit = {},
    onAddSleepTimerMinutes: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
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
    var showSleepTimerSheet by remember { mutableStateOf(false) }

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

    fun checkUsbDacOutput(): Boolean {
        return try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
        } catch (_: Exception) {
            playerUiState.isUsbDacConnected
        }
    }

    var isUsbDacOutput by remember { mutableStateOf(checkUsbDacOutput()) }

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                isUsbDacOutput = checkUsbDacOutput()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                isUsbDacOutput = checkUsbDacOutput()
            }
        }
        audioManager.registerAudioDeviceCallback(callback, null)
        isUsbDacOutput = checkUsbDacOutput()
        onDispose {
            audioManager.unregisterAudioDeviceCallback(callback)
        }
    }

    val audioBadgeText = remember(playerUiState.audioFormat, playerUiState.mediaUri, isUsbDacOutput) {
        playerUiState.audioFormat?.formatBadgeText(playerUiState.mediaUri, isUsbDacOutput)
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
        onClose()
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

    val prevSong = remember(queue, currentIndex, playerUiState.prevMediaUri, playerUiState.repeatMode) {
        if (playerUiState.prevMediaUri != null) {
            queue.find { it.mediaUri == playerUiState.prevMediaUri }
        } else if (queue.isEmpty() || currentIndex == -1) null
        else if (currentIndex > 0) queue[currentIndex - 1]
        else if (playerUiState.repeatMode == Player.REPEAT_MODE_ALL && queue.size > 1) queue.last()
        else null
    }

    val nextSong = remember(queue, currentIndex, playerUiState.nextMediaUri, playerUiState.repeatMode) {
        if (playerUiState.nextMediaUri != null) {
            queue.find { it.mediaUri == playerUiState.nextMediaUri }
        } else if (queue.isEmpty() || currentIndex == -1) null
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
    val songAccent = remember(coverBitmap, isLight) {
        if (coverBitmap != null) {
            ColorUtils.extractAccentColor(coverBitmap, isLight, defaultAccent)
        } else {
            defaultAccent
        }
    }
    val animatedSongAccent by animateColorAsState(
        targetValue = songAccent,
        animationSpec = tween(durationMillis = 350),
        label = "NowPlayingSongAccent"
    )

    val baseScrim = remember(coverBitmap) {
        if (coverBitmap != null) {
            (ColorUtils.ensureContrast(coverBitmap) * 0.65f).coerceIn(0.15f, 0.45f)
        } else {
            0.20f
        }
    }

    val nowPlayingBackgroundModifier = if (isGlassEnabled) {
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

    val sheetGlassBorder = if (isGlassEnabled) {
        Modifier.border(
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
        Modifier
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
            .then(sheetGlassBorder)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        val shouldDismiss = offsetY.value > dismissThresholdPx
                        coroutineScope.launch {
                            if (shouldDismiss) {
                                offsetY.snapTo(0f)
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
        // --- Layer 1 & 2: Vibrant Blurred Album Art Background ---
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
                            isFullBleed = isFullBleed,
                            isGlassEnabled = isGlassEnabled,
                            isLight = isLight,
                            accentColor = animatedSongAccent,
                            onClick = { onCoverClick() }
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
                            isFullBleed = isFullBleed,
                            isGlassEnabled = isGlassEnabled,
                            isLight = isLight,
                            accentColor = animatedSongAccent
                        )
                    } else {
                        val activeOffset = dragOffsetX.value

                        if (nextSong != null || activeOffset < 0f) {
                            NowPlayingCoverCard(
                                bitmap = nextBitmap,
                                translationX = activeOffset + slideDist,
                                scale = coverScale,
                                isFullBleed = isFullBleed,
                                isGlassEnabled = isGlassEnabled,
                                isLight = isLight,
                                accentColor = animatedSongAccent
                            )
                        }

                        if (prevSong != null || activeOffset > 0f) {
                            NowPlayingCoverCard(
                                bitmap = prevBitmap,
                                translationX = activeOffset - slideDist,
                                scale = coverScale,
                                isFullBleed = isFullBleed,
                                isGlassEnabled = isGlassEnabled,
                                isLight = isLight,
                                accentColor = animatedSongAccent
                            )
                        }

                        NowPlayingCoverCard(
                            bitmap = currentBitmap,
                            translationX = activeOffset,
                            scale = coverScale,
                            isFullBleed = isFullBleed,
                            isGlassEnabled = isGlassEnabled,
                            isLight = isLight,
                            accentColor = animatedSongAccent,
                            onClick = {
                                if (!isUserDragging && abs(dragOffsetX.value) < 5f) {
                                    onCoverClick()
                                }
                            }
                        )
                    }
                }
            }
        }

        // --- FULL COVER ART WITH FADE (Edge-to-Edge at Top with Zero Gap) ---
        if (fullCoverArtEnabled) {
            val screenWidth = LocalConfiguration.current.screenWidthDp.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(screenWidth * 1.05f)
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            ) {
                CoverCarouselContent(
                    isFullBleed = true,
                    carouselModifier = Modifier.fillMaxSize()
                )

                // Smooth vertical fade into the background (optimized for glass and standard modes)
                val fadeOverlayStops = if (isGlassEnabled) {
                    val glassFadeTone = if (isLight) Color.White else Color.Black
                    arrayOf(
                        0.00f to Color.Transparent,
                        0.40f to Color.Transparent,
                        0.62f to glassFadeTone.copy(alpha = if (isLight) 0.35f else 0.30f),
                        0.80f to glassFadeTone.copy(alpha = if (isLight) 0.65f else 0.58f),
                        0.94f to glassFadeTone.copy(alpha = if (isLight) 0.88f else 0.82f),
                        1.00f to (if (isLight) Color.White.copy(alpha = 0.95f) else Color.Black.copy(alpha = 0.90f))
                    )
                } else {
                    val bg = KanaTheme.colors.background
                    arrayOf(
                        0.00f to Color.Transparent,
                        0.36f to Color.Transparent,
                        0.60f to bg.copy(alpha = 0.40f),
                        0.80f to bg.copy(alpha = 0.80f),
                        0.94f to bg.copy(alpha = 0.98f),
                        1.00f to bg
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(colorStops = fadeOverlayStops))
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
                            if (isGlassEnabled) animatedSongAccent.copy(alpha = if (isLight) 0.50f else 0.40f)
                            else if (fullCoverArtEnabled) Color.White.copy(alpha = 0.45f)
                            else KanaTheme.colors.onBackground.copy(alpha = 0.28f)
                        )
                )
            }

            // Subtitle under top drag handle
            val headerText = activePlaylistName
            if (headerText != null) {
                Row(
                    modifier = Modifier.padding(top = 1.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_playlist),
                        contentDescription = null,
                        tint = if (isGlassEnabled) animatedSongAccent else (if (fullCoverArtEnabled) Color.White.copy(alpha = 0.85f) else KanaTheme.colors.accent),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = headerText,
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = if (isGlassEnabled) animatedSongAccent else (if (fullCoverArtEnabled) Color.White.copy(alpha = 0.85f) else KanaTheme.colors.accent),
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
                // Full Cover Mode: Artwork spans to the top; spacer matches cover height precisely
                val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val headerOffset = if (headerText != null) 25.dp else 0.dp
                val coverSpacerHeight = (screenWidth * 1.05f - statusBarTop - 18.dp - headerOffset).coerceAtLeast(100.dp)
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(coverSpacerHeight)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onCoverClick
                        )
                )
                Spacer(modifier = Modifier.height(14.dp))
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

                    Spacer(modifier = Modifier.width(8.dp))

                    // Quick Favorite Button (Individual song)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .shadow(
                                elevation = if (isGlassEnabled) 3.dp else 0.dp,
                                shape = CircleShape,
                                spotColor = if (isFavorited) Color(0xFFEF4444).copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.15f)
                            )
                            .clip(CircleShape)
                            .then(
                                if (isGlassEnabled) {
                                    Modifier.border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isLight) 0.80f else 0.35f),
                                                (if (isFavorited) Color(0xFFEF4444) else animatedSongAccent).copy(alpha = 0.35f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                } else Modifier
                            )
                            .background(
                                if (isGlassEnabled) {
                                    if (isFavorited) {
                                        Color(0xFFEF4444).copy(alpha = if (isLight) 0.16f else 0.25f)
                                    } else {
                                        if (isLight) Color.White.copy(alpha = 0.70f) else animatedSongAccent.copy(alpha = 0.20f)
                                    }
                                } else {
                                    if (isFavorited) Color(0xFFEF4444).copy(alpha = 0.15f) else animatedSongAccent.copy(alpha = 0.15f)
                                }
                            )
                            .clickable { onToggleFavorite() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (isFavorited) R.drawable.ic_favorite else R.drawable.ic_favorite_border
                            ),
                            contentDescription = if (isFavorited) "Hapus dari Favorit" else "Tambah ke Favorit",
                            tint = if (isFavorited) Color(0xFFEF4444) else animatedSongAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Song Details / Audio Info circular button (3-dots button)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .shadow(
                                elevation = if (isGlassEnabled) 3.dp else 0.dp,
                                shape = CircleShape,
                                spotColor = Color.Black.copy(alpha = 0.15f)
                            )
                            .clip(CircleShape)
                            .then(
                                if (isGlassEnabled) {
                                    Modifier.border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isLight) 0.80f else 0.35f),
                                                animatedSongAccent.copy(alpha = 0.35f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                } else Modifier
                            )
                            .background(
                                if (isGlassEnabled) {
                                    if (isLight) Color.White.copy(alpha = 0.70f) else animatedSongAccent.copy(alpha = 0.20f)
                                } else {
                                    animatedSongAccent.copy(alpha = 0.15f)
                                }
                            )
                            .clickable { onOpenSongInfo() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_more_vert),
                            contentDescription = "Song Details and Audio Info",
                            tint = animatedSongAccent,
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TimeFormat.formatMs(currentPos),
                            style = KanaTheme.typography.caption,
                            color = if (isGlassEnabled) {
                                if (isLight) animatedSongAccent.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.70f)
                            } else KanaTheme.colors.onSurfaceVariant
                        )
                        val remainingMs = (totalDurationMs - currentPos).coerceAtLeast(0L)
                        Text(
                            text = TimeFormat.formatMsRemaining(remainingMs),
                            style = KanaTheme.typography.caption,
                            color = if (isGlassEnabled) {
                                if (isLight) animatedSongAccent.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.70f)
                            } else KanaTheme.colors.onSurfaceVariant
                        )
                    }
                }

                // 3c. Transport Controls & Audio Quality Badge
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val shuffleRepeatInactiveTint = if (isLight) Color(0xFF5E6278) else Color.White.copy(alpha = 0.55f)
                    val isShuffleActive = playerUiState.shuffleModeEnabled

                    val sideBtnBrush = if (isGlassEnabled) {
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

                    val sideBtnBorder = if (isGlassEnabled) {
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

                    val sideBtnContent = if (isGlassEnabled) {
                        if (isLight) animatedSongAccent else Color.White
                    } else {
                        KanaTheme.colors.accent
                    }

                    val playBtnContainer = if (isGlassEnabled) animatedSongAccent else KanaTheme.colors.accent
                    val playBtnLum = ColorUtils.calculateLuminance(
                        (playBtnContainer.red * 255).roundToInt(),
                        (playBtnContainer.green * 255).roundToInt(),
                        (playBtnContainer.blue * 255).roundToInt()
                    )
                    val playBtnContent = if (playBtnLum > 0.42) Color(0xFF10121D) else Color.White

                    val playBtnBrush = if (isGlassEnabled) {
                        Brush.verticalGradient(
                            listOf(
                                playBtnContainer.copy(alpha = 0.95f),
                                playBtnContainer
                            )
                        )
                    } else null

                    val playBtnBorder = if (isGlassEnabled) {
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
                            spotColor = if (isLight) Color.Black.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.35f),
                            contentColor = sideBtnContent,
                            contentDescription = "Previous"
                        )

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
                            spotColor = if (isLight) Color.Black.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.35f),
                            contentColor = sideBtnContent,
                            contentDescription = "Next"
                        )

                        val isRepeatActive = playerUiState.repeatMode != 0
                        val isRepeatOne = playerUiState.repeatMode == 1
                        IconButton(
                            onClick = onRepeatToggle,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isGlassEnabled && isRepeatActive) {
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
                                    if (isRepeatActive) {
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
                                painter = painterResource(
                                    id = if (isRepeatOne) R.drawable.ic_repeat_one else R.drawable.ic_repeat
                                ),
                                contentDescription = "Repeat",
                                tint = if (isRepeatActive) animatedSongAccent else shuffleRepeatInactiveTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Audio Quality Badge (Tepat di bawah play button pas tengah)
                    if (!audioBadgeText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val badgeGlassBorder = if (isGlassEnabled) {
                            Modifier.border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = if (isLight) 0.95f else 0.40f),
                                        Color.White.copy(alpha = if (isLight) 0.30f else 0.10f)
                                    )
                                ),
                                shape = RoundedCornerShape(100.dp)
                            )
                        } else {
                            Modifier
                        }

                        val badgeBackground = if (isGlassEnabled) {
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
                        } else {
                            val flatColor = if (isLight) Color.Black.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.12f)
                            Brush.linearGradient(listOf(flatColor, flatColor))
                        }

                        Box(
                            modifier = Modifier
                                .shadow(
                                    elevation = if (isGlassEnabled) 3.dp else 0.dp,
                                    shape = RoundedCornerShape(100.dp),
                                    spotColor = Color.Black.copy(alpha = if (isLight) 0.08f else 0.20f)
                                )
                                .clip(RoundedCornerShape(100.dp))
                                .then(badgeGlassBorder)
                                .background(badgeBackground)
                                .padding(horizontal = 12.dp, vertical = 4.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = audioBadgeText,
                                style = KanaTheme.typography.caption.copy(
                                    fontSize = 12.sp
                                ),
                                color = if (isGlassEnabled) {
                                    if (isLight) animatedSongAccent else Color.White.copy(alpha = 0.88f)
                                } else {
                                    if (isLight) Color(0xFF222533).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.85f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                val volumeIconTint = if (isLight) Color(0xFF383D50) else animatedSongAccent

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .then(
                            if (isGlassEnabled) {
                                Modifier
                                    .clip(CircleShape)
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isLight) 0.80f else 0.28f),
                                                animatedSongAccent.copy(alpha = 0.30f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                    .background(
                                        if (isLight) Color.White.copy(alpha = 0.65f) else animatedSongAccent.copy(alpha = 0.12f)
                                    )
                            } else Modifier
                        ),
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
                        if (isLight) animatedSongAccent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.18f)
                    } else null,
                    onValueChange = { newVol ->
                        val requested = newVol.roundToInt()
                        val bounded = if (safeVolumeEnabled && requested > safeLimit) safeLimit else requested
                        currentVolume = bounded
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, bounded, 0)
                    },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .then(
                            if (isGlassEnabled) {
                                Modifier
                                    .clip(CircleShape)
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isLight) 0.80f else 0.28f),
                                                animatedSongAccent.copy(alpha = 0.30f)
                                            )
                                        ),
                                        shape = CircleShape
                                    )
                                    .background(
                                        if (isLight) Color.White.copy(alpha = 0.65f) else animatedSongAccent.copy(alpha = 0.12f)
                                    )
                            } else Modifier
                        ),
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

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Bottom Action Bar (Lyrics, Dedicated Output Device Route, Queue)
            // DPI & sizing matched with Poweramp's bottom dock (Height 54dp, Corner 26dp, Icon 24dp)
            val dockShape = RoundedCornerShape(26.dp)
            val dockGlassBorder = if (isGlassEnabled) {
                Modifier.border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isLight) 0.98f else 0.50f),
                            animatedSongAccent.copy(alpha = if (isLight) 0.30f else 0.45f),
                            Color.White.copy(alpha = if (isLight) 0.45f else 0.12f)
                        )
                    ),
                    shape = dockShape
                )
            } else {
                Modifier
            }

            val dockBackground = if (isGlassEnabled) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (isGlassEnabled) 12.dp else (if (isLight) 6.dp else 0.dp),
                        shape = dockShape,
                        spotColor = if (isGlassEnabled) {
                            if (isLight) Color.Black.copy(alpha = 0.10f) else animatedSongAccent.copy(alpha = 0.25f)
                        } else {
                            if (isLight) Color.Black.copy(alpha = 0.08f) else Color.Transparent
                        }
                    )
                    .clip(dockShape)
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
                                        Color.White.copy(alpha = if (isLight) 0.85f else 0.40f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // Interactive Glass Reflection Wave ("Gelombang Pantulan Kaca") on click
                if (isGlassEnabled && waveAlpha.value > 0.01f) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(dockShape)
                    ) {
                        val w = size.width
                        val h = size.height
                        val centerX = w * waveOriginX
                        val centerY = h * 0.5f
                        val maxRadius = w * 0.95f
                        val currentRadius = maxRadius * waveProgress.value
                        val alpha = waveAlpha.value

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
                        val sweepOffset = (waveProgress.value * 2f - 1f) * (w * 0.4f)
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
                        if (isLight) animatedSongAccent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.65f)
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

                    // 3. Sleep Timer (Pindahan dari Settings ke Now Playing)
                    IconButton(
                        onClick = {
                            if (isGlassEnabled) triggerGlassWave(0.62f)
                            showSleepTimerSheet = true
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
                            tint = animatedSongAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        if (showSleepTimerSheet) {
            SleepTimerModalSheet(
                remainingSeconds = playerUiState.sleepTimerRemainingSeconds,
                totalMinutes = playerUiState.sleepTimerTotalMinutes,
                onSetTimer = onSetSleepTimer,
                onAddMinutes = onAddSleepTimerMinutes,
                onCancelTimer = onCancelSleepTimer,
                onDismissRequest = { showSleepTimerSheet = false }
            )
        }
    }
}

@Composable
private fun NowPlayingCoverCard(
    bitmap: Bitmap?,
    translationX: Float,
    scale: Float,
    isFullBleed: Boolean = false,
    isGlassEnabled: Boolean = false,
    isLight: Boolean = false,
    accentColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else Modifier

    val cardModifier = if (isFullBleed) {
        modifier
            .fillMaxSize()
            .graphicsLayer {
                this.translationX = translationX
                this.scaleX = 1.0f
                this.scaleY = 1.0f
            }
            .then(clickableModifier)
            .background(
                if (bitmap == null) {
                    Brush.verticalGradient(
                        listOf(
                            KanaTheme.colors.surfaceElevated,
                            KanaTheme.colors.background
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
    } else {
        val glassCardBorder = if (isGlassEnabled) {
            Modifier.border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isLight) 0.85f else 0.40f),
                        Color.White.copy(alpha = if (isLight) 0.25f else 0.08f)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
        } else {
            Modifier
        }

        modifier
            .fillMaxSize()
            .graphicsLayer {
                this.translationX = translationX
                this.scaleX = scale
                this.scaleY = scale
            }
            .shadow(
                elevation = if (isGlassEnabled) 20.dp else 18.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = if (isGlassEnabled) accentColor.copy(alpha = 0.35f) else Color.Black
            )
            .clip(RoundedCornerShape(20.dp))
            .then(clickableModifier)
            .background(KanaTheme.colors.surfaceElevated)
            .then(glassCardBorder)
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
                modifier = Modifier.size(if (isFullBleed) 64.dp else 48.dp)
            )
        }
    }
}

