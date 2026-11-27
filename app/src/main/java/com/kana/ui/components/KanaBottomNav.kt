package com.kana.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.translate
import com.kana.settings.AppearanceMode
import com.kana.ui.theme.Glassmorphism
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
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
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.CartoonVinyl
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.drawCartoonOutline
import com.kana.ui.theme.stickerOutline
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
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

@Immutable
data class MiniTrackInfo(
    val artworkUri: Uri?,
    val title: String?,
    val artist: String?
)

@Immutable
private data class ResolvedMiniSlide(
    val key: String,
    val title: String?,
    val artist: String?,
    val artworkUri: Uri?,
    val bitmap: Bitmap?
)

private data class ActiveMiniTransition(
    val outgoing: ResolvedMiniSlide,
    val incoming: ResolvedMiniSlide,
    val direction: Int // +1 = Next (incoming enters from right), -1 = Prev (incoming enters from left)
)

private enum class MiniDragAxis { NONE, HORIZONTAL, VERTICAL }

private fun dampedOverdrag(progress: Float, maxProgress: Float = 0.16f): Float =
    maxProgress * (1f - exp(-progress.coerceAtLeast(0f) * 3.8f))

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
    prevTrack: MiniTrackInfo? = null,
    nextTrack: MiniTrackInfo? = null,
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
    val maxLiftPx = with(density) { 10.dp.toPx() }
    val slideProgress = remember { Animatable(0f) } // 0 = rest, -1 = next, +1 = prev
    val miniLiftY = remember { Animatable(0f) }
    var miniWidthPx by remember { mutableFloatStateOf(0f) }
    var isHorizontalDragging by remember { mutableStateOf(false) }
    var activeTransition by remember { mutableStateOf<ActiveMiniTransition?>(null) }
    var pendingManualTargetKey by remember { mutableStateOf<String?>(null) }
    var lastSettledSlide by remember { mutableStateOf<ResolvedMiniSlide?>(null) }
    var lastKnownPrevKey by remember { mutableStateOf<String?>(null) }
    var lastKnownNextKey by remember { mutableStateOf<String?>(null) }
    var transitionJob by remember { mutableStateOf<Job?>(null) }

    val vinylRotationProvider = remember(morphAnchors) {
        { morphAnchors?.vinylRotationDegrees ?: 0f }
    }

    var coverBitmap by remember(trackArtworkUri, backgroundCoverBitmap) {
        mutableStateOf(
            if (trackArtworkUri == null) null
            else thumbnailLoader?.getCachedThumbnail(trackArtworkUri, 320) ?: backgroundCoverBitmap
        )
    }
    var prevBitmap by remember(prevTrack?.artworkUri) {
        mutableStateOf(prevTrack?.artworkUri?.let { thumbnailLoader?.getCachedThumbnail(it, 320) })
    }
    var nextBitmap by remember(nextTrack?.artworkUri) {
        mutableStateOf(nextTrack?.artworkUri?.let { thumbnailLoader?.getCachedThumbnail(it, 320) })
    }

    LaunchedEffect(trackArtworkUri, backgroundCoverBitmap) {
        if (trackArtworkUri == null) {
            coverBitmap = null
        } else {
            val cached = thumbnailLoader?.getCachedThumbnail(trackArtworkUri, 320)
            if (cached != null) {
                coverBitmap = cached
            } else if (backgroundCoverBitmap != null) {
                coverBitmap = backgroundCoverBitmap
            } else if (thumbnailLoader != null && !thumbnailLoader.isFailed(trackArtworkUri, 320)) {
                coverBitmap = thumbnailLoader.loadThumbnail(trackArtworkUri, 320)
            } else {
                coverBitmap = null
            }
        }
    }

    LaunchedEffect(prevTrack?.artworkUri) {
        val uri = prevTrack?.artworkUri
        if (uri != null && thumbnailLoader != null) {
            val cached = thumbnailLoader.getCachedThumbnail(uri, 320)
            prevBitmap = if (cached != null) {
                cached
            } else if (!thumbnailLoader.isFailed(uri, 320)) {
                thumbnailLoader.loadThumbnail(uri, 320)
            } else null
        } else {
            prevBitmap = null
        }
    }

    LaunchedEffect(nextTrack?.artworkUri) {
        val uri = nextTrack?.artworkUri
        if (uri != null && thumbnailLoader != null) {
            val cached = thumbnailLoader.getCachedThumbnail(uri, 320)
            nextBitmap = if (cached != null) {
                cached
            } else if (!thumbnailLoader.isFailed(uri, 320)) {
                thumbnailLoader.loadThumbnail(uri, 320)
            } else null
        } else {
            nextBitmap = null
        }
    }

    val currentKey = remember(trackArtworkUri, trackTitle, trackArtist) {
        "${trackArtworkUri?.toString().orEmpty()}|${trackTitle.orEmpty()}|${trackArtist.orEmpty()}"
    }
    val latestCurrentKey by rememberUpdatedState(currentKey)

    val currentSlide = remember(currentKey, trackTitle, trackArtist, trackArtworkUri, coverBitmap) {
        ResolvedMiniSlide(
            key = currentKey,
            title = trackTitle,
            artist = trackArtist,
            artworkUri = trackArtworkUri,
            bitmap = coverBitmap
        )
    }
    val prevSlide = remember(prevTrack, prevBitmap) {
        prevTrack?.let {
            ResolvedMiniSlide(
                key = "${it.artworkUri?.toString().orEmpty()}|${it.title.orEmpty()}|${it.artist.orEmpty()}",
                title = it.title,
                artist = it.artist,
                artworkUri = it.artworkUri,
                bitmap = prevBitmap
            )
        }
    }
    val nextSlide = remember(nextTrack, nextBitmap) {
        nextTrack?.let {
            ResolvedMiniSlide(
                key = "${it.artworkUri?.toString().orEmpty()}|${it.title.orEmpty()}|${it.artist.orEmpty()}",
                title = it.title,
                artist = it.artist,
                artworkUri = it.artworkUri,
                bitmap = nextBitmap
            )
        }
    }

    // Keep settled snapshot & neighbor keys up-to-date while idle
    LaunchedEffect(currentSlide, prevSlide?.key, nextSlide?.key, activeTransition, isHorizontalDragging, hasTrack) {
        if (!hasTrack) {
            lastSettledSlide = null
            lastKnownPrevKey = null
            lastKnownNextKey = null
        } else if (activeTransition == null && !isHorizontalDragging) {
            lastSettledSlide = currentSlide
            lastKnownPrevKey = prevSlide?.key
            lastKnownNextKey = nextSlide?.key
        }
    }

    // If incoming bitmap finishes decoding mid-transition, patch it in immediately
    LaunchedEffect(coverBitmap, currentKey) {
        val currentTrans = activeTransition
        if (currentTrans != null && currentTrans.incoming.key == currentKey && coverBitmap != null && currentTrans.incoming.bitmap == null) {
            activeTransition = currentTrans.copy(incoming = currentTrans.incoming.copy(bitmap = coverBitmap))
        }
    }

    // Smooth slide animation when track changes externally (Next button tap, auto-advance, queue pick)
    LaunchedEffect(currentKey, hasTrack) {
        if (!hasTrack) {
            transitionJob?.cancel()
            activeTransition = null
            pendingManualTargetKey = null
            slideProgress.snapTo(0f)
            return@LaunchedEffect
        }

        if (morphAnchors?.sheetOpen == true) {
            transitionJob?.cancel()
            activeTransition = null
            pendingManualTargetKey = null
            slideProgress.snapTo(0f)
            lastSettledSlide = currentSlide
            lastKnownPrevKey = prevSlide?.key
            lastKnownNextKey = nextSlide?.key
            return@LaunchedEffect
        }

        if (pendingManualTargetKey == currentKey) {
            pendingManualTargetKey = null
            lastSettledSlide = currentSlide
            lastKnownPrevKey = prevSlide?.key
            lastKnownNextKey = nextSlide?.key
            return@LaunchedEffect
        }

        val outgoing = activeTransition?.incoming ?: lastSettledSlide
        if (outgoing != null && outgoing.key != currentKey && !isHorizontalDragging) {
            val direction = when (currentKey) {
                lastKnownPrevKey -> -1
                lastKnownNextKey -> 1
                else -> 1
            }
            transitionJob?.cancel()
            val incomingBitmap = coverBitmap
                ?: thumbnailLoader?.getCachedThumbnail(trackArtworkUri, 320)
            activeTransition = ActiveMiniTransition(
                outgoing = outgoing,
                incoming = currentSlide.copy(bitmap = incomingBitmap),
                direction = direction
            )
            slideProgress.snapTo(0f)
            val targetP = if (direction == 1) -1f else 1f
            try {
                slideProgress.animateTo(
                    targetValue = targetP,
                    animationSpec = tween(
                        durationMillis = 260,
                        easing = CubicBezierEasing(0.18f, 0.90f, 0.28f, 1.0f)
                    )
                )
            } finally {
                lastSettledSlide = currentSlide
                lastKnownPrevKey = prevSlide?.key
                lastKnownNextKey = nextSlide?.key
                activeTransition = null
                slideProgress.snapTo(0f)
            }
        } else if (activeTransition == null) {
            lastSettledSlide = currentSlide
        }
    }

    // Synchronous pre-frame detection of external track changes so Frame N never flashes the new track at 0f
    val pendingAutoTransition = remember(
        activeTransition,
        hasTrack,
        morphAnchors?.sheetOpen,
        isHorizontalDragging,
        pendingManualTargetKey,
        currentKey,
        lastSettledSlide,
        currentSlide,
        lastKnownPrevKey,
        lastKnownNextKey
    ) {
        if (activeTransition == null &&
            hasTrack &&
            morphAnchors?.sheetOpen != true &&
            !isHorizontalDragging &&
            pendingManualTargetKey != currentKey &&
            lastSettledSlide != null &&
            lastSettledSlide!!.key != currentKey
        ) {
            val dir = when (currentKey) {
                lastKnownPrevKey -> -1
                lastKnownNextKey -> 1
                else -> 1
            }
            ActiveMiniTransition(
                outgoing = lastSettledSlide!!,
                incoming = currentSlide,
                direction = dir
            )
        } else null
    }

    val isKawaii = KanaTheme.isKawaiiPop
    val appearanceMode = KanaTheme.mode
    val outlineColor = KanaTheme.colors.outline
    val onBackgroundColor = KanaTheme.colors.onBackground

    // Border modifier
    val navBorderModifier = remember(isKawaii, isGlassEnabled, isLight, songAccent, navShape, outlineColor) {
        when {
            isKawaii -> Modifier.border(BerryPopTokens.StrokeWidth, BerryPopTokens.Ink, navShape)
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
            isKawaii -> SolidColor(BerryPopTokens.Paper)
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

    val placeholderBrush = remember(songAccent, isLight, isKawaii, scrimBaseColor) {
        if (isKawaii) {
            Brush.horizontalGradient(
                listOf(
                    BerryPopTokens.Blush,
                    BerryPopTokens.Paper
                )
            )
        } else {
            Brush.horizontalGradient(
                listOf(
                    songAccent.copy(alpha = 0.42f),
                    scrimBaseColor
                )
            )
        }
    }

    val navHazeModifier = if (isGlassEnabled && hazeState != null) {
        Modifier.hazeBlur(
            input = HazeInput.Sources(hazeState),
            style = Glassmorphism.iosFrostedGlass(
                isLight = isLight,
                accentColor = songAccent,
                blurRadius = 40.dp,
                noiseFactor = 0.08f,
                tintAlphaOverride = if (isLight) 0.72f else 0.68f
            )
        )
    } else Modifier

    val bannerScrimBrush = remember(scrimBaseColor, isLight, isGlassEnabled, isKawaii) {
        if (isLight) {
            val softGlass = isGlassEnabled && !isKawaii
            Brush.horizontalGradient(
                0.0f to scrimBaseColor.copy(alpha = if (softGlass) 0.90f else 0.94f),
                0.42f to scrimBaseColor.copy(alpha = if (softGlass) 0.72f else 0.80f),
                0.70f to scrimBaseColor.copy(alpha = if (softGlass) 0.28f else 0.35f),
                1.0f to scrimBaseColor.copy(alpha = if (softGlass) 0.04f else 0.05f)
            )
        } else {
            Brush.horizontalGradient(
                0.0f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.84f else 0.90f),
                0.40f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.64f else 0.74f),
                0.68f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.28f else 0.36f),
                1.0f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.08f else 0.12f)
            )
        }
    }

    val bannerVignetteBrush = remember(scrimBaseColor, isLight, isGlassEnabled, isKawaii) {
        miniBannerVignetteBrush(
            isLight = isLight,
            isGlassEnabled = isGlassEnabled,
            isKawaii = isKawaii,
            scrimBaseColor = scrimBaseColor
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .graphicsLayer {
                val lift = miniLiftY.value
                if (lift != 0f) {
                    translationY = lift
                    val frac = (-lift / maxLiftPx).coerceIn(0f, 1f)
                    val s = 1f + frac * 0.012f
                    scaleX = s
                    scaleY = s
                }
            }
            .then(
                if (isKawaii) {
                    Modifier.drawBehind {
                        val outline = navShape.createOutline(size, layoutDirection, this)
                        val o = BerryPopTokens.ShadowOffset.toPx()
                        translate(o, o) { drawCartoonOutline(outline, BerryPopTokens.Ink) }
                    }
                } else {
                    Modifier.shadow(
                        elevation = if (isGlassEnabled) 14.dp else 8.dp,
                        shape = navShape,
                        spotColor = when {
                            isGlassEnabled -> if (isLight) songAccent.copy(alpha = 0.20f) else songAccent.copy(alpha = 0.35f)
                            else -> Color.Black.copy(alpha = if (isLight) 0.10f else 0.35f)
                        }
                    )
                }
            )
            .clip(navShape)
            .then(if (!isKawaii) navHazeModifier else Modifier)
            .then(navBorderModifier)
            .background(backgroundBrush)
    ) {
        if (isGlassEnabled && !isKawaii) {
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
                                Color.White.copy(alpha = if (isLight) 0.95f else 0.48f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // --- 1. Bagian MiniPlayer (Menyatu di bagian atas dock) ---
            if (hasTrack) {
                val showNextNeighbor by remember(activeTransition, nextSlide) {
                    derivedStateOf { activeTransition == null && nextSlide != null && slideProgress.value < -0.001f }
                }
                val showPrevNeighbor by remember(activeTransition, prevSlide) {
                    derivedStateOf { activeTransition == null && prevSlide != null && slideProgress.value > 0.001f }
                }

                val latestCurrentSlide by rememberUpdatedState(currentSlide)
                val latestPrevSlide by rememberUpdatedState(prevSlide)
                val latestNextSlide by rememberUpdatedState(nextSlide)
                val latestMiniWidthPx by rememberUpdatedState(miniWidthPx)
                val latestOnNext by rememberUpdatedState(onNext)
                val latestOnPrevious by rememberUpdatedState(onPrevious)
                val latestOnMiniPlayerClick by rememberUpdatedState(onMiniPlayerClick)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (miniPlayerStyle == MiniPlayerStyle.BANNER) 66.dp else 62.dp)
                        .morphMini(morphAnchors, MorphPart.Container)
                        .clipToBounds()
                        .onSizeChanged { miniWidthPx = it.width.toFloat() }
                        .pointerInput(hasTrack, miniPlayerStyle) {
                            val velocityTracker = VelocityTracker()
                            var dragAxis = MiniDragAxis.NONE
                            var totalX = 0f
                            var totalY = 0f
                            var lockOriginX = 0f
                            var lockOriginY = 0f
                            var isUpTriggered = false

                            detectDragGestures(
                                onDragStart = {
                                    velocityTracker.resetTracking()
                                    dragAxis = MiniDragAxis.NONE
                                    totalX = 0f
                                    totalY = 0f
                                    lockOriginX = 0f
                                    lockOriginY = 0f
                                    isUpTriggered = false
                                    if (activeTransition != null) {
                                        val previousIncoming = activeTransition?.incoming
                                        transitionJob?.cancel()
                                        activeTransition = null
                                        if (previousIncoming != null && latestCurrentKey == previousIncoming.key) {
                                            pendingManualTargetKey = null
                                            lastSettledSlide = previousIncoming
                                        }
                                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            slideProgress.snapTo(0f)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val velocity = velocityTracker.calculateVelocity()
                                    when (dragAxis) {
                                        MiniDragAxis.VERTICAL -> {
                                            val swipeUpThreshold = with(density) { 28.dp.toPx() }
                                            if (!isUpTriggered && (totalY < -swipeUpThreshold || (velocity.y < -650f && totalY < -12f))) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                latestOnMiniPlayerClick()
                                            }
                                            scope.launch {
                                                miniLiftY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMedium
                                                    )
                                                )
                                            }
                                        }
                                        MiniDragAxis.HORIZONTAL -> {
                                            val currentP = slideProgress.value
                                            val vx = velocity.x
                                            val activeNow = latestCurrentSlide
                                            val targetNext = latestNextSlide
                                            val targetPrev = latestPrevSlide

                                            if (targetNext != null && (currentP < -0.18f || (vx < -380f && currentP < -0.02f))) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                pendingManualTargetKey = targetNext.key
                                                activeTransition = ActiveMiniTransition(
                                                    outgoing = activeNow,
                                                    incoming = targetNext,
                                                    direction = 1
                                                )
                                                isHorizontalDragging = false
                                                latestOnNext()
                                                transitionJob?.cancel()
                                                transitionJob = scope.launch {
                                                    val remaining = (1f + currentP).coerceIn(0.15f, 1f)
                                                    val duration = (remaining * 220f).roundToInt().coerceIn(90, 220)
                                                    slideProgress.animateTo(
                                                        targetValue = -1f,
                                                        animationSpec = tween(
                                                            durationMillis = duration,
                                                            easing = CubicBezierEasing(0.18f, 0.90f, 0.28f, 1.0f)
                                                        )
                                                    )
                                                    var waited = 0
                                                    while (latestCurrentKey != targetNext.key && waited < 450) {
                                                        delay(16L)
                                                        waited += 16
                                                    }
                                                    if (latestCurrentKey == targetNext.key) {
                                                        lastSettledSlide = latestCurrentSlide
                                                    }
                                                    pendingManualTargetKey = null
                                                    activeTransition = null
                                                    slideProgress.snapTo(0f)
                                                }
                                            } else if (targetPrev != null && (currentP > 0.18f || (vx > 380f && currentP > 0.02f))) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                pendingManualTargetKey = targetPrev.key
                                                activeTransition = ActiveMiniTransition(
                                                    outgoing = activeNow,
                                                    incoming = targetPrev,
                                                    direction = -1
                                                )
                                                isHorizontalDragging = false
                                                latestOnPrevious()
                                                transitionJob?.cancel()
                                                transitionJob = scope.launch {
                                                    val remaining = (1f - currentP).coerceIn(0.15f, 1f)
                                                    val duration = (remaining * 220f).roundToInt().coerceIn(90, 220)
                                                    slideProgress.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(
                                                            durationMillis = duration,
                                                            easing = CubicBezierEasing(0.18f, 0.90f, 0.28f, 1.0f)
                                                        )
                                                    )
                                                    var waited = 0
                                                    while (latestCurrentKey != targetPrev.key && waited < 450) {
                                                        delay(16L)
                                                        waited += 16
                                                    }
                                                    if (latestCurrentKey == targetPrev.key) {
                                                        lastSettledSlide = latestCurrentSlide
                                                    }
                                                    pendingManualTargetKey = null
                                                    activeTransition = null
                                                    slideProgress.snapTo(0f)
                                                }
                                            } else {
                                                isHorizontalDragging = false
                                                scope.launch {
                                                    slideProgress.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        MiniDragAxis.NONE -> {
                                            isHorizontalDragging = false
                                        }
                                    }
                                    dragAxis = MiniDragAxis.NONE
                                    totalX = 0f
                                    totalY = 0f
                                    lockOriginX = 0f
                                    lockOriginY = 0f
                                    isUpTriggered = false
                                },
                                onDragCancel = {
                                    isHorizontalDragging = false
                                    dragAxis = MiniDragAxis.NONE
                                    totalX = 0f
                                    totalY = 0f
                                    lockOriginX = 0f
                                    lockOriginY = 0f
                                    isUpTriggered = false
                                    scope.launch {
                                        miniLiftY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                    }
                                    scope.launch {
                                        slideProgress.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    totalX += dragAmount.x
                                    totalY += dragAmount.y

                                    if (dragAxis == MiniDragAxis.NONE && (abs(totalX) > 4f || abs(totalY) > 4f)) {
                                        dragAxis = if (abs(totalX) >= abs(totalY) * 0.85f) {
                                            MiniDragAxis.HORIZONTAL
                                        } else {
                                            MiniDragAxis.VERTICAL
                                        }
                                        lockOriginX = totalX
                                        lockOriginY = totalY
                                        if (dragAxis == MiniDragAxis.HORIZONTAL) {
                                            isHorizontalDragging = true
                                        }
                                    }

                                    when (dragAxis) {
                                        MiniDragAxis.HORIZONTAL -> {
                                            change.consume()
                                            val width = latestMiniWidthPx.coerceAtLeast(1f)
                                            val effectiveX = totalX - lockOriginX
                                            val rawP = (effectiveX / width).coerceIn(-1f, 1f)
                                            val boundedP = when {
                                                rawP < 0f && latestNextSlide == null -> -dampedOverdrag(-rawP)
                                                rawP > 0f && latestPrevSlide == null -> dampedOverdrag(rawP)
                                                else -> rawP
                                            }
                                            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                slideProgress.snapTo(boundedP)
                                            }
                                        }
                                        MiniDragAxis.VERTICAL -> {
                                            val effectiveY = totalY - lockOriginY
                                            if (effectiveY < 0f) {
                                                change.consume()
                                                val liftRangePx = with(density) { 60.dp.toPx() }
                                                val lift = -maxLiftPx * (1f - exp(-(-effectiveY / liftRangePx)))
                                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                    miniLiftY.snapTo(lift)
                                                }
                                                if (!isUpTriggered && effectiveY <= -with(density) { 40.dp.toPx() }) {
                                                    isUpTriggered = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    scope.launch {
                                                        miniLiftY.animateTo(0f, tween(150))
                                                    }
                                                    latestOnMiniPlayerClick()
                                                }
                                            }
                                        }
                                        MiniDragAxis.NONE -> Unit
                                    }
                                }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { latestOnMiniPlayerClick() }
                        )
                ) {
                    val trans = activeTransition ?: pendingAutoTransition
                    if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                        // Layer 1-3: Full-Bleed Sliding Cover Art Banner + Stationary Scrim & Vignette
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .then(
                                    if (coverStyle != NowPlayingCoverStyle.VINYL) {
                                        Modifier.morphMini(morphAnchors, MorphPart.Cover)
                                    } else Modifier
                                )
                        ) {
                            if (trans != null) {
                                MiniBannerArtworkSlide(
                                    bitmap = trans.outgoing.bitmap,
                                    placeholderBrush = placeholderBrush,
                                    offsetFractionProvider = { slideProgress.value }
                                )
                                MiniBannerArtworkSlide(
                                    bitmap = trans.incoming.bitmap,
                                    placeholderBrush = placeholderBrush,
                                    offsetFractionProvider = { slideProgress.value + trans.direction.toFloat() }
                                )
                            } else {
                                if (showNextNeighbor && nextSlide != null) {
                                    MiniBannerArtworkSlide(
                                        bitmap = nextSlide.bitmap,
                                        placeholderBrush = placeholderBrush,
                                        offsetFractionProvider = { slideProgress.value + 1f }
                                    )
                                }
                                if (showPrevNeighbor && prevSlide != null) {
                                    MiniBannerArtworkSlide(
                                        bitmap = prevSlide.bitmap,
                                        placeholderBrush = placeholderBrush,
                                        offsetFractionProvider = { slideProgress.value - 1f }
                                    )
                                }
                                MiniBannerArtworkSlide(
                                    bitmap = currentSlide.bitmap,
                                    placeholderBrush = placeholderBrush,
                                    offsetFractionProvider = { slideProgress.value }
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(bannerScrimBrush)
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(bannerVignetteBrush)
                            )
                        }

                        // Layer 4: Foreground Content (Play Button tetap diam, Judul+Artis+Vinyl slide mulus di dalam viewport terklip)
                        val bannerTitleColor = when {
                            isKawaii -> BerryPopTokens.Ink
                            isLight -> KanaTheme.colors.onBackground
                            else -> Color.White
                        }
                        val bannerArtistColor = when {
                            isKawaii -> BerryPopTokens.InkSoft
                            isLight -> KanaTheme.colors.onBackground.copy(alpha = 0.75f)
                            else -> Color.White.copy(alpha = 0.78f)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 14.dp,
                                    end = if (coverStyle == NowPlayingCoverStyle.VINYL) 8.dp else 16.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BannerMiniPlayButton(
                                isPlaying = isPlaying,
                                isKawaii = isKawaii,
                                isLight = isLight,
                                isGlassEnabled = isGlassEnabled,
                                songAccent = songAccent,
                                onPlayPause = onPlayPause,
                                modifier = Modifier.graphicsLayer {
                                    val p = morphAnchors?.progressProvider?.invoke() ?: 1f
                                    val hideForMorph = morphAnchors != null &&
                                        morphAnchors.sheetOpen &&
                                        morphAnchors.isReady &&
                                        p < 0.999f &&
                                        coverStyle != NowPlayingCoverStyle.VINYL
                                    alpha = if (hideForMorph) 0f else 1f
                                }
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            // Clipped carousel viewport for Title, Artist, and optional right-side Vinyl
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clipToBounds()
                            ) {
                                if (trans != null) {
                                    MiniBannerInfoSlide(
                                        slide = trans.outgoing,
                                        titleColor = bannerTitleColor,
                                        artistColor = bannerArtistColor,
                                        isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                        isKawaii = isKawaii,
                                        vinylRotationProvider = vinylRotationProvider,
                                        morphAnchors = null,
                                        offsetFractionProvider = { slideProgress.value }
                                    )
                                    MiniBannerInfoSlide(
                                        slide = trans.incoming,
                                        titleColor = bannerTitleColor,
                                        artistColor = bannerArtistColor,
                                        isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                        isKawaii = isKawaii,
                                        vinylRotationProvider = vinylRotationProvider,
                                        morphAnchors = morphAnchors,
                                        offsetFractionProvider = { slideProgress.value + trans.direction.toFloat() }
                                    )
                                } else {
                                    if (showNextNeighbor && nextSlide != null) {
                                        MiniBannerInfoSlide(
                                            slide = nextSlide,
                                            titleColor = bannerTitleColor,
                                            artistColor = bannerArtistColor,
                                            isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                            isKawaii = isKawaii,
                                            vinylRotationProvider = vinylRotationProvider,
                                            morphAnchors = null,
                                            offsetFractionProvider = { slideProgress.value + 1f }
                                        )
                                    }
                                    if (showPrevNeighbor && prevSlide != null) {
                                        MiniBannerInfoSlide(
                                            slide = prevSlide,
                                            titleColor = bannerTitleColor,
                                            artistColor = bannerArtistColor,
                                            isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                            isKawaii = isKawaii,
                                            vinylRotationProvider = vinylRotationProvider,
                                            morphAnchors = null,
                                            offsetFractionProvider = { slideProgress.value - 1f }
                                        )
                                    }
                                    MiniBannerInfoSlide(
                                        slide = currentSlide,
                                        titleColor = bannerTitleColor,
                                        artistColor = bannerArtistColor,
                                        isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                        isKawaii = isKawaii,
                                        vinylRotationProvider = vinylRotationProvider,
                                        morphAnchors = morphAnchors,
                                        offsetFractionProvider = { slideProgress.value }
                                    )
                                }
                            }
                        }
                    } else {
                        // Gaya Kapsul Klasik (Cover + Judul/Artis slide mulus di kiri, tombol Play & Next tetap diam di kanan)
                        val classicCornerRadius = (cornerStyle.cornerRadiusDp / 2).coerceAtLeast(8).dp
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 8.dp, end = 14.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clipToBounds()
                            ) {
                                if (trans != null) {
                                    MiniClassicTrackSlide(
                                        slide = trans.outgoing,
                                        isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                        isKawaii = isKawaii,
                                        vinylRotationProvider = vinylRotationProvider,
                                        coverCornerRadius = classicCornerRadius,
                                        morphAnchors = null,
                                        offsetFractionProvider = { slideProgress.value }
                                    )
                                    MiniClassicTrackSlide(
                                        slide = trans.incoming,
                                        isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                        isKawaii = isKawaii,
                                        vinylRotationProvider = vinylRotationProvider,
                                        coverCornerRadius = classicCornerRadius,
                                        morphAnchors = morphAnchors,
                                        offsetFractionProvider = { slideProgress.value + trans.direction.toFloat() }
                                    )
                                } else {
                                    if (showNextNeighbor && nextSlide != null) {
                                        MiniClassicTrackSlide(
                                            slide = nextSlide,
                                            isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                            isKawaii = isKawaii,
                                            vinylRotationProvider = vinylRotationProvider,
                                            coverCornerRadius = classicCornerRadius,
                                            morphAnchors = null,
                                            offsetFractionProvider = { slideProgress.value + 1f }
                                        )
                                    }
                                    if (showPrevNeighbor && prevSlide != null) {
                                        MiniClassicTrackSlide(
                                            slide = prevSlide,
                                            isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                            isKawaii = isKawaii,
                                            vinylRotationProvider = vinylRotationProvider,
                                            coverCornerRadius = classicCornerRadius,
                                            morphAnchors = null,
                                            offsetFractionProvider = { slideProgress.value - 1f }
                                        )
                                    }
                                    MiniClassicTrackSlide(
                                        slide = currentSlide,
                                        isVinyl = coverStyle == NowPlayingCoverStyle.VINYL,
                                        isKawaii = isKawaii,
                                        vinylRotationProvider = vinylRotationProvider,
                                        coverCornerRadius = classicCornerRadius,
                                        morphAnchors = morphAnchors,
                                        offsetFractionProvider = { slideProgress.value }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Tombol Play / Pause bundar
                            val classicPlayInteraction = remember { MutableInteractionSource() }
                            val isClassicPlayPressed by classicPlayInteraction.collectIsPressedAsState()
                            val classicPlayScale by animateFloatAsState(
                                targetValue = if (isClassicPlayPressed) 0.88f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "ClassicPlayScale"
                            )
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .then(
                                        if (isKawaii) {
                                            Modifier.stickerOutline(
                                                shape = CircleShape,
                                                fill = BerryPopTokens.Ink,
                                                strokeWidth = BerryPopTokens.PillStrokeWidth,
                                                shadowOffset = 2.5.dp,
                                                outlineColor = BerryPopTokens.Ink,
                                                shadowColor = BerryPopTokens.Ink,
                                                shadowGap = 2.5.dp,
                                                isPressed = isClassicPlayPressed
                                            )
                                        } else {
                                            Modifier
                                                .graphicsLayer {
                                                    scaleX = classicPlayScale
                                                    scaleY = classicPlayScale
                                                }
                                                .clip(CircleShape)
                                                .background(
                                                    if (isGlassEnabled) {
                                                        if (isLight) Color.White.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.14f)
                                                    } else {
                                                        KanaTheme.colors.surfaceElevated
                                                    }
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isGlassEnabled) {
                                                        if (isLight) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.34f)
                                                    } else {
                                                        KanaTheme.colors.outline
                                                    },
                                                    shape = CircleShape
                                                )
                                        }
                                    )
                                    .clickable(
                                        interactionSource = classicPlayInteraction,
                                        indication = null,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayPause()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedContent(
                                    targetState = isPlaying,
                                    transitionSpec = {
                                        (fadeIn(tween(140)) + scaleIn(initialScale = 0.78f, animationSpec = tween(140))) togetherWith
                                            (fadeOut(tween(110)) + scaleOut(targetScale = 0.78f, animationSpec = tween(110)))
                                    },
                                    label = "ClassicPlayIcon"
                                ) { playing ->
                                    Icon(
                                        painter = painterResource(id = if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                                        contentDescription = if (playing) "Pause" else "Play",
                                        tint = when {
                                            isKawaii -> BerryPopTokens.Paper
                                            isGlassEnabled -> if (isLight) songAccent else Color.White
                                            else -> KanaTheme.colors.accent
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            val classicNextInteraction = remember { MutableInteractionSource() }
                            val isClassicNextPressed by classicNextInteraction.collectIsPressedAsState()
                            val classicNextScale by animateFloatAsState(
                                targetValue = if (isClassicNextPressed) 0.88f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "ClassicNextScale"
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .graphicsLayer {
                                        scaleX = classicNextScale
                                        scaleY = classicNextScale
                                    }
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = classicNextInteraction,
                                        indication = null,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onNext()
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_skip_next),
                                    contentDescription = "Next",
                                    tint = when {
                                        isKawaii -> BerryPopTokens.Ink
                                        isGlassEnabled -> if (isLight) songAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.88f)
                                        else -> KanaTheme.colors.onBackground.copy(alpha = 0.85f)
                                    },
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
                                isKawaii -> BerryPopTokens.AccentDim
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
                                        isKawaii -> BerryPopTokens.Accent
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
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "NavIndicatorSlide"
            )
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
                // Indikator geser antar tab (sliding dome untuk non-glass, iOS Liquid Glass lens untuk glass, pill untuk kawaii)
                if (isMonochromeDomeStyle) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp)
                    ) {
                        val slotWidth = size.width / navTabs.size
                        val centerX = slotWidth * (animatedTabIndex + 0.5f)
                        val domeRadius = 32.dp.toPx()
                        val peekHeight = 7.dp.toPx()

                        drawCircle(
                            color = nonGlassActiveColor,
                            radius = domeRadius,
                            center = Offset(centerX, size.height + domeRadius - peekHeight)
                        )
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
                                        .stickerOutline(
                                            shape = RoundedCornerShape(16.dp),
                                            fill = BerryPopTokens.Blush,
                                            strokeWidth = BerryPopTokens.PillStrokeWidth,
                                            shadowOffset = 2.dp,
                                            outlineColor = BerryPopTokens.Ink,
                                            shadowColor = BerryPopTokens.Ink
                                        )
                                )
                            } else if (isGlassEnabled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .height(44.dp)
                                        .shadow(
                                            elevation = if (isLight) 4.dp else 6.dp,
                                            shape = RoundedCornerShape(22.dp),
                                            spotColor = songAccent.copy(alpha = 0.25f)
                                        )
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(
                                            if (isLight) {
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.92f),
                                                        songAccent.copy(alpha = 0.14f)
                                                    )
                                                )
                                            } else {
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.24f),
                                                        songAccent.copy(alpha = 0.14f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            brush = Brush.verticalGradient(
                                                listOf(
                                                    Color.White.copy(alpha = if (isLight) 0.98f else 0.56f),
                                                    songAccent.copy(alpha = if (isLight) 0.30f else 0.36f),
                                                    Color.White.copy(alpha = if (isLight) 0.28f else 0.10f)
                                                )
                                            ),
                                            shape = RoundedCornerShape(22.dp)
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
                            isKawaii -> BerryPopTokens.Ink
                            isGlassEnabled -> if (isLight) songAccent else Color.White
                            else -> nonGlassActiveColor
                        }
                        val inactiveTabColor = when {
                            isKawaii -> BerryPopTokens.InkSoft
                            isGlassEnabled -> if (isLight) Color(0xFF3C4257).copy(alpha = 0.70f) else Color.White.copy(alpha = 0.60f)
                            else -> nonGlassActiveColor.copy(alpha = 0.40f)
                        }

                        val animatedTint by animateColorAsState(
                            targetValue = if (isSelected) activeTabColor else inactiveTabColor,
                            animationSpec = tween(durationMillis = 180),
                            label = "NavTabTint"
                        )
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val itemScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.90f else 1.0f,
                            animationSpec = tween(durationMillis = 80),
                            label = "NavItemScale"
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
                                        scaleX = itemScale
                                        scaleY = itemScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BannerMiniPlayButton(
    isPlaying: Boolean,
    isKawaii: Boolean,
    isLight: Boolean,
    isGlassEnabled: Boolean,
    songAccent: Color,
    onPlayPause: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val bannerPlayBg = when {
        isLight -> Color.White.copy(alpha = 0.88f)
        else -> Color.Black.copy(alpha = 0.35f)
    }
    val bannerPlayBorder = when {
        isLight -> Color.Black.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.48f)
    }
    val bannerPlayTint = when {
        isKawaii -> BerryPopTokens.Paper
        isLight -> if (isGlassEnabled) songAccent else KanaTheme.colors.onBackground
        else -> Color.White
    }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed && onPlayPause != null) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "BannerPlayScale"
    )
    val clickMod = if (onPlayPause != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayPause()
            }
        )
    } else Modifier

    Box(
        modifier = modifier
            .size(40.dp)
            .then(
                if (isKawaii) {
                    Modifier.stickerOutline(
                        shape = CircleShape,
                        fill = BerryPopTokens.Ink,
                        strokeWidth = BerryPopTokens.PillStrokeWidth,
                        shadowOffset = 2.5.dp,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink,
                        shadowGap = 2.5.dp,
                        isPressed = isPressed && onPlayPause != null
                    )
                } else {
                    Modifier
                        .graphicsLayer {
                            scaleX = buttonScale
                            scaleY = buttonScale
                        }
                        .clip(CircleShape)
                        .background(bannerPlayBg)
                        .border(
                            width = 1.2.dp,
                            color = bannerPlayBorder,
                            shape = CircleShape
                        )
                }
            )
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (fadeIn(tween(140)) + scaleIn(initialScale = 0.78f, animationSpec = tween(140))) togetherWith
                    (fadeOut(tween(110)) + scaleOut(targetScale = 0.78f, animationSpec = tween(110)))
            },
            label = "BannerPlayIcon"
        ) { playing ->
            Icon(
                painter = painterResource(id = if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = if (playing) "Pause" else "Play",
                tint = bannerPlayTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

internal fun miniBannerScrimBrush(
    isLight: Boolean,
    isGlassEnabled: Boolean = false,
    isKawaii: Boolean = false,
    scrimBaseColor: Color = if (isLight) Color.White else Color.Black
): Brush = if (isLight) {
    val softGlass = isGlassEnabled && !isKawaii
    Brush.horizontalGradient(
        0.0f to scrimBaseColor.copy(alpha = if (softGlass) 0.90f else 0.94f),
        0.42f to scrimBaseColor.copy(alpha = if (softGlass) 0.72f else 0.80f),
        0.70f to scrimBaseColor.copy(alpha = if (softGlass) 0.28f else 0.35f),
        1.0f to scrimBaseColor.copy(alpha = if (softGlass) 0.04f else 0.05f)
    )
} else {
    Brush.horizontalGradient(
        0.0f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.84f else 0.90f),
        0.40f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.64f else 0.74f),
        0.68f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.28f else 0.36f),
        1.0f to scrimBaseColor.copy(alpha = if (isGlassEnabled) 0.08f else 0.12f)
    )
}

