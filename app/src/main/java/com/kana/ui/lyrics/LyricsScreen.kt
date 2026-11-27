package com.kana.ui.lyrics

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.lyrics.RomajiConverter
import com.kana.lyrics.LyricLine
import com.kana.lyrics.LyricsRepository
import com.kana.lyrics.LyricsSearchResult
import com.kana.lyrics.LyricsSource
import com.kana.lyrics.LyricsUiState
import com.kana.playback.PlayerUiState
import com.kana.ui.components.KanaSlider
import com.kana.ui.theme.ADAPTIVE_BLUR_DP
import com.kana.ui.theme.KanaTheme
import com.kana.util.ColorUtils
import com.kana.util.TimeFormat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kana.ui.theme.Glassmorphism
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LyricsScreen(
    song: Song?,
    playerUiState: PlayerUiState,
    lyricsRepository: LyricsRepository,
    thumbnailLoader: ThumbnailLoader?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onClose: () -> Unit,
    isGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
    val dismissThresholdPx = with(density) { 70.dp.toPx() }
    val offsetY = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    val performDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            scope.launch {
                offsetY.animateTo(
                    targetValue = screenHeightPx,
                    animationSpec = tween(
                        durationMillis = 280,
                        easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
                    )
                )
                onClose()
            }
        }
    }

    BackHandler(enabled = !isDismissing, onBack = performDismiss)

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < 0 && offsetY.value > 0f) {
                    val newOffset = (offsetY.value + delta).coerceAtLeast(0f)
                    val consumed = offsetY.value - newOffset
                    scope.launch { offsetY.snapTo(newOffset) }
                    return Offset(0f, -consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0) {
                    val newOffset = (offsetY.value + available.y).coerceAtLeast(0f)
                    scope.launch { offsetY.snapTo(newOffset) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offsetY.value > dismissThresholdPx) {
                    performDismiss()
                    return available
                } else if (offsetY.value > 0f) {
                    offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (offsetY.value > dismissThresholdPx) {
                    performDismiss()
                } else if (offsetY.value > 0f) {
                    offsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                }
                return Velocity.Zero
            }
        }
    }

    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showShareCardSheet by remember { mutableStateOf(false) }
    var showOffsetControls by remember { mutableStateOf(false) }
    var showRomaji by rememberSaveable { mutableStateOf(false) }
    var showTranslation by rememberSaveable { mutableStateOf(false) }
    var isTranslating by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val lrcPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = lyricsRepository.importExternalLrcFromUri(uri, song)
                if (ok) {
                    Toast.makeText(context, "Lirik eksternal (.lrc) berhasil dimuat!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Gagal membaca file .lrc", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(playerUiState.mediaUri) {
        val uri = playerUiState.mediaUri
        coverBitmap = if (uri != null && thumbnailLoader != null) {
            thumbnailLoader.loadThumbnail(uri, sizeDp = 240)
        } else null
    }

    // Automatically trigger lyrics loading when song changes
    LaunchedEffect(playerUiState.mediaUri, playerUiState.currentItemTitle) {
        lyricsRepository.loadLyricsForSong(
            song = song,
            title = playerUiState.currentItemTitle,
            artist = playerUiState.currentItemArtist,
            durationMs = playerUiState.durationMs
        )
    }

    val dynamicDominantColor = remember(coverBitmap) {
        ColorUtils.extractAccentColor(coverBitmap, defaultColor = Color(0xFF8AB4FF))
    }

    // Gradient background: dynamic tint into deep dark tone
    val backgroundBrush = remember(dynamicDominantColor) {
        Brush.verticalGradient(
            colors = listOf(
                dynamicDominantColor.copy(alpha = 0.70f),
                dynamicDominantColor.copy(alpha = 0.40f),
                Color(0xFF121212),
                Color(0xFF0A0A0A)
            )
        )
    }

    val lyricsState by lyricsRepository.lyricsState.collectAsStateWithLifecycle()
    val lyricsHazeState = rememberHazeState()

    // Deteksi cerdas aksara non-Latin (Jepang / CJK) seperti di NetEase Cloud Music
    val hasNonLatinLyrics = remember(lyricsState) {
        when (val state = lyricsState) {
            is LyricsUiState.Success -> {
                val lines = state.lyrics.lines
                if (lines.isNotEmpty()) {
                    lines.any { containsCjkOrJapanese(it.text) }
                } else {
                    containsCjkOrJapanese(state.lyrics.plainLyrics ?: "")
                }
            }
            else -> false
        }
    }



    val dragFraction = (offsetY.value / screenHeightPx).coerceIn(0f, 1f)
    val currentScale = 1f - (0.04f * dragFraction)
    val bottomCornerRadius = (28 * dragFraction).dp
    val currentCornerShape = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomStart = bottomCornerRadius,
        bottomEnd = bottomCornerRadius
    )

    val isKawaii = KanaTheme.isKawaiiPop
    val isThemeLight = KanaTheme.colors.isLight
    val isLightGlass = isGlassEnabled && isThemeLight

    // Ensure system status bar icons stay legible against LyricsScreen canvas
    val view = LocalView.current
    DisposableEffect(view, isKawaii, isLightGlass, isThemeLight) {
        val window = (view.context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        if (insetsController != null && !view.isInEditMode) {
            insetsController.isAppearanceLightStatusBars = isKawaii || isLightGlass
        }
        onDispose {
            if (insetsController != null && !view.isInEditMode) {
                insetsController.isAppearanceLightStatusBars = isThemeLight
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        val backdropAlpha = (0.55f * (1f - dragFraction)).coerceAtLeast(0f)
        if (backdropAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = backdropAlpha))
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
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .clip(currentCornerShape)
                .background(
                    when {
                        isKawaii -> com.kana.ui.theme.KawaiiColors.Cream
                        isLightGlass -> Color(0xFFF6F8FC)
                        else -> Color(0xFF0F0F0F)
                    }
                )
                .nestedScroll(nestedScrollConnection)
        ) {
            if (isKawaii) {
                com.kana.ui.theme.KawaiiBackground(modifier = Modifier.fillMaxSize()) {}
            } else if (isLightGlass) {
                // Authentic iPhone Light Frosted Glass canvas
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFAFBFD), Color(0xFFEFF2F8))
                            )
                        )
                )
                val bmp = coverBitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.35f
                                scaleY = 1.35f
                                alpha = 0.65f
                            }
                            .then(
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    Modifier.blur(56.dp)
                                } else Modifier
                            )
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    dynamicDominantColor.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFF8FAFE).copy(alpha = 0.64f),
                                    Color(0xFFF1F4FA).copy(alpha = 0.82f)
                                )
                            )
                        )
                )
            } else {
                // Background blurred album art & gradient layer
                val bmp = coverBitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = if (isGlassEnabled) 0.42f else 0.28f }
                            .then(
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                    Modifier.blur(if (isGlassEnabled) 52.dp else ADAPTIVE_BLUR_DP)
                                } else Modifier
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(backgroundBrush)
                )
            }

            // Main Foreground content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // 1. Lyrics Header Bar (Clean & Minimalis)
                LyricsHeader(
                    title = playerUiState.currentItemTitle ?: "Lyrics",
                    artist = playerUiState.currentItemArtist ?: "",
                    lyricsSource = (lyricsState as? LyricsUiState.Success)?.lyrics?.source ?: LyricsSource.NONE,
                    onClose = performDismiss,
                    isGlassEnabled = isGlassEnabled,
                    isLightGlass = isLightGlass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    val shouldDismiss = offsetY.value > dismissThresholdPx
                                    if (shouldDismiss) {
                                        performDismiss()
                                    } else {
                                        scope.launch {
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
                                    scope.launch {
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
                                        change.consume()
                                        val nextOffset = (offsetY.value + dragAmount).coerceAtLeast(0f)
                                        scope.launch {
                                            offsetY.snapTo(nextOffset)
                                        }
                                    }
                                }
                            )
                        },
                    onOpenSearch = { showSearchDialog = true },
                    onToggleOffset = { showOffsetControls = !showOffsetControls },
                    onPickLrc = { lrcPickerLauncher.launch("*/*") },
                    onShareCard = { showShareCardSheet = true },
                    onToggleFloating = {
                        if (!android.provider.Settings.canDrawOverlays(context)) {
                            val intent = android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                            Toast.makeText(context, "Izinkan Kana Music tampil di atas aplikasi lain", Toast.LENGTH_LONG).show()
                        } else {
                            com.kana.lyrics.FloatingLyricsService.start(context)
                            Toast.makeText(context, "Lirik mengambang diaktifkan", Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                // Offset Calibration Bar (if toggled)
                AnimatedVisibility(visible = showOffsetControls) {
                    OffsetCalibrationBar(
                        currentOffsetMs = (lyricsState as? LyricsUiState.Success)?.lyrics?.timeOffsetMs ?: 0L,
                        onAdjustOffset = { delta -> lyricsRepository.adjustOffset(delta) },
                        onResetOffset = {
                            val currentOffset = (lyricsState as? LyricsUiState.Success)?.lyrics?.timeOffsetMs ?: 0L
                            lyricsRepository.adjustOffset(-currentOffset)
                        },
                        isLightGlass = isLightGlass
                    )
                }

                // Auto-translate newly loaded lyrics if user already turned on Arti ID
                LaunchedEffect(lyricsState, showTranslation) {
                    if (showTranslation) {
                        val success = (lyricsState as? LyricsUiState.Success)?.lyrics
                        if (success != null) {
                            val needsTranslation = if (success.isSynced && success.lines.isNotEmpty()) {
                                success.lines.none { !it.translation.isNullOrBlank() }
                            } else {
                                !success.plainLyrics.isNullOrBlank() && success.translatedPlainLyrics.isNullOrBlank()
                            }
                            if (needsTranslation && !isTranslating) {
                                isTranslating = true
                                try {
                                    lyricsRepository.translateCurrentLyrics("id")
                                } finally {
                                    isTranslating = false
                                }
                            }
                        }
                    }
                }

                // 2. Lyrics Content Area (Haze Source for backdrop blur)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .hazeSource(state = lyricsHazeState)
                ) {
                    when (val state = lyricsState) {
                        is LyricsUiState.Loading -> {
                            val loadingColor = when {
                                isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.85f)
                                isLightGlass -> Color(0xFF101320).copy(alpha = 0.80f)
                                else -> Color.White.copy(alpha = 0.8f)
                            }
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(
                                    color = when {
                                        isKawaii -> com.kana.ui.theme.KawaiiColors.Pink
                                        isLightGlass -> KanaTheme.colors.accent
                                        else -> Color.White
                                    },
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(42.dp)
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Mencari lirik...",
                                    style = KanaTheme.typography.body,
                                    color = loadingColor
                                )
                            }
                        }

                        is LyricsUiState.Success -> {
                            val data = state.lyrics
                            if (data.isSynced && data.lines.isNotEmpty()) {
                                SyncedLyricsList(
                                    lines = data.lines,
                                    currentPositionMs = playerUiState.currentPositionMs,
                                    timeOffsetMs = data.timeOffsetMs,
                                    showRomaji = showRomaji,
                                    showTranslation = showTranslation,
                                    isLightGlass = isLightGlass,
                                    onSeekTo = onSeekTo
                                )
                            } else {
                                PlainLyricsView(
                                    plainLyrics = data.plainLyrics ?: "Lirik tidak memiliki sinkronisasi waktu.",
                                    translatedPlain = if (showTranslation) data.translatedPlainLyrics else null,
                                    showRomaji = showRomaji,
                                    showTranslation = showTranslation,
                                    isLightGlass = isLightGlass,
                                    onSearchSynced = { showSearchDialog = true },
                                    onPickLrc = { lrcPickerLauncher.launch("*/*") }
                                )
                            }
                        }

                        is LyricsUiState.NoSong -> {
                            NoSongView(
                                isLightGlass = isLightGlass,
                                onClose = performDismiss
                            )
                        }

                        is LyricsUiState.Error, is LyricsUiState.Idle -> {
                            NoLyricsView(
                                errorMessage = (lyricsState as? LyricsUiState.Error)?.message,
                                isLightGlass = isLightGlass,
                                onSearchManually = { showSearchDialog = true },
                                onPickLrc = { lrcPickerLauncher.launch("*/*") },
                                onRetry = {
                                    scope.launch {
                                        lyricsRepository.loadLyricsForSong(
                                            song = song,
                                            title = playerUiState.currentItemTitle,
                                            artist = playerUiState.currentItemArtist,
                                            durationMs = playerUiState.durationMs,
                                            forceRefresh = true
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // 2.5 Floating Language Pills (NetEase adaptive style)
                if (lyricsState is LyricsUiState.Success) {
                    LyricsFloatingLanguagePills(
                        hasNonLatinLyrics = hasNonLatinLyrics,
                        showRomaji = showRomaji,
                        showTranslation = showTranslation,
                        isTranslating = isTranslating,
                        isGlassEnabled = isGlassEnabled,
                        isLightGlass = isLightGlass,
                        onToggleRomaji = {
                            val willShow = !showRomaji
                            showRomaji = willShow
                            if (willShow) {
                                val state = lyricsState
                                val linesNeedRomaji = (state as? LyricsUiState.Success)?.lyrics?.lines?.any { !it.romaji.isNullOrBlank() } != true
                                if (linesNeedRomaji) {
                                    isTranslating = true
                                    scope.launch {
                                        try {
                                            lyricsRepository.translateCurrentLyrics("id")
                                        } finally {
                                            isTranslating = false
                                        }
                                    }
                                }
                            }
                        },
                        onToggleTranslation = {
                            val willShow = !showTranslation
                            showTranslation = willShow
                            if (willShow) {
                                val state = lyricsState
                                val linesNeedTranslation = (state as? LyricsUiState.Success)?.lyrics?.lines?.any { !it.translation.isNullOrBlank() } != true
                                if (linesNeedTranslation) {
                                    isTranslating = true
                                    scope.launch {
                                        try {
                                            val ok = lyricsRepository.translateCurrentLyrics("id")
                                            if (!ok) {
                                                Toast.makeText(context, "Koneksi internet diperlukan untuk menerjemahkan lirik baru", Toast.LENGTH_SHORT).show()
                                            }
                                        } finally {
                                            isTranslating = false
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

            // 3. Mini Transport Controls at the bottom with Frosted Glass Backdrop Blur
            LyricsBottomTransport(
                playerUiState = playerUiState,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeekTo = onSeekTo,
                isLightGlass = isLightGlass,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .hazeBlur(
                        input = HazeInput.Sources(lyricsHazeState),
                        style = Glassmorphism.iosFrostedGlass(
                            isLight = isKawaii || isLightGlass,
                            accentColor = dynamicDominantColor,
                            blurRadius = if (isGlassEnabled) 40.dp else 36.dp,
                            noiseFactor = if (isGlassEnabled) 0.07f else 0.12f
                        )
                    )
                    .background(
                        when {
                            isKawaii -> Brush.verticalGradient(
                                listOf(
                                    com.kana.ui.theme.KawaiiColors.Cream.copy(alpha = 0.82f),
                                    com.kana.ui.theme.KawaiiColors.Cream.copy(alpha = 0.68f)
                                )
                            )
                            isLightGlass -> Glassmorphism.cardFillBrush(isLight = true, accentColor = dynamicDominantColor)
                            else -> Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        }
                    )
                    .border(
                        when {
                            isKawaii -> BorderStroke(
                                2.dp,
                                Brush.verticalGradient(
                                    listOf(
                                        com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.75f),
                                        com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.45f)
                                    )
                                )
                            )
                            isLightGlass -> Glassmorphism.specularBorder(isLight = true, accentColor = dynamicDominantColor)
                            else -> Glassmorphism.specularBorder(isLight = false)
                        },
                        RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }

        // Search Online Dialog
        if (showSearchDialog) {
            LyricsSearchDialog(
                initialQuery = "${playerUiState.currentItemArtist ?: ""} ${playerUiState.currentItemTitle ?: ""}".trim(),
                lyricsRepository = lyricsRepository,
                onSelectResult = { result ->
                    scope.launch {
                        lyricsRepository.applySearchResult(result)
                        showSearchDialog = false
                    }
                },
                onDismissRequest = { showSearchDialog = false }
            )
        }

        // Share Lyrics Card Modal Sheet
        if (showShareCardSheet) {
            val lyricsLines = when (val state = lyricsState) {
                is LyricsUiState.Success -> state.lyrics.lines
                else -> emptyList()
            }
            val currentPos = playerUiState.currentPositionMs
            val currentOffset = (lyricsState as? LyricsUiState.Success)?.lyrics?.timeOffsetMs ?: 0L
            val computedActiveIndex = lyricsLines.indexOfLast { (currentPos + currentOffset) >= it.timestampMs }

            ShareLyricsCardModalSheet(
                lines = lyricsLines,
                activeLineIndex = computedActiveIndex,
                songTitle = playerUiState.currentItemTitle,
                songArtist = playerUiState.currentItemArtist,
                coverBitmap = coverBitmap,
                accentColor = dynamicDominantColor,
                onDismissRequest = { showShareCardSheet = false }
            )
        }
    }
}

@Composable
private fun LyricsHeader(
    title: String,
    artist: String,
    lyricsSource: LyricsSource,
    onClose: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleOffset: () -> Unit,
    onPickLrc: () -> Unit,
    onShareCard: () -> Unit = {},
    onToggleFloating: () -> Unit = {},
    isGlassEnabled: Boolean = false,
    isLightGlass: Boolean = false,
    modifier: Modifier = Modifier
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    val isKawaii = KanaTheme.isKawaiiPop
    val headerContentColor = when {
        isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
        isLightGlass -> Color(0xFF101320)
        else -> Color.White
    }
    val headerButtonBg = when {
        isKawaii -> Color.White.copy(alpha = 0.72f)
        isLightGlass -> Color.White.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.14f)
    }

    Row(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Tombol Tutup (Panah bawah dengan background glass frosted circular)
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(40.dp)
                .then(
                    when {
                        isKawaii -> Modifier.border(1.5.dp, com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.5f), CircleShape)
                        isGlassEnabled -> Modifier.border(Glassmorphism.specularBorder(isLight = isLightGlass), CircleShape)
                        else -> Modifier
                    }
                )
                .clip(CircleShape)
                .background(headerButtonBg)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                contentDescription = "Tutup Lirik",
                tint = headerContentColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Info Judul Lagu & Artis (Tengah, bersih, elegan)
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = KanaTheme.typography.titleItem.copy(fontSize = 15.sp),
                fontWeight = FontWeight.Bold,
                color = headerContentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (lyricsSource != LyricsSource.NONE) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (lyricsSource == LyricsSource.LRCLIB_SYNCED || lyricsSource == LyricsSource.LOCAL_LRC) {
                                    if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent
                                } else Color(0xFFFFB800)
                            )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = lyricsSource.label,
                        style = KanaTheme.typography.caption,
                        color = headerContentColor.copy(alpha = 0.80f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = " · ${artist.ifBlank { "Kana Music" }}",
                        style = KanaTheme.typography.caption,
                        color = headerContentColor.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = artist.ifBlank { "Kana Music" },
                        style = KanaTheme.typography.caption,
                        color = headerContentColor.copy(alpha = 0.70f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Tombol Menu Titik Tiga (Opsi Lanjutan Lirik)
        Box {
            IconButton(
                onClick = { showMoreMenu = true },
                modifier = Modifier
                    .size(40.dp)
                    .then(
                        when {
                            isKawaii -> Modifier.border(1.5.dp, com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.5f), CircleShape)
                            isGlassEnabled -> Modifier.border(Glassmorphism.specularBorder(isLight = isLightGlass), CircleShape)
                            else -> Modifier
                        }
                    )
                    .clip(CircleShape)
                    .background(headerButtonBg)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_more_vert),
                    contentDescription = "Menu Opsi Lirik",
                    tint = headerContentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            val menuBg = if (isLightGlass) Color(0xFFF6F8FC) else Color(0xFF20222C)
            val menuTextColor = if (isLightGlass) Color(0xFF101320) else Color.White
            val menuBorderColor = if (isLightGlass) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
            DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(menuBg)
                    .border(1.dp, menuBorderColor, RoundedCornerShape(16.dp))
            ) {
                DropdownMenuItem(
                    text = { Text("Cari Lirik Online", color = menuTextColor, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.ic_search), null, tint = menuTextColor.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        showMoreMenu = false
                        onOpenSearch()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Pilih File .LRC Lokal", color = menuTextColor, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.ic_folder), null, tint = menuTextColor.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        showMoreMenu = false
                        onPickLrc()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Kalibrasi Waktu (Offset ±s)", color = menuTextColor, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.ic_sync), null, tint = menuTextColor.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        showMoreMenu = false
                        onToggleOffset()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Bagikan Kartu Lirik", color = menuTextColor, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.ic_share), null, tint = menuTextColor.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        showMoreMenu = false
                        onShareCard()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Lirik Mengambang", color = menuTextColor, fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.ic_fullscreen), null, tint = menuTextColor.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        showMoreMenu = false
                        onToggleFloating()
                    }
                )
            }
        }
    }
}

/**
 * Tombol kapsul melayang cerdas (NetEase style) untuk beralih mode Romaji dan Terjemahan.
 * Tombol Romaji otomatis disembunyikan jika lirik hanya mengandung aksara alfabet/Latin (lagu Barat/Indo).
 */
@Composable
private fun LyricsFloatingLanguagePills(
    hasNonLatinLyrics: Boolean,
    showRomaji: Boolean,
    showTranslation: Boolean,
    isTranslating: Boolean,
    isGlassEnabled: Boolean = false,
    isLightGlass: Boolean = false,
    onToggleRomaji: () -> Unit,
    onToggleTranslation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val inactiveBg = when {
        isKawaii -> Color.White.copy(alpha = 0.85f)
        isLightGlass -> Color.White.copy(alpha = 0.72f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val inactiveTextColor = when {
        isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
        isLightGlass -> Color(0xFF101320)
        else -> Color.White.copy(alpha = 0.88f)
    }
    val activeTextColor = if (isKawaii || isLightGlass) Color.White else Color.Black

    Row(
        modifier = modifier
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Tombol Romaji (Hanya jika lagu mengandung aksara Jepang / CJK)
        if (hasNonLatinLyrics) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(
                        if (showRomaji) {
                            if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent
                        } else inactiveBg
                    )
                    .border(
                        1.dp,
                        if (showRomaji) {
                            if (isKawaii) com.kana.ui.theme.KawaiiColors.Navy else KanaTheme.colors.accent
                        } else {
                            when {
                                isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.35f)
                                isLightGlass -> Color.White.copy(alpha = 0.88f)
                                isGlassEnabled -> Color.White.copy(alpha = 0.28f)
                                else -> Color.White.copy(alpha = 0.22f)
                            }
                        },
                        RoundedCornerShape(100.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onToggleRomaji
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "あ",
                        color = if (showRomaji) activeTextColor else inactiveTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Romaji",
                        color = if (showRomaji) activeTextColor else inactiveTextColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        // 2. Tombol Terjemahan (ID)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .background(
                    if (showTranslation) {
                        if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent
                    } else inactiveBg
                )
                .border(
                    1.dp,
                    if (showTranslation) {
                        if (isKawaii) com.kana.ui.theme.KawaiiColors.Navy else KanaTheme.colors.accent
                    } else {
                        when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.35f)
                            isLightGlass -> Color.White.copy(alpha = 0.88f)
                            isGlassEnabled -> Color.White.copy(alpha = 0.28f)
                            else -> Color.White.copy(alpha = 0.22f)
                        }
                    },
                    RoundedCornerShape(100.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onToggleTranslation
                )
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isTranslating) {
                    CircularProgressIndicator(
                        color = if (showTranslation) activeTextColor else inactiveTextColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                } else {
                    Text(
                        text = "译",
                        color = if (showTranslation) activeTextColor else inactiveTextColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = "Arti ID",
                    color = if (showTranslation) activeTextColor else inactiveTextColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp
                )
            }
        }
    }
}

/**
 * Deteksi apakah teks lirik mengandung aksara non-Latin (Kanji, Hiragana, Katakana, Hangeul).
 */
private fun containsCjkOrJapanese(text: String): Boolean {
    var i = 0
    while (i < text.length) {
        val codePoint = text.codePointAt(i)
        val block = Character.UnicodeBlock.of(codePoint)
        if (block == Character.UnicodeBlock.HIRAGANA ||
            block == Character.UnicodeBlock.KATAKANA ||
            block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
            block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
            block == Character.UnicodeBlock.KATAKANA_PHONETIC_EXTENSIONS ||
            block == Character.UnicodeBlock.HANGUL_SYLLABLES ||
            block == Character.UnicodeBlock.HANGUL_JAMO
        ) {
            return true
        }
        i += Character.charCount(codePoint)
    }
    return false
}

@Composable
private fun OffsetCalibrationBar(
    currentOffsetMs: Long,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    isLightGlass: Boolean = false
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val contentColor = when {
        isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
        isLightGlass -> Color(0xFF101320)
        else -> Color.White
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    isKawaii -> Color.White.copy(alpha = 0.80f)
                    isLightGlass -> Color.White.copy(alpha = 0.72f)
                    else -> Color.Black.copy(alpha = 0.55f)
                }
            )
            .then(
                when {
                    isKawaii -> Modifier.border(1.5.dp, com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    isLightGlass -> Modifier.border(Glassmorphism.specularBorder(isLight = true), RoundedCornerShape(16.dp))
                    else -> Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Sinkronisasi: ${if (currentOffsetMs >= 0) "+${currentOffsetMs}ms" else "${currentOffsetMs}ms"}",
            style = KanaTheme.typography.caption,
            color = contentColor.copy(alpha = 0.90f),
            fontWeight = FontWeight.SemiBold
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onAdjustOffset(-500L) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("-0.5s", color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onResetOffset,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Reset", color = if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = { onAdjustOffset(500L) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("+0.5s", color = contentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SyncedLyricsList(
    lines: List<LyricLine>,
    currentPositionMs: Long,
    timeOffsetMs: Long,
    showRomaji: Boolean = false,
    showTranslation: Boolean = false,
    isLightGlass: Boolean = false,
    onSeekTo: (Long) -> Unit
) {
    val listState = rememberLazyListState()
    val effectivePos = (currentPositionMs + timeOffsetMs).coerceAtLeast(0L)

    // Calculate active line index based on playback time
    val activeIndex = remember(lines, effectivePos) {
        lines.indexOfLast { effectivePos >= it.timestampMs }
    }

    // Reset scroll to top ONLY when a completely different song loads
    val songKey = remember(lines) { Triple(lines.size, lines.firstOrNull()?.timestampMs, lines.firstOrNull()?.text) }
    LaunchedEffect(songKey) {
        if (lines.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    var isUserScrolling by remember { mutableStateOf(false) }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            isUserScrolling = true
        } else if (isUserScrolling) {
            // Auto-resume sync after 3 seconds of user inactivity after dragging
            delay(3000)
            isUserScrolling = false
        }
    }

    val haptic = LocalHapticFeedback.current

    // Smoothly autoscroll to keep active line centered vertically with fluid upward sliding glide
    LaunchedEffect(activeIndex, isUserScrolling, showRomaji, showTranslation) {
        if (!isUserScrolling && lines.isNotEmpty()) {
            while (listState.layoutInfo.viewportSize.height <= 0) {
                delay(16)
            }
            val layoutInfo = listState.layoutInfo
            val viewportH = layoutInfo.viewportSize.height
            // visibleItem.offset is relative to beforeContentPadding, so viewport center in item coords is:
            val targetCenter = (viewportH / 2) - layoutInfo.beforeContentPadding
            val targetIdx = if (activeIndex >= 0) activeIndex else 0

            val visibleItem = layoutInfo.visibleItemsInfo.find { it.index == targetIdx }

            if (visibleItem != null) {
                // Item is already in layout: calculate exact difference from center
                val itemCenter = visibleItem.offset + (visibleItem.size / 2)
                val distance = itemCenter - targetCenter
                if (kotlin.math.abs(distance) > 2) {
                    listState.animateScrollBy(
                        value = distance.toFloat(),
                        animationSpec = tween(
                            durationMillis = 550,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            } else {
                // Item is not yet in view (e.g. user seeked or opened screen mid-song).
                // Positive scrollOffset shifts item upward relative to beforeContentPadding.
                val estimatedHeight = layoutInfo.visibleItemsInfo
                    .map { it.size }
                    .average()
                    .takeIf { !it.isNaN() }?.toInt() ?: 120
                val centerScrollOffset = (estimatedHeight / 2) - targetCenter

                listState.animateScrollToItem(
                    index = targetIdx,
                    scrollOffset = centerScrollOffset
                )

                // Fine-tune once item is laid out with its actual height
                val settledItem = listState.layoutInfo.visibleItemsInfo.find { it.index == targetIdx }
                if (settledItem != null) {
                    val settledCenter = settledItem.offset + (settledItem.size / 2)
                    val delta = settledCenter - targetCenter
                    if (kotlin.math.abs(delta) > 2) {
                        listState.animateScrollBy(
                            value = delta.toFloat(),
                            animationSpec = tween(
                                durationMillis = 250,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val halfHeight = maxHeight / 2

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = halfHeight,
                bottom = halfHeight
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(
                items = lines,
                key = { index, item -> "${item.timestampMs}_$index" },
                contentType = { _, _ -> "lyrics_line" }
            ) { index, item ->
                val isActive = index == activeIndex

                val isKawaii = KanaTheme.isKawaiiPop
                val baseLyricsColor = when {
                    isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
                    isLightGlass -> Color(0xFF101320)
                    else -> Color.White
                }

                // Smooth color transition
                val textColor by animateColorAsState(
                    targetValue = if (isActive) baseLyricsColor else baseLyricsColor.copy(alpha = 0.90f),
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "LyricsTextColor"
                )

                // Smooth scale transition without layout shifting (Apple Music / NetEase style)
                val lineScale by animateFloatAsState(
                    targetValue = if (isActive) 1.05f else 0.96f,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "LyricsLineScale"
                )

                // Apple Music depth-of-field soft blur on inactive lines
                val blurRadius by animateDpAsState(
                    targetValue = if (isActive) 0.dp else 1.2.dp,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "LyricsLineBlur"
                )

                // Smooth GPU opacity transition
                val lineAlpha by animateFloatAsState(
                    targetValue = if (isActive) 1f else if (isKawaii || isLightGlass) 0.45f else 0.35f,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "LyricsLineAlpha"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .graphicsLayer {
                            scaleX = lineScale
                            scaleY = lineScale
                            alpha = lineAlpha
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        }
                        .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeekTo(item.timestampMs)
                            isUserScrolling = false
                        }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 1. Teks Asli (Lirik Utama) - Selalu di tengah, bold modern typography
                        Text(
                            text = item.text.ifBlank { "..." },
                            color = if (isKawaii) {
                                if (isActive) com.kana.ui.theme.KawaiiColors.Navy else com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.70f)
                            } else textColor,
                            fontSize = 24.sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                            style = androidx.compose.ui.text.TextStyle.Default,
                            lineHeight = 34.sp,
                            textAlign = TextAlign.Center
                        )

                        // 2. Cara Baca (Romaji / Pronunciation dari Google Translate)
                        if (showRomaji) {
                            val romaji = item.romaji ?: remember(item.text) { RomajiConverter.toRomaji(item.text) }
                            if (romaji.isNotBlank() && romaji != item.text) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val romajiColor by animateColorAsState(
                                    targetValue = if (isActive) baseLyricsColor.copy(alpha = 0.90f) else baseLyricsColor.copy(alpha = 0.70f),
                                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                                    label = "RomajiColor"
                                )
                                Text(
                                    text = romaji,
                                    color = if (isKawaii) {
                                        if (isActive) com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.90f) else com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.65f)
                                    } else romajiColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = androidx.compose.ui.text.TextStyle.Default,
                                    lineHeight = 20.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // 3. Terjemahan Google (Bahasa Indonesia Sinkron)
                        if (showTranslation && !item.translation.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val translationColor by animateColorAsState(
                                targetValue = if (isActive) KanaTheme.colors.accent else baseLyricsColor.copy(alpha = 0.75f),
                                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                                label = "TranslationColor"
                            )
                            Text(
                                text = item.translation,
                                color = if (isKawaii) {
                                    if (isActive) com.kana.ui.theme.KawaiiColors.Pink else com.kana.ui.theme.KawaiiColors.Pink.copy(alpha = 0.70f)
                                } else translationColor,
                                fontSize = 14.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                style = androidx.compose.ui.text.TextStyle.Default,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Floating Sync Button when user scrolls manually
        AnimatedVisibility(
            visible = isUserScrolling && activeIndex >= 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        ) {
            val isKawaiiSync = KanaTheme.isKawaiiPop
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isKawaiiSync) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent)
                    .then(
                        if (isKawaiiSync) Modifier.border(1.5.dp, com.kana.ui.theme.KawaiiColors.Navy, CircleShape) else Modifier
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isUserScrolling = false
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_sync),
                    contentDescription = "Sync",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Lompat ke lirik saat ini",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun PlainLyricsView(
    plainLyrics: String,
    translatedPlain: String? = null,
    showRomaji: Boolean = false,
    showTranslation: Boolean = false,
    isLightGlass: Boolean = false,
    onSearchSynced: () -> Unit,
    onPickLrc: () -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val contentColor = when {
        isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
        isLightGlass -> Color(0xFF101320)
        else -> Color.White
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Lirik Teks (Tanpa Sinkronisasi)",
                style = KanaTheme.typography.caption,
                color = contentColor.copy(alpha = 0.70f)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onPickLrc) {
                    Text(
                        text = "Pilih .LRC",
                        color = contentColor.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                TextButton(onClick = onSearchSynced) {
                    Text(
                        text = "Cari Versi Sinkron",
                        color = if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp)
        ) {
            val lines = plainLyrics.lines()
            val translatedLines = translatedPlain?.lines() ?: emptyList()
            itemsIndexed(lines) { index, line ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = line.ifBlank { " " },
                        color = if (isKawaii || isLightGlass) contentColor else Color.White.copy(alpha = 0.92f),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        style = androidx.compose.ui.text.TextStyle.Default,
                        lineHeight = 32.sp,
                        textAlign = TextAlign.Center
                    )
                    if (showRomaji) {
                        val romaji = remember(line) { RomajiConverter.toRomaji(line) }
                        if (romaji.isNotBlank() && romaji != line) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = romaji,
                                color = contentColor.copy(alpha = 0.65f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                style = androidx.compose.ui.text.TextStyle.Default,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (showTranslation && translatedLines.isNotEmpty()) {
                        val tr = translatedLines.getOrNull(index)
                        if (!tr.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tr,
                                color = if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent.copy(alpha = 0.85f),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                style = androidx.compose.ui.text.TextStyle.Default,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoSongView(
    isLightGlass: Boolean = false,
    onClose: () -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val contentColor = when {
        isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
        isLightGlass -> Color(0xFF101320)
        else -> Color.White
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(if (isKawaii || isLightGlass) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_music_note),
                contentDescription = null,
                tint = (if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent).copy(alpha = 0.90f),
                modifier = Modifier.size(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Tidak Ada Lagu Diputar",
            style = KanaTheme.typography.titleNowPlaying,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Pilih dan putar lagu dari perpustakaan untuk melihat lirik secara sinkron di sini.",
            style = KanaTheme.typography.caption,
            color = contentColor.copy(alpha = 0.70f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onClose,
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent,
                contentColor = if (isKawaii || isLightGlass) Color.White else Color.Black
            )
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_library),
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Kembali ke Pustaka", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NoLyricsView(
    errorMessage: String?,
    isLightGlass: Boolean = false,
    onSearchManually: () -> Unit,
    onPickLrc: () -> Unit,
    onRetry: () -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val contentColor = when {
        isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
        isLightGlass -> Color(0xFF101320)
        else -> Color.White
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(if (isKawaii || isLightGlass) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_lyrics),
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.70f),
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Lirik Tidak Ditemukan",
            style = KanaTheme.typography.titleNowPlaying,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = errorMessage ?: "Belum ada lirik tag audio (USLT), file .lrc di folder lagu, atau di server online.",
            style = KanaTheme.typography.caption,
            color = contentColor.copy(alpha = 0.70f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onSearchManually,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isKawaii) com.kana.ui.theme.KawaiiColors.Pink else KanaTheme.colors.accent,
                        contentColor = if (isKawaii || isLightGlass) Color.White else Color.Black
                    )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cari Lirik Online", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isKawaii || isLightGlass) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.15f),
                        contentColor = contentColor
                    )
                ) {
                    Text("Coba Lagi")
                }
            }

            // Opsi Pilih File .LRC Lokal dari Penyimpanan
            Button(
                onClick = onPickLrc,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isKawaii || isLightGlass) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.10f),
                    contentColor = contentColor
                )
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_folder),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pilih File .LRC Eksternal", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LyricsBottomTransport(
    playerUiState: PlayerUiState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    isLightGlass: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val contentColor = when {
        isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
        isLightGlass -> Color(0xFF101320)
        else -> Color.White
    }
    Column(
        modifier = modifier
    ) {
        // Scrubber slider (Spotify white track style / Kawaii pink track)
        val duration = playerUiState.durationMs.coerceAtLeast(1L)
        val pos = playerUiState.currentPositionMs.coerceIn(0L, duration)

        var isScrubbing by remember { mutableStateOf(false) }
        var scrubPos by remember { mutableFloatStateOf(0f) }

        val activePos = if (isScrubbing) scrubPos.toLong() else pos

        KanaSlider(
            value = activePos.toFloat(),
            valueRange = 0f..duration.toFloat(),
            activeTrackColor = when {
                isKawaii -> com.kana.ui.theme.KawaiiColors.Pink
                isLightGlass -> KanaTheme.colors.accent
                else -> Color.White
            },
            inactiveTrackColor = when {
                isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.20f)
                isLightGlass -> Color(0xFF101320).copy(alpha = 0.16f)
                else -> Color.White.copy(alpha = 0.25f)
            },
            onValueChange = {
                isScrubbing = true
                scrubPos = it
            },
            onValueChangeFinished = {
                onSeekTo(scrubPos.toLong())
                isScrubbing = false
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = TimeFormat.formatMs(activePos),
                style = KanaTheme.typography.caption,
                color = contentColor.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = TimeFormat.formatMs(duration),
                style = KanaTheme.typography.caption,
                color = contentColor.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Spotify-style transport controls (Center Play/Pause with Previous & Next)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_previous),
                    contentDescription = "Previous",
                    tint = contentColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(36.dp))

            IconButton(
                onClick = onPlayPause,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Pink
                            isLightGlass -> Color(0xFF101320)
                            else -> Color.White
                        }
                    )
                    .then(
                        if (isKawaii) Modifier.border(2.dp, com.kana.ui.theme.KawaiiColors.Navy, CircleShape) else Modifier
                    )
            ) {
                Icon(
                    painter = painterResource(
                        id = if (playerUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                    ),
                    contentDescription = if (playerUiState.isPlaying) "Pause" else "Play",
                    tint = if (isKawaii || isLightGlass) Color.White else Color.Black,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.width(36.dp))

            IconButton(
                onClick = onNext,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_next),
                    contentDescription = "Next",
                    tint = contentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun LyricsSearchDialog(
    initialQuery: String,
    lyricsRepository: LyricsRepository,
    onSelectResult: (LyricsSearchResult) -> Unit,
    onDismissRequest: () -> Unit
) {
    var queryText by remember { mutableStateOf(initialQuery) }
    var isSearching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<LyricsSearchResult>>(emptyList()) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = Color(0xFF1E1E1E),
        title = {
            Text("Cari Lirik di LRCLIB", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = queryText,
                    onValueChange = { queryText = it },
                    label = { Text("Judul Lagu & Artis") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = KanaTheme.colors.accent,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = KanaTheme.colors.accent
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        scope.launch {
                            isSearching = true
                            results = lyricsRepository.searchOnline(queryText)
                            isSearching = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                ) {
                    if (isSearching) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Cari", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    if (results.isEmpty() && !isSearching) {
                        item {
                            Text(
                                text = "Ketik judul lagu dan tekan 'Cari' untuk mencari lirik.",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 16.dp)
                            )
                        }
                    }

                    itemsIndexed(results) { _, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectResult(item) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.trackName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.artistName}${if (!item.albumName.isNullOrBlank()) " • ${item.albumName}" else ""}",
                                    color = Color.Gray,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (item.isSynced) KanaTheme.colors.accent.copy(alpha = 0.2f) else Color.DarkGray)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (item.isSynced) "Synced" else "Plain",
                                    color = if (item.isSynced) KanaTheme.colors.accent else Color.LightGray,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Tutup", color = Color.Gray)
            }
        }
    )
}
