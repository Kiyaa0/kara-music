package com.kana.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.ThumbnailLoader
import com.kana.ui.theme.KanaTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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
 * dan Tab Navigasi Menu Bawah dalam satu kesatuan kapsul terapung yang harmonis,
 * dengan efek Glassmorphism murni (frosted blur, specular sheen, pantulan cahaya, & pop-up bercahaya).
 */
@Composable
fun KanaBottomNav(
    selectedTab: MainNavTab,
    onTabSelected: (MainNavTab) -> Unit,
    onTabReselected: ((MainNavTab) -> Unit)? = null,
    isGlassEnabled: Boolean = false,
    songAccent: Color = KanaTheme.colors.accent,
    backgroundCoverBitmap: Bitmap? = null,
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

    // Interactive glass reflection ripple wave & radiant pop-up states
    var waveOriginX by remember { mutableFloatStateOf(0.5f) }
    var lastClickedTab by remember { mutableStateOf<MainNavTab?>(null) }
    val tabPopScale = remember { Animatable(1.0f) }
    val tabPopOffsetY = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(0f) }
    val waveProgress = remember { Animatable(0f) }
    val waveAlpha = remember { Animatable(0f) }

    fun triggerGlassWave(tab: MainNavTab) {
        val tabIndex = MainNavTab.entries.indexOf(tab).coerceAtLeast(0)
        val tabCount = MainNavTab.entries.size
        waveOriginX = (tabIndex + 0.5f) / tabCount.toFloat()
        lastClickedTab = tab

        scope.launch {
            // 1. Pop-Up Spring Animation on the clicked tab icon & pill
            launch {
                tabPopScale.snapTo(1.28f)
                tabPopScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                tabPopOffsetY.snapTo(-11f)
                tabPopOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }

            // 2. White-hot specular flash & lens flare burst ("seperti kaya bercahaya")
            launch {
                flashAlpha.snapTo(1f)
                flashAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutLinearInEasing)
                )
            }

            // 3. Expanding glass chromatic shockwave & light sweep ("pantulan cahaya ke kaca")
            launch {
                waveProgress.snapTo(0f)
                waveProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 560,
                        easing = CubicBezierEasing(0.08f, 0.82f, 0.17f, 1.0f)
                    )
                )
            }
            launch {
                waveAlpha.snapTo(1f)
                waveAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 560, easing = FastOutLinearInEasing)
                )
            }
        }
    }

    // Glass dynamic refractive border
    val glassBorderModifier = if (isGlassEnabled) {
        Modifier.border(
            width = 1.2.dp,
            brush = Brush.verticalGradient(
                colors = if (isLight) {
                    listOf(
                        Color.White.copy(alpha = 0.95f),
                        songAccent.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.20f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.65f),
                        songAccent.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.18f),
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
                elevation = if (isGlassEnabled) 20.dp else 12.dp,
                shape = navShape,
                ambientColor = if (isGlassEnabled) songAccent.copy(alpha = 0.40f) else Color.Black,
                spotColor = if (isGlassEnabled) songAccent.copy(alpha = 0.55f) else Color.Black
            )
            .clip(navShape)
            .then(glassBorderModifier)
            .background(
                if (isGlassEnabled) {
                    if (isLight) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.85f),
                                Color(0xFFF2F5FB).copy(alpha = 0.76f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF161928).copy(alpha = 0.78f),
                                Color(0xFF0C0E18).copy(alpha = 0.72f)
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
        // --- 0. Real Frosted Backdrop Blur (Cover Art & Ambient Layer) ---
        if (isGlassEnabled) {
            if (backgroundCoverBitmap != null) {
                Image(
                    bitmap = backgroundCoverBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            scaleX = 1.45f
                            scaleY = 1.45f
                            alpha = if (isLight) 0.65f else 0.70f
                        }
                        .blur(48.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = if (isLight) 0.45f else 0.55f }
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    songAccent.copy(alpha = 0.45f),
                                    songAccent.copy(alpha = 0.15f),
                                    Color.Transparent
                                ),
                                center = Offset(250f, 60f),
                                radius = 750f
                            )
                        )
                        .blur(36.dp)
                )
            }

            // Frosted glass fine diffusion sheen
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isLight) 0.26f else 0.12f),
                                Color.White.copy(alpha = if (isLight) 0.08f else 0.03f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        if (isGlassEnabled) {
            // Ambient dynamic music accent underglow
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                songAccent.copy(alpha = if (isLight) 0.16f else 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(200f, 0f),
                            radius = 800f
                        )
                    )
            )

            // Polished glass diagonal specular sheen (pantulan kilau kaca)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = if (isLight) 0.30f else 0.14f),
                                0.22f to Color.White.copy(alpha = if (isLight) 0.10f else 0.04f),
                                0.48f to Color.Transparent,
                                0.72f to Color.White.copy(alpha = if (isLight) 0.08f else 0.03f),
                                1.00f to Color.Transparent
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(900f, 450f)
                        )
                    )
            )

            // Top-edge cut-glass bevel highlight (tepi kaca tajam bersinar)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 20.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isLight) 0.90f else 0.60f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // --- Gelombang Pantulan Kaca & Pop-Up Cahaya (Glass Light Refraction & Bloom) ---
        if (waveAlpha.value > 0.005f || flashAlpha.value > 0.005f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val originPx = Offset(size.width * waveOriginX, size.height * 0.74f)
                val maxRadius = size.width * 0.95f
                val currentRadius = waveProgress.value * maxRadius
                val alpha = waveAlpha.value
                val flash = flashAlpha.value

                // 1. White-hot Specular Flash & Radiant Glow Bloom ("seperti kaya bercahaya")
                if (flash > 0.005f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (if (isLight) 0.95f else 0.90f) * flash),
                                songAccent.copy(alpha = (if (isLight) 0.75f else 0.70f) * flash),
                                songAccent.copy(alpha = (if (isLight) 0.30f else 0.35f) * flash),
                                Color.Transparent
                            ),
                            center = originPx,
                            radius = 72.dp.toPx() * (0.8f + 0.4f * (1f - flash))
                        ),
                        center = originPx,
                        radius = 72.dp.toPx() * (0.8f + 0.4f * (1f - flash))
                    )

                    // Specular 4-point star lens flare (pantulan silau kaca tajam)
                    val flareLenH = 76.dp.toPx() * flash
                    val flareLenV = 40.dp.toPx() * flash
                    // Horizontal flare streak
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = (if (isLight) 0.90f else 0.85f) * flash),
                                Color.Transparent
                            ),
                            startX = originPx.x - flareLenH,
                            endX = originPx.x + flareLenH
                        ),
                        start = Offset(originPx.x - flareLenH, originPx.y),
                        end = Offset(originPx.x + flareLenH, originPx.y),
                        strokeWidth = 2.5f
                    )
                    // Vertical flare streak
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = (if (isLight) 0.85f else 0.75f) * flash),
                                Color.Transparent
                            ),
                            startY = originPx.y - flareLenV,
                            endY = originPx.y + flareLenV
                        ),
                        start = Offset(originPx.x, originPx.y - flareLenV),
                        end = Offset(originPx.x, originPx.y + flareLenV),
                        strokeWidth = 2f
                    )
                }

                // 2. Pantulan Cahaya ke Kaca (Reflective Glass Sheen Sweep)
                if (alpha > 0.005f) {
                    val sweepOffset = (waveProgress.value * 2f - 0.5f) * size.width
                    val sheenLeft = (originPx.x + sweepOffset - size.width * 0.30f).coerceAtLeast(0f)
                    val sheenRight = (originPx.x + sweepOffset + size.width * 0.30f).coerceAtMost(size.width)
                    if (sheenRight > sheenLeft) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = (if (isLight) 0.45f else 0.30f) * alpha),
                                    songAccent.copy(alpha = (if (isLight) 0.35f else 0.25f) * alpha),
                                    Color.Transparent
                                ),
                                start = Offset(sheenLeft, 0f),
                                end = Offset(sheenRight, size.height)
                            ),
                            topLeft = Offset(0f, 0f),
                            size = size
                        )
                    }
                }

                // 3. Expanding Concentric Chromatic Glass Ripple Ring
                if (currentRadius > 4f && alpha > 0.005f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                songAccent.copy(alpha = (if (isLight) 0.25f else 0.30f) * alpha),
                                songAccent.copy(alpha = (if (isLight) 0.08f else 0.12f) * alpha),
                                Color.Transparent
                            ),
                            center = originPx,
                            radius = (currentRadius * 1.15f).coerceAtLeast(10f)
                        ),
                        center = originPx,
                        radius = (currentRadius * 1.15f).coerceAtLeast(10f)
                    )

                    val strokeWidth = (4.0f * (1f - waveProgress.value * 0.5f)).coerceAtLeast(1.5f)
                    drawCircle(
                        color = Color.White.copy(alpha = (if (isLight) 0.85f else 0.70f) * alpha),
                        center = originPx,
                        radius = currentRadius,
                        style = Stroke(width = strokeWidth)
                    )
                }

                // 4. Top-edge glass bevel refraction streak (kilatan cahaya pada sudut atas kaca)
                if (alpha > 0.005f) {
                    val streakHalfWidth = size.width * (0.20f + 0.50f * waveProgress.value)
                    val streakLeft = (originPx.x - streakHalfWidth).coerceAtLeast(0f)
                    val streakRight = (originPx.x + streakHalfWidth).coerceAtMost(size.width)
                    if (streakRight > streakLeft) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.3f to songAccent.copy(alpha = (if (isLight) 0.65f else 0.55f) * alpha),
                                    0.5f to Color.White.copy(alpha = (if (isLight) 0.95f else 0.85f) * alpha),
                                    0.7f to songAccent.copy(alpha = (if (isLight) 0.65f else 0.55f) * alpha),
                                    1.0f to Color.Transparent
                                ),
                                startX = streakLeft,
                                endX = streakRight
                            ),
                            start = Offset(streakLeft, 1f),
                            end = Offset(streakRight, 1f),
                            strokeWidth = 3f
                        )
                    }
                }
            }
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
                    // Cover art di kiri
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (isGlassEnabled) {
                                        Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(songAccent.copy(alpha = if (isLight) 0.16f else 0.22f))
                                            .border(1.dp, Color.White.copy(alpha = if (isLight) 0.55f else 0.28f), RoundedCornerShape(percent = 50))
                                    } else Modifier
                                )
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
                    .height(62.dp)
                    .padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainNavTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val isJustClicked = tab == lastClickedTab && flashAlpha.value > 0.01f
                    val activeTabColor = if (isGlassEnabled) songAccent else KanaTheme.colors.accent
                    val inactiveTabColor = if (isGlassEnabled) {
                        if (isLight) Color(0xFF4A5064).copy(alpha = 0.70f) else Color(0xFFA5ACBF).copy(alpha = 0.65f)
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
                    val baseTabScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "NavTabSelectionScale"
                    )

                    val dynamicScale = if (tab == lastClickedTab) tabPopScale.value else 1.0f
                    val dynamicOffsetY = if (tab == lastClickedTab) tabPopOffsetY.value else 0f

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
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
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        // Pop-up illuminated glowing pill behind active / clicked tab (hanya ada di glass theme)
                        if (isGlassEnabled && (isSelected || isJustClicked)) {
                            val pillAlpha by animateFloatAsState(
                                targetValue = if (isSelected) 1f else flashAlpha.value,
                                animationSpec = tween(180),
                                label = "PillAlpha"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(50.dp)
                                    .graphicsLayer { alpha = pillAlpha }
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                songAccent.copy(alpha = if (isLight) 0.22f else 0.28f),
                                                songAccent.copy(alpha = if (isLight) 0.08f else 0.12f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isLight) 0.65f else 0.38f),
                                                songAccent.copy(alpha = 0.45f),
                                                Color.Transparent
                                            )
                                        ),
                                        shape = RoundedCornerShape(22.dp)
                                    )
                            )
                        }

                        Column(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = itemScale * baseTabScale * dynamicScale
                                    scaleY = itemScale * baseTabScale * dynamicScale
                                    translationY = dynamicOffsetY * density.density
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                painter = painterResource(id = tab.iconRes),
                                contentDescription = stringResource(id = tab.titleRes),
                                tint = animatedTint,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(2.5.dp))
                            Text(
                                text = stringResource(id = tab.titleRes),
                                style = KanaTheme.typography.caption.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 14.sp,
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
}
