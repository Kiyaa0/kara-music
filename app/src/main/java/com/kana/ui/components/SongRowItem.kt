package com.kana.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.theme.KanaTheme
import com.kana.util.TimeFormat
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRowItem(
    song: Song,
    isPlaying: Boolean,
    thumbnailLoader: ThumbnailLoader?,
    trackNumber: Int? = null,
    showCover: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onOptionsClick: () -> Unit = onLongClick,
    onSwipeToQueue: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }
    val density = LocalDensity.current
    val view = LocalView.current
    val swipeThresholdPx = with(density) { 76.dp.toPx() }
    val maxDragPx = with(density) { 140.dp.toPx() }
    var hasHapticTriggered by remember { mutableStateOf(false) }
    val isDragging = abs(dragOffsetX.value) > 1f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .then(
                if (isDragging) Modifier.clip(RoundedCornerShape(12.dp)) else Modifier
            )
    ) {
        // --- Layer 1: Swipe Action Background (Vibrant Green on the right side) ---
        if (isDragging) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF10B981))
                    .padding(end = 20.dp)
                    .graphicsLayer {
                        val currentVal = dragOffsetX.value
                        alpha = if (currentVal < -2f) {
                            (abs(currentVal) / swipeThresholdPx).coerceIn(0f, 1f)
                        } else 0f
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Antrian",
                        style = KanaTheme.typography.titleItem.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = Color.White
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_queue),
                        contentDescription = "Tambahkan ke Antrian",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // --- Layer 2: Foreground Song Row (Draggable, Clickable, LongClickable) ---
        Row(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(dragOffsetX.value.roundToInt(), 0) }
                .then(
                    if (isDragging) Modifier.background(KanaTheme.colors.background) else Modifier
                )
                .pointerInput(song) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            hasHapticTriggered = false
                        },
                        onDragEnd = {
                            val finalOffset = dragOffsetX.value
                            val absFinal = abs(finalOffset)
                            coroutineScope.launch {
                                if (absFinal >= swipeThresholdPx) {
                                    onSwipeToQueue()
                                    try {
                                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    } catch (_: Exception) {}
                                }
                                // Smooth return with NO bounce
                                dragOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                dragOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            // Allow dragging to the left (negative offset)
                            if (dragAmount < 0f || dragOffsetX.value < 0f) {
                                change.consume()
                                val nextOffset = (dragOffsetX.value + dragAmount).coerceIn(-maxDragPx, 0f)
                                val currentAbs = abs(nextOffset)
                                if (currentAbs >= swipeThresholdPx && !hasHapticTriggered) {
                                    hasHapticTriggered = true
                                    try {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    } catch (_: Exception) {}
                                } else if (currentAbs < swipeThresholdPx) {
                                    hasHapticTriggered = false
                                }
                                coroutineScope.launch {
                                    dragOffsetX.snapTo(nextOffset)
                                }
                            }
                        }
                    )
                }
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Track Number (Optional, for Album view)
            if (trackNumber != null) {
                Text(
                    text = "$trackNumber",
                    style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                    color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.width(32.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }

            // Cover Art (Optional)
            if (showCover) {
                val isKawaii = KanaTheme.isKawaiiPop
                CoverArt(
                    artworkUri = song.artworkUri ?: song.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = if (isKawaii) 12.dp else 8.dp,
                    sizeDp = 48,
                    modifier = Modifier
                        .size(46.dp)
                        .then(
                            if (isKawaii) Modifier.border(
                                2.dp,
                                com.kana.ui.theme.KawaiiColors.Navy,
                                RoundedCornerShape(12.dp)
                            ) else Modifier
                        )
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            // Song Info (Title & Artist)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = KanaTheme.typography.titleItem.copy(fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium),
                    color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${song.artist} · ${song.album}",
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Duration
            Text(
                text = TimeFormat.formatMs(song.durationMs),
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )

            // 3-Dots Action Button - Tanpa border lingkaran, dipertegas di semua tema
            IconButton(
                onClick = onOptionsClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_more_vert),
                    contentDescription = "Opsi Lagu",
                    tint = KanaTheme.colors.onBackground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
