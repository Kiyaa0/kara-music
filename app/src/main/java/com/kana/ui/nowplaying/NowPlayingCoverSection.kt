package com.kana.ui.nowplaying

import android.graphics.Bitmap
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.Song
import com.kana.ui.theme.KanaTheme
import kotlinx.coroutines.CoroutineScope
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
    rotationDegrees: Float,
    modifier: Modifier = Modifier,
    isMini: Boolean = false,
    contentDescription: String = "Vinyl Record"
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(Color(0xFF0F0F12))
            .border(
                width = if (isMini) 1.dp else 2.dp,
                color = Color.White.copy(alpha = if (isMini) 0.14f else 0.18f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    this.rotationZ = rotationDegrees
                },
            contentAlignment = Alignment.Center
        ) {
            if (!isMini) {
                // Concentric vinyl grooves (large)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.07f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(30.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.09f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(48.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.06f), CircleShape)
                )
            } else {
                // Subtle single groove for mini version
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .border(0.75.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                )
            }

            // Center Circular Album Label (54% ratio in both full and mini for perfect morph alignment)
            Box(
                modifier = Modifier
                    .fillMaxSize(fraction = 0.54f)
                    .clip(CircleShape)
                    .background(KanaTheme.colors.surfaceElevated)
                    .border(if (isMini) 1.dp else 2.dp, Color(0xFF222226), CircleShape),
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
                        modifier = Modifier.size(if (isMini) 12.dp else 36.dp)
                    )
                }

                // Center spindle hole
                Box(
                    modifier = Modifier
                        .size(if (isMini) 6.dp else 20.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(
                            width = if (isMini) 1.dp else 1.5.dp,
                            color = Color.White.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                )
            }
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
    translationX: Float,
    scale: Float,
    isFullBleed: Boolean = false,
    isVinyl: Boolean = false,
    isPlaying: Boolean = false,
    rotationDegrees: Float = 0f,
    isGlassEnabled: Boolean = false,
    isLight: Boolean = false,
    accentColor: Color = Color.Transparent,
    onClick: (() -> Unit)? = null,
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
            com.kana.ui.theme.CartoonVinyl(
                isPlaying = isPlaying,
                modifier = modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.translationX = translationX
                        this.scaleX = scale
                        this.scaleY = scale
                    }
                    .then(clickableModifier),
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
                                contentDescription = null,
                                tint = com.kana.ui.theme.KawaiiColors.Navy,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            )
        } else {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.translationX = translationX
                        this.scaleX = scale
                        this.scaleY = scale
                    }
                    .padding(end = 6.dp, bottom = 6.dp)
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
                                    tint = com.kana.ui.theme.KawaiiColors.Navy.copy(alpha = 0.5f),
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
                this.translationX = translationX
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
                this.translationX = translationX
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
                this.translationX = translationX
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
            rotationDegrees = rotationDegrees,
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
    autoSlideOffset: Animatable<Float, *>,
    autoSlideDirection: Int,
    dragOffsetX: Animatable<Float, *>,
    coverScale: Float,
    isUserDragging: Boolean,
    onUserDraggingChange: (Boolean) -> Unit,
    onManualSwipeTransitionChange: (Boolean) -> Unit,
    coroutineScope: CoroutineScope,
    isFullBleed: Boolean,
    isVinyl: Boolean = false,
    isPlaying: Boolean = false,
    rotationDegrees: Float = 0f,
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(currentSong, prevSong, nextSong, slideDist) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            onUserDraggingChange(true)
                        },
                        onDragEnd = {
                            val threshold = slideDist * 0.18f
                            val currentVal = dragOffsetX.value
                            coroutineScope.launch {
                                if (currentVal < -threshold && nextSong != null) {
                                    onManualSwipeTransitionChange(true)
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
                                    onManualSwipeTransitionChange(true)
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
                                onUserDraggingChange(false)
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
                                onUserDraggingChange(false)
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
                NowPlayingCoverCard(
                    bitmap = currentBitmap,
                    translationX = autoSlideOffset.value,
                    scale = coverScale,
                    isFullBleed = isFullBleed,
                    isVinyl = isVinyl,
                    isPlaying = isPlaying,
                    rotationDegrees = rotationDegrees,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    accentColor = animatedSongAccent,
                    onClick = { onCoverClick() }
                )
                val outgoingOffset = if (autoSlideDirection == 1) {
                    autoSlideOffset.value - slideDist
                } else {
                    autoSlideOffset.value + slideDist
                }
                NowPlayingCoverCard(
                    bitmap = outgoingBitmap,
                    translationX = outgoingOffset,
                    scale = coverScale,
                    isFullBleed = isFullBleed,
                    isVinyl = isVinyl,
                    isPlaying = isPlaying,
                    rotationDegrees = rotationDegrees,
                    isGlassEnabled = isGlassEnabled,
                    isLight = isLight,
                    accentColor = animatedSongAccent
                )
            } else {
                val activeOffset = dragOffsetX.value

                if (nextSong != null || activeOffset < 0f) {
                    NowPlayingCoverCard(
                        bitmap = nextBitmap,
                        translationX = activeOffset + slideDist,
                        scale = coverScale,
                        isFullBleed = isFullBleed,
                        isVinyl = isVinyl,
                        isPlaying = false,
                        rotationDegrees = 0f,
                        isGlassEnabled = isGlassEnabled,
                        isLight = isLight,
                        accentColor = animatedSongAccent
                    )
                }

                if (prevSong != null || activeOffset > 0f) {
                    NowPlayingCoverCard(
                        bitmap = prevBitmap,
                        translationX = activeOffset - slideDist,
                        scale = coverScale,
                        isFullBleed = isFullBleed,
                        isVinyl = isVinyl,
                        isPlaying = false,
                        rotationDegrees = 0f,
                        isGlassEnabled = isGlassEnabled,
                        isLight = isLight,
                        accentColor = animatedSongAccent
                    )
                }

                NowPlayingCoverCard(
                    bitmap = currentBitmap,
                    translationX = activeOffset,
                    scale = coverScale,
                    isFullBleed = isFullBleed,
                    isVinyl = isVinyl,
                    isPlaying = isPlaying,
                    rotationDegrees = rotationDegrees,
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
    autoSlideOffset: Animatable<Float, *>,
    autoSlideDirection: Int,
    dragOffsetX: Animatable<Float, *>,
    coverScale: Float,
    isUserDragging: Boolean,
    onUserDraggingChange: (Boolean) -> Unit,
    onManualSwipeTransitionChange: (Boolean) -> Unit,
    coroutineScope: CoroutineScope,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    animatedSongAccent: Color,
    onCoverClick: () -> Unit,
    onNext: () -> Unit,
    onPrevious: (force: Boolean) -> Unit,
    screenWidth: Dp = LocalConfiguration.current.screenWidthDp.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(screenWidth * 1.05f)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
    ) {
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
            coverScale = coverScale,
            isUserDragging = isUserDragging,
            onUserDraggingChange = onUserDraggingChange,
            onManualSwipeTransitionChange = onManualSwipeTransitionChange,
            coroutineScope = coroutineScope,
            isFullBleed = true,
            isGlassEnabled = isGlassEnabled,
            isLight = isLight,
            animatedSongAccent = animatedSongAccent,
            onCoverClick = onCoverClick,
            onNext = onNext,
            onPrevious = onPrevious,
            modifier = Modifier.fillMaxSize()
        )

        // Smooth vertical fade into the background
        val fadeOverlayStops = if (isGlassEnabled) {
            val glassFadeTone = if (isLight) Color.White else Color.Black
            arrayOf(
                0.00f to Color.Transparent,
                0.40f to Color.Transparent,
                0.62f to glassFadeTone.copy(alpha = if (isLight) 0.35f else 0.30f),
                0.80f to glassFadeTone.copy(alpha = if (isLight) 0.65f else 0.58f),
                0.94f to glassFadeTone.copy(alpha = if (isLight) 0.88f else 0.82f),
                1.00f to (if (isLight) Color.White.copy(alpha = 0.95f) else Color.Black.copy(alpha = 0.90f))
            )
        } else {
            val bg = KanaTheme.colors.background
            arrayOf(
                0.00f to Color.Transparent,
                0.36f to Color.Transparent,
                0.60f to bg.copy(alpha = 0.40f),
                0.80f to bg.copy(alpha = 0.80f),
                0.94f to bg.copy(alpha = 0.98f),
                1.00f to bg
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colorStops = fadeOverlayStops))
        )

        if (isGlassEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.55f to Color.Transparent,
                                0.80f to animatedSongAccent.copy(alpha = if (isLight) 0.08f else 0.14f),
                                1.00f to animatedSongAccent.copy(alpha = if (isLight) 0.16f else 0.24f)
                            )
                        )
                    )
            )
        }
    }
}
