package com.kana.ui.lyrics

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.lyrics.RomajiConverter
import com.kana.lyrics.LyricLine
import com.kana.lyrics.LyricsData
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val scope = rememberCoroutineScope()
    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
    ) {
        // Background blurred album art & gradient layer
        val bmp = coverBitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.28f }
                    .then(
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            Modifier.blur(ADAPTIVE_BLUR_DP)
                        } else Modifier
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
        )

        // Main Foreground content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 1. Lyrics Header Bar
            LyricsHeader(
                title = playerUiState.currentItemTitle ?: "Lyrics",
                artist = playerUiState.currentItemArtist ?: "",
                coverBitmap = coverBitmap,
                lyricsSource = (lyricsState as? LyricsUiState.Success)?.lyrics?.source ?: LyricsSource.NONE,
                timeOffsetMs = (lyricsState as? LyricsUiState.Success)?.lyrics?.timeOffsetMs ?: 0L,
                showRomaji = showRomaji,
                showTranslation = showTranslation,
                isTranslating = isTranslating,
                onClose = onClose,
                onOpenSearch = { showSearchDialog = true },
                onToggleOffset = { showOffsetControls = !showOffsetControls },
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
                onPickLrc = { lrcPickerLauncher.launch("*/*") }
            )

            // Offset Calibration Bar (if toggled)
            AnimatedVisibility(visible = showOffsetControls) {
                OffsetCalibrationBar(
                    currentOffsetMs = (lyricsState as? LyricsUiState.Success)?.lyrics?.timeOffsetMs ?: 0L,
                    onAdjustOffset = { delta -> lyricsRepository.adjustOffset(delta) },
                    onResetOffset = {
                        val currentOffset = (lyricsState as? LyricsUiState.Success)?.lyrics?.timeOffsetMs ?: 0L
                        lyricsRepository.adjustOffset(-currentOffset)
                    }
                )
            }

            // 2. Lyrics Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val state = lyricsState) {
                    is LyricsUiState.Loading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Mencari lirik...",
                                style = KanaTheme.typography.body,
                                color = Color.White.copy(alpha = 0.8f)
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
                                onSeekTo = onSeekTo
                            )
                        } else {
                            PlainLyricsView(
                                plainLyrics = data.plainLyrics ?: "Lirik tidak memiliki sinkronisasi waktu.",
                                translatedPlain = data.plainLyrics?.let { if (showTranslation) it else null },
                                showRomaji = showRomaji,
                                showTranslation = showTranslation,
                                onSearchSynced = { showSearchDialog = true },
                                onPickLrc = { lrcPickerLauncher.launch("*/*") }
                            )
                        }
                    }

                    is LyricsUiState.Error, is LyricsUiState.Idle -> {
                        NoLyricsView(
                            errorMessage = (lyricsState as? LyricsUiState.Error)?.message,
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

            // 3. Mini Transport Controls at the bottom
            LyricsBottomTransport(
                playerUiState = playerUiState,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onSeekTo = onSeekTo
            )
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
    }
}

