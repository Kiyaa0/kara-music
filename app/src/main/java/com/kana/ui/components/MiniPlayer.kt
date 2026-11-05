package com.kana.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.ThumbnailLoader
import com.kana.settings.NowPlayingCoverStyle
import com.kana.ui.nowplaying.MorphPart
import com.kana.ui.nowplaying.PlayerMorphAnchors
import com.kana.ui.nowplaying.VinylCover
import com.kana.ui.nowplaying.morphMini
import com.kana.ui.theme.KanaTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val MiniPlayerCardShape = RoundedCornerShape(22.dp)

@Composable
fun MiniPlayer(
    title: String?,
    artist: String?,
    artworkUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    isPlaying: Boolean,
    progressFraction: Float = 0f,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit = {},
    onClick: () -> Unit,
    isGlassEnabled: Boolean = false,
    songAccent: Color = KanaTheme.colors.accent,
    isFavorited: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    backgroundCoverBitmap: Bitmap? = null,
    coverStyle: NowPlayingCoverStyle = NowPlayingCoverStyle.CARD,
    morphAnchors: PlayerMorphAnchors? = null,
    modifier: Modifier = Modifier
) {
    val isLight = KanaTheme.colors.isLight
    val surfaceElevated = KanaTheme.colors.surfaceElevated
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 36.dp.toPx() }
    val dragOffsetX = remember { Animatable(0f) }
    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    var isDragConsumed by remember { mutableStateOf(false) }

    var coverBitmap by remember(artworkUri, backgroundCoverBitmap) {
        mutableStateOf(backgroundCoverBitmap ?: thumbnailLoader?.getCachedThumbnail(artworkUri, 400))
    }

    LaunchedEffect(artworkUri, backgroundCoverBitmap) {
        if (backgroundCoverBitmap != null) {
            coverBitmap = backgroundCoverBitmap
        } else if (artworkUri != null && thumbnailLoader != null) {
            val cached = thumbnailLoader.getCachedThumbnail(artworkUri, 400)
            if (cached != null) {
                coverBitmap = cached
            } else if (!thumbnailLoader.isFailed(artworkUri, 400)) {
                coverBitmap = thumbnailLoader.loadThumbnail(artworkUri, 400)
            } else {
                coverBitmap = null
            }
        } else {
            coverBitmap = null
        }
    }

    val glassBorderModifier = remember(isGlassEnabled, isLight, songAccent) {
        if (isGlassEnabled) {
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
                shape = MiniPlayerCardShape
            )
        } else {
            Modifier
        }
    }

    val backgroundBrush = remember(isGlassEnabled, isLight, surfaceElevated) {
        if (isGlassEnabled) {
            if (isLight) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.80f),
                        Color.White.copy(alpha = 0.68f)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF181B28).copy(alpha = 0.76f),
                        Color(0xFF0F1018).copy(alpha = 0.68f)
                    )
                )
            }
        } else {
            SolidColor(surfaceElevated.copy(alpha = 0.96f))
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
            .shadow(
                elevation = if (isGlassEnabled) 14.dp else 6.dp,
                shape = MiniPlayerCardShape,
                ambientColor = if (isGlassEnabled) songAccent.copy(alpha = 0.30f) else (if (isLight) Color.Transparent else Color.Black),
                spotColor = if (isGlassEnabled) songAccent.copy(alpha = 0.40f) else (if (isLight) Color.Black.copy(alpha = 0.10f) else Color.Black)
            )
            .clip(MiniPlayerCardShape)
            .then(glassBorderModifier)
            .background(backgroundBrush)
            .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
            .pointerInput(title, artist) {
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
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            } else if (absX > absY) {
                                if (totalDragX < -swipeThresholdPx) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNext()
                                } else if (totalDragX > swipeThresholdPx) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPrevious()
                                }
                            }
                        }
                        scope.launch {
                            dragOffsetX.animateTo(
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
                        scope.launch { dragOffsetX.animateTo(0f) }
                        totalDragX = 0f
                        totalDragY = 0f
                        isDragConsumed = false
                    },
                    onDrag = { change, dragAmount ->
                        totalDragX += dragAmount.x
                        totalDragY += dragAmount.y

                        if (!isDragConsumed && totalDragY < -with(density) { 42.dp.toPx() } && abs(totalDragY) > abs(totalDragX)) {
                            isDragConsumed = true
                            change.consume()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        } else if (abs(totalDragX) > abs(totalDragY)) {
                            change.consume()
                            scope.launch {
                                dragOffsetX.snapTo((totalDragX * 0.35f).coerceIn(-70f, 70f))
                            }
                        }
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    ) {
        // Layer 1: Full-Bleed Cover Art Banner
        if (coverBitmap != null) {
            val bannerModifier = if (coverStyle == NowPlayingCoverStyle.VINYL) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .morphMini(morphAnchors, MorphPart.Cover)
            }
            Image(
                bitmap = coverBitmap!!.asImageBitmap(),
                contentDescription = "Cover Art Banner",
                contentScale = ContentScale.Crop,
                modifier = bannerModifier
            )
        } else {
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

        // Layer 3: Vignette vertikal bawah
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bannerVignetteBrush)
        )

        // Layer 4: Foreground Content (Tombol Play/Pause circular di kiri & Info Lagu)
        val bannerPlayBg = if (isLight) Color.White.copy(alpha = 0.88f) else Color.Black.copy(alpha = 0.35f)
        val bannerPlayBorder = if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.48f)
        val bannerPlayTint = if (isLight) {
            if (isGlassEnabled) songAccent else KanaTheme.colors.onBackground
        } else Color.White
        val bannerTitleColor = if (isLight) KanaTheme.colors.onBackground else Color.White
        val bannerArtistColor = if (isLight) KanaTheme.colors.onBackground.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.78f)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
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
                    text = title ?: "Unknown Track",
                    style = KanaTheme.typography.titleItem.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        letterSpacing = 0.15.sp
                    ),
                    color = bannerTitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .basicMarquee()
                        .morphMini(morphAnchors, MorphPart.Title)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = artist ?: "Unknown Artist",
                    style = KanaTheme.typography.caption.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = bannerArtistColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .basicMarquee()
                        .morphMini(morphAnchors, MorphPart.Artist)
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

        // Layer 5: Progress line di bawah
        if (progressFraction > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(fraction = progressFraction.coerceIn(0f, 1f))
                    .height(2.5.dp)
                    .background(if (isGlassEnabled) songAccent else KanaTheme.colors.accent)
            )
        }
    }
}
