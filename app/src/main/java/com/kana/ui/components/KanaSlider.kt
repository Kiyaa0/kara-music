package com.kana.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kana.ui.theme.KanaTheme

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback

@Composable
fun KanaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    activeTrackColor: Color? = null,
    inactiveTrackColor: Color? = null,
    abLoopStartFraction: Float? = null,
    abLoopEndFraction: Float? = null,
    abLoopHighlightColor: Color? = null,
    onValueChangeFinished: (() -> Unit)? = null
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 4.dp,
        animationSpec = tween(durationMillis = 150),
        label = "KanaSliderHeight"
    )

    val currentFraction = if (isDragging) {
        dragProgress
    } else {
        if (valueRange.endInclusive > valueRange.start) {
            ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    val resolvedActiveColor = activeTrackColor ?: KanaTheme.colors.accent
    val resolvedInactiveColor = inactiveTrackColor ?: KanaTheme.colors.onBackground.copy(alpha = 0.24f)
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(valueRange) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isDragging = true
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    var currentX = down.position.x.coerceIn(0f, width)
                    var fraction = currentX / width
                    dragProgress = fraction
                    val newValue = valueRange.start + fraction * (valueRange.endInclusive - valueRange.start)
                    onValueChange(newValue)

                    val pointerId = down.id
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.changedToUp()) {
                            change.consume()
                            break
                        }
                        if (change.positionChange() != Offset.Zero) {
                            change.consume()
                            currentX = change.position.x.coerceIn(0f, width)
                            fraction = currentX / width
                            dragProgress = fraction
                            val updatedVal = valueRange.start + fraction * (valueRange.endInclusive - valueRange.start)
                            onValueChange(updatedVal)
                        }
                    }

                    val finalValue = valueRange.start + dragProgress * (valueRange.endInclusive - valueRange.start)
                    onValueChange(finalValue)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChangeFinished?.invoke()
                    isDragging = false
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val shape = RoundedCornerShape(percent = 50)

        // Inactive Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(shape)
                .background(resolvedInactiveColor)
        )

        // Active Track
        Box(
            modifier = Modifier
                .fillMaxWidth(currentFraction)
                .height(trackHeight)
                .clip(shape)
                .background(resolvedActiveColor)
        )

        // A-B Loop Range & Pin Markers
        if (abLoopStartFraction != null) {
            val startF = abLoopStartFraction.coerceIn(0f, 1f)
            val endF = (abLoopEndFraction ?: 1f).coerceIn(startF, 1f)
            val loopWidthFraction = (endF - startF).coerceAtLeast(0f)
            val loopColor = abLoopHighlightColor ?: resolvedActiveColor

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight + 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val fullWidth = maxWidth
                val startOffset = fullWidth * startF
                val loopWidth = fullWidth * loopWidthFraction

                // Highlighted interval bar
                if (loopWidthFraction > 0.001f) {
                    Box(
                        modifier = Modifier
                            .offset(x = startOffset)
                            .width(loopWidth)
                            .height(trackHeight + 2.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(loopColor.copy(alpha = 0.35f))
                            .border(1.dp, loopColor.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                    )
                }

                // Marker A Pin
                Box(
                    modifier = Modifier
                        .offset(x = (startOffset - 1.dp).coerceAtLeast(0.dp))
                        .width(3.dp)
                        .height(trackHeight + 8.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(loopColor)
                )

                // Marker B Pin (if set)
                if (abLoopEndFraction != null) {
                    val endOffset = (fullWidth * endF - 2.dp).coerceAtLeast(0.dp)
                    Box(
                        modifier = Modifier
                            .offset(x = endOffset)
                            .width(3.dp)
                            .height(trackHeight + 8.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(loopColor)
                    )
                }
            }
        }
    }
}
