package com.kana.ui.nowplaying

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.kana.audio.OutputState
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.lyrics.LyricsRepository
import com.kana.lyrics.LyricsUiState
import com.kana.playback.PlayerUiState
import com.kana.settings.AppearanceMode
import com.kana.settings.CornerStyle
import com.kana.settings.MiniPlayerStyle
import com.kana.settings.NowPlayingCoverStyle
import com.kana.ui.components.BannerMiniPlayButton
import com.kana.ui.components.miniBannerPlaceholderBrush
import com.kana.ui.components.miniBannerScrimBrush
import com.kana.ui.components.miniBannerVignetteBrush
import com.kana.ui.settings.SleepTimerModalSheet
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.CartoonVinyl
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.drawCartoonOutline
import com.kana.util.ColorUtils
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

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
    miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.BANNER,
    cornerStyle: CornerStyle = CornerStyle.ROUNDED_PILL,
    isGlassEnabled: Boolean = false,
    audioVisualizerEnabled: Boolean = true,
    spectrumBins: List<Float> = emptyList(),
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
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val dismissThresholdPx = with(density) { 72.dp.toPx() }
    val swipeUpThresholdPx = with(density) { 48.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    var totalUpwardDrag by remember { mutableFloatStateOf(0f) }
    var upwardPullPx by remember { mutableFloatStateOf(0f) }
    var isLyricsSwipeTriggered by remember { mutableStateOf(false) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    // ---- Morph terpadu 0f (layar penuh) .. 1f (mini player) ----
    val isBerryPop = KanaTheme.isKawaiiPop
    val reduceMotion = remember(context, isBerryPop) {
        if (!isBerryPop) false
        else try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val isFullBleed = coverStyle == NowPlayingCoverStyle.FULL_BLEED || fullCoverArtEnabled
    val canStartFromMini = morphAnchors?.miniCover != null
    val morphAnim = remember { Animatable(if (canStartFromMini) 1f else 0f) }
    var isOpening by remember { mutableStateOf(canStartFromMini) }
    var isDismissing by remember { mutableStateOf(false) }

    val morphEnabled = morphAnchors?.isReady == true
    val morphDistancePx = morphAnchors?.travelDistancePx(screenHeightPx) ?: screenHeightPx
    val vinylRotationProvider = remember(morphAnchors) {
        { morphAnchors?.vinylRotationDegrees ?: 0f }
    }

    val isThemeLight = KanaTheme.colors.isLight
    val view = LocalView.current
    DisposableEffect(view, isBerryPop, isFullBleed, isThemeLight) {
        val window = (view.context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        if (insetsController != null && !view.isInEditMode && isBerryPop && isFullBleed) {
            insetsController.isAppearanceLightStatusBars = false
        }
        onDispose {
            if (insetsController != null && !view.isInEditMode && isBerryPop) {
                insetsController.isAppearanceLightStatusBars = isThemeLight
            }
        }
    }

    DisposableEffect(morphAnchors) {
        morphAnchors?.sheetOpen = true
        morphAnchors?.progressProvider = { morphAnim.value.coerceIn(0f, 1f) }
        onDispose {
            morphAnchors?.sheetOpen = false
            morphAnchors?.progressProvider = null
        }
    }

    LaunchedEffect(Unit) {
        if (canStartFromMini) {
            var tries = 0
            while (!morphAnchors.isReady && tries < 4) {
                withFrameNanos { }
                tries++
            }
            if (morphAnchors.isReady && !(isBerryPop && reduceMotion)) {
                morphAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = if (isBerryPop) {
                        tween(durationMillis = 300, easing = FastOutSlowInEasing)
                    } else {
                        spring(
                            dampingRatio = 0.94f,
                            stiffness = 460f
                        )
                    }
                )
            } else {
                morphAnim.snapTo(0f)
            }
            isOpening = false
        }
    }

    val performDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            isOpening = false
            coroutineScope.launch {
                if (isBerryPop && reduceMotion) {
                    morphAnim.snapTo(1f)
                } else {
                    val remaining = (1f - morphAnim.value.coerceIn(0f, 1f))
                    val duration = (remaining * 300f).roundToInt().coerceIn(70, 300)
                    morphAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = duration,
                            easing = if (isBerryPop) {
                                FastOutSlowInEasing
                            } else {
                                CubicBezierEasing(0.20f, 0.92f, 0.30f, 1.0f)
                            }
                        )
                    )
                }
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

    val prevSong = remember(queue, currentIndex, playerUiState.prevMediaUri) {
        if (playerUiState.prevMediaUri != null) {
            queue.find { it.mediaUri == playerUiState.prevMediaUri }
        } else if (queue.isEmpty() || currentIndex == -1) null
        else if (currentIndex > 0) queue[currentIndex - 1]
        else if (queue.size > 1) queue.last()
        else null
    }

    val nextSong = remember(queue, currentIndex, playerUiState.nextMediaUri) {
        if (playerUiState.nextMediaUri != null) {
            queue.find { it.mediaUri == playerUiState.nextMediaUri }
        } else if (queue.isEmpty() || currentIndex == -1) null
        else if (currentIndex < queue.lastIndex) queue[currentIndex + 1]
        else if (queue.size > 1) queue.first()
        else null
    }

    // Preload cover art for all 3 cards so adjacent images are visible during slide without pop-in
    var currentBitmap by remember(currentSong?.mediaUri) {
        mutableStateOf(thumbnailLoader?.getCachedThumbnail(currentSong?.mediaUri, sizeDp = 320))
    }
    var prevBitmap by remember(prevSong?.mediaUri) {
        mutableStateOf(thumbnailLoader?.getCachedThumbnail(prevSong?.mediaUri, sizeDp = 320))
    }
    var nextBitmap by remember(nextSong?.mediaUri) {
        mutableStateOf(thumbnailLoader?.getCachedThumbnail(nextSong?.mediaUri, sizeDp = 320))
    }

    LaunchedEffect(currentSong?.mediaUri) {
        val uri = currentSong?.mediaUri
        currentBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.getCachedThumbnail(uri, sizeDp = 320) ?: thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
        } else null
        coverBitmap = currentBitmap
    }

    LaunchedEffect(prevSong?.mediaUri) {
        val uri = prevSong?.mediaUri
        prevBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.getCachedThumbnail(uri, sizeDp = 320) ?: thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
        } else null
    }

    LaunchedEffect(nextSong?.mediaUri) {
        val uri = nextSong?.mediaUri
        nextBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.getCachedThumbnail(uri, sizeDp = 320) ?: thumbnailLoader.loadThumbnail(uri, sizeDp = 320)
        } else null
    }

    // Interactive Drag and Smooth Slide Animations
    val dragOffsetX = remember { Animatable(0f) }
    var isUserDragging by remember { mutableStateOf(false) }

    var settledMediaUri by remember { mutableStateOf(playerUiState.mediaUri) }
    var settledCoverBitmap by remember { mutableStateOf<Bitmap?>(currentBitmap) }
    var outgoingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val autoSlideFraction = remember { Animatable(0f) }
    var isAutoTransitioning by remember { mutableStateOf(false) }
    var autoSlideDirection by remember { mutableIntStateOf(1) } // 1 for next, -1 for prev
    var isManualSwipeTransition by remember { mutableStateOf(false) }
    var manualSwipeCommittedUri by remember { mutableStateOf<Uri?>(null) }
    var fullBleedSettledUri by remember { mutableStateOf<Uri?>(null) }
    var fullBleedSettledBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(currentBitmap, isAutoTransitioning, isUserDragging) {
        if (!isAutoTransitioning && !isUserDragging && currentBitmap != null) {
            settledCoverBitmap = currentBitmap
        }
    }

    LaunchedEffect(isManualSwipeTransition) {
        if (isManualSwipeTransition) {
            delay(1200.milliseconds)
            isManualSwipeTransition = false
        }
    }

    // Synchronous pre-frame detection of external track change (Next/Prev button or auto-advance)
    // so Frame N already renders outgoing track at 0f and incoming track offscreen (no 1-frame flash).
    val currentMediaUri = playerUiState.mediaUri
    val isPendingExternalAutoSlide = !isManualSwipeTransition &&
        !isUserDragging &&
        !isAutoTransitioning &&
        fullBleedSettledUri == null &&
        currentMediaUri != null &&
        settledMediaUri != null &&
        currentMediaUri != settledMediaUri &&
        manualSwipeCommittedUri != currentMediaUri

    val pendingAutoDirection = remember(isPendingExternalAutoSlide, settledMediaUri, currentMediaUri, queue) {
        if (!isPendingExternalAutoSlide || settledMediaUri == null || currentMediaUri == null) 1
        else {
            val oldIdx = queue.indexOfFirst { it.mediaUri == settledMediaUri }
            val newIdx = queue.indexOfFirst { it.mediaUri == currentMediaUri }
            val isNext = if (oldIdx != -1 && newIdx != -1) {
                if (oldIdx == queue.lastIndex && newIdx == 0) true
                else if (oldIdx == 0 && newIdx == queue.lastIndex) false
                else newIdx > oldIdx
            } else true
            if (isNext) 1 else -1
        }
    }
    val pendingOutgoingBitmap = remember(isPendingExternalAutoSlide, settledMediaUri, settledCoverBitmap) {
        if (!isPendingExternalAutoSlide || settledMediaUri == null) null
        else thumbnailLoader?.getCachedThumbnail(settledMediaUri, sizeDp = 320) ?: settledCoverBitmap
    }

    val effectiveAutoTransitioning = isAutoTransitioning || isPendingExternalAutoSlide
    val effectiveAutoDirection = if (isAutoTransitioning) autoSlideDirection else pendingAutoDirection
    val effectiveOutgoingBitmap = if (isAutoTransitioning) outgoingBitmap else pendingOutgoingBitmap
    val effectiveAutoSlideFractionProvider: () -> Float = {
        if (!isAutoTransitioning && isPendingExternalAutoSlide) pendingAutoDirection.toFloat()
        else autoSlideFraction.value
    }

    // When a song finishes naturally or track changes, trigger the auto-slide transition
    LaunchedEffect(playerUiState.mediaUri) {
        val newUri = playerUiState.mediaUri
        val oldUri = settledMediaUri

        if (isManualSwipeTransition || (newUri != null && manualSwipeCommittedUri == newUri)) {
            settledMediaUri = newUri
            if (currentBitmap != null) settledCoverBitmap = currentBitmap
            if (manualSwipeCommittedUri == newUri) manualSwipeCommittedUri = null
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
            outgoingBitmap = thumbnailLoader?.getCachedThumbnail(oldUri, sizeDp = 320) ?: settledCoverBitmap
            autoSlideFraction.snapTo(if (dir == 1) 1f else -1f)
            isAutoTransitioning = true
            settledMediaUri = newUri
            try {
                if (isBerryPop && reduceMotion) {
                    autoSlideFraction.snapTo(0f)
                } else {
                    autoSlideFraction.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = 320,
                            easing = CubicBezierEasing(0.18f, 0.90f, 0.28f, 1.0f)
                        )
                    )
                }
            } finally {
                if (currentBitmap != null) settledCoverBitmap = currentBitmap
                isAutoTransitioning = false
                outgoingBitmap = null
            }
        } else {
            settledMediaUri = newUri
        }
    }

    // Keep scale stable (1.0f) during slide/transitions,
    // and apply a subtle (~2dp) inset when paused so the artwork never looks overly shrunk
    val coverScale by animateFloatAsState(
        targetValue = if (playerUiState.isPlaying || isUserDragging || effectiveAutoTransitioning || isManualSwipeTransition) 1.0f else 0.950f,
        animationSpec = tween(
            durationMillis = 240,
            easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
        ),
        label = "CoverScale"
    )

    val isLight = KanaTheme.colors.isLight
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

    val themeBackground = KanaTheme.colors.background
    val rawFullBleedPalette = remember(coverBitmap, isLight, themeBackground, defaultAccent) {
        ColorUtils.extractFullBleedPalette(
            bitmap = coverBitmap,
            isLight = isLight,
            themeBackground = themeBackground,
            fallbackAccent = defaultAccent
        )
    }
    val animatedFullBleedEdge by animateColorAsState(
        targetValue = rawFullBleedPalette.edgeColor,
        animationSpec = tween(durationMillis = 420),
        label = "FullBleedEdgeColor"
    )
    val animatedFullBleedAmbient by animateColorAsState(
        targetValue = rawFullBleedPalette.ambientColor,
        animationSpec = tween(durationMillis = 420),
        label = "FullBleedAmbientColor"
    )
    val animatedFullBleedDeep by animateColorAsState(
        targetValue = rawFullBleedPalette.deepColor,
        animationSpec = tween(durationMillis = 420),
        label = "FullBleedDeepColor"
    )
    val animatedFullBleedPalette = remember(
        animatedFullBleedEdge,
        animatedFullBleedAmbient,
        animatedFullBleedDeep,
        rawFullBleedPalette.isTopBright
    ) {
        ColorUtils.FullBleedPalette(
            edgeColor = animatedFullBleedEdge,
            ambientColor = animatedFullBleedAmbient,
            deepColor = animatedFullBleedDeep,
            isTopBright = rawFullBleedPalette.isTopBright
        )
    }

    val baseScrim = remember(coverBitmap) {
        if (coverBitmap != null) {
            (ColorUtils.ensureContrast(coverBitmap) * 0.65f).coerceIn(0.15f, 0.45f)
        } else {
            0.20f
        }
    }

    // 0f = Now Playing penuh, 1f = menyatu di mini player
    val t = morphAnim.value.coerceIn(0f, 1f)
    val showMorphOverlay = morphEnabled && t > 0.0005f && t < 0.999f
    val hideRestingMorphTargets = showMorphOverlay ||
        (!morphEnabled && isOpening) ||
        (morphEnabled && t >= 0.999f)
    val isRestingAtFull = !isOpening && !isDismissing && t <= 0.0005f
    val restingCoverScale = coverScale

    val topCornerRadius = lerp(28f, cornerStyle.cornerRadiusDp.toFloat(), t).dp
    val bottomCornerRadius = lerp(
        0f,
        if (miniPlayerStyle == MiniPlayerStyle.BANNER) 0f else (cornerStyle.cornerRadiusDp * 0.5f).coerceAtLeast(12f),
        t
    ).dp
    val currentCornerShape = RoundedCornerShape(
        topStart = topCornerRadius,
        topEnd = topCornerRadius,
        bottomStart = bottomCornerRadius,
        bottomEnd = bottomCornerRadius
    )

    val sheetBgAlpha = when {
        isBerryPop && morphEnabled -> (1f - ((t - 0.85f) / 0.15f).coerceIn(0f, 1f))
        morphEnabled -> (1f - t * 1.25f).coerceIn(0f, 1f)
        t > 0.45f -> (1f - ((t - 0.45f) / 0.50f)).coerceIn(0f, 1f)
        else -> 1f
    }
    val controlsAlpha = (1f - t * (if (morphEnabled) 3.4f else 2.2f)).coerceIn(0f, 1f)
    val controlsShiftPx = if (morphEnabled) t * with(density) { 42.dp.toPx() } else 0f

    val miniContainerLocal = morphAnchors?.miniContainer?.translate(-rootOrigin.x, -rootOrigin.y)
    val fullSheetRect = Rect(0f, upwardPullPx, screenWidthPx, screenHeightPx + upwardPullPx)
    val sheetRect = if (morphEnabled && miniContainerLocal != null) {
        lerpRect(fullSheetRect, miniContainerLocal, t)
    } else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.positionInRoot() }
    ) {
        // Dimmed backdrop behind the sheet that fades out in real-time as user drags down
        val backdropColor = if (isLight) Color(0xFF161928) else Color.Black
        val backdropMaxAlpha = if (isLight) 0.16f else 0.55f
        val backdropAlpha = (backdropMaxAlpha * (1f - t)).coerceAtLeast(0f)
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

        // --- 1. Contracting Sheet Background Container ---
        val sheetBoxModifier = if (sheetRect != null) {
            Modifier
                .offset { IntOffset(sheetRect.left.roundToInt(), sheetRect.top.roundToInt()) }
                .size(
                    width = with(density) { sheetRect.width.toDp() },
                    height = with(density) { sheetRect.height.toDp() }
                )
        } else {
            val fallbackScale = 1f - 0.14f * t
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, (upwardPullPx + t * screenHeightPx * 0.4f).roundToInt()) }
                .graphicsLayer {
                    scaleX = fallbackScale
                    scaleY = fallbackScale
                    transformOrigin = TransformOrigin(0.5f, 0.94f)
                }
        }

        Box(
            modifier = sheetBoxModifier
                .graphicsLayer { alpha = sheetBgAlpha }
                .then(
                    if (isBerryPop) {
                        Modifier.drawBehind {
                            if (t > 0.02f) {
                                val outline = currentCornerShape.createOutline(size, layoutDirection, this)
                                val offsetPx = (BerryPopTokens.ShadowOffset.toPx() * t)
                                translate(offsetPx, offsetPx) {
                                    drawCartoonOutline(outline, BerryPopTokens.Ink)
                                }
                            }
                        }
                    } else {
                        Modifier.shadow(
                            elevation = (24 * sheetBgAlpha).dp,
                            shape = currentCornerShape,
                            ambientColor = if (isGlassEnabled) animatedSongAccent.copy(alpha = if (isLight) 0.12f else 0.20f) else Color.Black,
                            spotColor = if (isGlassEnabled) {
                                if (isLight) animatedSongAccent.copy(alpha = 0.20f) else animatedSongAccent.copy(alpha = 0.35f)
                            } else {
                                Color.Black.copy(alpha = if (isLight) 0.10f else 0.45f)
                            }
                        )
                    }
                )
                .clip(currentCornerShape)
                .then(
                    when {
                        isBerryPop -> Modifier.border(
                            width = BerryPopTokens.StrokeWidth,
                            color = BerryPopTokens.Ink,
                            shape = currentCornerShape
                        )
                        morphEnabled && t > 0.02f -> Modifier
                        else -> Modifier.nowPlayingSheetBorder(isGlassEnabled, isLight)
                    }
                )
        ) {
            NowPlayingBackground(
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                fullCoverArtEnabled = isFullBleed,
                coverBitmap = coverBitmap,
                animatedSongAccent = animatedSongAccent,
                baseScrim = baseScrim,
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                fullBleedPalette = animatedFullBleedPalette,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = nowPlayingHazeState)
            )
        }

        // --- 2. Stationary Foreground Content + Vertical Drag Gesture ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, upwardPullPx.roundToInt()) }
                .pointerInput(onOpenLyrics, morphDistancePx) {
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = {
                            totalUpwardDrag = 0f
                            isLyricsSwipeTriggered = false
                            velocityTracker.resetTracking()
                        },
                        onDragEnd = {
                            val velocityY = velocityTracker.calculateVelocity().y
                            if (!isLyricsSwipeTriggered && totalUpwardDrag < -swipeUpThresholdPx) {
                                isLyricsSwipeTriggered = true
                                upwardPullPx = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenLyrics()
                            } else {
                                upwardPullPx = 0f
                                val currentPx = morphAnim.value * morphDistancePx
                                val shouldDismiss = currentPx > dismissThresholdPx || velocityY > 900f
                                if (shouldDismiss) {
                                    performDismiss()
                                } else {
                                    coroutineScope.launch {
                                        morphAnim.animateTo(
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
                            upwardPullPx = 0f
                            isLyricsSwipeTriggered = false
                            coroutineScope.launch {
                                morphAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            if (morphAnim.value > 0f || dragAmount > 0f) {
                                change.consume()
                                upwardPullPx = 0f
                                val nextT = (morphAnim.value + dragAmount / morphDistancePx).coerceIn(0f, 1f)
                                coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    morphAnim.snapTo(nextT)
                                }
                            } else if (dragAmount < 0f) {
                                change.consume()
                                totalUpwardDrag += dragAmount
                                upwardPullPx = (totalUpwardDrag * 0.25f).coerceIn(-48f, 0f)
                                if (!isLyricsSwipeTriggered && totalUpwardDrag <= -swipeUpThresholdPx) {
                                    isLyricsSwipeTriggered = true
                                    upwardPullPx = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenLyrics()
                                }
                            }
                        }
                    )
                }
        ) {
        // --- 2A. Full Cover Art Header Mode (if enabled) ---
        if (isFullBleed) {
            NowPlayingFullBleedCover(
                currentSong = currentSong,
                prevSong = prevSong,
                nextSong = nextSong,
                currentBitmap = currentBitmap,
                prevBitmap = prevBitmap,
                nextBitmap = nextBitmap,
                outgoingBitmap = effectiveOutgoingBitmap,
                isAutoTransitioning = effectiveAutoTransitioning,
                autoSlideFraction = autoSlideFraction,
                autoSlideFractionProvider = effectiveAutoSlideFractionProvider,
                autoSlideDirection = effectiveAutoDirection,
                dragOffsetX = dragOffsetX,
                coverScale = coverScale,
                isUserDragging = isUserDragging,
                onUserDraggingChange = { isUserDragging = it },
                onManualSwipeTransitionChange = { isManualSwipeTransition = it },
                onManualSwipeCommitted = { uri -> manualSwipeCommittedUri = uri },
                externalSettledUri = fullBleedSettledUri,
                externalSettledBitmap = fullBleedSettledBitmap,
                coroutineScope = coroutineScope,
                isGlassEnabled = isGlassEnabled,
                isLight = isLight,
                animatedSongAccent = animatedSongAccent,
                isTopBright = animatedFullBleedPalette.isTopBright,
                onCoverClick = handleCoverClick,
                onNext = onNext,
                onPrevious = onPrevious,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .morphFullAnchor(morphAnchors, MorphPart.Cover)
                    .graphicsLayer { alpha = if (hideRestingMorphTargets) 0f else 1f }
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
                fullCoverArtEnabled = isFullBleed,
                animatedSongAccent = animatedSongAccent,
                onDismiss = performDismiss,
                modifier = Modifier.graphicsLayer { alpha = controlsAlpha }
            )

            if (!isFullBleed) {
                val isBerryVinyl = isBerryPop && coverStyle == NowPlayingCoverStyle.VINYL
                val coverSizeModifier = if (isBerryVinyl) {
                    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                    Modifier
                        .width((screenWidth * 0.75f) + BerryPopTokens.ShadowOffset)
                        .aspectRatio(1f)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                }
                // Standard Card Mode: Swipeable Cover Carousel
                NowPlayingCoverCarousel(
                    currentSong = currentSong,
                    prevSong = prevSong,
                    nextSong = nextSong,
                    currentBitmap = currentBitmap,
                    prevBitmap = prevBitmap,
                    nextBitmap = nextBitmap,
                    outgoingBitmap = effectiveOutgoingBitmap,
                    isAutoTransitioning = effectiveAutoTransitioning,
                    autoSlideFraction = autoSlideFraction,
                    autoSlideFractionProvider = effectiveAutoSlideFractionProvider,
                    autoSlideDirection = effectiveAutoDirection,
                    dragOffsetX = dragOffsetX,
                    coverScale = restingCoverScale,
                    isUserDragging = isUserDragging,
                    onUserDraggingChange = { isUserDragging = it },
                    onManualSwipeTransitionChange = { isManualSwipeTransition = it },
                    onManualSwipeCommitted = { uri -> manualSwipeCommittedUri = uri },
                    coroutineScope = coroutineScope,
                    isFullBleed = false,
                    isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                    isPlaying = playerUiState.isPlaying,
                    rotationDegreesProvider = vinylRotationProvider,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    animatedSongAccent = animatedSongAccent,
                    onCoverClick = handleCoverClick,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    modifier = coverSizeModifier
                        .morphFullAnchor(morphAnchors, MorphPart.Cover)
                        .graphicsLayer { alpha = if (hideRestingMorphTargets) 0f else 1f }
                )
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                // Full Cover Mode: Gesture-enabled area matching cover height precisely
                val screenWidth = LocalConfiguration.current.screenWidthDp.dp
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val headerOffset = if (activePlaylistName != null) 25.dp else 0.dp
                val coverSpacerHeight = (screenWidth * 1.03f - statusBarTop - 18.dp - headerOffset).coerceAtLeast(100.dp)
                val density = LocalDensity.current
                val slideDist = with(density) { screenWidth.toPx() + 24.dp.toPx() }
                val latestCurrentSong by rememberUpdatedState(currentSong)
                val latestPrevSong by rememberUpdatedState(prevSong)
                val latestNextSong by rememberUpdatedState(nextSong)
                val latestNextBitmap by rememberUpdatedState(nextBitmap)
                val latestPrevBitmap by rememberUpdatedState(prevBitmap)
                val latestOnNext by rememberUpdatedState(onNext)
                val latestOnPrevious by rememberUpdatedState(onPrevious)
                var fullBleedSwipeJob by remember { mutableStateOf<Job?>(null) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(coverSpacerHeight)
                        .pointerInput(slideDist) {
                            val velocityTracker = VelocityTracker()
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    fullBleedSwipeJob?.cancel()
                                    fullBleedSettledUri = null
                                    fullBleedSettledBitmap = null
                                    isManualSwipeTransition = false
                                    isUserDragging = true
                                },
                                onDragEnd = {
                                    val threshold = slideDist * 0.18f
                                    val currentVal = dragOffsetX.value
                                    val vx = velocityTracker.calculateVelocity().x
                                    val targetNext = latestNextSong
                                    val targetPrev = latestPrevSong
                                    fullBleedSwipeJob?.cancel()
                                    fullBleedSwipeJob = coroutineScope.launch {
                                        if (targetNext != null && (currentVal < -threshold || (vx < -480f && currentVal < -12f))) {
                                            isManualSwipeTransition = true
                                            val remaining = ((slideDist + currentVal) / slideDist).coerceIn(0.15f, 1f)
                                            val dur = (remaining * 210f).toInt().coerceIn(85, 210)
                                            dragOffsetX.animateTo(
                                                targetValue = -slideDist,
                                                animationSpec = tween(
                                                    durationMillis = dur,
                                                    easing = CubicBezierEasing(0.16f, 0.88f, 0.30f, 1.0f)
                                                )
                                            )
                                            val targetUri = targetNext.mediaUri
                                            fullBleedSettledUri = targetUri
                                            fullBleedSettledBitmap = latestNextBitmap
                                            dragOffsetX.snapTo(0f)
                                            manualSwipeCommittedUri = targetUri
                                            latestOnNext()
                                            var waited = 0
                                            while (latestCurrentSong?.mediaUri != targetUri && waited < 450) {
                                                delay(16.milliseconds)
                                                waited += 16
                                            }
                                            fullBleedSettledUri = null
                                            fullBleedSettledBitmap = null
                                            isManualSwipeTransition = false
                                        } else if (targetPrev != null && (currentVal > threshold || (vx > 480f && currentVal > 12f))) {
                                            isManualSwipeTransition = true
                                            val remaining = ((slideDist - currentVal) / slideDist).coerceIn(0.15f, 1f)
                                            val dur = (remaining * 210f).toInt().coerceIn(85, 210)
                                            dragOffsetX.animateTo(
                                                targetValue = slideDist,
                                                animationSpec = tween(
                                                    durationMillis = dur,
                                                    easing = CubicBezierEasing(0.16f, 0.88f, 0.30f, 1.0f)
                                                )
                                            )
                                            val targetUri = targetPrev.mediaUri
                                            fullBleedSettledUri = targetUri
                                            fullBleedSettledBitmap = latestPrevBitmap
                                            dragOffsetX.snapTo(0f)
                                            manualSwipeCommittedUri = targetUri
                                            latestOnPrevious(true)
                                            var waited = 0
                                            while (latestCurrentSong?.mediaUri != targetUri && waited < 450) {
                                                delay(16.milliseconds)
                                                waited += 16
                                            }
                                            fullBleedSettledUri = null
                                            fullBleedSettledBitmap = null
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
                                    fullBleedSwipeJob?.cancel()
                                    fullBleedSwipeJob = coroutineScope.launch {
                                        dragOffsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                        isUserDragging = false
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    change.consume()
                                    val currentVal = dragOffsetX.value
                                    val newVal = currentVal + dragAmount
                                    val boundedVal = when {
                                        newVal < 0f && latestNextSong == null -> currentVal + dragAmount * 0.25f
                                        newVal > 0f && latestPrevSong == null -> currentVal + dragAmount * 0.25f
                                        else -> newVal
                                    }
                                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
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
                modifier = Modifier.fillMaxWidth(),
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
                    titleModifier = Modifier.morphFullAnchor(morphAnchors, MorphPart.Title),
                    artistModifier = Modifier.morphFullAnchor(morphAnchors, MorphPart.Artist),
                    isTextVisible = !hideRestingMorphTargets,
                    enableMarquee = if (isBerryPop) isRestingAtFull && playerUiState.isPlaying else isRestingAtFull,
                    actionsAlpha = controlsAlpha
                )

                // Seek Bar / Scrubber (dengan Audio Visualizer sejajar di baris waktu)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = controlsAlpha
                            translationY = controlsShiftPx
                        }
                ) {
                    NowPlayingScrubber(
                        currentPositionMs = playerUiState.currentPositionMs,
                        durationMs = playerUiState.durationMs,
                        abLoopPointA = playerUiState.abLoopPointA,
                        abLoopPointB = playerUiState.abLoopPointB,
                        audioVisualizerEnabled = audioVisualizerEnabled,
                        isPlaying = playerUiState.isPlaying,
                        spectrumBins = spectrumBins,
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
                        .graphicsLayer {
                            alpha = controlsAlpha
                            translationY = controlsShiftPx
                        }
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
                    .graphicsLayer {
                        alpha = controlsAlpha
                        translationY = controlsShiftPx
                    }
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
                    .graphicsLayer {
                        alpha = controlsAlpha
                        translationY = controlsShiftPx
                    }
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
                modifier = Modifier.graphicsLayer {
                    alpha = controlsAlpha
                    translationY = controlsShiftPx
                }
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
                modifier = Modifier.graphicsLayer {
                    alpha = controlsAlpha
                    translationY = controlsShiftPx
                }
            )
        }
        }

        // --- 4. Seamless Morph Overlay (Alpha = 1f penuh: Cover/Banner & Teks menyatu ke Mini Player) ---
        if (showMorphOverlay && morphAnchors != null) {
            val fullCoverLocal = morphAnchors.fullCover?.translate(-rootOrigin.x, -rootOrigin.y)
            val miniCoverLocal = morphAnchors.miniCover?.translate(-rootOrigin.x, -rootOrigin.y)
            val fullTitleLocal = morphAnchors.fullTitle?.translate(-rootOrigin.x, -rootOrigin.y)
            val miniTitleLocal = morphAnchors.miniTitle?.translate(-rootOrigin.x, -rootOrigin.y)
            val fullArtistLocal = morphAnchors.fullArtist?.translate(-rootOrigin.x, -rootOrigin.y)
            val miniArtistLocal = morphAnchors.miniArtist?.translate(-rootOrigin.x, -rootOrigin.y)

            val isKawaii = KanaTheme.isKawaiiPop
            val scrimBaseColor = remember(isKawaii, appearanceMode, isLight) {
                when {
                    isKawaii -> BerryPopTokens.Paper
                    appearanceMode == AppearanceMode.WARM_SEPIA -> Color(0xFFFBF7F0)
                    isLight -> Color.White
                    appearanceMode == AppearanceMode.MIDNIGHT_NAVY -> Color(0xFF0E1320)
                    appearanceMode == AppearanceMode.CYBERPUNK -> Color(0xFF100A22)
                    appearanceMode == AppearanceMode.AMOLED -> Color.Black
                    else -> Color(0xFF0A0B0F)
                }
            }

            // A. Morph Cover / Banner
            if (fullCoverLocal != null && miniCoverLocal != null) {
                val startCoverLocal = if (isFullBleed) {
                    fullCoverLocal
                } else {
                    fullCoverLocal.scaledAroundCenter(restingCoverScale)
                }
                val linearCoverRect = lerpRect(startCoverLocal, miniCoverLocal, t)
                val coverRect = if (miniPlayerStyle == MiniPlayerStyle.BANNER &&
                    (coverStyle != NowPlayingCoverStyle.VINYL || isFullBleed)
                ) {
                    val bottomT = lerp(t, 1f - (1f - t) * (1f - t), 0.42f)
                    linearCoverRect.copy(
                        bottom = lerp(startCoverLocal.bottom, miniCoverLocal.bottom, bottomT)
                    )
                } else {
                    linearCoverRect
                }

                if (coverStyle == NowPlayingCoverStyle.VINYL && !isFullBleed) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(coverRect.left.roundToInt(), coverRect.top.roundToInt()) }
                            .size(
                                width = with(density) { coverRect.width.toDp() },
                                height = with(density) { coverRect.height.toDp() }
                            )
                            .then(
                                if (isKawaii) {
                                    Modifier.padding(
                                        end = lerp(BerryPopTokens.ShadowOffset.value, 2f, t).dp,
                                        bottom = lerp(BerryPopTokens.ShadowOffset.value, 2f, t).dp
                                    )
                                } else {
                                    Modifier.shadow(
                                        elevation = lerp(20f, 6f, t).dp,
                                        shape = CircleShape,
                                        spotColor = Color.Black.copy(alpha = 0.45f)
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isKawaii) {
                            CartoonVinyl(
                                isPlaying = playerUiState.isPlaying,
                                rotationDegreesProvider = vinylRotationProvider,
                                strokeWidth = lerp(BerryPopTokens.StrokeWidth.value, 1.5f, t).dp,
                                shadowOffset = lerp(BerryPopTokens.ShadowOffset.value, 2f, t).dp,
                                modifier = Modifier.fillMaxSize(),
                                cover = {
                                    if (currentBitmap != null) {
                                        Image(
                                            bitmap = currentBitmap!!.asImageBitmap(),
                                            contentDescription = "Cover Art",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            )
                        } else {
                            VinylCover(
                                bitmap = currentBitmap,
                                rotationDegreesProvider = vinylRotationProvider,
                                isMini = false,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    val startTopDp = if (isFullBleed) 28f else if (isKawaii) BerryPopTokens.RadiusCover.value else 20f
                    val startBottomDp = if (isFullBleed) 0f else if (isKawaii) BerryPopTokens.RadiusCover.value else 20f
                    val targetTopDp = if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                        cornerStyle.cornerRadiusDp.toFloat()
                    } else {
                        (cornerStyle.cornerRadiusDp / 2).coerceAtLeast(8).toFloat()
                    }
                    val targetBottomDp = if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                        0f
                    } else {
                        (cornerStyle.cornerRadiusDp / 2).coerceAtLeast(8).toFloat()
                    }
                    val morphCoverShape = RoundedCornerShape(
                        topStart = lerp(startTopDp, targetTopDp, t).dp,
                        topEnd = lerp(startTopDp, targetTopDp, t).dp,
                        bottomStart = lerp(startBottomDp, targetBottomDp, t).dp,
                        bottomEnd = lerp(startBottomDp, targetBottomDp, t).dp
                    )

                    val fullBleedFadeProgress = if (isFullBleed) (1f - t * 2.5f).coerceIn(0f, 1f) else 0f
                    val useTransparentFullBleedBase = isFullBleed && currentBitmap != null && fullBleedFadeProgress > 0.01f
                    val kawaiiShadowDp = if (isKawaii && !isFullBleed) {
                        if (miniPlayerStyle == MiniPlayerStyle.BANNER) lerp(BerryPopTokens.ShadowOffset.value, 0f, t)
                        else lerp(BerryPopTokens.ShadowOffset.value, 2f, t)
                    } else 0f
                    val kawaiiStrokeDp = if (isKawaii && !isFullBleed) {
                        if (miniPlayerStyle == MiniPlayerStyle.BANNER) lerp(BerryPopTokens.StrokeWidth.value, 0f, t)
                        else lerp(BerryPopTokens.StrokeWidth.value, 1.5f, t)
                    } else 0f

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(coverRect.left.roundToInt(), coverRect.top.roundToInt()) }
                            .size(
                                width = with(density) { coverRect.width.toDp() },
                                height = with(density) { coverRect.height.toDp() }
                            )
                            .then(
                                if (isKawaii) {
                                    Modifier
                                        .padding(end = kawaiiShadowDp.dp, bottom = kawaiiShadowDp.dp)
                                        .drawBehind {
                                            if (kawaiiShadowDp > 0.1f) {
                                                val outline = morphCoverShape.createOutline(size, layoutDirection, this)
                                                val o = kawaiiShadowDp.dp.toPx()
                                                translate(o, o) {
                                                    drawCartoonOutline(outline, BerryPopTokens.Ink)
                                                }
                                            }
                                        }
                                } else {
                                    Modifier.shadow(
                                        elevation = when {
                                            isFullBleed && fullBleedFadeProgress > 0.01f -> 0.dp
                                            miniPlayerStyle == MiniPlayerStyle.BANNER -> lerp(20f, 0f, t).dp
                                            else -> lerp(20f, 4f, t).dp
                                        },
                                        shape = morphCoverShape,
                                        spotColor = if (isGlassEnabled) animatedSongAccent.copy(alpha = 0.35f) else Color.Black
                                    )
                                }
                            )
                            .clip(morphCoverShape)
                            .background(if (useTransparentFullBleedBase) Color.Transparent else KanaTheme.colors.surfaceElevated)
                            .then(
                                if (kawaiiStrokeDp > 0.1f) {
                                    Modifier.border(kawaiiStrokeDp.dp, BerryPopTokens.Ink, morphCoverShape)
                                } else Modifier
                            )
                    ) {
                        if (currentBitmap != null) {
                            Image(
                                bitmap = currentBitmap!!.asImageBitmap(),
                                contentDescription = "Morphing Cover Art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (isFullBleed && fullBleedFadeProgress > 0.01f) {
                                            Modifier
                                                .graphicsLayer {
                                                    compositingStrategy = CompositingStrategy.Offscreen
                                                }
                                                .drawWithContent {
                                                    drawContent()
                                                    if (isKawaii) {
                                                        drawRect(
                                                            brush = Brush.verticalGradient(
                                                                colorStops = arrayOf(
                                                                    0.00f to Color.Transparent,
                                                                    0.48f to Color.Transparent,
                                                                    0.68f to BerryPopTokens.Paper.copy(alpha = 0.42f * fullBleedFadeProgress),
                                                                    0.85f to BerryPopTokens.Paper.copy(alpha = 0.88f * fullBleedFadeProgress),
                                                                    1.00f to BerryPopTokens.Paper.copy(alpha = fullBleedFadeProgress)
                                                                )
                                                            )
                                                        )
                                                    }
                                                    drawRect(
                                                        brush = Brush.verticalGradient(
                                                            colorStops = arrayOf(
                                                                0.00f to Color.Black,
                                                                0.44f to Color.Black,
                                                                0.64f to Color.Black.copy(alpha = lerp(1f, 0.78f, fullBleedFadeProgress)),
                                                                0.80f to Color.Black.copy(alpha = lerp(1f, 0.36f, fullBleedFadeProgress)),
                                                                0.92f to Color.Black.copy(alpha = lerp(1f, 0.08f, fullBleedFadeProgress)),
                                                                1.00f to Color.Black.copy(alpha = 1f - fullBleedFadeProgress)
                                                            )
                                                        ),
                                                        blendMode = BlendMode.DstIn
                                                    )
                                                }
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        } else if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(miniBannerPlaceholderBrush(animatedSongAccent, isLight, isKawaii, scrimBaseColor))
                            )
                        }

                        if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                            val scrimAlpha = ((t - 0.12f) / 0.72f).coerceIn(0f, 1f)
                            if (scrimAlpha > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = scrimAlpha }
                                        .background(miniBannerScrimBrush(isLight, isGlassEnabled, isKawaii, scrimBaseColor))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = scrimAlpha }
                                        .background(miniBannerVignetteBrush(isLight, isGlassEnabled, isKawaii, scrimBaseColor))
                                )
                            }

                            val playAlpha = ((t - 0.52f) / 0.40f).coerceIn(0f, 1f)
                            if (playAlpha > 0f) {
                                val playScale = lerp(0.76f, 1f, playAlpha)
                                val buttonSizePx = with(density) { 40.dp.toPx() }
                                val targetPlayCenterY = if (fullTitleLocal != null && fullArtistLocal != null) {
                                    val startCenterY = (fullTitleLocal.top + fullArtistLocal.bottom) * 0.5f
                                    val endCenterY = miniCoverLocal.center.y
                                    lerp(startCenterY, endCenterY, t)
                                } else {
                                    coverRect.center.y
                                }
                                val localPlayTopPx = (targetPlayCenterY - coverRect.top - buttonSizePx * 0.5f)
                                    .coerceIn(0f, (coverRect.height - buttonSizePx).coerceAtLeast(0f))
                                val playShiftX = with(density) { lerp(-10.dp.toPx(), 0f, playAlpha) }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset { IntOffset(0, localPlayTopPx.roundToInt()) }
                                        .padding(start = 14.dp)
                                        .graphicsLayer {
                                            alpha = playAlpha
                                            translationX = playShiftX
                                            scaleX = playScale
                                            scaleY = playScale
                                        }
                                ) {
                                    BannerMiniPlayButton(
                                        isPlaying = playerUiState.isPlaying,
                                        isKawaii = isKawaii,
                                        isLight = isLight,
                                        isGlassEnabled = isGlassEnabled,
                                        songAccent = animatedSongAccent,
                                        onPlayPause = null
                                    )
                                }
                            }
                        } else if (isGlassEnabled && !isKawaii) {
                            val cardBorderAlpha = (1f - t).coerceIn(0f, 1f)
                            if (cardBorderAlpha > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = cardBorderAlpha }
                                        .border(
                                            width = 1.2.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = if (isLight) 0.85f else 0.40f),
                                                    Color.White.copy(alpha = if (isLight) 0.25f else 0.08f)
                                                )
                                            ),
                                            shape = morphCoverShape
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // B. Morph Title Text (100% Opaque, tanpa fade)
            if (fullTitleLocal != null && miniTitleLocal != null) {
                val baseTitleStyle = KanaTheme.typography.titleNowPlaying
                val fullTitleSp = baseTitleStyle.fontSize.value
                val miniTitleSp = if (miniPlayerStyle == MiniPlayerStyle.BANNER) 14.5f else 14f
                val targetScale = (miniTitleSp / fullTitleSp).coerceIn(0.4f, 1f)
                val currentTextScale = lerp(1f, targetScale, t)

                val textXT = if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                    1f - (1f - t) * (1f - t)
                } else t
                val posX = lerp(fullTitleLocal.left, miniTitleLocal.left, textXT)
                val posY = lerp(fullTitleLocal.top, miniTitleLocal.top, t)
                val visualRight = lerp(fullTitleLocal.right, miniTitleLocal.right, textXT)
                val layoutWidthPx = ((visualRight - posX).coerceAtLeast(1f) / currentTextScale)

                val fullTitleColor = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onBackground
                val miniTitleColor = when {
                    isKawaii -> BerryPopTokens.Ink
                    miniPlayerStyle == MiniPlayerStyle.BANNER && isLight -> KanaTheme.colors.onBackground
                    miniPlayerStyle == MiniPlayerStyle.BANNER -> Color.White
                    else -> KanaTheme.colors.onBackground
                }
                val startWeight = baseTitleStyle.fontWeight?.weight ?: 600
                val endWeight = if (isKawaii) 600f else 700f
                val startSpacing = if (baseTitleStyle.letterSpacing.isSpecified) baseTitleStyle.letterSpacing.value else 0f
                val endSpacing = if (miniPlayerStyle == MiniPlayerStyle.BANNER) 0.15f else 0f

                Text(
                    text = playerUiState.currentItemTitle ?: "Tidak Ada Lagu",
                    style = baseTitleStyle.copy(
                        fontWeight = FontWeight(lerp(startWeight.toFloat(), endWeight, t).roundToInt()),
                        letterSpacing = lerp(startSpacing, endSpacing, t).sp
                    ),
                    color = lerp(fullTitleColor, miniTitleColor, t),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                        .width(with(density) { layoutWidthPx.toDp() })
                        .graphicsLayer {
                            scaleX = currentTextScale
                            scaleY = currentTextScale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                )
            }

            // C. Morph Artist Text (100% Opaque, tanpa fade)
            if (fullArtistLocal != null && miniArtistLocal != null) {
                val baseArtistStyle = KanaTheme.typography.artistNowPlaying
                val fullArtistSp = baseArtistStyle.fontSize.value
                val miniArtistSp = 12f
                val targetScale = (miniArtistSp / fullArtistSp).coerceIn(0.4f, 1f)
                val currentTextScale = lerp(1f, targetScale, t)

                val textXT = if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                    1f - (1f - t) * (1f - t)
                } else t
                val posX = lerp(fullArtistLocal.left, miniArtistLocal.left, textXT)
                val posY = lerp(fullArtistLocal.top, miniArtistLocal.top, t)
                val visualRight = lerp(fullArtistLocal.right, miniArtistLocal.right, textXT)
                val layoutWidthPx = ((visualRight - posX).coerceAtLeast(1f) / currentTextScale)

                val fullArtistColor = if (isKawaii) {
                    BerryPopTokens.InkSoft
                } else {
                    KanaTheme.colors.onSurfaceVariant
                }
                val miniArtistColor = when {
                    isKawaii -> BerryPopTokens.InkSoft
                    miniPlayerStyle == MiniPlayerStyle.BANNER && isLight -> KanaTheme.colors.onBackground.copy(alpha = 0.75f)
                    miniPlayerStyle == MiniPlayerStyle.BANNER -> Color.White.copy(alpha = 0.78f)
                    else -> KanaTheme.colors.onSurfaceVariant
                }
                val startWeight = baseArtistStyle.fontWeight?.weight ?: 400
                val endWeight = if (isKawaii) 500f else 400f

                Text(
                    text = playerUiState.currentItemArtist ?: "Pilih lagu untuk diputar",
                    style = baseArtistStyle.copy(
                        fontWeight = FontWeight(lerp(startWeight.toFloat(), endWeight, t).roundToInt())
                    ),
                    color = lerp(fullArtistColor, miniArtistColor, t),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                        .width(with(density) { layoutWidthPx.toDp() })
                        .graphicsLayer {
                            scaleX = currentTextScale
                            scaleY = currentTextScale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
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
