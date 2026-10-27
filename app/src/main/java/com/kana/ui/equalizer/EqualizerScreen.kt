package com.kana.ui.equalizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.ui.theme.KanaTheme
import kotlin.math.roundToInt

private val FREQUENCY_LABELS = listOf(
    "31Hz", "62Hz", "125Hz", "250Hz", "500Hz",
    "1kHz", "2kHz", "4kHz", "8kHz", "16kHz"
)

private val PRESETS = mapOf(
    "Flat" to floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    "Bass Boost" to floatArrayOf(6f, 5.5f, 4f, 2f, 0.5f, 0f, 0f, 0f, 0f, 0f),
    "Treble Boost" to floatArrayOf(0f, 0f, 0f, 0f, 0.5f, 1.5f, 3f, 5f, 6.5f, 7f),
    "Vocal" to floatArrayOf(-1f, 0f, 1f, 3f, 4.5f, 4f, 2.5f, 1f, 0f, -1f),
    "Rock" to floatArrayOf(4.5f, 3.5f, 2f, 0f, -1f, -0.5f, 1.5f, 3f, 4.5f, 5f),
    "Pop" to floatArrayOf(1.5f, 2.5f, 3.5f, 3f, 1.5f, 0f, 1.5f, 2.5f, 3f, 2f),
    "Electronic" to floatArrayOf(5.5f, 4.5f, 2f, 0f, -1.5f, 1f, 2f, 3.5f, 5f, 5.5f),
    "Acoustic" to floatArrayOf(3f, 2f, 1.5f, 1f, 1.5f, 2f, 3f, 3.5f, 3f, 2f)
)

/**
 * Modern Audiophile Equalizer & Sound Stage Screen (Mockup v1.0).
 * Provides a 10-band interactive graphical equalizer with live curve rendering,
 * sound presets, Bass Boost, Virtualizer, and Pre-Amp controls.
 */
