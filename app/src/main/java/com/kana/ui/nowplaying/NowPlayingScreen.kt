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
                                        durationMillis = 200,
                                        easing = FastOutLinearInEasing
                                    )
                                )
                                onClose()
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
                                alpha = 0.98f
                            }
                            .blur(ADAPTIVE_BLUR_DP)
                    )
                }
            }

            // Scrim overlay
            val scrimColors = if (isLight) {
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
                        .background(KanaTheme.colors.onBackground.copy(alpha = 0.28f))
                )
            }

            if (activePlaylistName != null) {
                Row(
                    modifier = Modifier.padding(top = 1.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_playlist),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = activePlaylistName,
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = KanaTheme.colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Cover Art Carousel (Hugs album art card snugly without bottom gap)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center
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
                                            // Swipe Left -> Glide to Next Track smoothly
                                            isManualSwipeTransition = true
                                            dragOffsetX.animateTo(
                                                targetValue = -slideDist,
                                                animationSpec = tween(
                                                    durationMillis = 200,
                                                    easing = CubicBezierEasing(0.15f, 0.85f, 0.35f, 1.0f)
                                                )
                                            )
                                            onNext()
                                            delay(350)
                                            if (isManualSwipeTransition) {
                                                dragOffsetX.snapTo(0f)
                                                isManualSwipeTransition = false
                                            }
                                        } else if (currentVal > threshold && prevSong != null) {
                                            // Swipe Right -> Glide to Previous Track smoothly (bypassing 3s rewind rule)
                                            isManualSwipeTransition = true
                                            dragOffsetX.animateTo(
                                                targetValue = slideDist,
                                                animationSpec = tween(
                                                    durationMillis = 200,
                                                    easing = CubicBezierEasing(0.15f, 0.85f, 0.35f, 1.0f)
                                                )
                                            )
                                            onPrevious(true)
                                            delay(350)
                                            if (isManualSwipeTransition) {
                                                dragOffsetX.snapTo(0f)
                                                isManualSwipeTransition = false
                                            }
                                        } else {
                                            // Cancel drag and snap back to center without bounce
                                            dragOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.9f,
                                                    stiffness = Spring.StiffnessMediumLow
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
                        // Applied when song finishes: outgoing slides out, incoming slides in
                        NowPlayingCoverCard(
                            bitmap = currentBitmap,
                            translationX = autoSlideOffset.value,
                            scale = coverScale
                        )
                        val outgoingOffset = if (autoSlideDirection == 1) {
                            autoSlideOffset.value - slideDist
                        } else {
                            autoSlideOffset.value + slideDist
                        }
                        NowPlayingCoverCard(
                            bitmap = outgoingBitmap,
                            translationX = outgoingOffset,
                            scale = coverScale
                        )
                    } else {
                        val activeOffset = dragOffsetX.value

                        // Next song cover (visible on right when swiping left)
                        if (nextSong != null || activeOffset < 0f) {
                            NowPlayingCoverCard(
                                bitmap = nextBitmap,
                                translationX = activeOffset + slideDist,
                                scale = coverScale
                            )
                        }

                        // Previous song cover (visible on left when swiping right)
                        if (prevSong != null || activeOffset > 0f) {
                            NowPlayingCoverCard(
                                bitmap = prevBitmap,
                                translationX = activeOffset - slideDist,
                                scale = coverScale
                            )
                        }

                        // Current song cover
                        NowPlayingCoverCard(
                            bitmap = currentBitmap,
                            translationX = activeOffset,
                            scale = coverScale
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(2f))

            // 3. Middle Controls Group (Centered with balanced breathing room towards the red line)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                KanaTheme.colors.accent.copy(alpha = 0.55f)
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
                                KanaTheme.colors.accent.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 3d. Volume Slider (Seamless sync with physical phone volume keys)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_volume_down),
                        contentDescription = "Volume Down",
                        tint = KanaTheme.colors.accent,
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
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 4. Bottom Action Bar (Lyrics, Dedicated Output Device Route, Queue)
            // DPI & sizing matched with Poweramp's bottom dock (Height 54dp, Corner 26dp, Icon 24dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        if (isLight) KanaTheme.colors.surface.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.40f)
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
                            tint = if (isLyricsSynced) KanaTheme.colors.accent else KanaTheme.colors.accent.copy(alpha = 0.70f),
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
                                KanaTheme.colors.accent
                            } else {
                                KanaTheme.colors.accent.copy(alpha = 0.70f)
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
                            tint = KanaTheme.colors.accent,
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
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.translationX = translationX
                this.scaleX = scale
                this.scaleY = scale
            }
            .shadow(18.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(KanaTheme.colors.surfaceElevated),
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

