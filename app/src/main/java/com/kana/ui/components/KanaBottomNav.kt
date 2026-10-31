package com.kana.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.ThumbnailLoader
import com.kana.ui.theme.KanaTheme
import kotlinx.coroutines.launch

enum class MainNavTab(val titleRes: Int, val iconRes: Int) {
    HOME(R.string.home, R.drawable.ic_home),
    LIBRARY(R.string.library, R.drawable.ic_library),
    SEARCH(R.string.search, R.drawable.ic_search),
    EQUALIZER(R.string.equalizer, R.drawable.ic_equalizer),
    SETTINGS(R.string.settings, R.drawable.ic_settings);

    companion object {
        val LISTEN_NOW = HOME
        val ALBUMS = LIBRARY
        val SONGS_SEARCH = SEARCH
    }
}

/**
 * Unified Floating Dock: Menggabungkan MiniPlayer, Bar Durasi melintang (gap 14dp),
 * dan Tab Navigasi Menu Bawah dalam satu kesatuan kapsul terapung yang harmonis.
 */
@Composable
fun KanaBottomNav(
    selectedTab: MainNavTab,
    onTabSelected: (MainNavTab) -> Unit,
    onTabReselected: ((MainNavTab) -> Unit)? = null,
    isGlassEnabled: Boolean = false,
    songAccent: Color = KanaTheme.colors.accent,
    hasTrack: Boolean = false,
    trackTitle: String? = null,
    trackArtist: String? = null,
    trackArtworkUri: Uri? = null,
    thumbnailLoader: ThumbnailLoader? = null,
    isPlaying: Boolean = false,
    progressFraction: Float = 0f,
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onMiniPlayerClick: () -> Unit = {},
    isFavorited: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val navShape = RoundedCornerShape(32.dp)
    val haptic = LocalHapticFeedback.current
    val isLight = KanaTheme.colors.isLight
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 36.dp.toPx() }
    val miniDragOffsetX = remember { Animatable(0f) }
    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    var isDragConsumed by remember { mutableStateOf(false) }

    // Interactive glass reflection ripple wave state
    var waveOriginX by remember { mutableFloatStateOf(0.5f) }
    val waveProgress = remember { Animatable(0f) }
    val waveAlpha = remember { Animatable(0f) }

    fun triggerGlassWave(tab: MainNavTab) {
        val tabIndex = MainNavTab.entries.indexOf(tab).coerceAtLeast(0)
        val tabCount = MainNavTab.entries.size
        waveOriginX = (tabIndex + 0.5f) / tabCount.toFloat()
        scope.launch {
            waveProgress.snapTo(0f)
            waveAlpha.snapTo(1f)
            launch {
                waveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 480, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                waveAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 480, easing = FastOutLinearInEasing)
                )
            }
        }
    }

    // Glass dynamic border brush
    val glassBorderModifier = if (isGlassEnabled) {
        Modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = if (isLight) {
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        songAccent.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.25f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.30f),
                        songAccent.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.08f)
                    )
                }
            ),
            shape = navShape
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(
                elevation = if (isGlassEnabled) 16.dp else 12.dp,
                shape = navShape,
                ambientColor = if (isGlassEnabled) songAccent.copy(alpha = 0.35f) else Color.Black,
                spotColor = if (isGlassEnabled) songAccent.copy(alpha = 0.45f) else Color.Black
            )
            .clip(navShape)
            .then(glassBorderModifier)
            .background(
                if (isGlassEnabled) {
                    if (isLight) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.68f),
                                Color.White.copy(alpha = 0.52f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF141724).copy(alpha = 0.60f),
                                Color(0xFF0C0E16).copy(alpha = 0.48f)
                            )
                        )
                    }
                } else {
                    SolidColor(
                        if (isLight) KanaTheme.colors.surface.copy(alpha = 0.98f)
                        else KanaTheme.colors.surfaceElevated.copy(alpha = 0.98f)
                    )
                }
            )
    ) {
        // --- Gelombang Pantulan Kaca (Glass Reflection Ripple Wave) ---
        if (waveAlpha.value > 0.005f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val originPx = Offset(size.width * waveOriginX, size.height * 0.5f)
                val maxRadius = size.width * 0.95f
                val currentRadius = waveProgress.value * maxRadius
                val alpha = waveAlpha.value

                // 1. Expanding chromatic glow bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            songAccent.copy(alpha = (if (isLight) 0.35f else 0.45f) * alpha),
                            songAccent.copy(alpha = (if (isLight) 0.12f else 0.20f) * alpha),
                            Color.Transparent
                        ),
                        center = originPx,
                        radius = (currentRadius * 1.25f).coerceAtLeast(10f)
                    ),
                    center = originPx,
                    radius = (currentRadius * 1.25f).coerceAtLeast(10f)
                )

                // 2. Specular glass crest ring (pantulan cincin kaca tajam)
                if (currentRadius > 6f) {
                    val strokeWidth = (3.5f * (1f - waveProgress.value * 0.6f)).coerceAtLeast(1.2f)
                    drawCircle(
                        color = Color.White.copy(alpha = (if (isLight) 0.75f else 0.60f) * alpha),
                        center = originPx,
                        radius = currentRadius,
                        style = Stroke(width = strokeWidth)
                    )
                }

                // 3. Top-edge glass bevel refraction streak (kilatan cahaya pada sudut atas kaca)
                val streakHalfWidth = size.width * (0.15f + 0.45f * waveProgress.value)
                val streakLeft = (originPx.x - streakHalfWidth).coerceAtLeast(0f)
                val streakRight = (originPx.x + streakHalfWidth).coerceAtMost(size.width)
                if (streakRight > streakLeft) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.5f to Color.White.copy(alpha = (if (isLight) 0.85f else 0.70f) * alpha),
                                1.0f to Color.Transparent
                            ),
                            startX = streakLeft,
                            endX = streakRight
                        ),
                        start = Offset(streakLeft, 1f),
                        end = Offset(streakRight, 1f),
                        strokeWidth = 2.5f
                    )
                }
            }
        }

        // Top edge subtle permanent bevel highlight for authentic cut-glass look
        if (isGlassEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isLight) 0.65f else 0.35f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            // --- 1. Bagian MiniPlayer (Menyatu di bagian atas dock) ---
            if (hasTrack) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .offset { IntOffset(miniDragOffsetX.value.roundToInt(), 0) }
                        .pointerInput(hasTrack) {
                            detectDragGestures(
                                onDragStart = {
                                    totalDragX = 0f
                                    totalDragY = 0f
                                    isDragConsumed = false
                                },
                                onDragEnd = {
                                    val absX = abs(totalDragX)
                                    val absY = abs(totalDragY)
                                    if (!isDragConsumed) {
                                        if (absY > absX && totalDragY < -swipeThresholdPx) {
                                            // Swipe Up -> Buka Now Playing
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMiniPlayerClick()
                                        } else if (absX > absY) {
                                            if (totalDragX < -swipeThresholdPx) {
                                                // Swipe Left -> Lagu Selanjutnya (Next)
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onNext()
                                            } else if (totalDragX > swipeThresholdPx) {
                                                // Swipe Right -> Lagu Sebelumnya (Previous)
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPrevious()
                                            }
                                        }
                                    }
                                    scope.launch {
                                        miniDragOffsetX.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                    totalDragX = 0f
                                    totalDragY = 0f
                                    isDragConsumed = false
                                },
                                onDragCancel = {
                                    scope.launch {
                                        miniDragOffsetX.animateTo(0f)
                                    }
                                    totalDragX = 0f
                                    totalDragY = 0f
                                    isDragConsumed = false
                                },
                                onDrag = { change, dragAmount ->
                                    totalDragX += dragAmount.x
                                    totalDragY += dragAmount.y

                                    // Instant responsive swipe up
                                    if (!isDragConsumed && totalDragY < -with(density) { 42.dp.toPx() } && abs(totalDragY) > abs(totalDragX)) {
                                        isDragConsumed = true
                                        change.consume()
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMiniPlayerClick()
                                    } else if (abs(totalDragX) > abs(totalDragY)) {
                                        change.consume()
                                        scope.launch {
                                            miniDragOffsetX.snapTo((totalDragX * 0.35f).coerceIn(-70f, 70f))
                                        }
                                    }
                                }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onMiniPlayerClick
                        )
                        .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Cover art di kiri (bar full secara proporsional)
                    CoverArt(
                        artworkUri = trackArtworkUri,
                        thumbnailLoader = thumbnailLoader,
                        cornerRadius = 14.dp,
                        sizeDp = 48,
                        modifier = Modifier.size(44.dp)
                    )

                    // Center Music Player (Judul dan artis terpusat di tengah)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = trackTitle ?: stringResource(id = R.string.no_track_selected),
                            style = KanaTheme.typography.titleItem.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = KanaTheme.colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = trackArtist ?: stringResource(id = R.string.unknown_artist),
                            style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                            color = KanaTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Kontrol Favorit, Play/Pause & Next di kanan
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = if (isFavorited) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
                                contentDescription = if (isFavorited) "Hapus dari Favorit" else "Tambah ke Favorit",
                                tint = if (isFavorited) Color(0xFFEF4444) else (
                                    if (isGlassEnabled) songAccent.copy(alpha = 0.85f) else KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = if (isGlassEnabled) songAccent else KanaTheme.colors.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_skip_next),
                                contentDescription = "Next",
                                tint = if (isGlassEnabled) songAccent.copy(alpha = 0.85f) else KanaTheme.colors.onBackground.copy(alpha = 0.85f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // --- 2. Bar Durasi di antara Menu & MiniPlayer (Gap 14px di kiri dan kanan, baris tipis 2px) ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            if (isGlassEnabled) {
                                if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
                            } else {
                                KanaTheme.colors.outline.copy(alpha = 0.35f)
                            }
                        )
                ) {
                    if (progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = progressFraction.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(percent = 50))
                                .background(if (isGlassEnabled) songAccent else KanaTheme.colors.accent)
                        )
                    }
                }
            }

            // --- 3. Menu Navigasi Bawah (Tabs) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(start = 8.dp, end = 8.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainNavTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val activeTabColor = if (isGlassEnabled) songAccent else KanaTheme.colors.accent
                    val inactiveTabColor = if (isGlassEnabled) {
                        if (isLight) Color(0xFF5A6075).copy(alpha = 0.65f) else Color(0xFF9DA4B9).copy(alpha = 0.60f)
                    } else {
                        KanaTheme.colors.accent.copy(alpha = 0.48f)
                    }

                    val animatedTint by animateColorAsState(
                        targetValue = if (isSelected) activeTabColor else inactiveTabColor,
                        animationSpec = tween(durationMillis = 160),
                        label = "NavTabTint"
                    )
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val itemScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.88f else 1.0f,
                        animationSpec = tween(durationMillis = 80),
                        label = "NavItemScale"
                    )
                    val tabScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "NavTabSelectionScale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = itemScale * tabScale
                                scaleY = itemScale * tabScale
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    triggerGlassWave(tab)
                                    if (isSelected) {
                                        onTabReselected?.invoke(tab)
                                    } else {
                                        onTabSelected(tab)
                                    }
                                }
                            )
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(id = tab.iconRes),
                            contentDescription = stringResource(id = tab.titleRes),
                            tint = animatedTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(id = tab.titleRes),
                            style = KanaTheme.typography.caption.copy(
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = animatedTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