internal fun miniBannerVignetteBrush(
    isLight: Boolean,
    isGlassEnabled: Boolean = false,
    isKawaii: Boolean = false,
    scrimBaseColor: Color = if (isLight) Color.White else Color.Black
): Brush {
    val endAlpha = when {
        isKawaii -> 0.88f
        isLight -> if (isGlassEnabled) 0.68f else 0.85f
        else -> if (isGlassEnabled) 0.62f else 0.85f
    }
    return Brush.verticalGradient(
        0.0f to Color.Transparent,
        0.55f to Color.Transparent,
        0.82f to scrimBaseColor.copy(alpha = endAlpha * 0.48f),
        1.0f to scrimBaseColor.copy(alpha = endAlpha)
    )
}

internal fun miniBannerPlaceholderBrush(
    songAccent: Color,
    isLight: Boolean,
    isKawaii: Boolean = false,
    scrimBaseColor: Color = if (isLight) Color(0xFFDFE6F2) else Color(0xFF1E2336)
): Brush =
    if (isKawaii) {
        Brush.horizontalGradient(
            listOf(
                BerryPopTokens.Blush,
                BerryPopTokens.Paper
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                songAccent.copy(alpha = 0.45f),
                scrimBaseColor
            )
        )
    }

@Composable
private fun MiniBannerArtworkSlide(
    bitmap: Bitmap?,
    placeholderBrush: Brush,
    offsetFractionProvider: () -> Float
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = offsetFractionProvider() * size.width
            }
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Cover Art Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(placeholderBrush)
            )
        }
    }
}

