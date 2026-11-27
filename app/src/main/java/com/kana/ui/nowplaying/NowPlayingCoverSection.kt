package com.kana.ui.nowplaying

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.Song
import com.kana.ui.theme.KanaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Shared Vinyl Record Composable used by both Now Playing and Mini Player.
 * When [isMini] is false, displays full concentric grooves and large spindle hole for Now Playing.
 * When [isMini] is true, displays a clean compact vinyl record suitable for the mini player.
 */
@Composable
fun VinylCover(
    bitmap: Bitmap?,
    rotationDegrees: Float = 0f,
    modifier: Modifier = Modifier,
    isMini: Boolean = false,
    rotationDegreesProvider: () -> Float = { rotationDegrees },
    contentDescription: String = "Vinyl Record"
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(Color(0xFF0F0F12)),
        contentAlignment = Alignment.Center
    ) {
        val discDp = maxWidth
        val outerBorderDp = (discDp * 0.008f).coerceIn(0.85.dp, 2.dp)
        val labelBorderDp = (discDp * 0.008f).coerceIn(0.85.dp, 2.dp)
        val holeBorderDp = (discDp * 0.0055f).coerceIn(0.75.dp, 1.5.dp)

        // Concentric vinyl grooves & outer rim — proportional to disc size so morph scaling is 100% seamless
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotationDegreesProvider()
                }
        ) {
            val radius = size.minDimension / 2f
            val rimStroke = outerBorderDp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = (radius - rimStroke * 0.5f).coerceAtLeast(1f),
                style = Stroke(width = rimStroke)
            )

            val grooveStroke = (radius * 0.006f).coerceIn(0.55.dp.toPx(), 1.15.dp.toPx())
            val grooveFactors = floatArrayOf(0.91f, 0.80f, 0.69f)
            val grooveAlphas = floatArrayOf(0.075f, 0.095f, 0.065f)
            for (i in grooveFactors.indices) {
                drawCircle(
                    color = Color.White.copy(alpha = grooveAlphas[i]),
                    radius = radius * grooveFactors[i],
                    style = Stroke(width = grooveStroke)
                )
            }
        }

        // Subtle stationary vinyl light sheen (never rotates with record)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f * 0.84f
            val arcStroke = (r * 0.032f).coerceIn(1.dp.toPx(), 3.8.dp.toPx())
            drawArc(
                color = Color.White.copy(alpha = 0.09f),
                startAngle = 205f,
                sweepAngle = 34f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = Color.White.copy(alpha = 0.05f),
                startAngle = 25f,
                sweepAngle = 34f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )
        }

        // Center Circular Album Label (54% ratio, rotates smoothly in graphicsLayer)
        Box(
            modifier = Modifier
                .fillMaxSize(fraction = 0.54f)
                .graphicsLayer {
                    rotationZ = rotationDegreesProvider()
                }
                .clip(CircleShape)
                .background(KanaTheme.colors.surfaceElevated)
                .border(labelBorderDp, Color(0xFF222226), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.ic_music_note),
                    contentDescription = "Cover Art Placeholder",
                    tint = KanaTheme.colors.accent.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxSize(fraction = 0.42f)
                )
            }

            // Proportional center spindle hole (same ratio at full size & mini player)
            Box(
                modifier = Modifier
                    .fillMaxSize(fraction = 0.145f)
                    .clip(CircleShape)
                    .background(Color.Black)
                    .border(
                        width = holeBorderDp,
                        color = Color.White.copy(alpha = 0.45f),
                        shape = CircleShape
                    )
            )
        }
    }
}

/**
 * Individual album art card supporting Full Bleed or Floating Rounded Card
 * or Retro Vinyl Record with Glassmorphism or Standard theme styling.
 */
