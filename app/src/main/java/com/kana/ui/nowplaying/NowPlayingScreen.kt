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
import androidx.core.content.ContextCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.kana.audio.OutputState
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.lyrics.LyricsRepository
import com.kana.lyrics.LyricsUiState
import com.kana.playback.PlayerUiState
import com.kana.settings.AppearanceMode
import com.kana.settings.NowPlayingCoverStyle
import com.kana.ui.settings.SleepTimerModalSheet
import com.kana.ui.theme.KanaTheme
import com.kana.util.ColorUtils
import kotlinx.coroutines.launch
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
    onToggleAbLoop: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onOpenOutput: () -> Unit = {},
    onOpenSongInfo: () -> Unit = {},
    onOpenLyrics: () -> Unit = {},
    lyricsRepository: LyricsRepository? = null,
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    activePlaylistName: String? = null,
    safeVolumeEnabled: Boolean = true,
    fullCoverArtEnabled: Boolean = false,
    coverStyle: NowPlayingCoverStyle = if (fullCoverArtEnabled) NowPlayingCoverStyle.FULL_BLEED else NowPlayingCoverStyle.CARD,
    isGlassEnabled: Boolean = false,
    audioVisualizerEnabled: Boolean = true,
    isFavorited: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onSetSleepTimer: (Int) -> Unit = {},
    onAddSleepTimerMinutes: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    morphAnchors: PlayerMorphAnchors? = null,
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
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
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
    val nowPlayingHazeState = rememberHazeState()
    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val dismissThresholdPx = with(density) { 70.dp.toPx() }
    val swipeUpThresholdPx = with(density) { 48.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    var totalUpwardDrag by remember { mutableFloatStateOf(0f) }
    var isLyricsSwipeTriggered by remember { mutableStateOf(false) }

    // ---- Morph ke mini player ----
    val isFullBleed = coverStyle == NowPlayingCoverStyle.FULL_BLEED || fullCoverArtEnabled
    val morph = morphAnchors?.takeIf { !isFullBleed && it.isReady }
    val morphEnabled = morph != null
    // Jarak geser sampai cover pas di posisi mini. Kalau morph mati = tinggi layar (perilaku lama).
    val morphDistancePx = morph?.travelDistancePx() ?: screenHeightPx

    DisposableEffect(morphAnchors, morphEnabled, morphDistancePx) {
        morphAnchors?.sheetOpen = morphEnabled
        morphAnchors?.progressProvider = if (morphEnabled) {
            { (offsetY.value / morphDistancePx).coerceIn(0f, 1f) }
        } else {
            null
        }
        onDispose {
            morphAnchors?.sheetOpen = false
            morphAnchors?.progressProvider = null
        }
    }

    var isDismissing by remember { mutableStateOf(false) }

    val performDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                val remaining = (1f - (offsetY.value / morphDistancePx).coerceIn(0f, 1f))
                val duration = (remaining * 300f).roundToInt().coerceIn(130, 300)
                offsetY.animateTo(
                    targetValue = morphDistancePx,
                    animationSpec = tween(
                        durationMillis = duration,
                        easing = CubicBezierEasing(0.16f, 0.90f, 0.24f, 1.0f)
                    )
                )
                morphAnchors?.sheetOpen = false
                morphAnchors?.progressProvider = null
                onClose()
            }
        }
    }

    val handleCoverClick: () -> Unit = {
        if (!isDismissing) {
            onCoverClick()
            performDismiss()
        }
    }

    // Intercept hardware/gesture back button to cleanly slide down Now Playing
    BackHandler(enabled = true, onBack = performDismiss)

    var lyricsState by remember { mutableStateOf<LyricsUiState>(LyricsUiState.Idle) }
    LaunchedEffect(lyricsRepository) {
        lyricsRepository?.lyricsState?.collect {
            lyricsState = it
        }
    }

    // Identify current, previous, and next song from the active queue
    val currentIndex = remember(queue, playerUiState.mediaUri, playerUiState.currentItemTitle) {
        if (playerUiState.mediaUri == null) -1
        else {
            val idx = queue.indexOfFirst { it.mediaUri == playerUiState.mediaUri }
            if (idx != -1) idx
            else queue.indexOfFirst {
                it.title.equals(playerUiState.currentItemTitle, ignoreCase = true) &&
                (playerUiState.currentItemArtist == null || it.artist.equals(playerUiState.currentItemArtist, ignoreCase = true))
            }
        }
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

    LaunchedEffect(isManualSwipeTransition) {
        if (isManualSwipeTransition) {
            delay(1200)
            isManualSwipeTransition = false
        }
    }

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

    // Keep scale stable (1.0f) during slide/transitions,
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

    // 0f = Now Playing penuh, 1f = cover sudah di posisi mini player
    val dragFraction = (offsetY.value / morphDistancePx).coerceIn(0f, 1f)
    val currentScale = if (morphEnabled) 1f else 1f - (0.14f * dragFraction)
    val bottomCornerRadius = (28 * dragFraction).dp
    val topCornerRadius = (28 + 4 * dragFraction).dp
    val currentCornerShape = RoundedCornerShape(
        topStart = topCornerRadius,
        topEnd = topCornerRadius,
        bottomStart = bottomCornerRadius,
        bottomEnd = bottomCornerRadius
    )
    // Saat morph, container harus tetap opaque supaya cover/judul/artis yang terbang
    // tidak ikut pudar. Yang dipudarkan cuma background-nya.
    val sheetAlpha = if (morphEnabled) 1f else if (dragFraction > 0.45f) {
        (1f - ((dragFraction - 0.45f) / 0.50f)).coerceIn(0f, 1f)
    } else 1f
    val backgroundAlpha = if (morphEnabled) (1f - dragFraction * 1.5f).coerceIn(0f, 1f) else 1f
    val controlsAlpha = (1f - (dragFraction * (if (morphEnabled) 3f else 2.2f))).coerceIn(0f, 1f)
    val groupAlpha = if (morphEnabled) 1f else controlsAlpha
    val partAlpha = if (morphEnabled) controlsAlpha else 1f

    val sheetShift: () -> Float = { offsetY.value }
    val morphProgress: () -> Float = { (offsetY.value / morphDistancePx).coerceIn(0f, 1f) }
    fun morphMod(part: MorphPart): Modifier =
        if (morphAnchors != null && !isFullBleed)
            Modifier.morphFull(morphAnchors, part, morphEnabled, sheetShift, morphProgress)
        else Modifier

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Dimmed backdrop behind the sheet that fades out in real-time as user drags down
        val backdropColor = if (isLight) Color(0xFF161928) else Color.Black
        val backdropMaxAlpha = if (isLight) 0.16f else 0.55f
        val backdropAlpha = (backdropMaxAlpha * (1f - dragFraction)).coerceAtLeast(0f)
        if (backdropAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(backdropColor.copy(alpha = backdropAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = performDismiss
                    )
            )
        }

        // Sliding sheet container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = currentScale
                    scaleY = currentScale
                    alpha = sheetAlpha
                    transformOrigin = TransformOrigin(0.5f, 0.94f)
                }
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .shadow(
                    elevation = when {
                        morphEnabled -> (24 * backgroundAlpha).dp
                        dragFraction > 0f -> (24 * (1f - dragFraction * 0.5f)).dp
                        else -> 24.dp
                    },
                    shape = currentCornerShape,
                    ambientColor = if (isGlassEnabled) animatedSongAccent.copy(alpha = if (isLight) 0.12f else 0.20f) else Color.Black,
                    spotColor = if (isGlassEnabled) {
                        if (isLight) animatedSongAccent.copy(alpha = 0.20f) else animatedSongAccent.copy(alpha = 0.35f)
                    } else {
                        Color.Black.copy(alpha = if (isLight) 0.10f else 0.45f)
                    }
                )
                .clip(currentCornerShape)
                .then(
                    if (morphEnabled && dragFraction > 0.02f) Modifier
                    else Modifier.nowPlayingSheetBorder(isGlassEnabled, isLight)
                )
                .pointerInput(onOpenLyrics, morphDistancePx) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            totalUpwardDrag = 0f
                            isLyricsSwipeTriggered = false
                        },
                        onDragEnd = {
                            if (!isLyricsSwipeTriggered && totalUpwardDrag < -swipeUpThresholdPx) {
                                isLyricsSwipeTriggered = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenLyrics()
                            } else {
                                val shouldDismiss = offsetY.value > dismissThresholdPx
                                if (shouldDismiss) {
                                    performDismiss()
                                } else {
                                    coroutineScope.launch {
                                        offsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                }
                            }
                            totalUpwardDrag = 0f
                            isLyricsSwipeTriggered = false
                        },
                        onDragCancel = {
                            totalUpwardDrag = 0f
                            isLyricsSwipeTriggered = false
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
                            if (offsetY.value > 0f || dragAmount > 0f) {
                                // Drag down to dismiss Now Playing sheet
                                change.consume()
                                val nextOffset = (offsetY.value + dragAmount).coerceIn(0f, morphDistancePx)
                                coroutineScope.launch {
                                    offsetY.snapTo(nextOffset)
                                }
                            } else if (dragAmount < 0f) {
                                // Drag up to open Lyrics screen
                                change.consume()
                                totalUpwardDrag += dragAmount
                                coroutineScope.launch {
                                    offsetY.snapTo((totalUpwardDrag * 0.25f).coerceIn(-48f, 0f))
                                }
                                if (!isLyricsSwipeTriggered && totalUpwardDrag <= -swipeUpThresholdPx) {
                                    isLyricsSwipeTriggered = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenLyrics()
                                }
                            }
                        }
                    )
                }
        ) {
        // --- 1. Background Layers (Glass Frosted Backdrop vs Standard Blurred Cover) ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backgroundAlpha }
        ) {
            NowPlayingBackground(
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                fullCoverArtEnabled = fullCoverArtEnabled,
                coverBitmap = coverBitmap,
                animatedSongAccent = animatedSongAccent,
                baseScrim = baseScrim,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = nowPlayingHazeState)
            )
        }

        // --- 2. Full Cover Art Header Mode (if enabled) ---
        if (fullCoverArtEnabled) {
            NowPlayingFullBleedCover(
                currentSong = currentSong,
                prevSong = prevSong,
                nextSong = nextSong,
                currentBitmap = currentBitmap,
                prevBitmap = prevBitmap,
                nextBitmap = nextBitmap,
                outgoingBitmap = outgoingBitmap,
                isAutoTransitioning = isAutoTransitioning,
                autoSlideOffset = autoSlideOffset,
                autoSlideDirection = autoSlideDirection,
                dragOffsetX = dragOffsetX,
                coverScale = coverScale,
                isUserDragging = isUserDragging,
                onUserDraggingChange = { isUserDragging = it },
                onManualSwipeTransitionChange = { isManualSwipeTransition = it },
                coroutineScope = coroutineScope,
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                animatedSongAccent = animatedSongAccent,
                onCoverClick = handleCoverClick,
                onNext = onNext,
                onPrevious = onPrevious,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // --- 3. Foreground Content ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 0.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: Drag Handle & Playlist Subtitle
            NowPlayingHeader(
                activePlaylistName = activePlaylistName,
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                fullCoverArtEnabled = fullCoverArtEnabled,
                animatedSongAccent = animatedSongAccent,
                onDismiss = performDismiss,
                modifier = Modifier.graphicsLayer { alpha = controlsAlpha }
            )

            if (!fullCoverArtEnabled) {
                // Standard Card Mode: Swipeable Cover Carousel
                NowPlayingCoverCarousel(
                    currentSong = currentSong,
                    prevSong = prevSong,
                    nextSong = nextSong,
                    currentBitmap = currentBitmap,
                    prevBitmap = prevBitmap,
                    nextBitmap = nextBitmap,
                    outgoingBitmap = outgoingBitmap,
                    isAutoTransitioning = isAutoTransitioning,
                    autoSlideOffset = autoSlideOffset,
                    autoSlideDirection = autoSlideDirection,
                    dragOffsetX = dragOffsetX,
                    coverScale = if (morphEnabled)
                        coverScale + (1f - coverScale) * (dragFraction * 4f).coerceIn(0f, 1f)
                    else coverScale,
                    isUserDragging = isUserDragging,
                    onUserDraggingChange = { isUserDragging = it },
                    onManualSwipeTransitionChange = { isManualSwipeTransition = it },
                    coroutineScope = coroutineScope,
                    isFullBleed = false,
                    isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                    isPlaying = playerUiState.isPlaying,
                    rotationDegrees = morphAnchors?.vinylRotationDegrees ?: 0f,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    animatedSongAccent = animatedSongAccent,
                    onCoverClick = handleCoverClick,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .then(morphMod(MorphPart.Cover))
                )
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                // Full Cover Mode: Gesture-enabled area matching cover height precisely
                val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val headerOffset = if (activePlaylistName != null) 25.dp else 0.dp
                val coverSpacerHeight = (screenWidth * 1.05f - statusBarTop - 18.dp - headerOffset).coerceAtLeast(100.dp)
                val density = LocalDensity.current
                val slideDist = with(density) { screenWidth.toPx() + 24.dp.toPx() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(coverSpacerHeight)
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
                                                    durationMillis = 180,
                                                    easing = CubicBezierEasing(0.15f, 0.85f, 0.35f, 1.0f)
                                                )
                                            )
                                            dragOffsetX.snapTo(0f)
                                        } else if (currentVal > threshold && prevSong != null) {
                                            isManualSwipeTransition = true
                                            onPrevious(true)
                                            dragOffsetX.animateTo(
                                                targetValue = slideDist,
                                                animationSpec = tween(
                                                    durationMillis = 180,
                                                    easing = CubicBezierEasing(0.15f, 0.85f, 0.35f, 1.0f)
                                                )
                                            )
                                            dragOffsetX.snapTo(0f)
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
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!isUserDragging && abs(dragOffsetX.value) < 18f) {
                                    handleCoverClick()
                                }
                            }
                        )
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Middle Controls Group (Title, Seek Bar, Transport, Audio Badge)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = groupAlpha },
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Track Title & Artist Info + Favorite & Details buttons
                NowPlayingTrackInfo(
                    title = playerUiState.currentItemTitle,
                    artist = playerUiState.currentItemArtist,
                    isFavorited = isFavorited,
                    onToggleFavorite = onToggleFavorite,
                    onOpenSongInfo = onOpenSongInfo,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    animatedSongAccent = animatedSongAccent,
                    titleModifier = morphMod(MorphPart.Title),
                    artistModifier = morphMod(MorphPart.Artist),
                    actionsAlpha = partAlpha
                )

                // Real-time Audio Visualizer (Spectrum / Wave / Pulse)
                if (audioVisualizerEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .graphicsLayer { alpha = partAlpha }
                    ) {
                        com.kana.ui.components.AudioVisualizer(
                            isPlaying = playerUiState.isPlaying,
                            accentColor = animatedSongAccent,
                            height = 26.dp
                        )
                    }
                }

                // Seek Bar / Scrubber
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = partAlpha }
                ) {
                    NowPlayingScrubber(
                        currentPositionMs = playerUiState.currentPositionMs,
                        durationMs = playerUiState.durationMs,
                        abLoopPointA = playerUiState.abLoopPointA,
                        abLoopPointB = playerUiState.abLoopPointB,
                        onSeekTo = onSeekTo,
                        onToggleAbLoop = onToggleAbLoop,
                        isGlassEnabled = isGlassEnabled,
                        isLight = isLight,
                        animatedSongAccent = animatedSongAccent
                    )
                }

                // Transport Controls (Shuffle, Prev, Play/Pause, Next, Repeat)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = partAlpha }
                ) {
                    NowPlayingTransportControls(
                        playerUiState = playerUiState,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onShuffleToggle = onShuffleToggle,
                        onRepeatToggle = onRepeatToggle,
                        onToggleAbLoop = onToggleAbLoop,
                        isGlassEnabled = isGlassEnabled,
                        isLight = isLight,
                        animatedSongAccent = animatedSongAccent
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.7f))

            // Audio Quality / Music Details Badge (Ditempatkan di tengah ruang kosong sesuai posisi garis putih)
            NowPlayingAudioBadge(
                audioBadgeText = audioBadgeText,
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                animatedSongAccent = animatedSongAccent,
                hazeState = nowPlayingHazeState,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .graphicsLayer { alpha = controlsAlpha }
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Inline Live Lyrics Snippet (Mengisi ruang antara badge audio dan volume slider)
            NowPlayingLiveLyricsSnippet(
                lyricsState = lyricsState,
                currentPositionMs = playerUiState.currentPositionMs,
                animatedSongAccent = animatedSongAccent,
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                onClick = onOpenLyrics,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .graphicsLayer { alpha = controlsAlpha }
            )

            Spacer(modifier = Modifier.weight(1f))

            // Volume Slider (Seamless sync with physical volume keys)
            NowPlayingVolumeBar(
                currentVolume = currentVolume,
                maxVolume = maxVolume,
                safeVolumeEnabled = safeVolumeEnabled,
                safeLimit = safeLimit,
                audioManager = audioManager,
                onVolumeChanged = { currentVolume = it },
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                animatedSongAccent = animatedSongAccent,
                modifier = Modifier.graphicsLayer { alpha = controlsAlpha }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Action Bar / Dock (Lyrics, Output Device Route, Sleep Timer, Queue)
            NowPlayingBottomDock(
                playerUiState = playerUiState,
                outputState = outputState,
                lyricsState = lyricsState,
                onOpenLyrics = onOpenLyrics,
                onOpenOutput = onOpenOutput,
                onOpenSleepTimer = { showSleepTimerSheet = true },
                onOpenQueue = onOpenQueue,
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                animatedSongAccent = animatedSongAccent,
                hazeState = nowPlayingHazeState,
                modifier = Modifier.graphicsLayer { alpha = controlsAlpha }
            )
        }

        }

        // Sleep Timer Modal Sheet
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