@Composable
fun EqualizerScreen(
    modifier: Modifier = Modifier
) {
    var isEnabled by remember { mutableStateOf(true) }
    var selectedPreset by remember { mutableStateOf("Flat") }
    var bandGains by remember {
        mutableStateOf(floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f))
    }
    var bassBoost by remember { mutableFloatStateOf(20f) }
    var virtualizer by remember { mutableFloatStateOf(10f) }
    var preAmpGain by remember { mutableFloatStateOf(0f) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(KanaTheme.colors.background),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = KanaTheme.spacing.bottomListScrollPadding,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header (Title, Subtitle & Master EQ Toggle)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(id = R.string.equalizer),
                        style = KanaTheme.typography.titleScreen.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = KanaTheme.colors.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isEnabled) "DSP Aktif · 10-Band Hi-Fi" else "Bypass · Suara Asli Flat",
                        style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                        color = if (isEnabled) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isEnabled) "AKTIF" else "OFF",
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = if (isEnabled) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = KanaTheme.colors.surface,
                            checkedTrackColor = KanaTheme.colors.accent,
                            uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                            uncheckedTrackColor = KanaTheme.colors.surface
                        )
                    )
                }
            }
        }

        // 2. Mockup Status Badge
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(KanaTheme.colors.accent.copy(alpha = 0.10f))
                    .border(1.dp, KanaTheme.colors.accent.copy(alpha = 0.20f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_equalizer),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mockup Equalizer DSP (v1.0)",
                            style = KanaTheme.typography.caption.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            color = KanaTheme.colors.accent
                        )
                        Text(
                            text = "Tata letak kontrol audio siap untuk disambungkan ke AudioTrack EQ DSP pada rilis final.",
                            style = KanaTheme.typography.caption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Preset Horizontal Selector Chips
        item {
            Column {
                Text(
                    text = "Preset Suara",
                    style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PRESETS.keys.forEach { presetName ->
                        val isSelected = selectedPreset == presetName
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isSelected) KanaTheme.colors.accent
                                    else KanaTheme.colors.surfaceElevated
                                )
                                .clickable {
                                    selectedPreset = presetName
                                    PRESETS[presetName]?.let { presetCurve ->
                                        bandGains = presetCurve.copyOf()
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = presetName,
                                style = KanaTheme.typography.caption.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                ),
                                color = if (isSelected) KanaTheme.colors.surface else KanaTheme.colors.onBackground
                            )
                        }
                    }

                    // Custom Indicator
                    val isCustom = !PRESETS.containsKey(selectedPreset)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isCustom) KanaTheme.colors.accent
                                else KanaTheme.colors.surfaceElevated
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Custom",
                            style = KanaTheme.typography.caption.copy(
                                fontWeight = if (isCustom) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            color = if (isCustom) KanaTheme.colors.surface else KanaTheme.colors.onBackground
                        )
                    }
                }
            }
        }

        // 4. Equalizer Curve Visualizer & 10-Band Sliders Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .border(1.dp, KanaTheme.colors.onBackground.copy(alpha = 0.06f), RoundedCornerShape(24.dp))
                    .alpha(if (isEnabled) 1.0f else 0.40f)
                    .padding(16.dp)
            ) {
                Column {
                    // Header of the card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Grafik Respon Frekuensi",
                            style = KanaTheme.typography.caption.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 0.5.sp
                            ),
                            color = KanaTheme.colors.accent
                        )

                        Text(
                            text = "Rentang: ±12 dB",
                            style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Kurva visualisasi respons frekuensi (Smooth Bezier Spline)
                    EqualizerCurveVisualizer(
                        bandGains = bandGains,
                        accentColor = KanaTheme.colors.accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KanaTheme.colors.surface)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 10 Interactive Vertical Sliders
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FREQUENCY_LABELS.forEachIndexed { index, freqLabel ->
                            val currentGain = bandGains.getOrElse(index) { 0f }
                            VerticalBandSlider(
                                frequency = freqLabel,
                                gainDb = currentGain,
                                enabled = isEnabled,
                                onGainChange = { newGain ->
                                    val updated = bandGains.copyOf()
                                    updated[index] = newGain
                                    bandGains = updated
                                    selectedPreset = "Custom"
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. Sound Enhancement Stage (Bass Boost, Virtualizer & Pre-Amp)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isEnabled) 1.0f else 0.40f)
            ) {
                Text(
                    text = "Panggung Suara (Sound Stage)",
                    style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(KanaTheme.colors.surfaceElevated)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Bass Boost
                        SoundEnhancementItem(
                            title = "Bass Boost (Sub-Woofer)",
                            valueText = "${bassBoost.roundToInt()}%",
                            value = bassBoost,
                            valueRange = 0f..100f,
                            iconRes = R.drawable.ic_speaker,
                            onValueChange = { bassBoost = it }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(KanaTheme.colors.onBackground.copy(alpha = 0.06f))
                        )

                        // Virtualizer (3D Surround Soundstage)
                        SoundEnhancementItem(
                            title = "Surround Virtualizer (Soundstage)",
                            valueText = "${virtualizer.roundToInt()}%",
                            value = virtualizer,
                            valueRange = 0f..100f,
                            iconRes = R.drawable.ic_radio,
                            onValueChange = { virtualizer = it }
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(KanaTheme.colors.onBackground.copy(alpha = 0.06f))
                        )

                        // Pre-Amp Headroom Gain (-6 dB to +6 dB)
                        SoundEnhancementItem(
                            title = "Pre-Amp Gain (Headroom Proteksi)",
                            valueText = "${if (preAmpGain > 0) "+%.1f" else "%.1f"} dB".format(preAmpGain),
                            value = preAmpGain,
                            valueRange = -6f..6f,
                            iconRes = R.drawable.ic_volume_up,
                            onValueChange = { preAmpGain = it }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Visual kurva respon frekuensi yang menghubungkan 10 titik band gain dengan kurva lembut.
 */
@Composable
private fun EqualizerCurveVisualizer(
    bandGains: FloatArray,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val midY = height / 2f

        // Garis batas tengah (0 dB baseline)
        drawLine(
            color = Color.White.copy(alpha = 0.12f),
            start = Offset(0f, midY),
            end = Offset(width, midY),
            strokeWidth = 1.dp.toPx()
        )

        if (bandGains.isEmpty()) return@Canvas

        val stepX = width / (bandGains.size - 1).coerceAtLeast(1)
        val points = bandGains.mapIndexed { idx, gain ->
            val clampedGain = gain.coerceIn(-12f, 12f)
            // -12 dB -> bottom (height), +12 dB -> top (0)
            val normalizedY = midY - (clampedGain / 12f) * (midY * 0.85f)
            Offset(idx * stepX, normalizedY)
        }

        // Buat path kurva halus
        val curvePath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val controlX = (p0.x + p1.x) / 2f
                cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
            }
        }

        // Isi gradien di bawah kurva
        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                startY = 0f,
                endY = height
            )
        )

        // Gambar garis kurva utama
        drawPath(
            path = curvePath,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx())
        )

        // Gambar titik-titik kontrol band
        points.forEach { pt ->
            drawCircle(
                color = accentColor,
                radius = 3.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = Color.White,
                radius = 1.5.dp.toPx(),
                center = pt
            )
        }
    }
}