@Composable
private fun LyricsHeader(
    title: String,
    artist: String,
    coverBitmap: Bitmap?,
    lyricsSource: LyricsSource,
    timeOffsetMs: Long,
    showRomaji: Boolean = false,
    showTranslation: Boolean = false,
    isTranslating: Boolean = false,
    onClose: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleOffset: () -> Unit,
    onToggleRomaji: () -> Unit = {},
    onToggleTranslation: () -> Unit = {},
    onPickLrc: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Bagian Kiri: Mini Player Header (Tombol Tutup + Cover Album + Judul & Artis)
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                    contentDescription = "Tutup Lirik",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Mini Cover Art Album (Mirip mini player dengan sudut membulat & border tipis)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.40f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (coverBitmap != null && !coverBitmap.isRecycled) {
                    Image(
                        bitmap = coverBitmap.asImageBitmap(),
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_album),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Info Judul Lagu & Artis (Rata kiri di ujung atas, ringkas & rapi)
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = KanaTheme.typography.titleItem,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (lyricsSource != LyricsSource.NONE) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (lyricsSource == LyricsSource.LRCLIB_SYNCED || lyricsSource == LyricsSource.LOCAL_LRC) KanaTheme.colors.accent else Color(0xFFFFB800))
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = lyricsSource.label,
                            style = KanaTheme.typography.caption,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (timeOffsetMs != 0L) {
                            Text(
                                text = " (${if (timeOffsetMs > 0) "+${timeOffsetMs}ms" else "${timeOffsetMs}ms"})",
                                style = KanaTheme.typography.caption,
                                color = KanaTheme.colors.accent,
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        Text(
                            text = artist.ifBlank { "Kana Music" },
                            style = KanaTheme.typography.caption,
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Tombol Aksi di Kanan (.LRC lokal, Translate ID, Romajiあ/A, Offset±s, Cari Online)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            // Pilih file .LRC lokal dari penyimpanan
            IconButton(
                onClick = onPickLrc,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_folder),
                    contentDescription = "Pilih File .LRC",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(3.dp))

            // Terjemahan Otomatis Google (Bahasa Indonesia)
            IconButton(
                onClick = onToggleTranslation,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (showTranslation) KanaTheme.colors.accent.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.35f))
            ) {
                if (isTranslating) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(13.dp)
                    )
                } else {
                    Text(
                        text = "ID",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(3.dp))

            // Cara Baca Romaji (あ/A)
            IconButton(
                onClick = onToggleRomaji,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (showRomaji) KanaTheme.colors.accent.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "あ/A",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }

            Spacer(modifier = Modifier.width(3.dp))

            // Kalibrasi Offset Waktu
            IconButton(
                onClick = onToggleOffset,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "±s",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.width(3.dp))

            // Cari Lirik Online
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = "Cari Lirik Online",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun OffsetCalibrationBar(
    currentOffsetMs: Long,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Sinkronisasi: ${if (currentOffsetMs >= 0) "+${currentOffsetMs}ms" else "${currentOffsetMs}ms"}",
            style = KanaTheme.typography.caption,
            color = Color.White.copy(alpha = 0.85f),
            fontWeight = FontWeight.SemiBold
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = { onAdjustOffset(-500L) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("-0.5s", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onResetOffset,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Reset", color = KanaTheme.colors.accent, fontSize = 12.sp)
            }

            TextButton(
                onClick = { onAdjustOffset(500L) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("+0.5s", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
    onSeekTo: (Long) -> Unit
) {
    val listState = rememberLazyListState()
    val effectivePos = (currentPositionMs + timeOffsetMs).coerceAtLeast(0L)

    // Calculate active line index based on playback time
    val activeIndex = remember(lines, effectivePos) {
        lines.indexOfLast { effectivePos >= it.timestampMs }
    }

    var isUserScrolling by remember { mutableStateOf(false) }
    var lastInteractionTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            isUserScrolling = true
            lastInteractionTime = System.currentTimeMillis()
        }
    }

    // Auto-resume sync after 4 seconds of user inactivity
    LaunchedEffect(isUserScrolling, lastInteractionTime) {
        if (isUserScrolling) {
            delay(4000)
            isUserScrolling = false
        }
    }

    val haptic = LocalHapticFeedback.current

    // Smoothly autoscroll to keep active line centered vertically with upward sliding transition
    LaunchedEffect(activeIndex, isUserScrolling) {
        if (activeIndex >= 0 && !isUserScrolling && activeIndex < lines.size) {
            val visibleItem = listState.layoutInfo.visibleItemsInfo.find { it.index == activeIndex }
            val viewportH = listState.layoutInfo.viewportSize.height
            if (viewportH > 0 && visibleItem != null) {
                val itemCenter = visibleItem.offset + (visibleItem.size / 2)
                val targetCenter = viewportH / 2
                val distance = itemCenter - targetCenter
                if (kotlin.math.abs(distance) > 4) {
                    listState.animateScrollBy(
                        value = distance.toFloat(),
                        animationSpec = tween(
                            durationMillis = 650,
                            easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
                        )
                    )
                }
            } else {
                listState.animateScrollToItem(activeIndex)
                delay(60)
                val newVisible = listState.layoutInfo.visibleItemsInfo.find { it.index == activeIndex }
                val newVpH = listState.layoutInfo.viewportSize.height
                if (newVpH > 0 && newVisible != null) {
                    val itemCenter = newVisible.offset + (newVisible.size / 2)
                    val targetCenter = newVpH / 2
                    val distance = itemCenter - targetCenter
                    if (kotlin.math.abs(distance) > 4) {
                        listState.animateScrollBy(
                            value = distance.toFloat(),
                            animationSpec = tween(
                                durationMillis = 450,
                                easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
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
                start = 24.dp,
                end = 24.dp,
                top = (halfHeight - 36.dp).coerceAtLeast(60.dp),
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
                val isUpcoming = index > activeIndex

                val textColor by animateColorAsState(
                    targetValue = if (isActive) Color.White else if (isUpcoming) Color.White.copy(alpha = 0.40f) else Color.White.copy(alpha = 0.20f),
                    animationSpec = tween(durationMillis = 280),
                    label = "LyricsTextColorAnimation"
                )

                val lineScale by animateFloatAsState(
                    targetValue = if (isActive) 1.06f else if (isUpcoming) 0.98f else 0.94f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "ActiveLineScale"
                )

                val lineOffsetY by animateDpAsState(
                    targetValue = if (isActive) 0.dp else if (isUpcoming) 6.dp else (-4).dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "ActiveLineOffsetY"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isActive) 14.dp else 9.dp)
                        .graphicsLayer {
                            scaleX = lineScale
                            scaleY = lineScale
                            translationY = lineOffsetY.toPx()
                        }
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
                        // 1. Teks Asli (Lirik Utama) - Selalu di tengah
                        Text(
                            text = item.text.ifBlank { "..." },
                            color = textColor,
                            fontSize = if (isActive) 29.sp else 21.sp,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                            lineHeight = if (isActive) 39.sp else 30.sp,
                            textAlign = TextAlign.Center
                        )

                        // 2. Cara Baca (Romaji / Pronunciation dari Google Translate)
                        if (showRomaji) {
                            val romaji = item.romaji ?: remember(item.text) { RomajiConverter.toRomaji(item.text) }
                            if (romaji.isNotBlank() && romaji != item.text) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = romaji,
                                    color = textColor.copy(alpha = if (isActive) 0.84f else 0.35f),
                                    fontSize = if (isActive) 16.sp else 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = if (isActive) 23.sp else 19.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // 3. Terjemahan Google (Bahasa Indonesia Sinkron)
                        if (showTranslation && !item.translation.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.translation,
                                color = if (isActive) KanaTheme.colors.accent else textColor.copy(alpha = 0.40f),
                                fontSize = if (isActive) 16.sp else 13.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                lineHeight = if (isActive) 23.sp else 19.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Top Gradient Dissolve Scrim (YouTube Music style)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.85f),
                            Color.Black.copy(alpha = 0.35f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Bottom Gradient Dissolve Scrim (YouTube Music style)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.50f),
                            Color.Black.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        // Floating Sync Button when user scrolls manually
        AnimatedVisibility(
            visible = isUserScrolling && activeIndex >= 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(KanaTheme.colors.accent)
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
    onSearchSynced: () -> Unit,
    onPickLrc: () -> Unit
) {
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
                color = Color.White.copy(alpha = 0.65f)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onPickLrc) {
                    Text(
                        text = "Pilih .LRC",
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                TextButton(onClick = onSearchSynced) {
                    Text(
                        text = "Cari Versi Sinkron",
                        color = KanaTheme.colors.accent,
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
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 30.sp,
                        textAlign = TextAlign.Center
                    )
                    if (showRomaji) {
                        val romaji = remember(line) { RomajiConverter.toRomaji(line) }
                        if (romaji.isNotBlank() && romaji != line) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = romaji,
                                color = Color.White.copy(alpha = 0.60f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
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
                                color = KanaTheme.colors.accent.copy(alpha = 0.85f),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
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
private fun NoLyricsView(
    errorMessage: String?,
    onSearchManually: () -> Unit,
    onPickLrc: () -> Unit,
    onRetry: () -> Unit
) {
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
                .background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_lyrics),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Lirik Tidak Ditemukan",
            style = KanaTheme.typography.titleNowPlaying,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = errorMessage ?: "Belum ada lirik tag audio (USLT), file .lrc di folder lagu, atau di server online.",
            style = KanaTheme.typography.caption,
            color = Color.White.copy(alpha = 0.65f),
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
                        containerColor = KanaTheme.colors.accent,
                        contentColor = Color.Black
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
                        containerColor = Color.White.copy(alpha = 0.15f),
                        contentColor = Color.White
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
                    containerColor = Color.White.copy(alpha = 0.10f),
                    contentColor = Color.White
                )
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_folder),
                    contentDescription = null,
                    tint = Color.White,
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
    onSeekTo: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        // Scrubber slider
        val duration = playerUiState.durationMs.coerceAtLeast(1L)
        val pos = playerUiState.currentPositionMs.coerceIn(0L, duration)

        var isScrubbing by remember { mutableStateOf(false) }
        var scrubPos by remember { mutableStateOf(0f) }

        val activePos = if (isScrubbing) scrubPos.toLong() else pos

        KanaSlider(
            value = activePos.toFloat(),
            valueRange = 0f..duration.toFloat(),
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
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = TimeFormat.formatMs(activePos),
                style = KanaTheme.typography.caption,
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 11.sp
            )
            Text(
                text = TimeFormat.formatMs(duration),
                style = KanaTheme.typography.caption,
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 11.sp
            )
        }

        // Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_previous),
                    contentDescription = "Previous",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }

            IconButton(
                onClick = onPlayPause,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (playerUiState.isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                    ),
                    contentDescription = if (playerUiState.isPlaying) "Pause" else "Play",
                    tint = Color.Black,
                    modifier = Modifier.size(28.dp)
                )
            }

            IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_skip_next),
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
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
