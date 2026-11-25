package com.kana.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import com.kana.settings.AppearanceMode
import com.kana.ui.theme.Glassmorphism
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.ThumbnailLoader
import com.kana.settings.CornerStyle
import com.kana.settings.MiniPlayerStyle
import com.kana.settings.NowPlayingCoverStyle
import com.kana.ui.nowplaying.MorphPart
import com.kana.ui.nowplaying.PlayerMorphAnchors
import com.kana.ui.nowplaying.VinylCover
import com.kana.ui.nowplaying.morphMini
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

private val DurationBarShape = RoundedCornerShape(percent = 50)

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
    miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.BANNER,
    coverStyle: NowPlayingCoverStyle = NowPlayingCoverStyle.CARD,
    cornerStyle: CornerStyle = CornerStyle.ROUNDED_PILL,
    hazeState: HazeState? = null,
    morphAnchors: PlayerMorphAnchors? = null,
    modifier: Modifier = Modifier
) {
    val navShape = remember(cornerStyle) { RoundedCornerShape(cornerStyle.cornerRadiusDp.dp) }
    val haptic = LocalHapticFeedback.current
    val isLight = KanaTheme.colors.isLight
    val surfaceColor = KanaTheme.colors.surface
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 36.dp.toPx() }
    val miniDragOffsetX = remember { Animatable(0f) }
    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    var isDragConsumed by remember { mutableStateOf(false) }

    var coverBitmap by remember(trackArtworkUri, backgroundCoverBitmap) {
        mutableStateOf(backgroundCoverBitmap ?: thumbnailLoader?.getCachedThumbnail(trackArtworkUri, 400))
    }

    LaunchedEffect(trackArtworkUri, backgroundCoverBitmap) {
        if (backgroundCoverBitmap != null) {
            coverBitmap = backgroundCoverBitmap
        } else if (trackArtworkUri != null && thumbnailLoader != null) {
            val cached = thumbnailLoader.getCachedThumbnail(trackArtworkUri, 400)
            if (cached != null) {
                coverBitmap = cached
            } else if (!thumbnailLoader.isFailed(trackArtworkUri, 400)) {
                coverBitmap = thumbnailLoader.loadThumbnail(trackArtworkUri, 400)
            } else {
                coverBitmap = null
            }
        } else {
            coverBitmap = null
        }
    }

    val isKawaii = KanaTheme.isKawaiiPop
    val appearanceMode = KanaTheme.mode
    val outlineColor = KanaTheme.colors.outline
    val onBackgroundColor = KanaTheme.colors.onBackground

    // Border modifier
    val navBorderModifier = remember(isKawaii, isGlassEnabled, isLight, songAccent, navShape, outlineColor) {
        when {
            isKawaii -> Modifier.border(2.5.dp, com.kana.ui.theme.KawaiiColors.Navy, navShape)
            isGlassEnabled -> Modifier.border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = if (isLight) {
                        listOf(
                            Color.White.copy(alpha = 0.90f),
                            songAccent.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.15f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.45f),
                            songAccent.copy(alpha = 0.35f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    }
                ),
                shape = navShape
            )
            else -> Modifier.border(
                width = 1.dp,
                color = if (isLight) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.08f),
                shape = navShape
            )
        }
    }

    val backgroundBrush = remember(isKawaii, isGlassEnabled, isLight, appearanceMode, surfaceColor, hazeState != null) {
        when {
            isKawaii -> SolidColor(com.kana.ui.theme.KawaiiColors.Cream)
            isGlassEnabled -> {
                if (hazeState != null) {
                    // Subtle gradient sheen over the frosted glass
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isLight) 0.22f else 0.08f),
                            Color.Transparent
                        )
                    )
                } else {
                    if (isLight) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.92f),
                                Color(0xFFF2F5FB).copy(alpha = 0.84f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF161928).copy(alpha = 0.90f),
                                Color(0xFF0C0E18).copy(alpha = 0.84f)
                            )
                        )
                    }
                }
            }
            else -> SolidColor(
                when {
                    isLight -> surfaceColor
                    appearanceMode == AppearanceMode.DARK || appearanceMode == AppearanceMode.AMOLED -> Color(0xFF0A0B0F)
                    else -> surfaceColor
                }
            )
        }
    }

    val placeholderBrush = remember(songAccent, isLight) {
        Brush.horizontalGradient(
            listOf(
                songAccent.copy(alpha = 0.45f),
                if (isLight) Color(0xFFDFE6F2) else Color(0xFF1E2336)
            )
        )
    }

    val navHazeModifier = if (isGlassEnabled && hazeState != null) {
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = Glassmorphism.iosFrostedGlass(
                isLight = isLight,
                accentColor = songAccent,
                blurRadius = 36.dp,
                noiseFactor = 0.12f
            )
        )
    } else Modifier

    val bannerScrimBrush = remember(isLight) {
        if (isLight) {
            Brush.horizontalGradient(
                0.0f to Color.White.copy(alpha = 0.94f),
                0.42f to Color.White.copy(alpha = 0.80f),
                0.70f to Color.White.copy(alpha = 0.35f),
                1.0f to Color.White.copy(alpha = 0.05f)
            )
        } else {
            Brush.horizontalGradient(
                0.0f to Color.Black.copy(alpha = 0.88f),
                0.40f to Color.Black.copy(alpha = 0.72f),
                0.68f to Color.Black.copy(alpha = 0.35f),
                1.0f to Color.Black.copy(alpha = 0.12f)
            )
        }
    }

    val bannerVignetteBrush = remember(isLight) {
        if (isLight) {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.65f to Color.Transparent,
                1.0f to Color.White.copy(alpha = 0.35f)
            )
        } else {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.65f to Color.Transparent,
                1.0f to Color.Black.copy(alpha = 0.45f)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(
                elevation = when {
                    isKawaii -> 10.dp
                    isGlassEnabled -> 14.dp
                    else -> 8.dp
                },
                shape = navShape,
                spotColor = when {
                    isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.45f)
                    isGlassEnabled -> if (isLight) songAccent.copy(alpha = 0.20f) else songAccent.copy(alpha = 0.35f)
                    else -> Color.Black.copy(alpha = if (isLight) 0.10f else 0.35f)
                }
            )
            .clip(navShape)
            .then(if (!isKawaii) navHazeModifier else Modifier)
            .then(navBorderModifier)
            .background(backgroundBrush)
    ) {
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (miniPlayerStyle == MiniPlayerStyle.BANNER) 66.dp else 58.dp)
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
                ) {
                    if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                        // Layer 1: Full-Bleed Cover Art Banner
                        // Dalam mode BANNER + CARD, rasio banner lebar penuh (bukan 1:1) sehingga
                        // morph cover tidak dipakai agar kartu tidak membesar melampaui lebar layar.
                        if (coverBitmap != null) {
                            Image(
                                bitmap = coverBitmap!!.asImageBitmap(),
                                contentDescription = "Cover Art Banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            // Gradient placeholder jika belum ada cover
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(placeholderBrush)
                            )
                        }

                        // Layer 2: Scrim Gradient Horizontal (Menjaga keterbacaan teks tanpa menutupi cover sepenuhnya)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bannerScrimBrush)
                        )

                        // Layer 3: Vignette vertikal halus di bagian bawah agar menyatu mulus dengan dock
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bannerVignetteBrush)
                        )

                        // Layer 4: Foreground Content (Tombol Play/Pause lingkaran di kiri, Judul + Artis rata kiri, Vinyl di kanan jika gaya VINYL)
                        val bannerPlayBg = when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Pink
                            isLight -> Color.White.copy(alpha = 0.88f)
                            else -> Color.Black.copy(alpha = 0.35f)
                        }
                        val bannerPlayBorder = when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
                            isLight -> Color.Black.copy(alpha = 0.12f)
                            else -> Color.White.copy(alpha = 0.48f)
                        }
                        val bannerPlayTint = when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
                            isLight -> if (isGlassEnabled) songAccent else KanaTheme.colors.onBackground
                            else -> Color.White
                        }
                        val bannerTitleColor = when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
                            isLight -> KanaTheme.colors.onBackground
                            else -> Color.White
                        }
                        val bannerArtistColor = when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.75f)
                            isLight -> KanaTheme.colors.onBackground.copy(alpha = 0.75f)
                            else -> Color.White.copy(alpha = 0.78f)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 14.dp,
                                    end = if (coverStyle == NowPlayingCoverStyle.VINYL) 12.dp else 16.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tombol Circular Play / Pause di kiri dengan outline transparan dan backdrop adaptif
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(bannerPlayBg)
                                    .border(
                                        width = 1.2.dp,
                                        color = bannerPlayBorder,
                                        shape = CircleShape
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onPlayPause
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = bannerPlayTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Info Lagu (Judul & Artis adaptif terang/gelap, rata kiri)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = trackTitle ?: stringResource(id = R.string.no_track_selected),
                                    style = KanaTheme.typography.titleItem.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        letterSpacing = 0.15.sp
                                    ),
                                    color = bannerTitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.morphMini(morphAnchors, MorphPart.Title)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = trackArtist ?: stringResource(id = R.string.unknown_artist),
                                    style = KanaTheme.typography.caption.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal
                                    ),
                                    color = bannerArtistColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.morphMini(morphAnchors, MorphPart.Artist)
                                )
                            }

                            // Jika gaya cover VINYL, tampilkan piringan hitam di sebelah kanan dengan aspect ratio 1:1 untuk morph
                            if (coverStyle == NowPlayingCoverStyle.VINYL) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .aspectRatio(1f)
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = CircleShape,
                                            spotColor = Color.Black.copy(alpha = 0.45f)
                                        )
                                        .morphMini(morphAnchors, MorphPart.Cover),
                                    contentAlignment = Alignment.Center
                                ) {
                                    VinylCover(
                                        bitmap = coverBitmap,
                                        rotationDegrees = morphAnchors?.vinylRotationDegrees ?: 0f,
                                        isMini = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    } else {
                        // Gaya Kapsul Klasik (Classic Compact Row)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (coverStyle == NowPlayingCoverStyle.VINYL) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .aspectRatio(1f)
                                        .shadow(
                                            elevation = 6.dp,
                                            shape = CircleShape,
                                            spotColor = Color.Black.copy(alpha = 0.45f)
                                        )
                                        .morphMini(morphAnchors, MorphPart.Cover),
                                    contentAlignment = Alignment.Center
                                ) {
                                    VinylCover(
                                        bitmap = coverBitmap,
                                        rotationDegrees = morphAnchors?.vinylRotationDegrees ?: 0f,
                                        isMini = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                CoverArt(
                                    artworkUri = trackArtworkUri,
                                    thumbnailLoader = thumbnailLoader,
                                    cornerRadius = (cornerStyle.cornerRadiusDp / 2).coerceAtLeast(8).dp,
                                    sizeDp = 48,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .aspectRatio(1f)
                                        .morphMini(morphAnchors, MorphPart.Cover)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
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
                                    modifier = Modifier.morphMini(morphAnchors, MorphPart.Title)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = trackArtist ?: stringResource(id = R.string.unknown_artist),
                                    style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                                    color = KanaTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.morphMini(morphAnchors, MorphPart.Artist)
                                )
                            }

                            // Tombol Play / Pause bundar
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isGlassEnabled) songAccent.copy(alpha = if (isLight) 0.16f else 0.22f)
                                        else KanaTheme.colors.surfaceElevated
                                    )
                                    .border(
                                        1.dp,
                                        if (isGlassEnabled) Color.White.copy(alpha = if (isLight) 0.55f else 0.28f) else KanaTheme.colors.outline,
                                        CircleShape
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onPlayPause
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = if (isGlassEnabled) songAccent else KanaTheme.colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onNext
                                    ),
                                contentAlignment = Alignment.Center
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
                }

                // --- 2. Bar Durasi di antara Menu & MiniPlayer (Lebar penuh berjarak 16dp kiri kanan, tinggi 2.5dp) ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp)
                        .height(if (isKawaii) 3.5.dp else 2.5.dp)
                        .clip(DurationBarShape)
                        .background(
                            when {
                                isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.15f)
                                isGlassEnabled -> if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
                                else -> if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.14f)
                            }
                        )
                ) {
                    if (progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = progressFraction.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(DurationBarShape)
                                .background(
                                    when {
                                        isKawaii -> com.kana.ui.theme.KawaiiColors.Pink
                                        isGlassEnabled -> songAccent
                                        else -> KanaTheme.colors.accent
                                    }
                                )
                        )
                    }
                }
            }

            // --- 3. Menu Navigasi Bawah (Tabs) ---
            val navTabs = MainNavTab.entries
            val selectedIndex = navTabs.indexOf(selectedTab).coerceAtLeast(0)
            val animatedTabIndex by animateFloatAsState(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "NavIndicatorSlide"
            )
            val slideTravel = abs(selectedIndex - animatedTabIndex).coerceIn(0f, 1.2f)
            val isMonochromeDomeStyle = !isKawaii && !isGlassEnabled
            val nonGlassActiveColor = remember(isLight, appearanceMode, onBackgroundColor) {
                when {
                    appearanceMode == AppearanceMode.LIGHT -> Color(0xFF111318)
                    appearanceMode == AppearanceMode.DARK || appearanceMode == AppearanceMode.AMOLED -> Color.White
                    else -> onBackgroundColor
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                // Indikator geser antar tab (sliding dome untuk non-glass, sliding pill untuk glass/kawaii)
                if (isMonochromeDomeStyle) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp)
                    ) {
                        val slotWidth = size.width / navTabs.size
                        val centerX = slotWidth * (animatedTabIndex + 0.5f)
                        val stretchX = 1f + (slideTravel.coerceAtMost(1f) * 0.36f)
                        val domeRadius = 32.dp.toPx()
                        val peekHeight = 7.dp.toPx() * (1f - slideTravel.coerceAtMost(1f) * 0.16f)

                        scale(
                            scaleX = stretchX,
                            scaleY = 1f,
                            pivot = Offset(centerX, size.height)
                        ) {
                            drawCircle(
                                color = nonGlassActiveColor,
                                radius = domeRadius,
                                center = Offset(centerX, size.height + domeRadius - peekHeight)
                            )
                        }
                    }
                } else {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val slotWidth = maxWidth / navTabs.size
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((slotWidth.toPx() * animatedTabIndex).roundToInt(), 0) }
                                .width(slotWidth)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isKawaii) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(com.kana.ui.theme.KawaiiColors.PinkSoft)
                                        .border(
                                            width = 1.5.dp,
                                            color = com.kana.ui.theme.KawaiiColors.Navy,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                )
                            } else if (isGlassEnabled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.88f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(20.dp))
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
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 4.dp,
                            end = 4.dp,
                            bottom = if (isMonochromeDomeStyle) 4.dp else 0.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navTabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val activeTabColor = when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Navy
                            isGlassEnabled -> songAccent
                            else -> nonGlassActiveColor
                        }
                        val inactiveTabColor = when {
                            isKawaii -> com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.55f)
                            isGlassEnabled -> if (isLight) Color(0xFF4A5064).copy(alpha = 0.70f) else Color(0xFFA5ACBF).copy(alpha = 0.65f)
                            else -> nonGlassActiveColor.copy(alpha = 0.40f)
                        }

                        val animatedTint by animateColorAsState(
                            targetValue = if (isSelected) activeTabColor else inactiveTabColor,
                            animationSpec = tween(durationMillis = 200),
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
                            targetValue = if (isSelected) 1.08f else 0.98f,
                            animationSpec = spring(
                                dampingRatio = 0.68f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "NavTabSelectionScale"
                        )
                        val tabLiftDp by animateDpAsState(
                            targetValue = if (isMonochromeDomeStyle && isSelected) (-1.5).dp else 0.dp,
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "NavTabLift"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isSelected) {
                                            onTabReselected?.invoke(tab)
                                        } else {
                                            onTabSelected(tab)
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = tab.iconRes),
                                contentDescription = stringResource(id = tab.titleRes),
                                tint = animatedTint,
                                modifier = Modifier
                                    .size(if (isMonochromeDomeStyle) 24.dp else 25.dp)
                                    .graphicsLayer {
                                        scaleX = itemScale * baseTabScale
                                        scaleY = itemScale * baseTabScale
                                        translationY = tabLiftDp.toPx()
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