/**
 * Slider band frekuensi vertikal interaktif yang responsif terhadap sentuhan/drag.
 */
@Composable
private fun VerticalBandSlider(
    frequency: String,
    gainDb: Float,
    enabled: Boolean,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var componentHeightPx by remember { mutableFloatStateOf(180f) }

    Column(
        modifier = modifier.width(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pill nilai dB
        val gainInt = gainDb.roundToInt()
        val textDb = if (gainInt > 0) "+$gainInt" else "$gainInt"
        Text(
            text = textDb,
            style = KanaTheme.typography.caption.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = if (gainInt != 0) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Track Slider Vertikal Kustom
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(130.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(KanaTheme.colors.surface)
                .onSizeChanged { componentHeightPx = it.height.toFloat() }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val ratio = 1f - (offset.y / componentHeightPx).coerceIn(0f, 1f)
                        val newGain = (ratio * 24f) - 12f // -12 to +12
                        onGainChange(newGain.coerceIn(-12f, 12f))
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures { change, _ ->
                        change.consume()
                        val ratio = 1f - (change.position.y / componentHeightPx).coerceIn(0f, 1f)
                        val newGain = (ratio * 24f) - 12f
                        onGainChange(newGain.coerceIn(-12f, 12f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Garis tengah 0 dB
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.14f))
            )

            // Posisi jempol slider vertikal
            // gain: +12 -> ratio = 1.0 (top), -12 -> ratio = 0.0 (bottom)
            val thumbRatio = ((gainDb + 12f) / 24f).coerceIn(0f, 1f)

            // Fill bar indikator warna
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(KanaTheme.colors.accent.copy(alpha = 0.20f))
            )

            // Knob jempol
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxHeight(fraction = thumbRatio.coerceAtLeast(0.01f))
                    .width(4.dp)
                    .background(KanaTheme.colors.accent)
            )

            // Knob bundar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (130 * thumbRatio - 9).coerceIn(0f, 112f).dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(KanaTheme.colors.accent)
                    .border(2.dp, Color.White, CircleShape)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Label Frekuensi
        Text(
            text = frequency,
            style = KanaTheme.typography.caption.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            ),
            color = KanaTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * Item pengatur efek suara (Bass Boost, Virtualizer, Pre-Amp).
 */
@Composable
private fun SoundEnhancementItem(
    title: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    iconRes: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = KanaTheme.colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = KanaTheme.typography.body.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = KanaTheme.colors.onBackground
                )
            }

            Text(
                text = valueText,
                style = KanaTheme.typography.caption.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = KanaTheme.colors.accent
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = KanaTheme.colors.accent,
                activeTrackColor = KanaTheme.colors.accent,
                inactiveTrackColor = KanaTheme.colors.surface
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
