package com.kana.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kana.ui.theme.KanaTheme
import kotlin.math.abs

@Composable
fun KanaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    touchHeight: Dp = 48.dp,
    allowVerticalScroll: Boolean = false,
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

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0f)
    val currentFraction = if (isDragging) {
        dragProgress
    } else {
        if (span > 0f) {
            ((value - valueRange.start) / span).coerceIn(0f, 1f)
        } else {
            0f
        }
    }

    val resolvedActiveColor = activeTrackColor ?: KanaTheme.colors.accent
    val resolvedInactiveColor = inactiveTrackColor ?: KanaTheme.colors.onBackground.copy(alpha = 0.24f)
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val currentRange by rememberUpdatedState(valueRange)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .then(
                if (enabled) {
                    Modifier.pointerInput(allowVerticalScroll) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            val range = currentRange
                            val rangeSpan = range.endInclusive - range.start

                            if (!allowVerticalScroll) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isDragging = true
                                try {
                                    var currentX = down.position.x.coerceIn(0f, width)
                                    var fraction = currentX / width
                                    dragProgress = fraction
                                    currentOnValueChange(range.start + fraction * rangeSpan)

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
                                            currentOnValueChange(range.start + fraction * rangeSpan)
                                        }
                                    }

                                    currentOnValueChange(range.start + dragProgress * rangeSpan)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnValueChangeFinished?.invoke()
                                } finally {
                                    isDragging = false
                                }
                            } else {
                                // Yield vertical swipes to parent LazyColumn; lock horizontal drag or quick tap
                                val startPos = down.position
                                var lockedHorizontal = false
                                var abortedForScroll = false
                                val pointerId = down.id

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (change.changedToUp()) {
                                            if (!abortedForScroll) {
                                                change.consume()
                                                val f = (change.position.x / width).coerceIn(0f, 1f)
                                                dragProgress = f
                                                currentOnValueChange(range.start + f * rangeSpan)
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                currentOnValueChangeFinished?.invoke()
                                            }
                                            break
                                        }

                                        if (!lockedHorizontal && !abortedForScroll) {
                                            val dx = abs(change.position.x - startPos.x)
                                            val dy = abs(change.position.y - startPos.y)
                                            if (dy > touchSlop && dy > dx * 1.15f) {
                                                abortedForScroll = true
                                            } else if (dx > touchSlop * 0.45f && dx >= dy) {
                                                lockedHorizontal = true
                                                isDragging = true
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }

                                        if (lockedHorizontal && change.positionChange() != Offset.Zero) {
                                            change.consume()
                                            val f = (change.position.x / width).coerceIn(0f, 1f)
                                            dragProgress = f
                                            currentOnValueChange(range.start + f * rangeSpan)
                                        }
                                    }
                                } finally {
                                    isDragging = false
                                }
                            }
                        }
                    }
                } else Modifier
            ),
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

                Box(
                    modifier = Modifier
                        .offset(x = (startOffset - 1.dp).coerceAtLeast(0.dp))
                        .width(3.dp)
                        .height(trackHeight + 8.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(loopColor)
                )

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

/**
 * Bidirectional slim slider aligned to KanaSlider style, filling outward from [centerValue]
 * (ideal for EQ gain, Pre-Amp, Tone, and Left/Right Channel Balance).
 */
@Composable
fun KanaCenterSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = -12f..12f,
    centerValue: Float = 0f,
    enabled: Boolean = true,
    touchHeight: Dp = 36.dp,
    activeTrackColor: Color? = null,
    inactiveTrackColor: Color? = null,
    onResetToCenter: (() -> Unit)? = null
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0.5f) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 4.dp,
        animationSpec = tween(durationMillis = 150),
        label = "KanaCenterSliderHeight"
    )

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val centerFraction = ((centerValue - valueRange.start) / span).coerceIn(0f, 1f)
    val currentFraction = if (isDragging) {
        dragProgress
    } else {
        ((value - valueRange.start) / span).coerceIn(0f, 1f)
    }

    val resolvedActiveColor = activeTrackColor ?: KanaTheme.colors.accent
    val resolvedInactiveColor = inactiveTrackColor ?: KanaTheme.colors.onBackground.copy(alpha = 0.20f)
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    val currentRange by rememberUpdatedState(valueRange)
    val currentCenter by rememberUpdatedState(centerValue)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnReset by rememberUpdatedState(onResetToCenter)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .then(
                if (enabled) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            val range = currentRange
                            val rangeSpan = (range.endInclusive - range.start).coerceAtLeast(0.0001f)
                            val centerVal = currentCenter
                            val centerFrac = ((centerVal - range.start) / rangeSpan).coerceIn(0f, 1f)

                            val startPos = down.position
                            var lockedHorizontal = false
                            var abortedForScroll = false
                            var wasAtCenter = abs((startPos.x / width) - centerFrac) < 0.025f
                            val pointerId = down.id

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (change.changedToUp()) {
                                        if (!abortedForScroll) {
                                            change.consume()
                                            if (!lockedHorizontal) {
                                                // Tap or Double-Tap
                                                val now = System.currentTimeMillis()
                                                val distFromLastTap = (change.position - lastTapPos).getDistance()
                                                if (now - lastTapTimeMs < 300L && distFromLastTap < touchSlop * 2f) {
                                                    lastTapTimeMs = 0L
                                                    dragProgress = centerFrac
                                                    if (currentOnReset != null) {
                                                        currentOnReset?.invoke()
                                                    } else {
                                                        currentOnValueChange(centerVal)
                                                    }
                                                } else {
                                                    lastTapTimeMs = now
                                                    lastTapPos = change.position
                                                    val f = (change.position.x / width).coerceIn(0f, 1f)
                                                    val atCenter = abs(f - centerFrac) < 0.03f
                                                    dragProgress = if (atCenter) centerFrac else f
                                                    currentOnValueChange(if (atCenter) centerVal else range.start + f * rangeSpan)
                                                }
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else {
                                                val finalVal = if (abs(dragProgress - centerFrac) < 0.022f) {
                                                    centerVal
                                                } else {
                                                    range.start + dragProgress * rangeSpan
                                                }
                                                currentOnValueChange(finalVal)
                                            }
                                        }
                                        break
                                    }

                                    if (!lockedHorizontal && !abortedForScroll) {
                                        val dx = abs(change.position.x - startPos.x)
                                        val dy = abs(change.position.y - startPos.y)
                                        if (dy > touchSlop && dy > dx * 1.15f) {
                                            abortedForScroll = true
                                        } else if (dx > touchSlop * 0.45f && dx >= dy) {
                                            lockedHorizontal = true
                                            isDragging = true
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }

                                    if (lockedHorizontal && change.positionChange() != Offset.Zero) {
                                        change.consume()
                                        val f = (change.position.x / width).coerceIn(0f, 1f)
                                        val nowAtCenter = abs(f - centerFrac) < 0.022f
                                        if (nowAtCenter && !wasAtCenter) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        wasAtCenter = nowAtCenter
                                        dragProgress = if (nowAtCenter) centerFrac else f
                                        currentOnValueChange(if (nowAtCenter) centerVal else range.start + f * rangeSpan)
                                    }
                                }
                            } finally {
                                isDragging = false
                            }
                        }
                    }
                } else Modifier
            ),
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

        // Bidirectional Active Fill + Center Tick
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight + 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val fullWidth = maxWidth
            val minF = minOf(centerFraction, currentFraction)
            val maxF = maxOf(centerFraction, currentFraction)
            val fillWidth = fullWidth * (maxF - minF).coerceAtLeast(0f)

            if (fillWidth > 1.dp) {
                Box(
                    modifier = Modifier
                        .offset(x = fullWidth * minF)
                        .width(fillWidth)
                        .height(trackHeight)
                        .clip(shape)
                        .background(resolvedActiveColor)
                )
            }

            // Center 0-point marker
            Box(
                modifier = Modifier
                    .offset(x = (fullWidth * centerFraction - 1.dp).coerceAtLeast(0.dp))
                    .width(2.dp)
                    .height(trackHeight + 4.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(KanaTheme.colors.onBackground.copy(alpha = 0.45f))
            )
        }
    }
}
