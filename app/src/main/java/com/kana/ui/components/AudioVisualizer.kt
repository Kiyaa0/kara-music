package com.kana.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kana.ui.theme.KanaTheme
import kotlin.math.sin

enum class VisualizerStyle(val label: String) {
    BARS("Spectrum Bars"),
    WAVE("Smooth Waveform"),
    DOTS("Neon Pulse")
}

@Composable
fun AudioVisualizer(
    isPlaying: Boolean,
    accentColor: Color = KanaTheme.colors.accent,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp,
    barCount: Int = 30,
    initialStyle: VisualizerStyle = VisualizerStyle.BARS
) {
    var style by remember { mutableStateOf(initialStyle) }
    val haptic = LocalHapticFeedback.current

    val infiniteTransition = rememberInfiniteTransition(label = "VisualizerClock")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Phase"
    )

    // Smooth activity factor (rises when playing, settles to rest when paused)
    val activityAnim = remember { Animatable(if (isPlaying) 1f else 0.15f) }
    LaunchedEffect(isPlaying) {
        activityAnim.animateTo(
            targetValue = if (isPlaying) 1f else 0.15f,
            animationSpec = tween(durationMillis = 400)
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                style = when (style) {
                    VisualizerStyle.BARS -> VisualizerStyle.WAVE
                    VisualizerStyle.WAVE -> VisualizerStyle.DOTS
                    VisualizerStyle.DOTS -> VisualizerStyle.BARS
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val activity = activityAnim.value

            val gradientBrush = Brush.verticalGradient(
                colors = listOf(
                    accentColor,
                    accentColor.copy(alpha = 0.40f)
                ),
                startY = 0f,
                endY = canvasHeight
            )

            when (style) {
                VisualizerStyle.BARS -> {
                    val gap = 3.dp.toPx()
                    val totalGap = (barCount - 1) * gap
                    val barWidth = ((canvasWidth - totalGap) / barCount).coerceAtLeast(2f)

                    for (i in 0 until barCount) {
                        val normX = i.toFloat() / barCount.toFloat()
                        // Multi-harmonic synthesized waveform curve
                        val harmonic1 = sin(Math.toRadians((phase * 2.2 + i * 16.0)).toFloat())
                        val harmonic2 = sin(Math.toRadians((phase * 4.0 - i * 22.0)).toFloat()) * 0.5f
                        val harmonic3 = sin(Math.toRadians((phase * 1.1 + i * 8.0)).toFloat()) * 0.3f
                        val centerWeight = 1f - (2f * normX - 1f) * (2f * normX - 1f) * 0.45f

                        val rawMagnitude = ((harmonic1 + harmonic2 + harmonic3 + 1.8f) / 3.6f)
                        val magnitude = (rawMagnitude * centerWeight).coerceIn(0.08f, 1.0f) * activity

                        val barHeight = (canvasHeight * 0.88f * magnitude).coerceAtLeast(3.dp.toPx())
                        val left = i * (barWidth + gap)
                        val top = (canvasHeight - barHeight) / 2f

                        drawRoundRect(
                            brush = gradientBrush,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }

                VisualizerStyle.WAVE -> {
                    val path = Path()
                    val fillPath = Path()
                    val step = (canvasWidth / 64f).coerceAtLeast(1f)
                    val midY = canvasHeight / 2f

                    path.moveTo(0f, midY)
                    fillPath.moveTo(0f, canvasHeight)
                    fillPath.lineTo(0f, midY)

                    var x = 0f
                    while (x <= canvasWidth) {
                        val norm = x / canvasWidth
                        val wave = (sin(Math.toRadians((phase * 3.0 + norm * 720.0)).toFloat()) * 0.6f +
                                sin(Math.toRadians((phase * 1.5 - norm * 360.0)).toFloat()) * 0.4f)
                        val envelope = sin(Math.PI * norm).toFloat()
                        val y = midY + wave * (canvasHeight * 0.38f * activity) * envelope

                        path.lineTo(x, y)
                        fillPath.lineTo(x, y)
                        x += step
                    }

                    fillPath.lineTo(canvasWidth, canvasHeight)
                    fillPath.close()

                    // Glowing fill under wave
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.25f * activity),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = canvasHeight
                        )
                    )

                    // Stroke wave line
                    drawPath(
                        path = path,
                        color = accentColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                }

                VisualizerStyle.DOTS -> {
                    val dotCount = (barCount * 0.75f).toInt().coerceAtLeast(12)
                    val spacing = canvasWidth / (dotCount + 1)
                    val midY = canvasHeight / 2f

                    for (i in 1..dotCount) {
                        val norm = i.toFloat() / dotCount.toFloat()
                        val offsetWave = sin(Math.toRadians((phase * 2.5 + i * 28.0)).toFloat())
                        val radius = (3.dp.toPx() + (offsetWave + 1f) * 1.5.dp.toPx() * activity).coerceIn(2.dp.toPx(), 6.dp.toPx())
                        val y = midY + offsetWave * (canvasHeight * 0.28f * activity)
                        val x = i * spacing

                        drawCircle(
                            color = accentColor.copy(alpha = (0.5f + (offsetWave + 1f) * 0.25f).coerceIn(0.3f, 1f)),
                            radius = radius,
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}
