package com.kana.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.ThumbnailLoader
import com.kana.ui.theme.KanaTheme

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
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(22.dp)
    val isLight = KanaTheme.colors.isLight
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 36.dp.toPx() }
    val dragOffsetX = remember { Animatable(0f) }
    var totalDragX by remember { mutableFloatStateOf(0f) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    var isDragConsumed by remember { mutableStateOf(false) }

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
            shape = cardShape
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isGlassEnabled) 14.dp else 6.dp,
                shape = cardShape,
                ambientColor = if (isGlassEnabled) songAccent.copy(alpha = 0.30f) else Color.Black,
                spotColor = if (isGlassEnabled) songAccent.copy(alpha = 0.40f) else Color.Black
            )
            .clip(cardShape)
            .then(glassBorderModifier)
            .background(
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
                    SolidColor(KanaTheme.colors.surfaceElevated.copy(alpha = 0.96f))
                }
            )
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
        // Authentic cut-glass top highlight bevel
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
                                Color.White.copy(alpha = if (isLight) 0.60f else 0.30f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoverArt(
                artworkUri = artworkUri,
                thumbnailLoader = thumbnailLoader,
                cornerRadius = 14.dp,
                sizeDp = 48,
                modifier = Modifier.size(46.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title ?: "Unknown Track",
                    style = KanaTheme.typography.titleItem,
                    color = KanaTheme.colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = artist ?: "Unknown Artist",
                    style = KanaTheme.typography.body,
                    color = KanaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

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

            Spacer(modifier = Modifier.width(2.dp))

            TransportButton(
                iconRes = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                onClick = onPlayPause,
                targetSize = 44.dp,
                iconSize = 26.dp,
                hasCircularDisc = false,
                contentColor = if (isGlassEnabled) songAccent else KanaTheme.colors.onBackground,
                contentDescription = if (isPlaying) "Pause" else "Play"
            )

            Spacer(modifier = Modifier.width(2.dp))

            TransportButton(
                iconRes = R.drawable.ic_skip_next,
                onClick = onNext,
                targetSize = 44.dp,
                iconSize = 26.dp,
                hasCircularDisc = false,
                contentColor = if (isGlassEnabled) songAccent else KanaTheme.colors.onBackground,
                contentDescription = "Next"
            )
        }

        // Progress line neatly contained inside card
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