@Composable
private fun MiniBannerInfoSlide(
    slide: ResolvedMiniSlide,
    titleColor: Color,
    artistColor: Color,
    isVinyl: Boolean,
    isKawaii: Boolean,
    vinylRotationProvider: () -> Float,
    morphAnchors: PlayerMorphAnchors?,
    offsetFractionProvider: () -> Float
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = if (isVinyl) 6.dp else 0.dp)
            .graphicsLayer {
                val frac = offsetFractionProvider()
                translationX = frac * size.width
                alpha = (1f - abs(frac) * 0.35f).coerceIn(0f, 1f)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = slide.title ?: stringResource(id = R.string.no_track_selected),
                style = if (isKawaii) {
                    KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 18.125.sp
                    )
                } else {
                    KanaTheme.typography.titleItem.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        lineHeight = 18.125.sp,
                        letterSpacing = 0.15.sp
                    )
                },
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (morphAnchors != null) Modifier.morphMini(morphAnchors, MorphPart.Title) else Modifier)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = slide.artist ?: stringResource(id = R.string.unknown_artist),
                style = if (isKawaii) {
                    KanaTheme.typography.artistNowPlaying.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp
                    )
                } else {
                    KanaTheme.typography.caption.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Normal
                    )
                },
                color = artistColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (morphAnchors != null) Modifier.morphMini(morphAnchors, MorphPart.Artist) else Modifier)
            )
        }

        if (isVinyl) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .aspectRatio(1f)
                    .then(if (morphAnchors != null) Modifier.morphMini(morphAnchors, MorphPart.Cover) else Modifier)
                    .then(
                        if (!isKawaii) {
                            Modifier.shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                spotColor = Color.Black.copy(alpha = 0.45f)
                            )
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isKawaii) {
                    CartoonVinyl(
                        isPlaying = false,
                        rotationDegreesProvider = vinylRotationProvider,
                        strokeWidth = 1.5.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 2.dp, bottom = 2.dp),
                        cover = {
                            if (slide.bitmap != null) {
                                Image(
                                    bitmap = slide.bitmap.asImageBitmap(),
                                    contentDescription = "Cover Art",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(BerryPopTokens.Blush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_music_note),
                                        contentDescription = "Cover Art Placeholder",
                                        tint = BerryPopTokens.Ink,
                                        modifier = Modifier.fillMaxSize(0.55f)
                                    )
                                }
                            }
                        }
                    )
                } else {
                    VinylCover(
                        bitmap = slide.bitmap,
                        rotationDegreesProvider = vinylRotationProvider,
                        isMini = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniClassicTrackSlide(
    slide: ResolvedMiniSlide,
    isVinyl: Boolean,
    isKawaii: Boolean,
    vinylRotationProvider: () -> Float,
    coverCornerRadius: androidx.compose.ui.unit.Dp,
    morphAnchors: PlayerMorphAnchors?,
    offsetFractionProvider: () -> Float
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 6.dp)
            .graphicsLayer {
                val frac = offsetFractionProvider()
                translationX = frac * size.width
                alpha = (1f - abs(frac) * 0.25f).coerceIn(0f, 1f)
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isVinyl) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .aspectRatio(1f)
                    .then(if (morphAnchors != null) Modifier.morphMini(morphAnchors, MorphPart.Cover) else Modifier)
                    .then(
                        if (!isKawaii) {
                            Modifier.shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                spotColor = Color.Black.copy(alpha = 0.45f)
                            )
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isKawaii) {
                    CartoonVinyl(
                        isPlaying = false,
                        rotationDegreesProvider = vinylRotationProvider,
                        strokeWidth = 1.5.dp,
                        shadowOffset = 2.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 2.dp, bottom = 2.dp),
                        cover = {
                            if (slide.bitmap != null) {
                                Image(
                                    bitmap = slide.bitmap.asImageBitmap(),
                                    contentDescription = "Cover Art",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(BerryPopTokens.Blush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_music_note),
                                        contentDescription = "Cover Art Placeholder",
                                        tint = BerryPopTokens.Ink,
                                        modifier = Modifier.fillMaxSize(0.55f)
                                    )
                                }
                            }
                        }
                    )
                } else {
                    VinylCover(
                        bitmap = slide.bitmap,
                        rotationDegreesProvider = vinylRotationProvider,
                        isMini = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            val coverShape = RoundedCornerShape(coverCornerRadius)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .aspectRatio(1f)
                    .then(if (morphAnchors != null) Modifier.morphMini(morphAnchors, MorphPart.Cover) else Modifier)
                    .then(
                        if (isKawaii) {
                            Modifier
                                .padding(end = 2.dp, bottom = 2.dp)
                                .stickerOutline(
                                    shape = coverShape,
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = 1.5.dp,
                                    shadowOffset = 2.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        } else {
                            Modifier
                                .clip(coverShape)
                                .background(KanaTheme.colors.surfaceElevated)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (slide.bitmap != null) {
                    Image(
                        bitmap = slide.bitmap.asImageBitmap(),
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_music_note),
                        contentDescription = "Cover Art Placeholder",
                        tint = if (isKawaii) BerryPopTokens.InkSoft else KanaTheme.colors.accent.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxSize(0.42f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = slide.title ?: stringResource(id = R.string.no_track_selected),
                style = if (isKawaii) {
                    KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 14.sp,
                        lineHeight = 17.5.sp
                    )
                } else {
                    KanaTheme.typography.titleItem.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 17.5.sp
                    )
                },
                color = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (morphAnchors != null) Modifier.morphMini(morphAnchors, MorphPart.Title) else Modifier)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = slide.artist ?: stringResource(id = R.string.unknown_artist),
                style = if (isKawaii) {
                    KanaTheme.typography.artistNowPlaying.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp
                    )
                } else {
                    KanaTheme.typography.caption.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                },
                color = if (isKawaii) BerryPopTokens.InkSoft else KanaTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (morphAnchors != null) Modifier.morphMini(morphAnchors, MorphPart.Artist) else Modifier)
            )
        }
    }
}