@Composable
fun NowPlayingCoverCard(
    bitmap: Bitmap?,
    translationX: Float = 0f,
    scale: Float,
    isFullBleed: Boolean = false,
    isVinyl: Boolean = false,
    isPlaying: Boolean = false,
    rotationDegrees: Float = 0f,
    isGlassEnabled: Boolean = false,
    isLight: Boolean = false,
    accentColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
    translationXProvider: () -> Float = { translationX },
    rotationDegreesProvider: () -> Float = { rotationDegrees },
    modifier: Modifier = Modifier
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else Modifier

    if (com.kana.ui.theme.KanaTheme.isKawaiiPop && !isFullBleed) {
        if (isVinyl) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.translationX = translationXProvider()
                        this.scaleX = scale
                        this.scaleY = scale
                    }
                    .padding(
                        end = com.kana.ui.theme.BerryPopTokens.ShadowOffset,
                        bottom = com.kana.ui.theme.BerryPopTokens.ShadowOffset
                    )
                    .then(clickableModifier),
                contentAlignment = Alignment.Center
            ) {
                com.kana.ui.theme.CartoonVinyl(
                    isPlaying = isPlaying,
                    rotationDegreesProvider = rotationDegreesProvider,
                    modifier = Modifier.fillMaxSize(),
                    cover = {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Cover Art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_music_note),
                                    contentDescription = "Cover Art Placeholder",
                                    tint = com.kana.ui.theme.BerryPopTokens.Ink,
                                    modifier = Modifier.fillMaxSize(0.42f)
                                )
                            }
                        }
                    }
                )
            }
        } else {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.translationX = translationXProvider()
                        this.scaleX = scale
                        this.scaleY = scale
                    }
                    .padding(
                        end = com.kana.ui.theme.BerryPopTokens.ShadowOffset,
                        bottom = com.kana.ui.theme.BerryPopTokens.ShadowOffset
                    )
                    .then(clickableModifier)
            ) {
                com.kana.ui.theme.CartoonCoverCard(
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize(),
                    cover = {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Cover Art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_music_note),
                                    contentDescription = "Cover Art Placeholder",
                                    tint = com.kana.ui.theme.BerryPopTokens.InkSoft,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                    }
                )
            }
        }
        return
    }

    val cardModifier = if (isFullBleed) {
        modifier
            .fillMaxSize()
            .graphicsLayer {
                this.translationX = translationXProvider()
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
    } else if (isVinyl) {
        modifier
            .fillMaxSize()
            .graphicsLayer {
                this.translationX = translationXProvider()
                this.scaleX = scale
                this.scaleY = scale
            }
            .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                spotColor = Color.Black.copy(alpha = 0.55f)
            )
            .then(clickableModifier)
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
                this.translationX = translationXProvider()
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

    if (isVinyl) {
        VinylCover(
            bitmap = bitmap,
            rotationDegreesProvider = rotationDegreesProvider,
            isMini = false,
            modifier = cardModifier
        )
    } else {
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
}

/**
 * Interactive swipeable album art carousel for transitioning between songs.
 */
@Composable
fun NowPlayingCoverCarousel(
    currentSong: Song?,
    prevSong: Song?,
    nextSong: Song?,
    currentBitmap: Bitmap?,
    prevBitmap: Bitmap?,
    nextBitmap: Bitmap?,
    outgoingBitmap: Bitmap?,
    isAutoTransitioning: Boolean,
    autoSlideFraction: Animatable<Float, *>,
    autoSlideFractionProvider: (() -> Float)? = null,
    autoSlideDirection: Int,
    dragOffsetX: Animatable<Float, *>,
    coverScale: Float,
    isUserDragging: Boolean,
    onUserDraggingChange: (Boolean) -> Unit,
    onManualSwipeTransitionChange: (Boolean) -> Unit,
    onManualSwipeCommitted: (Uri) -> Unit = {},
    externalSettledUri: Uri? = null,
    externalSettledBitmap: Bitmap? = null,
    coroutineScope: CoroutineScope,
    isFullBleed: Boolean,
    isVinyl: Boolean = false,
    isPlaying: Boolean = false,
    rotationDegreesProvider: () -> Float = { 0f },
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    onCoverClick: () -> Unit,
    onNext: () -> Unit,
    onPrevious: (force: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        val containerWidthPx = constraints.maxWidth.toFloat()
        val spacingPx = with(LocalDensity.current) { 24.dp.toPx() }
        val slideDist = containerWidthPx + spacingPx
        val latestCurrentSong by rememberUpdatedState(currentSong)
        val latestPrevSong by rememberUpdatedState(prevSong)
        val latestNextSong by rememberUpdatedState(nextSong)
        val latestNextBitmap by rememberUpdatedState(nextBitmap)
        val latestPrevBitmap by rememberUpdatedState(prevBitmap)
        val latestSlideDist by rememberUpdatedState(slideDist)
        val latestOnNext by rememberUpdatedState(onNext)
        val latestOnPrevious by rememberUpdatedState(onPrevious)
        val latestOnManualSwipeCommitted by rememberUpdatedState(onManualSwipeCommitted)
        var swipeJob by remember { mutableStateOf<Job?>(null) }
        var localSettledUri by remember { mutableStateOf<Uri?>(null) }
        var localSettledBitmap by remember { mutableStateOf<Bitmap?>(null) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isFullBleed) {
                    val velocityTracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = {
                            velocityTracker.resetTracking()
                            swipeJob?.cancel()
                            localSettledUri = null
                            localSettledBitmap = null
                            onManualSwipeTransitionChange(false)
                            onUserDraggingChange(true)
                        },
                        onDragEnd = {
                            val dist = latestSlideDist.coerceAtLeast(1f)
                            val threshold = dist * 0.18f
                            val currentVal = dragOffsetX.value
                            val vx = velocityTracker.calculateVelocity().x
                            val targetNext = latestNextSong
                            val targetPrev = latestPrevSong
                            swipeJob?.cancel()
                            swipeJob = coroutineScope.launch {
                                if (targetNext != null && (currentVal < -threshold || (vx < -480f && currentVal < -12f))) {
                                    onManualSwipeTransitionChange(true)
                                    val remaining = ((dist + currentVal) / dist).coerceIn(0.15f, 1f)
                                    val dur = (remaining * 210f).toInt().coerceIn(85, 210)
                                    dragOffsetX.animateTo(
                                        targetValue = -dist,
                                        animationSpec = tween(
                                            durationMillis = dur,
                                            easing = CubicBezierEasing(0.16f, 0.88f, 0.30f, 1.0f)
                                        )
                                    )
                                    val targetUri = targetNext.mediaUri
                                    localSettledUri = targetUri
                                    localSettledBitmap = latestNextBitmap
                                    dragOffsetX.snapTo(0f)
                                    latestOnManualSwipeCommitted(targetUri)
                                    latestOnNext()
                                    var waited = 0
                                    while (latestCurrentSong?.mediaUri != targetUri && waited < 450) {
                                        delay(16L)
                                        waited += 16
                                    }
                                    localSettledUri = null
                                    localSettledBitmap = null
                                    onManualSwipeTransitionChange(false)
                                } else if (targetPrev != null && (currentVal > threshold || (vx > 480f && currentVal > 12f))) {
                                    onManualSwipeTransitionChange(true)
                                    val remaining = ((dist - currentVal) / dist).coerceIn(0.15f, 1f)
                                    val dur = (remaining * 210f).toInt().coerceIn(85, 210)
                                    dragOffsetX.animateTo(
                                        targetValue = dist,
                                        animationSpec = tween(
                                            durationMillis = dur,
                                            easing = CubicBezierEasing(0.16f, 0.88f, 0.30f, 1.0f)
                                        )
                                    )
                                    val targetUri = targetPrev.mediaUri
                                    localSettledUri = targetUri
                                    localSettledBitmap = latestPrevBitmap
                                    dragOffsetX.snapTo(0f)
                                    latestOnManualSwipeCommitted(targetUri)
                                    latestOnPrevious(true)
                                    var waited = 0
                                    while (latestCurrentSong?.mediaUri != targetUri && waited < 450) {
                                        delay(16L)
                                        waited += 16
                                    }
                                    localSettledUri = null
                                    localSettledBitmap = null
                                    onManualSwipeTransitionChange(false)
                                } else {
                                    dragOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                                onUserDraggingChange(false)
                            }
                        },
                        onDragCancel = {
                            swipeJob?.cancel()
                            swipeJob = coroutineScope.launch {
                                dragOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                                onUserDraggingChange(false)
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
                },
            contentAlignment = Alignment.TopCenter
        ) {
            val activeSettledUri = externalSettledUri ?: localSettledUri
            val activeSettledBitmap = if (externalSettledUri != null) externalSettledBitmap else localSettledBitmap
            val resolveAutoFraction: () -> Float = autoSlideFractionProvider ?: { autoSlideFraction.value }

            if (activeSettledUri != null) {
                val pinnedBitmap = if (currentSong?.mediaUri == activeSettledUri) {
                    currentBitmap ?: activeSettledBitmap
                } else {
                    activeSettledBitmap
                }
                NowPlayingCoverCard(
                    bitmap = pinnedBitmap,
                    translationXProvider = { 0f },
                    scale = coverScale,
                    isFullBleed = isFullBleed,
                    isVinyl = isVinyl,
                    isPlaying = isPlaying,
                    rotationDegreesProvider = rotationDegreesProvider,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    accentColor = animatedSongAccent,
                    onClick = { onCoverClick() }
                )
            } else if (isAutoTransitioning) {
                NowPlayingCoverCard(
                    bitmap = currentBitmap,
                    translationXProvider = { resolveAutoFraction() * slideDist },
                    scale = coverScale,
                    isFullBleed = isFullBleed,
                    isVinyl = isVinyl,
                    isPlaying = isPlaying,
                    rotationDegreesProvider = rotationDegreesProvider,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    accentColor = animatedSongAccent,
                    onClick = { onCoverClick() }
                )
                NowPlayingCoverCard(
                    bitmap = outgoingBitmap,
                    translationXProvider = {
                        resolveAutoFraction() * slideDist - autoSlideDirection * slideDist
                    },
                    scale = coverScale,
                    isFullBleed = isFullBleed,
                    isVinyl = isVinyl,
                    isPlaying = isPlaying,
                    rotationDegreesProvider = rotationDegreesProvider,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    accentColor = animatedSongAccent
                )
            } else {
                val activeOffset = dragOffsetX.value

                if (nextSong != null || activeOffset < 0f) {
                    NowPlayingCoverCard(
                        bitmap = nextBitmap,
                        translationXProvider = { dragOffsetX.value + slideDist },
                        scale = coverScale,
                        isFullBleed = isFullBleed,
                        isVinyl = isVinyl,
                        isPlaying = false,
                        rotationDegreesProvider = rotationDegreesProvider,
                        isGlassEnabled = isGlassEnabled,
                        isLight = isLight,
                        accentColor = animatedSongAccent
                    )
                }

                if (prevSong != null || activeOffset > 0f) {
                    NowPlayingCoverCard(
                        bitmap = prevBitmap,
                        translationXProvider = { dragOffsetX.value - slideDist },
                        scale = coverScale,
                        isFullBleed = isFullBleed,
                        isVinyl = isVinyl,
                        isPlaying = false,
                        rotationDegreesProvider = rotationDegreesProvider,
                        isGlassEnabled = isGlassEnabled,
                        isLight = isLight,
                        accentColor = animatedSongAccent
                    )
                }

                NowPlayingCoverCard(
                    bitmap = currentBitmap,
                    translationXProvider = { dragOffsetX.value },
                    scale = coverScale,
                    isFullBleed = isFullBleed,
                    isVinyl = isVinyl,
                    isPlaying = isPlaying,
                    rotationDegreesProvider = rotationDegreesProvider,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    accentColor = animatedSongAccent,
                    onClick = {
                        if (!isUserDragging && abs(dragOffsetX.value) < 18f) {
                            onCoverClick()
                        }
                    }
                )
            }
        }
    }
}

/**
 * Full-bleed cover art layout at the top edge-to-edge with vertical fade gradient.
 */
@Composable
fun NowPlayingFullBleedCover(
    currentSong: Song?,
    prevSong: Song?,
    nextSong: Song?,
    currentBitmap: Bitmap?,
    prevBitmap: Bitmap?,
    nextBitmap: Bitmap?,
    outgoingBitmap: Bitmap?,
    isAutoTransitioning: Boolean,
    autoSlideFraction: Animatable<Float, *>,
    autoSlideFractionProvider: (() -> Float)? = null,
    autoSlideDirection: Int,
    dragOffsetX: Animatable<Float, *>,
    coverScale: Float,
    isUserDragging: Boolean,
    onUserDraggingChange: (Boolean) -> Unit,
    onManualSwipeTransitionChange: (Boolean) -> Unit,
    onManualSwipeCommitted: (Uri) -> Unit = {},
    externalSettledUri: Uri? = null,
    externalSettledBitmap: Bitmap? = null,
    coroutineScope: CoroutineScope,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    isTopBright: Boolean = false,
    onCoverClick: () -> Unit,
    onNext: () -> Unit,
    onPrevious: (force: Boolean) -> Unit,
    screenWidth: Dp = LocalConfiguration.current.screenWidthDp.dp,
    modifier: Modifier = Modifier
) {
    val isBerryPop = KanaTheme.isKawaiiPop
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(screenWidth * 1.12f)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
    ) {
        // Alpha mask DstIn: cover art memudar hingga alpha = 0f murni sehingga menyatu
        // langsung ke latar belakang warna cover (atau ke `paper` -> gradasi lavender/pink di Berry Pop).
        NowPlayingCoverCarousel(
            currentSong = currentSong,
            prevSong = prevSong,
            nextSong = nextSong,
            currentBitmap = currentBitmap,
            prevBitmap = prevBitmap,
            nextBitmap = nextBitmap,
            outgoingBitmap = outgoingBitmap,
            isAutoTransitioning = isAutoTransitioning,
            autoSlideFraction = autoSlideFraction,
            autoSlideFractionProvider = autoSlideFractionProvider,
            autoSlideDirection = autoSlideDirection,
            dragOffsetX = dragOffsetX,
            coverScale = coverScale,
            isUserDragging = isUserDragging,
            onUserDraggingChange = onUserDraggingChange,
            onManualSwipeTransitionChange = onManualSwipeTransitionChange,
            onManualSwipeCommitted = onManualSwipeCommitted,
            externalSettledUri = externalSettledUri,
            externalSettledBitmap = externalSettledBitmap,
            coroutineScope = coroutineScope,
            isFullBleed = true,
            isGlassEnabled = isGlassEnabled,
            isLight = isLight,
            animatedSongAccent = animatedSongAccent,
            onCoverClick = onCoverClick,
            onNext = onNext,
            onPrevious = onPrevious,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    if (isBerryPop) {
                        // Memudar ke `paper` (#FFF7FA) di bagian bawah sebelum menyatu ke gradasi lavender->pink
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.00f to Color.Transparent,
                                    0.48f to Color.Transparent,
                                    0.68f to com.kana.ui.theme.BerryPopTokens.Paper.copy(alpha = 0.42f),
                                    0.85f to com.kana.ui.theme.BerryPopTokens.Paper.copy(alpha = 0.88f),
                                    1.00f to com.kana.ui.theme.BerryPopTokens.Paper
                                )
                            )
                        )
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = if (isBerryPop) {
                                arrayOf(
                                    0.00f to Color.Black,
                                    0.50f to Color.Black,
                                    0.72f to Color.Black.copy(alpha = 0.86f),
                                    0.86f to Color.Black.copy(alpha = 0.45f),
                                    0.95f to Color.Black.copy(alpha = 0.12f),
                                    1.00f to Color.Transparent
                                )
                            } else {
                                arrayOf(
                                    0.00f to Color.Black,
                                    0.44f to Color.Black,
                                    0.64f to Color.Black.copy(alpha = 0.78f),
                                    0.80f to Color.Black.copy(alpha = 0.36f),
                                    0.92f to Color.Black.copy(alpha = 0.08f),
                                    1.00f to Color.Transparent
                                )
                            }
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        )

        // Pelindung kontras halus di bagian paling atas (drag handle, label playlist, status bar)
        val topScrimAlpha = when {
            isBerryPop -> if (isTopBright) 0.46f else 0.34f
            isTopBright -> 0.40f
            !isLight -> 0.24f
            else -> 0.16f
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isBerryPop) 96.dp else 88.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = topScrimAlpha),
                        0.55f to Color.Black.copy(alpha = topScrimAlpha * 0.40f),
                        1.0f to Color.Transparent
                    )
                )
        )
    }
}
