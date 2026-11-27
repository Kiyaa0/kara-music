package com.kana.ui.equalizer

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kana.R
import com.kana.audio.OutputState
import com.kana.audio.dsp.BUILTIN_AUTO_EQ_MODELS
import com.kana.audio.dsp.BUILTIN_PRESETS
import com.kana.audio.dsp.BassTunerMode
import com.kana.audio.dsp.BiquadCoefficients
import com.kana.audio.dsp.BiquadMath
import com.kana.audio.dsp.COMPACT_FREQ_LABELS
import com.kana.audio.dsp.DspLiveTelemetry
import com.kana.audio.dsp.EqController
import com.kana.audio.dsp.EqDeviceProfileState
import com.kana.audio.dsp.EqTabSection
import com.kana.audio.dsp.EqUiState
import com.kana.audio.dsp.GRAPHIC_EQ_FREQUENCIES_HZ
import com.kana.audio.dsp.PeqBand
import com.kana.audio.dsp.PeqFilterType
import com.kana.audio.dsp.ReverbRoomPreset
import com.kana.audio.dsp.defaultPeqBands
import com.kana.settings.EqDspSettings
import com.kana.settings.EqEngineMode
import com.kana.settings.EqOutputRoute
import com.kana.settings.EqProcessingPrecision
import com.kana.ui.components.KanaCenterSlider
import com.kana.ui.components.KanaSlider
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

private object EqScreenSession {
    var selectedTab by mutableStateOf(EqTabSection.GRAPHIC)
    var lastSyncedDefaultMode by mutableStateOf<EqEngineMode?>(null)
    var selectedPeqBandIndex by mutableIntStateOf(0)
}

/**
 * Wavelet + Poweramp inspired Equalizer & Real-time DSP Screen.
 * Strictly follows .docs/rule.md:
 * 1. No nested "box inside box inside box" borders.
 * 2. All 10 graphic bands fit full-width with zero horizontal scroll.
 * 3. All horizontal sliders use KanaSlider / KanaCenterSlider slim tracks.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EqualizerScreen(
    isGlassEnabled: Boolean = false,
    songAccent: Color = KanaTheme.colors.accent,
    eqSettings: EqDspSettings = EqDspSettings(),
    eqController: EqController? = null,
    outputState: OutputState? = null,
    onOpenOutputSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val activeAccent = if (isGlassEnabled) songAccent else KanaTheme.colors.accent

    val fallbackUiState = remember { mutableStateOf(EqUiState()) }
    val eqUiState by (eqController?.uiState?.collectAsStateWithLifecycle() ?: fallbackUiState)
    val fallbackTelemetry = remember { DspLiveTelemetry() }
    val telemetry by (eqController?.telemetry?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(fallbackTelemetry) })

    LaunchedEffect(eqSettings.defaultMode) {
        if (EqScreenSession.lastSyncedDefaultMode != eqSettings.defaultMode) {
            EqScreenSession.lastSyncedDefaultMode = eqSettings.defaultMode
            EqScreenSession.selectedTab = when (eqSettings.defaultMode) {
                EqEngineMode.GRAPHIC_10 -> EqTabSection.GRAPHIC
                EqEngineMode.PARAMETRIC_8 -> EqTabSection.PARAMETRIC
            }
            eqController?.setActiveEqMode(eqSettings.defaultMode)
        }
    }

    val activeRouteKey = eqUiState.selectedDevice
    val profile = eqUiState.activeProfile
    fun updateProfile(transform: (EqDeviceProfileState) -> EqDeviceProfileState) {
        eqController?.updateActiveProfile(transform)
    }

    var showAutoEqSheet by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetToDelete by remember { mutableStateOf<String?>(null) }

    val isBitPerfectForcedBypass =
        eqUiState.bitPerfectBypassActive || ((outputState is OutputState.BitPerfectActive) && eqSettings.autoBypassBitPerfect)
    val isDspEffectivelyActive = profile.isEnabled && !isBitPerfectForcedBypass

    val cardShape = RoundedCornerShape(22.dp)
    val cardBaseModifier = Modifier
        .fillMaxWidth()
        .then(
            when {
                isGlassEnabled -> Modifier
                    .clip(cardShape)
                    .background(Glassmorphism.cardFillBrush(isLight = isLight, accentColor = activeAccent))
                    .border(Glassmorphism.specularBorder(isLight = isLight, accentColor = activeAccent), cardShape)
                isKawaii -> Modifier
                    .padding(bottom = BerryPopTokens.ShadowOffset)
                    .stickerOutline(
                        shape = cardShape,
                        fill = BerryPopTokens.Paper,
                        strokeWidth = BerryPopTokens.StrokeWidth,
                        shadowOffset = BerryPopTokens.ShadowOffset,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink
                    )
                else -> Modifier
                    .clip(cardShape)
                    .background(KanaTheme.colors.surfaceElevated)
                    .border(1.dp, KanaTheme.colors.outline, cardShape)
            }
        )

    val subtleTrackColor = when {
        isKawaii -> BerryPopTokens.AccentDim.copy(alpha = 0.55f)
        isGlassEnabled -> if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.18f)
        else -> KanaTheme.colors.onBackground.copy(alpha = 0.14f)
    }

    val hairlineColor = when {
        isKawaii -> BerryPopTokens.Ink.copy(alpha = 0.16f)
        isGlassEnabled -> if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
        else -> KanaTheme.colors.outline
    }

    val eqSwitchColors = if (isKawaii) {
        SwitchDefaults.colors(
            checkedThumbColor = BerryPopTokens.Paper,
            checkedTrackColor = activeAccent,
            checkedBorderColor = BerryPopTokens.Ink,
            uncheckedThumbColor = BerryPopTokens.InkSoft,
            uncheckedTrackColor = BerryPopTokens.Blush,
            uncheckedBorderColor = BerryPopTokens.Ink
        )
    } else {
        SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = activeAccent,
            uncheckedThumbColor = if (isGlassEnabled && !isLight) Color.White.copy(alpha = 0.78f) else KanaTheme.colors.onSurfaceVariant,
            uncheckedTrackColor = subtleTrackColor
        )
    }

    val allAutoEqModels = eqUiState.allAutoEqModels
    val activeAutoEqModel = allAutoEqModels.find { it.id == profile.autoEqModelId } ?: BUILTIN_AUTO_EQ_MODELS.first()
    val allPresets = eqUiState.allPresets

    val autoEqOverlayColor = if (abs(activeAccent.red - 0.96f) < 0.22f && activeAccent.green > 0.45f && activeAccent.blue < 0.35f) {
        Color(0xFF22D3EE)
    } else {
        Color(0xFFF59E0B)
    }
    val autoEqCurveOverlay = if (profile.autoEqEnabled && eqSettings.showTargetOverlay) {
        val strengthFactor = profile.autoEqStrength / 100f
        if (activeAutoEqModel.parametricBands.isNotEmpty()) {
            val sr = telemetry.sampleRateHz.takeIf { it > 0 }?.toDouble() ?: 48_000.0
            val coeffs = activeAutoEqModel.parametricBands.map {
                BiquadMath.designForPeq(it.copy(gainDb = it.gainDb * strengthFactor), sr)
            }
            GRAPHIC_EQ_FREQUENCIES_HZ.map { f ->
                coeffs.sumOf { BiquadMath.magnitudeDb(it, f.toDouble(), sr) }
                    .toFloat().coerceIn(-12f, 12f)
            }
        } else {
            activeAutoEqModel.curve10Band.map { it * strengthFactor }
        }
    } else null

    val peqVisibleCount = eqSettings.parametricBandsCount.coerceIn(5, 10)
    LaunchedEffect(peqVisibleCount) {
        if (EqScreenSession.selectedPeqBandIndex >= peqVisibleCount) {
            EqScreenSession.selectedPeqBandIndex = peqVisibleCount - 1
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isGlassEnabled || isKawaii) Modifier
                else Modifier.background(KanaTheme.colors.background)
            ),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = KanaTheme.spacing.bottomListScrollPadding,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header & Master Controls
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.equalizer),
                        style = KanaTheme.typography.titleScreen.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = KanaTheme.colors.onBackground
                    )
                    Spacer(modifier = Modifier.height(3.dp))

                    val modeTag = if (profile.activeEqMode == EqEngineMode.PARAMETRIC_8) "PEQ" else "GEQ"
                    val rateTag = if (telemetry.sampleRateHz > 0) " · ${telemetry.sampleRateHz / 1000}k" else ""
                    val statusText = when {
                        isBitPerfectForcedBypass -> "Bit-Perfect Active · DSP Auto-Bypassed"
                        !profile.isEnabled -> "DSP Off · Flat Output"
                        else -> {
                            val precisionTag =
                                if (eqSettings.precision == EqProcessingPrecision.FLOAT_64) "64-bit" else "32-bit"
                            val autoEqTag = if (profile.autoEqEnabled) " · AutoEq" else ""
                            "${activeRouteKey.label} · $modeTag · $precisionTag$rateTag$autoEqTag"
                        }
                    }
                    val statusColor = when {
                        isBitPerfectForcedBypass -> KanaTheme.colors.error
                        isDspEffectivelyActive -> activeAccent
                        else -> KanaTheme.colors.onSurfaceVariant
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .then(
                                if (onOpenOutputSheet != null) Modifier.clickable(onClick = onOpenOutputSheet)
                                else Modifier
                            )
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            style = KanaTheme.typography.caption.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = profile.isEnabled,
                    onCheckedChange = { enabled -> eqController?.setMasterEnabled(enabled) },
                    colors = eqSwitchColors
                )
            }
        }

        // 2. Output Device Profile Selector (if per-device profiles enabled)
        if (eqSettings.perDeviceProfile) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqOutputRoute.entries.forEach { route ->
                        val isSelected = eqUiState.selectedDevice == route
                        val iconRes = when (route) {
                            EqOutputRoute.SPEAKER -> R.drawable.ic_speaker
                            EqOutputRoute.WIRED_IEM -> R.drawable.ic_music_note
                            EqOutputRoute.BLUETOOTH -> R.drawable.ic_radio
                            EqOutputRoute.USB_DAC -> R.drawable.ic_usb
                        }
                        EqPillChip(
                            label = if (route == eqUiState.detectedRoute) "${route.label} •" else route.label,
                            iconRes = iconRes,
                            selected = isSelected,
                            accentColor = activeAccent,
                            isGlassEnabled = isGlassEnabled,
                            isLight = isLight,
                            onClick = { eqController?.selectOutputRoute(route) }
                        )
                    }
                }
            }
        }

        // 3. Mode Segmented Control (Graphic | Parametric | FX & Stage)
        item {
            val segShape = RoundedCornerShape(16.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isKawaii) Modifier.padding(bottom = 3.dp, end = 2.dp) else Modifier)
                    .then(
                        if (isKawaii) {
                            Modifier.stickerOutline(
                                shape = segShape,
                                fill = BerryPopTokens.Paper,
                                strokeWidth = 2.dp,
                                shadowOffset = 3.dp,
                                outlineColor = BerryPopTokens.Ink,
                                shadowColor = BerryPopTokens.Ink
                            )
                        } else {
                            Modifier
                                .clip(segShape)
                                .background(
                                    if (isGlassEnabled) {
                                        if (isLight) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f)
                                    } else {
                                        KanaTheme.colors.surfaceElevated
                                    }
                                )
                                .border(
                                    if (isGlassEnabled) Glassmorphism.specularBorder(isLight = isLight, width = 0.8.dp)
                                    else BorderStroke(1.dp, hairlineColor),
                                    segShape
                                )
                        }
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EqTabSection.entries.forEach { tab ->
                    val isSelected = EqScreenSession.selectedTab == tab
                    val itemShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(itemShape)
                            .background(if (isSelected) activeAccent else Color.Transparent)
                            .then(
                                if (isKawaii && isSelected) {
                                    Modifier.border(1.5.dp, BerryPopTokens.Ink, itemShape)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                EqScreenSession.selectedTab = tab
                                when (tab) {
                                    EqTabSection.GRAPHIC -> eqController?.setActiveEqMode(EqEngineMode.GRAPHIC_10)
                                    EqTabSection.PARAMETRIC -> eqController?.setActiveEqMode(EqEngineMode.PARAMETRIC_8)
                                    EqTabSection.FX_STAGE -> Unit
                                }
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = KanaTheme.typography.caption.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else if (isKawaii) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = when {
                                isSelected -> Color.White
                                isKawaii -> BerryPopTokens.Ink
                                else -> KanaTheme.colors.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 4. Active Section Content
        when (EqScreenSession.selectedTab) {
            EqTabSection.GRAPHIC -> {
                // 4A. Wavelet-style AutoEq Card (single card, no inner boxes)
                item {
                    Column(
                        modifier = cardBaseModifier
                            .alpha(if (isDspEffectivelyActive) 1f else 0.48f)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = isDspEffectivelyActive) {
                                        showAutoEqSheet = true
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "AutoEq",
                                            style = KanaTheme.typography.titleItem.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = KanaTheme.colors.onBackground
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = activeAutoEqModel.category,
                                            style = KanaTheme.typography.caption.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = activeAccent
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${activeAutoEqModel.name} · ${activeAutoEqModel.target}",
                                            style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                                            color = KanaTheme.colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_chevron_right),
                                            contentDescription = null,
                                            tint = KanaTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                val previewScale = if (profile.autoEqEnabled) profile.autoEqStrength / 100f else 1f
                                AutoEqMiniCurvePreview(
                                    curveGains = activeAutoEqModel.curve10Band.map { it * previewScale },
                                    isActive = profile.autoEqEnabled,
                                    accentColor = activeAccent,
                                    gridColor = hairlineColor,
                                    mutedColor = KanaTheme.colors.onSurfaceVariant,
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(30.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Switch(
                                checked = profile.autoEqEnabled,
                                onCheckedChange = { enabled ->
                                    eqController?.setAutoEqEnabled(enabled)
                                },
                                colors = eqSwitchColors
                            )
                        }

                        AnimatedVisibility(
                            visible = profile.autoEqEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.5.dp)
                                        .background(hairlineColor)
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Kekuatan Koreksi",
                                        style = KanaTheme.typography.caption.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = KanaTheme.colors.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${profile.autoEqStrength.roundToInt()}%",
                                        style = KanaTheme.typography.caption.copy(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = activeAccent
                                    )
                                }
                                KanaSlider(
                                    value = profile.autoEqStrength,
                                    onValueChange = { v -> eqController?.setAutoEqStrength(v) },
                                    valueRange = 0f..100f,
                                    enabled = isDspEffectivelyActive,
                                    touchHeight = 36.dp,
                                    allowVerticalScroll = true,
                                    activeTrackColor = activeAccent,
                                    inactiveTrackColor = subtleTrackColor
                                )
                            }
                        }
                    }
                }

                // 4B. Preset Strip + Save / Reset (long-press custom preset to delete)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        allPresets.keys.forEach { presetName ->
                            val isSelected = profile.selectedPreset == presetName
                            val isCustomPreset = !BUILTIN_PRESETS.containsKey(presetName)
                            EqPillChip(
                                label = presetName,
                                selected = isSelected,
                                accentColor = activeAccent,
                                isGlassEnabled = isGlassEnabled,
                                isLight = isLight,
                                onClick = { eqController?.selectPreset(presetName) },
                                onLongClick = if (isCustomPreset) {
                                    { presetToDelete = presetName }
                                } else null
                            )
                        }
                        if (!allPresets.containsKey(profile.selectedPreset)) {
                            EqPillChip(
                                label = "Custom",
                                selected = true,
                                accentColor = activeAccent,
                                isGlassEnabled = isGlassEnabled,
                                isLight = isLight,
                                onClick = {}
                            )
                        }
                    }
                }

                // 4C. Unified 10-Band Graphic Equalizer Card (Rule 1 & Rule 2 Compliant)
                item {
                    Column(
                        modifier = cardBaseModifier
                            .alpha(if (isDspEffectivelyActive) 1f else 0.45f)
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        // Top Bar inside Card
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "10-Band Graphic EQ",
                                    style = KanaTheme.typography.titleItem.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = KanaTheme.colors.onBackground
                                )
                                Text(
                                    text = "Double-tap fader untuk reset 0 dB · ±12 dB",
                                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                                    color = KanaTheme.colors.onSurfaceVariant
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CompactActionChip(
                                    label = "Save",
                                    accentColor = activeAccent,
                                    hairlineColor = hairlineColor,
                                    onClick = { showSavePresetDialog = true }
                                )
                                CompactActionChip(
                                    label = "Flat",
                                    accentColor = KanaTheme.colors.onSurfaceVariant,
                                    hairlineColor = hairlineColor,
                                    onClick = { eqController?.resetFlat() }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Monotone Graphic Response Curve + AutoEq Target Overlay + Live RTA Spectrum
                        GraphicEqCurveCanvas(
                            bandGains = profile.bandGains,
                            autoEqOverlay = autoEqCurveOverlay,
                            autoEqOverlayColor = autoEqOverlayColor,
                            spectrumBins = if (isDspEffectivelyActive && telemetry.isDspProcessing) telemetry.spectrumBins else emptyList(),
                            sampleRateHz = telemetry.sampleRateHz.takeIf { it > 0 } ?: 48_000,
                            accentColor = activeAccent,
                            gridColor = hairlineColor,
                            labelColor = KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(hairlineColor)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Full-width 10-Band Vertical Faders (NO horizontalScroll!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            COMPACT_FREQ_LABELS.forEachIndexed { index, freqLabel ->
                                val currentGain = profile.bandGains.getOrElse(index) { 0f }
                                SlimVerticalBandFader(
                                    frequency = freqLabel,
                                    gainDb = currentGain,
                                    enabled = isDspEffectivelyActive,
                                    accentColor = activeAccent,
                                    railColor = subtleTrackColor,
                                    zeroLineColor = KanaTheme.colors.onBackground.copy(alpha = 0.28f),
                                    onGainChange = { newGain ->
                                        eqController?.updateGraphicBand(index, newGain)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            EqTabSection.PARAMETRIC -> {
                val visibleBands = profile.peqBands.take(peqVisibleCount)
                val safeSelectedIndex = EqScreenSession.selectedPeqBandIndex.coerceIn(0, (visibleBands.size - 1).coerceAtLeast(0))
                val activeBand = visibleBands.getOrElse(safeSelectedIndex) { visibleBands.first() }

                item {
                    val chipListState = rememberLazyListState()
                    LaunchedEffect(safeSelectedIndex) {
                        chipListState.animateScrollToItem(safeSelectedIndex)
                    }

                    Column(
                        modifier = cardBaseModifier
                            .alpha(if (isDspEffectivelyActive) 1f else 0.45f)
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Parametric EQ · $peqVisibleCount Bands",
                                    style = KanaTheme.typography.titleItem.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = KanaTheme.colors.onBackground
                                )
                                Text(
                                    text = "Seret titik pada grafik · Double-tap reset 0 dB",
                                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                                    color = KanaTheme.colors.onSurfaceVariant
                                )
                            }
                            val hasGraphicCurve = profile.bandGains.any { abs(it) > 0.05f }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CompactActionChip(
                                    label = "Flat",
                                    accentColor = activeAccent,
                                    hairlineColor = hairlineColor,
                                    onClick = {
                                        updateProfile { current ->
                                            current.copy(
                                                peqBands = current.peqBands.map { it.copy(gainDb = 0f) },
                                                peqCustomEdited = true
                                            )
                                        }
                                    }
                                )
                                CompactActionChip(
                                    label = if (hasGraphicCurve && profile.peqCustomEdited) "Sync" else "Reset",
                                    accentColor = if (hasGraphicCurve && profile.peqCustomEdited) activeAccent else KanaTheme.colors.onSurfaceVariant,
                                    hairlineColor = hairlineColor,
                                    onClick = {
                                        if (hasGraphicCurve) {
                                            eqController?.syncParametricFromGraphic()
                                        } else {
                                            updateProfile {
                                                it.copy(
                                                    peqBands = defaultPeqBands(),
                                                    peqCustomEdited = false
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Interactive Logarithmic Parametric Curve Canvas (20 Hz - 20 kHz)
                        InteractiveParametricCanvas(
                            bands = visibleBands,
                            selectedIndex = safeSelectedIndex,
                            enabled = isDspEffectivelyActive,
                            autoEqOverlay = autoEqCurveOverlay,
                            autoEqOverlayColor = autoEqOverlayColor,
                            spectrumBins = if (isDspEffectivelyActive && telemetry.isDspProcessing) telemetry.spectrumBins else emptyList(),
                            sampleRateHz = telemetry.sampleRateHz.takeIf { it > 0 } ?: 48_000,
                            accentColor = activeAccent,
                            gridColor = hairlineColor,
                            labelColor = KanaTheme.colors.onSurfaceVariant,
                            onSelectBand = { idx -> EqScreenSession.selectedPeqBandIndex = idx },
                            onUpdateBand = { idx, newFreq, newGain ->
                                eqController?.updatePeqBand(idx) {
                                    it.copy(
                                        freqHz = newFreq.coerceIn(20f, 20000f),
                                        gainDb = newGain.coerceIn(-15f, 15f)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(188.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Auto-scrolling Band Selector Strip
                        LazyRow(
                            state = chipListState,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(visibleBands, key = { _, band -> band.id }) { idx, band ->
                                val isSelected = idx == safeSelectedIndex
                                val freqText = if (band.freqHz >= 1000f) {
                                    String.format(Locale.US, "%.1fk", band.freqHz / 1000f).replace(".0k", "k")
                                } else {
                                    "${band.freqHz.roundToInt()}"
                                }
                                val gainPrefix = if (band.gainDb > 0.05f) "+" else ""
                                val chipLabel = "B${idx + 1} · $freqText · $gainPrefix${String.format(Locale.US, "%.1f", band.gainDb)}"
                                EqPillChip(
                                    label = chipLabel,
                                    selected = isSelected,
                                    accentColor = activeAccent,
                                    isGlassEnabled = isGlassEnabled,
                                    isLight = isLight,
                                    onClick = { EqScreenSession.selectedPeqBandIndex = idx }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(hairlineColor)
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Filter Type Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PeqFilterType.entries.forEach { type ->
                                val isSelected = activeBand.type == type
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(if (isKawaii) Modifier.padding(bottom = 2.dp, end = 1.dp) else Modifier)
                                        .then(
                                            if (isKawaii) {
                                                Modifier.stickerOutline(
                                                    shape = RoundedCornerShape(10.dp),
                                                    fill = if (isSelected) activeAccent else BerryPopTokens.Blush,
                                                    strokeWidth = 1.8.dp,
                                                    shadowOffset = if (isSelected) 1.5.dp else 2.5.dp,
                                                    outlineColor = BerryPopTokens.Ink,
                                                    shadowColor = BerryPopTokens.Ink
                                                )
                                            } else {
                                                Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isSelected) activeAccent.copy(alpha = 0.16f)
                                                        else subtleTrackColor.copy(alpha = 0.45f)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) activeAccent else hairlineColor,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                            }
                                        )
                                        .clickable(enabled = isDspEffectivelyActive) {
                                            val idx = EqScreenSession.selectedPeqBandIndex
                                            eqController?.updatePeqBand(idx) { it.copy(type = type) }
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = type.label,
                                        style = KanaTheme.typography.caption.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = when {
                                            isKawaii && isSelected -> BerryPopTokens.Paper
                                            isKawaii -> BerryPopTokens.Ink
                                            isSelected -> activeAccent
                                            else -> KanaTheme.colors.onBackground
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Frequency (Log Scale mapped 0..1 -> 20..20000 Hz)
                        val freqLogNorm = freqToLogNorm(activeBand.freqHz)
                        SlimSliderRow(
                            label = "Frequency",
                            valueText = if (activeBand.freqHz >= 1000f) {
                                "${String.format(Locale.US, "%.2f", activeBand.freqHz / 1000f)} kHz"
                            } else {
                                "${activeBand.freqHz.roundToInt()} Hz"
                            },
                            accentColor = activeAccent
                        ) {
                            KanaSlider(
                                value = freqLogNorm,
                                onValueChange = { norm ->
                                    val idx = EqScreenSession.selectedPeqBandIndex
                                    val newFreq = logNormToFreq(norm)
                                    eqController?.updatePeqBand(idx) { it.copy(freqHz = newFreq) }
                                },
                                valueRange = 0f..1f,
                                enabled = isDspEffectivelyActive,
                                touchHeight = 36.dp,
                                allowVerticalScroll = true,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Gain (-15 .. +15 dB)
                        SlimSliderRow(
                            label = "Gain",
                            valueText = "${if (activeBand.gainDb > 0.05f) "+" else ""}${String.format(Locale.US, "%.1f", activeBand.gainDb)} dB",
                            accentColor = activeAccent
                        ) {
                            KanaCenterSlider(
                                value = activeBand.gainDb,
                                onValueChange = { g ->
                                    val idx = EqScreenSession.selectedPeqBandIndex
                                    eqController?.updatePeqBand(idx) { it.copy(gainDb = g) }
                                },
                                valueRange = -15f..15f,
                                centerValue = 0f,
                                enabled = isDspEffectivelyActive,
                                touchHeight = 36.dp,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Q-Factor (0.2 .. 10.0)
                        SlimSliderRow(
                            label = "Q-Factor (Bandwidth)",
                            valueText = String.format(Locale.US, "%.2f", activeBand.qFactor),
                            accentColor = activeAccent
                        ) {
                            KanaSlider(
                                value = activeBand.qFactor,
                                onValueChange = { q ->
                                    val idx = EqScreenSession.selectedPeqBandIndex
                                    eqController?.updatePeqBand(idx) { it.copy(qFactor = q) }
                                },
                                valueRange = 0.2f..10f,
                                enabled = isDspEffectivelyActive,
                                touchHeight = 36.dp,
                                allowVerticalScroll = true,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }
                    }
                }
            }

            EqTabSection.FX_STAGE -> {
                // 4D. Pre-Amp & Limiter Card (Wavelet Limiter + Poweramp Headroom + Live GR)
                item {
                    val maxEqPeak = (profile.bandGains.maxOrNull() ?: 0f).coerceAtLeast(0f)
                    val effectivePeak = maxEqPeak + profile.preAmpDb
                    val headroomStatus = when {
                        isDspEffectivelyActive && telemetry.isDspProcessing && telemetry.outputPeakDb > -90f -> {
                            val grPart = if (profile.limiterEnabled) {
                                "GR ${String.format(Locale.US, "%.1f", telemetry.limiterGainReductionDb)} dB · "
                            } else ""
                            val hrPart = if (telemetry.autoHeadroomAttenuationDb < -0.1f) {
                                " · HR ${String.format(Locale.US, "%.1f", telemetry.autoHeadroomAttenuationDb)} dB"
                            } else ""
                            "${grPart}Peak ${String.format(Locale.US, "%.1f", telemetry.outputPeakDb)} dBFS$hrPart"
                        }
                        profile.limiterEnabled || eqSettings.autoHeadroomLimiter -> "Limiter Protected"
                        effectivePeak > 0.5f -> "Risk Clipping (+${"%.1f".format(effectivePeak)} dB)"
                        else -> "Headroom Aman"
                    }

                    Column(
                        modifier = cardBaseModifier
                            .alpha(if (isDspEffectivelyActive) 1f else 0.45f)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Pre-Amp & Limiter",
                                    style = KanaTheme.typography.titleItem.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = KanaTheme.colors.onBackground
                                )
                                Text(
                                    text = headroomStatus,
                                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                                    color = if (effectivePeak > 0.5f && !profile.limiterEnabled && !eqSettings.autoHeadroomLimiter) {
                                        KanaTheme.colors.error
                                    } else activeAccent
                                )
                            }

                            Switch(
                                checked = profile.limiterEnabled,
                                onCheckedChange = { enabled ->
                                    updateProfile { it.copy(limiterEnabled = enabled) }
                                },
                                colors = eqSwitchColors
                            )
                        }

                        SlimSliderRow(
                            label = "Pre-Amp Gain",
                            valueText = "${if (profile.preAmpDb > 0.05f) "+" else ""}${"%.1f".format(profile.preAmpDb)} dB",
                            accentColor = activeAccent
                        ) {
                            KanaCenterSlider(
                                value = profile.preAmpDb,
                                onValueChange = { v -> updateProfile { it.copy(preAmpDb = v) } },
                                valueRange = -12f..6f,
                                centerValue = 0f,
                                enabled = isDspEffectivelyActive,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }

                        AnimatedVisibility(
                            visible = profile.limiterEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.5.dp)
                                        .background(hairlineColor)
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                SlimSliderRow(
                                    label = "Threshold",
                                    valueText = "${String.format(Locale.US, "%.1f", profile.limiterThresholdDb)} dB",
                                    accentColor = activeAccent
                                ) {
                                    KanaSlider(
                                        value = profile.limiterThresholdDb,
                                        onValueChange = { v -> updateProfile { it.copy(limiterThresholdDb = v) } },
                                        valueRange = -12f..0f,
                                        enabled = isDspEffectivelyActive,
                                        touchHeight = 36.dp,
                                        allowVerticalScroll = true,
                                        activeTrackColor = activeAccent,
                                        inactiveTrackColor = subtleTrackColor
                                    )
                                }

                                SlimSliderRow(
                                    label = "Attack / Release",
                                    valueText = "${profile.limiterAttackMs.roundToInt()} ms · ${profile.limiterReleaseMs.roundToInt()} ms",
                                    accentColor = activeAccent
                                ) {
                                    KanaSlider(
                                        value = profile.limiterAttackMs,
                                        onValueChange = { v ->
                                            updateProfile {
                                                it.copy(
                                                    limiterAttackMs = v,
                                                    limiterReleaseMs = (v * 6f + 40f).coerceIn(20f, 300f)
                                                )
                                            }
                                        },
                                        valueRange = 1f..50f,
                                        enabled = isDspEffectivelyActive,
                                        touchHeight = 36.dp,
                                        allowVerticalScroll = true,
                                        activeTrackColor = activeAccent,
                                        inactiveTrackColor = subtleTrackColor
                                    )
                                }

                                SlimSliderRow(
                                    label = "Post-Gain",
                                    valueText = "${if (profile.limiterPostGainDb > 0.05f) "+" else ""}${"%.1f".format(profile.limiterPostGainDb)} dB",
                                    accentColor = activeAccent
                                ) {
                                    KanaCenterSlider(
                                        value = profile.limiterPostGainDb,
                                        onValueChange = { v -> updateProfile { it.copy(limiterPostGainDb = v) } },
                                        valueRange = -6f..6f,
                                        centerValue = 0f,
                                        enabled = isDspEffectivelyActive,
                                        activeTrackColor = activeAccent,
                                        inactiveTrackColor = subtleTrackColor
                                    )
                                }
                            }
                        }
                    }
                }

                // 4E. Bass Tuner & Tone Card (Wavelet Bass Tuner + Poweramp Tone)
                item {
                    Column(
                        modifier = cardBaseModifier
                            .alpha(if (isDspEffectivelyActive) 1f else 0.45f)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Bass Tuner & Tone",
                                    style = KanaTheme.typography.titleItem.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = KanaTheme.colors.onBackground
                                )
                                Text(
                                    text = "Karakter sub-bass & treble ala Wavelet + Poweramp",
                                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                                    color = KanaTheme.colors.onSurfaceVariant
                                )
                            }

                            Switch(
                                checked = profile.bassTunerEnabled,
                                onCheckedChange = { enabled ->
                                    updateProfile { it.copy(bassTunerEnabled = enabled) }
                                },
                                colors = eqSwitchColors
                            )
                        }

                        AnimatedVisibility(
                            visible = profile.bassTunerEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BassTunerMode.entries.forEach { mode ->
                                        val isSelected = profile.bassTunerMode == mode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .then(if (isKawaii) Modifier.padding(bottom = 2.dp, end = 1.dp) else Modifier)
                                                .then(
                                                    if (isKawaii) {
                                                        Modifier.stickerOutline(
                                                            shape = RoundedCornerShape(10.dp),
                                                            fill = if (isSelected) activeAccent else BerryPopTokens.Blush,
                                                            strokeWidth = 1.8.dp,
                                                            shadowOffset = if (isSelected) 1.5.dp else 2.5.dp,
                                                            outlineColor = BerryPopTokens.Ink,
                                                            shadowColor = BerryPopTokens.Ink
                                                        )
                                                    } else {
                                                        Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(
                                                                if (isSelected) activeAccent.copy(alpha = 0.16f)
                                                                else subtleTrackColor.copy(alpha = 0.45f)
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (isSelected) activeAccent else hairlineColor,
                                                                RoundedCornerShape(10.dp)
                                                            )
                                                    }
                                                )
                                                .clickable(enabled = isDspEffectivelyActive) {
                                                    updateProfile { it.copy(bassTunerMode = mode) }
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Bass: ${mode.label}",
                                                style = KanaTheme.typography.caption.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = when {
                                                    isKawaii && isSelected -> BerryPopTokens.Paper
                                                    isKawaii -> BerryPopTokens.Ink
                                                    isSelected -> activeAccent
                                                    else -> KanaTheme.colors.onBackground
                                                }
                                            )
                                        }
                                    }
                                }

                                SlimSliderRow(
                                    label = "Bass Gain",
                                    valueText = "${if (profile.bassGainDb > 0.05f) "+" else ""}${String.format(Locale.US, "%.1f", profile.bassGainDb)} dB",
                                    accentColor = activeAccent
                                ) {
                                    KanaCenterSlider(
                                        value = profile.bassGainDb,
                                        onValueChange = { v -> updateProfile { it.copy(bassGainDb = v) } },
                                        valueRange = -6f..12f,
                                        centerValue = 0f,
                                        enabled = isDspEffectivelyActive,
                                        activeTrackColor = activeAccent,
                                        inactiveTrackColor = subtleTrackColor
                                    )
                                }

                                SlimSliderRow(
                                    label = "Cutoff Frequency",
                                    valueText = "${profile.bassCutoffHz.roundToInt()} Hz",
                                    accentColor = activeAccent
                                ) {
                                    KanaSlider(
                                        value = profile.bassCutoffHz,
                                        onValueChange = { v -> updateProfile { it.copy(bassCutoffHz = v) } },
                                        valueRange = 40f..180f,
                                        enabled = isDspEffectivelyActive,
                                        touchHeight = 36.dp,
                                        allowVerticalScroll = true,
                                        activeTrackColor = activeAccent,
                                        inactiveTrackColor = subtleTrackColor
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(hairlineColor)
                        )

                        SlimSliderRow(
                            label = "Treble Tone",
                            valueText = "${if (profile.trebleToneDb > 0.05f) "+" else ""}${String.format(Locale.US, "%.1f", profile.trebleToneDb)} dB",
                            accentColor = activeAccent
                        ) {
                            KanaCenterSlider(
                                value = profile.trebleToneDb,
                                onValueChange = { v -> updateProfile { it.copy(trebleToneDb = v) } },
                                valueRange = -6f..12f,
                                centerValue = 0f,
                                enabled = isDspEffectivelyActive,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }
                    }
                }

                // 4F. Spatial, Reverberation & Channel Balance Card
                item {
                    Column(
                        modifier = cardBaseModifier
                            .alpha(if (isDspEffectivelyActive) 1f else 0.45f)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Spatial, Reverb & Balance",
                            style = KanaTheme.typography.titleItem.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = KanaTheme.colors.onBackground
                        )

                        SlimSliderRow(
                            label = "Virtualizer (Stereo Width)",
                            valueText = "${profile.virtualizerPct.roundToInt()}%",
                            accentColor = activeAccent
                        ) {
                            KanaSlider(
                                value = profile.virtualizerPct,
                                onValueChange = { v -> updateProfile { it.copy(virtualizerPct = v) } },
                                valueRange = 0f..100f,
                                enabled = isDspEffectivelyActive,
                                touchHeight = 36.dp,
                                allowVerticalScroll = true,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }

                        SlimSliderRow(
                            label = "Headphone Crossfeed",
                            valueText = "${profile.crossfeedPct.roundToInt()}%",
                            accentColor = activeAccent
                        ) {
                            KanaSlider(
                                value = profile.crossfeedPct,
                                onValueChange = { v -> updateProfile { it.copy(crossfeedPct = v) } },
                                valueRange = 0f..100f,
                                enabled = isDspEffectivelyActive,
                                touchHeight = 36.dp,
                                allowVerticalScroll = true,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(hairlineColor)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reverberation",
                                style = KanaTheme.typography.body.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = KanaTheme.colors.onBackground
                            )
                            Switch(
                                checked = profile.reverbEnabled,
                                onCheckedChange = { enabled ->
                                    updateProfile { it.copy(reverbEnabled = enabled) }
                                },
                                colors = eqSwitchColors
                            )
                        }

                        AnimatedVisibility(
                            visible = profile.reverbEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ReverbRoomPreset.entries.forEach { preset ->
                                        EqPillChip(
                                            label = preset.label,
                                            selected = profile.reverbPreset == preset,
                                            accentColor = activeAccent,
                                            isGlassEnabled = isGlassEnabled,
                                            isLight = isLight,
                                            onClick = { updateProfile { it.copy(reverbPreset = preset) } }
                                        )
                                    }
                                }

                                SlimSliderRow(
                                    label = "Reverb Mix",
                                    valueText = "${profile.reverbMixPct.roundToInt()}%",
                                    accentColor = activeAccent
                                ) {
                                    KanaSlider(
                                        value = profile.reverbMixPct,
                                        onValueChange = { v -> updateProfile { it.copy(reverbMixPct = v) } },
                                        valueRange = 0f..100f,
                                        enabled = isDspEffectivelyActive,
                                        touchHeight = 36.dp,
                                        allowVerticalScroll = true,
                                        activeTrackColor = activeAccent,
                                        inactiveTrackColor = subtleTrackColor
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(hairlineColor)
                        )

                        val balancePct = profile.channelBalance * 100f
                        val balanceText = when {
                            abs(balancePct) < 1f -> "Center"
                            balancePct < 0f -> "L ${abs(balancePct).roundToInt()}%"
                            else -> "R ${balancePct.roundToInt()}%"
                        }
                        SlimSliderRow(
                            label = "Channel Balance (L / R)",
                            valueText = balanceText,
                            accentColor = activeAccent
                        ) {
                            KanaCenterSlider(
                                value = balancePct,
                                onValueChange = { v ->
                                    updateProfile { it.copy(channelBalance = (v / 100f).coerceIn(-1f, 1f)) }
                                },
                                valueRange = -100f..100f,
                                centerValue = 0f,
                                enabled = isDspEffectivelyActive,
                                activeTrackColor = activeAccent,
                                inactiveTrackColor = subtleTrackColor
                            )
                        }
                    }
                }
            }
        }
    }

    // AutoEq Headphone Search + Import .txt BottomSheet
    if (showAutoEqSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by remember { mutableStateOf("") }
        val filteredModels = remember(searchQuery, allAutoEqModels) {
            if (searchQuery.isBlank()) allAutoEqModels
            else allAutoEqModels.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true) ||
                    it.target.contains(searchQuery, ignoreCase = true)
            }
        }

        val autoEqImportLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            try {
                val fileName = resolveDisplayName(context, uri) ?: "Imported AutoEq.txt"
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (content.isNullOrBlank()) {
                    Toast.makeText(context, "Berkas AutoEq kosong", Toast.LENGTH_SHORT).show()
                } else {
                    val res = eqController?.importAutoEqText(fileName, content)
                    res?.onSuccess { imported ->
                        Toast.makeText(context, "Berhasil impor: ${imported.name}", Toast.LENGTH_SHORT).show()
                        showAutoEqSheet = false
                    }?.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Format AutoEq tidak dikenali", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal membaca berkas: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showAutoEqSheet = false },
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surface,
            contentColor = KanaTheme.colors.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pilih Profil AutoEq",
                            style = KanaTheme.typography.titleScreen.copy(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = KanaTheme.colors.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Bawaan & Impor .txt (Wavelet / EqualizerAPO)",
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }
                    CompactActionChip(
                        label = "+ Impor .txt",
                        accentColor = activeAccent,
                        hairlineColor = hairlineColor,
                        onClick = { autoEqImportLauncher.launch(arrayOf("text/plain", "*/*")) }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Clean Search Field
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KanaTheme.colors.surfaceElevated)
                        .border(1.dp, KanaTheme.colors.outline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = null,
                        tint = KanaTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Cari model (contoh: Moondrop, Sony, HD 600)...",
                                style = KanaTheme.typography.body,
                                color = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = KanaTheme.typography.body.copy(color = KanaTheme.colors.onBackground),
                            cursorBrush = SolidColor(activeAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredModels, key = { it.id }) { model ->
                        val isSelected = model.id == profile.autoEqModelId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) activeAccent.copy(alpha = 0.14f)
                                    else KanaTheme.colors.surfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) activeAccent else KanaTheme.colors.outline,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    eqController?.selectAutoEqModel(model.id, autoEnable = true)
                                    showAutoEqSheet = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = model.name,
                                    style = KanaTheme.typography.titleItem.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (isSelected) activeAccent else KanaTheme.colors.onBackground
                                )
                                Text(
                                    text = "${model.category} · ${model.target}",
                                    style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                                    color = KanaTheme.colors.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (model.isCustomImported) {
                                    IconButton(
                                        onClick = { eqController?.deleteCustomAutoEqModel(model.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_delete),
                                            contentDescription = "Hapus",
                                            tint = KanaTheme.colors.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_check),
                                        contentDescription = null,
                                        tint = activeAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Save Custom Preset Dialog
    if (showSavePresetDialog) {
        var presetNameInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KanaTheme.colors.surfaceElevated,
            title = {
                Text(
                    text = "Simpan Preset Kustom",
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground
                )
            },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    singleLine = true,
                    label = { Text("Nama Preset") },
                    placeholder = { Text("Misal: IEM Late Night") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeAccent,
                        focusedLabelColor = activeAccent,
                        cursorColor = activeAccent,
                        focusedTextColor = KanaTheme.colors.onBackground,
                        unfocusedTextColor = KanaTheme.colors.onBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (eqController?.saveCustomPreset(presetNameInput) == true) {
                            showSavePresetDialog = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = activeAccent)
                ) {
                    Text("Simpan", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Batal", color = KanaTheme.colors.onSurfaceVariant)
                }
            }
        )
    }

    // Delete Custom Preset Confirmation Dialog
    val deletingName = presetToDelete
    if (deletingName != null) {
        AlertDialog(
            onDismissRequest = { presetToDelete = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = KanaTheme.colors.surfaceElevated,
            title = {
                Text(
                    text = "Hapus Preset \"$deletingName\"?",
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground
                )
            },
            text = {
                Text(
                    text = "Preset kustom ini akan dihapus secara permanen.",
                    style = KanaTheme.typography.body,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        eqController?.deleteCustomPreset(deletingName)
                        presetToDelete = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.error)
                ) {
                    Text("Hapus", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { presetToDelete = null }) {
                    Text("Batal", color = KanaTheme.colors.onSurfaceVariant)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)

@Composable
private fun EqPillChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    isGlassEnabled: Boolean,
    isLight: Boolean,
    iconRes: Int? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val chipShape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .then(if (isKawaii) Modifier.padding(bottom = 3.dp, end = 2.dp) else Modifier)
            .then(
                when {
                    isKawaii -> Modifier.stickerOutline(
                        shape = chipShape,
                        fill = if (selected) accentColor else BerryPopTokens.Blush,
                        strokeWidth = 1.8.dp,
                        shadowOffset = if (selected) 2.dp else 3.dp,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink
                    )
                    selected -> Modifier
                        .clip(chipShape)
                        .background(accentColor)
                        .then(
                            if (isGlassEnabled) {
                                Modifier.border(
                                    1.dp,
                                    Color.White.copy(alpha = if (isLight) 0.72f else 0.42f),
                                    chipShape
                                )
                            } else Modifier
                        )
                    else -> Modifier
                        .clip(chipShape)
                        .background(
                            if (isGlassEnabled) {
                                if (isLight) Color.White.copy(alpha = 0.56f) else Color(0xFF1A1E2E).copy(alpha = 0.56f)
                            } else KanaTheme.colors.surfaceElevated
                        )
                        .border(
                            if (isGlassEnabled) Glassmorphism.specularBorder(isLight = isLight, width = 0.8.dp)
                            else BorderStroke(1.dp, KanaTheme.colors.outline),
                            chipShape
                        )
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = when {
                    selected -> Color.White
                    isKawaii -> BerryPopTokens.Ink
                    else -> KanaTheme.colors.onSurfaceVariant
                },
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = KanaTheme.typography.caption.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = when {
                selected -> Color.White
                isKawaii -> BerryPopTokens.Ink
                else -> KanaTheme.colors.onBackground
            },
            maxLines = 1
        )
    }
}

@Composable
private fun CompactActionChip(
    label: String,
    accentColor: Color,
    hairlineColor: Color,
    onClick: () -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    Box(
        modifier = Modifier
            .then(if (isKawaii) Modifier.padding(bottom = 2.dp, end = 2.dp) else Modifier)
            .then(
                if (isKawaii) {
                    Modifier.stickerOutline(
                        shape = RoundedCornerShape(50),
                        fill = BerryPopTokens.Blush,
                        strokeWidth = 1.6.dp,
                        shadowOffset = 2.dp,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink
                    )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, hairlineColor, RoundedCornerShape(50))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = KanaTheme.typography.caption.copy(
                fontSize = 11.sp,
                fontWeight = if (isKawaii) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (isKawaii) BerryPopTokens.Ink else accentColor
        )
    }
}

@Composable
private fun SlimSliderRow(
    label: String,
    valueText: String,
    accentColor: Color,
    sliderContent: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = KanaTheme.typography.body.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = KanaTheme.colors.onBackground
            )
            Text(
                text = valueText,
                style = KanaTheme.typography.caption.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = accentColor
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        sliderContent()
    }
}

/**
 * Smooth Monotone Graphic EQ Response Curve Canvas + subtle Live FFT RTA overlay.
 * Passes directly through every band's fader dB point without inter-band sagging,
 * keeping equal-gain segments straight and peaks smoothly rounded upward.
 */
@Composable
private fun AutoEqMiniCurvePreview(
    curveGains: List<Float>,
    isActive: Boolean,
    accentColor: Color,
    gridColor: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isActive) accentColor else mutedColor.copy(alpha = 0.55f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padV = 4.dp.toPx()
        val usableH = (h - padV * 2f).coerceAtLeast(1f)
        val midY = padV + usableH / 2f

        drawLine(
            color = gridColor.copy(alpha = 0.7f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 0.8.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
        )

        if (curveGains.isEmpty()) return@Canvas
        val colW = w / curveGains.size.coerceAtLeast(1)
        val pts = curveGains.mapIndexed { idx, gain ->
            val clamped = gain.coerceIn(-8f, 8f)
            val y = midY - (clamped / 8f) * (usableH / 2f)
            Offset((idx + 0.5f) * colW, y)
        }
        val path = buildMonotoneEqPath(pts, w)
        val fill = Path().apply {
            addPath(path)
            lineTo(w, midY)
            lineTo(0f, midY)
            close()
        }
        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = if (isActive) 0.28f else 0.12f),
                    lineColor.copy(alpha = 0.02f),
                    lineColor.copy(alpha = if (isActive) 0.22f else 0.10f)
                ),
                startY = padV,
                endY = padV + usableH
            )
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Smooth Monotone Graphic EQ Response Curve Canvas + subtle Live FFT RTA overlay.
 * Passes directly through every band's fader dB point without inter-band sagging,
 * keeping equal-gain segments straight and peaks smoothly rounded upward.
 */
@Composable
private fun GraphicEqCurveCanvas(
    bandGains: List<Float>,
    autoEqOverlay: List<Float>?,
    autoEqOverlayColor: Color,
    spectrumBins: List<Float>,
    @Suppress("UNUSED_PARAMETER") sampleRateHz: Int,
    accentColor: Color,
    gridColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val topPad = 8.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val usableHeight = (height - topPad - bottomPad).coerceAtLeast(1f)
            val midY = topPad + usableHeight / 2f

            // Subtle live RTA Spectrum bars behind EQ grid
            if (spectrumBins.isNotEmpty()) {
                val n = spectrumBins.size
                val gap = 2.dp.toPx()
                val barW = ((width - (n - 1) * gap) / n).coerceAtLeast(2f)
                for (i in 0 until n) {
                    val mag = spectrumBins[i].coerceIn(0f, 1f)
                    val barH = (usableHeight * 0.88f * mag).coerceAtLeast(1.5.dp.toPx())
                    val left = i * (barW + gap)
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.13f),
                        topLeft = Offset(left, topPad + usableHeight - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = topPad + usableHeight * frac
                drawLine(
                    color = if (frac == 0.5f) gridColor.copy(alpha = 0.9f) else gridColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = if (frac == 0.5f) 1.2.dp.toPx() else 0.8.dp.toPx(),
                    pathEffect = if (frac == 0.5f) null else dash
                )
            }

            val colW = width / 10f
            fun bandCenterX(idx: Int): Float = (idx + 0.5f) * colW
            fun yFromGain(gain: Float): Float {
                val clamped = gain.coerceIn(-12f, 12f)
                return midY - (clamped / 12f) * (usableHeight / 2f)
            }

            // Optional Wavelet AutoEq Overlay Curve
            if (autoEqOverlay != null && autoEqOverlay.size > 1) {
                val targetPts = autoEqOverlay.mapIndexed { idx, gain ->
                    Offset(bandCenterX(idx), yFromGain(gain))
                }
                val targetPath = buildMonotoneEqPath(targetPts, width)
                drawPath(
                    path = targetPath,
                    color = autoEqOverlayColor.copy(alpha = 0.88f),
                    style = Stroke(
                        width = 1.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                    )
                )
            }

            val bandPts = List(GRAPHIC_EQ_FREQUENCIES_HZ.size) { idx ->
                val gain = bandGains.getOrElse(idx) { 0f }
                Offset(bandCenterX(idx), yFromGain(gain))
            }
            val curvePath = buildMonotoneEqPath(bandPts, width)

            val fillPath = Path().apply {
                addPath(curvePath)
                lineTo(width, midY)
                lineTo(0f, midY)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.24f),
                        accentColor.copy(alpha = 0.04f),
                        accentColor.copy(alpha = 0.20f)
                    ),
                    startY = topPad,
                    endY = topPad + usableHeight
                )
            )

            drawPath(
                path = curvePath,
                color = accentColor,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Draw band dots directly on each band's exact fader gain point
            bandPts.forEachIndexed { idx, pt ->
                val gain = bandGains.getOrElse(idx) { 0f }
                val active = abs(gain) > 0.1f
                drawCircle(
                    color = accentColor,
                    radius = if (active) 3.4.dp.toPx() else 2.2.dp.toPx(),
                    center = pt
                )
                if (active) {
                    drawCircle(
                        color = Color.White,
                        radius = 1.4.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 2.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "+12",
                style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"),
                color = labelColor.copy(alpha = 0.65f)
            )
            Text(
                text = "0 dB",
                style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"),
                color = labelColor.copy(alpha = 0.75f)
            )
            Text(
                text = "-12",
                style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"),
                color = labelColor.copy(alpha = 0.65f)
            )
        }

        if (autoEqOverlay != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(10.dp)
                            .height(2.dp)
                            .background(accentColor, RoundedCornerShape(1.dp))
                    )
                    Text(
                        text = "EQ",
                        style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                        color = accentColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(autoEqOverlayColor)
                    )
                    Text(
                        text = "AutoEq",
                        style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                        color = autoEqOverlayColor
                    )
                }
            }
        }
    }
}

/**
 * Full-width proportional vertical band fader with bidirectional fill from 0 dB center,
 * exact rail-padded touch mapping, haptic snap at 0 dB, and double-tap reset.
 */
@Composable
private fun SlimVerticalBandFader(
    frequency: String,
    gainDb: Float,
    enabled: Boolean,
    accentColor: Color,
    railColor: Color,
    zeroLineColor: Color,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    var trackHeightPx by remember { mutableFloatStateOf(300f) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }

    val currentGain by rememberUpdatedState(gainDb)
    val currentOnGainChange by rememberUpdatedState(onGainChange)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val rounded = (gainDb * 2f).roundToInt() / 2f
        val textDb = when {
            abs(rounded) < 0.05f -> "0"
            rounded > 0f -> if (rounded % 1f == 0f) "+${rounded.toInt()}" else "+$rounded"
            else -> if (rounded % 1f == 0f) "${rounded.toInt()}" else "$rounded"
        }

        Text(
            text = textDb,
            style = KanaTheme.typography.caption.copy(
                fontSize = 9.5.sp,
                fontWeight = if (abs(rounded) > 0.05f) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = if (abs(rounded) > 0.05f) accentColor else KanaTheme.colors.onSurfaceVariant,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val pad = 7.dp.toPx()
                        val usableH = (trackHeightPx - pad * 2f).coerceAtLeast(1f)
                        val startPos = down.position
                        var moved = false
                        var wasNearZero = abs(currentGain) < 0.5f

                        fun gainFromY(y: Float): Float {
                            val clampedY = (y - pad).coerceIn(0f, usableH)
                            val ratio = 1f - (clampedY / usableH)
                            return (ratio * 24f - 12f).coerceIn(-12f, 12f)
                        }

                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (change.changedToUp()) {
                                change.consume()
                                if (!moved) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTapTimeMs < 300L) {
                                        lastTapTimeMs = 0L
                                        currentOnGainChange(0f)
                                    } else {
                                        lastTapTimeMs = now
                                        val raw = gainFromY(change.position.y)
                                        currentOnGainChange(if (abs(raw) < 0.6f) 0f else raw)
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                break
                            }
                            if (change.positionChange() != Offset.Zero) {
                                change.consume()
                                if (!moved && (change.position - startPos).getDistance() > touchSlop * 0.35f) {
                                    moved = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (moved) {
                                    val raw = gainFromY(change.position.y)
                                    val nearZero = abs(raw) < 0.5f
                                    if (nearZero && !wasNearZero) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    wasNearZero = nearZero
                                    currentOnGainChange(if (nearZero) 0f else raw)
                                }
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val pad = 7.dp.toPx()
                val usableH = (size.height - pad * 2f).coerceAtLeast(1f)
                val midY = pad + usableH / 2f
                val railW = 3.5.dp.toPx()

                // Base slim vertical rail
                drawLine(
                    color = railColor,
                    start = Offset(cx, pad),
                    end = Offset(cx, pad + usableH),
                    strokeWidth = railW,
                    cap = StrokeCap.Round
                )

                // Center 0 dB tick
                drawLine(
                    color = zeroLineColor,
                    start = Offset(cx - 6.dp.toPx(), midY),
                    end = Offset(cx + 6.dp.toPx(), midY),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val thumbY = midY - (gainDb.coerceIn(-12f, 12f) / 12f) * (usableH / 2f)

                // Bidirectional fill starting from 0 dB center line
                if (abs(thumbY - midY) > 1f) {
                    drawLine(
                        color = accentColor,
                        start = Offset(cx, midY),
                        end = Offset(cx, thumbY),
                        strokeWidth = railW,
                        cap = StrokeCap.Round
                    )
                }

                // Clean slim thumb dot
                val thumbRadius = 6.dp.toPx()
                drawCircle(
                    color = Color.White,
                    radius = thumbRadius + 1.5.dp.toPx(),
                    center = Offset(cx, thumbY)
                )
                drawCircle(
                    color = accentColor,
                    radius = thumbRadius,
                    center = Offset(cx, thumbY)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = frequency,
            style = KanaTheme.typography.caption.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = KanaTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * Interactive Logarithmic Parametric EQ Curve Canvas (20 Hz - 20 kHz, ±15 dB).
 * Uses exact shared coordinate padding between rendering and touch hit-testing,
 * consumes pointer events immediately to prevent LazyColumn scroll interference,
 * and reads live state via rememberUpdatedState so drags never cancel mid-gesture.
 */
@Composable
private fun InteractiveParametricCanvas(
    bands: List<PeqBand>,
    selectedIndex: Int,
    enabled: Boolean,
    autoEqOverlay: List<Float>?,
    autoEqOverlayColor: Color,
    spectrumBins: List<Float>,
    sampleRateHz: Int,
    accentColor: Color,
    gridColor: Color,
    labelColor: Color,
    onSelectBand: (Int) -> Unit,
    onUpdateBand: (Int, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val textMeasurer = rememberTextMeasurer()

    var canvasWidthPx by remember { mutableFloatStateOf(800f) }
    var canvasHeightPx by remember { mutableFloatStateOf(400f) }
    var lastTapTimeMs by remember { mutableLongStateOf(0L) }
    var lastTapBandIdx by remember { mutableIntStateOf(-1) }

    val currentBands by rememberUpdatedState(bands)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelectBand by rememberUpdatedState(onSelectBand)
    val currentOnUpdateBand by rememberUpdatedState(onUpdateBand)

    val srD = sampleRateHz.toDouble()
    val peqCoeffs: List<BiquadCoefficients> = remember(bands, sampleRateHz) {
        bands.map { BiquadMath.designForPeq(it, srD) }
    }

    val activeBand = bands.getOrNull(selectedIndex)
    val activeFreqText = activeBand?.let { b ->
        if (b.freqHz >= 1000f) "${String.format(Locale.US, "%.2f", b.freqHz / 1000f)} kHz"
        else "${b.freqHz.roundToInt()} Hz"
    } ?: ""
    val activeGainText = activeBand?.let { b ->
        "${if (b.gainDb > 0.05f) "+" else ""}${String.format(Locale.US, "%.1f", b.gainDb)} dB"
    } ?: ""

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    canvasWidthPx = it.width.toFloat().coerceAtLeast(1f)
                    canvasHeightPx = it.height.toFloat().coerceAtLeast(1f)
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val list = currentBands
                        if (list.isEmpty()) return@awaitEachGesture

                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()

                        val padH = 14.dp.toPx()
                        val padTop = 26.dp.toPx()
                        val padBottom = 24.dp.toPx()
                        val usableW = (canvasWidthPx - padH * 2f).coerceAtLeast(1f)
                        val usableH = (canvasHeightPx - padTop - padBottom).coerceAtLeast(1f)
                        val midY = padTop + usableH / 2f

                        fun bandCenter(band: PeqBand): Offset {
                            val bx = padH + freqToLogNorm(band.freqHz) * usableW
                            val by = midY - (band.gainDb.coerceIn(-15f, 15f) / 15f) * (usableH / 2f)
                            return Offset(bx, by)
                        }

                        val curIdx = currentSelectedIndex.coerceIn(0, list.lastIndex)
                        val curDistSq = (down.position - bandCenter(list[curIdx])).let { it.x * it.x + it.y * it.y }
                        var nearest = curIdx
                        var bestDistSq = Float.MAX_VALUE
                        list.forEachIndexed { idx, band ->
                            val d = down.position - bandCenter(band)
                            val distSq = d.x * d.x + d.y * d.y
                            if (distSq < bestDistSq) {
                                bestDistSq = distSq
                                nearest = idx
                            }
                        }
                        val tightStickySq = (14.dp.toPx()).let { it * it }
                        val targetIdx = if (curDistSq <= tightStickySq && curDistSq <= bestDistSq * 1.4f) {
                            curIdx
                        } else {
                            nearest
                        }

                        currentOnSelectBand(targetIdx)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                        val startPos = down.position
                        var moved = false
                        var wasNearZero = abs(list[targetIdx].gainDb) < 0.45f

                        fun applyPos(pos: Offset) {
                            val normX = ((pos.x - padH) / usableW).coerceIn(0f, 1f)
                            val newFreq = logNormToFreq(normX)
                            val normY = ((midY - pos.y) / (usableH / 2f)).coerceIn(-1f, 1f)
                            val rawGain = normY * 15f
                            val nearZero = abs(rawGain) < 0.45f
                            if (nearZero && !wasNearZero) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            wasNearZero = nearZero
                            currentOnUpdateBand(targetIdx, newFreq, if (nearZero) 0f else rawGain)
                        }

                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (change.changedToUp()) {
                                change.consume()
                                if (!moved) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTapTimeMs < 300L && lastTapBandIdx == targetIdx) {
                                        lastTapTimeMs = 0L
                                        val bandFreq = currentBands.getOrNull(targetIdx)?.freqHz ?: 1000f
                                        currentOnUpdateBand(targetIdx, bandFreq, 0f)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else {
                                        lastTapTimeMs = now
                                        lastTapBandIdx = targetIdx
                                    }
                                }
                                break
                            }
                            if (change.positionChange() != Offset.Zero) {
                                change.consume()
                                if (!moved && (change.position - startPos).getDistance() > touchSlop * 0.35f) {
                                    moved = true
                                }
                                if (moved) {
                                    applyPos(change.position)
                                }
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padH = 14.dp.toPx()
            val padTop = 26.dp.toPx()
            val padBottom = 24.dp.toPx()
            val usableW = (w - padH * 2f).coerceAtLeast(1f)
            val usableH = (h - padTop - padBottom).coerceAtLeast(1f)
            val midY = padTop + usableH / 2f

            // Subtle live RTA Spectrum bars behind PEQ grid
            if (spectrumBins.isNotEmpty()) {
                val n = spectrumBins.size
                val gap = 2.dp.toPx()
                val barW = ((usableW - (n - 1) * gap) / n).coerceAtLeast(2f)
                for (i in 0 until n) {
                    val mag = spectrumBins[i].coerceIn(0f, 1f)
                    val barH = (usableH * 0.85f * mag).coerceAtLeast(1.5.dp.toPx())
                    val left = padH + i * (barW + gap)
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.12f),
                        topLeft = Offset(left, padTop + usableH - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }

            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                val y = padTop + usableH * frac
                drawLine(
                    color = if (frac == 0.5f) gridColor.copy(alpha = 0.9f) else gridColor.copy(alpha = 0.48f),
                    start = Offset(padH, y),
                    end = Offset(padH + usableW, y),
                    strokeWidth = if (frac == 0.5f) 1.2.dp.toPx() else 0.8.dp.toPx(),
                    pathEffect = if (frac == 0.5f) null else dash
                )
            }

            listOf(20f, 50f, 100f, 250f, 500f, 1000f, 2000f, 5000f, 10000f, 20000f).forEach { f ->
                val x = padH + freqToLogNorm(f) * usableW
                drawLine(
                    color = gridColor.copy(alpha = 0.38f),
                    start = Offset(x, padTop),
                    end = Offset(x, padTop + usableH),
                    strokeWidth = 0.7.dp.toPx(),
                    pathEffect = dash
                )
            }

            // High-resolution X sample points including every band's exact center frequency
            val baseSampleCount = 180
            val sampleNorms = (0..baseSampleCount).map { it.toFloat() / baseSampleCount }
                .plus(bands.map { freqToLogNorm(it.freqHz) })
                .distinct()
                .sorted()

            // Selected band's individual biquad response curve (helps visualize bell/shelf vs summed curve)
            val selCoeff = peqCoeffs.getOrNull(selectedIndex)
            if (selCoeff != null && !selCoeff.isIdentity) {
                val selPath = Path()
                sampleNorms.forEachIndexed { i, normX ->
                    val freq = logNormToFreq(normX)
                    val db = BiquadMath.magnitudeDb(selCoeff, freq.toDouble(), srD).toFloat().coerceIn(-15f, 15f)
                    val x = padH + normX * usableW
                    val y = midY - (db / 15f) * (usableH / 2f)
                    if (i == 0) selPath.moveTo(x, y) else selPath.lineTo(x, y)
                }
                val selFill = Path().apply {
                    addPath(selPath)
                    lineTo(padH + usableW, midY)
                    lineTo(padH, midY)
                    close()
                }
                drawPath(
                    path = selFill,
                    color = accentColor.copy(alpha = 0.10f)
                )
                drawPath(
                    path = selPath,
                    color = accentColor.copy(alpha = 0.42f),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
                    )
                )
            }

            // Optional AutoEq target curve overlay in logarithmic 20 Hz - 20 kHz space
            if (autoEqOverlay != null && autoEqOverlay.size == GRAPHIC_EQ_FREQUENCIES_HZ.size) {
                val targetPts = GRAPHIC_EQ_FREQUENCIES_HZ.mapIndexed { idx, f ->
                    val bx = padH + freqToLogNorm(f) * usableW
                    val by = midY - (autoEqOverlay[idx].coerceIn(-15f, 15f) / 15f) * (usableH / 2f)
                    Offset(bx, by)
                }
                val targetPath = buildMonotoneEqPath(targetPts, padH + usableW, startX = padH)
                drawPath(
                    path = targetPath,
                    color = autoEqOverlayColor.copy(alpha = 0.85f),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f)
                    )
                )
            }

            // Exact complex biquad summed response curve
            val curvePath = Path()
            sampleNorms.forEachIndexed { i, normX ->
                val freq = logNormToFreq(normX)
                var totalDb = 0.0
                for (c in peqCoeffs) {
                    totalDb += BiquadMath.magnitudeDb(c, freq.toDouble(), srD)
                }
                val clampedDb = totalDb.toFloat().coerceIn(-15f, 15f)
                val x = padH + normX * usableW
                val y = midY - (clampedDb / 15f) * (usableH / 2f)
                if (i == 0) curvePath.moveTo(x, y) else curvePath.lineTo(x, y)
            }

            val fillPath = Path().apply {
                addPath(curvePath)
                lineTo(padH + usableW, midY)
                lineTo(padH, midY)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.25f),
                        accentColor.copy(alpha = 0.04f),
                        accentColor.copy(alpha = 0.20f)
                    ),
                    startY = padTop,
                    endY = padTop + usableH
                )
            )

            drawPath(
                path = curvePath,
                color = accentColor,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            bands.forEachIndexed { idx, band ->
                val bx = padH + freqToLogNorm(band.freqHz) * usableW
                val by = midY - (band.gainDb.coerceIn(-15f, 15f) / 15f) * (usableH / 2f)

                // Draw subtle anchor tether to the summed curve if shelf/overlapping bands offset it
                var summedDb = 0.0
                for (c in peqCoeffs) {
                    summedDb += BiquadMath.magnitudeDb(c, band.freqHz.toDouble(), srD)
                }
                val summedY = midY - (summedDb.toFloat().coerceIn(-15f, 15f) / 15f) * (usableH / 2f)
                val isSelected = idx == selectedIndex
                if (abs(by - summedY) > 3.dp.toPx()) {
                    drawLine(
                        color = accentColor.copy(alpha = if (isSelected) 0.55f else 0.28f),
                        start = Offset(bx, by),
                        end = Offset(bx, summedY),
                        strokeWidth = 1.1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = if (isSelected) 0.9f else 0.55f),
                        radius = 2.6.dp.toPx(),
                        center = Offset(bx, summedY)
                    )
                }

                if (isSelected) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.22f),
                        radius = 15.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
                drawCircle(
                    color = Color.White,
                    radius = if (isSelected) 9.5.dp.toPx() else 6.5.dp.toPx(),
                    center = Offset(bx, by)
                )
                drawCircle(
                    color = if (isSelected) accentColor else accentColor.copy(alpha = 0.82f),
                    radius = if (isSelected) 8.dp.toPx() else 5.2.dp.toPx(),
                    center = Offset(bx, by)
                )

                val numText = "${idx + 1}"
                val measured = textMeasurer.measure(
                    text = numText,
                    style = TextStyle(
                        fontSize = if (isSelected) 9.sp else 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        bx - measured.size.width / 2f,
                        by - measured.size.height / 2f
                    )
                )
            }

            // Exact Y-axis labels aligned to 0 dB and -15 dB lines
            val yLabelStyle = TextStyle(
                fontSize = 9.sp,
                fontFeatureSettings = "tnum",
                color = labelColor.copy(alpha = 0.72f)
            )
            val zeroMeasured = textMeasurer.measure("0", yLabelStyle)
            drawText(
                textLayoutResult = zeroMeasured,
                topLeft = Offset(2.dp.toPx(), midY - zeroMeasured.size.height / 2f)
            )
            val minMeasured = textMeasurer.measure("-15", yLabelStyle)
            drawText(
                textLayoutResult = minMeasured,
                topLeft = Offset(2.dp.toPx(), padTop + usableH - minMeasured.size.height / 2f)
            )

            // Exact logarithmic X-axis labels aligned to vertical frequency gridlines
            val xTicks = listOf(
                20f to "20",
                100f to "100",
                500f to "500",
                1000f to "1k",
                5000f to "5k",
                20000f to "20k"
            )
            val xLabelStyle = TextStyle(
                fontSize = 9.5.sp,
                fontFeatureSettings = "tnum",
                color = labelColor.copy(alpha = 0.72f)
            )
            val tickTopY = padTop + usableH + 5.dp.toPx()
            xTicks.forEachIndexed { idx, (freq, text) ->
                val measured = textMeasurer.measure(text, xLabelStyle)
                val exactX = padH + freqToLogNorm(freq) * usableW
                val drawX = when (idx) {
                    0 -> exactX
                    xTicks.lastIndex -> exactX - measured.size.width
                    else -> exactX - measured.size.width / 2f
                }.coerceIn(0f, (w - measured.size.width).coerceAtLeast(0f))
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(drawX, tickTopY)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "+15 dB",
                    style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"),
                    color = labelColor.copy(alpha = 0.65f)
                )
                if (autoEqOverlay != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(autoEqOverlayColor)
                        )
                        Text(
                            text = "AutoEq",
                            style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                            color = autoEqOverlayColor
                        )
                    }
                }
            }
            if (activeBand != null) {
                Text(
                    text = "B${selectedIndex + 1} · $activeFreqText · $activeGainText · Q ${String.format(Locale.US, "%.2f", activeBand.qFactor)}",
                    style = KanaTheme.typography.caption.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = accentColor
                )
            }
        }
    }
}

private fun buildMonotoneEqPath(points: List<Offset>, width: Float, startX: Float = 0f): Path {
    val path = Path()
    if (points.isEmpty()) return path
    if (points.size == 1) {
        path.moveTo(startX, points[0].y)
        path.lineTo(width, points[0].y)
        return path
    }

    val n = points.size
    val dx = FloatArray(n - 1)
    val delta = FloatArray(n - 1)
    for (i in 0 until n - 1) {
        val span = points[i + 1].x - points[i].x
        dx[i] = span
        delta[i] = if (span > 1e-4f) (points[i + 1].y - points[i].y) / span else 0f
    }

    val m = FloatArray(n)
    m[0] = 0f
    m[n - 1] = 0f
    for (i in 1 until n - 1) {
        val dPrev = delta[i - 1]
        val dNext = delta[i]
        if (abs(dPrev) < 1e-5f || abs(dNext) < 1e-5f || dPrev * dNext <= 0f) {
            m[i] = 0f
        } else {
            val w1 = 2f * dx[i] + dx[i - 1]
            val w2 = dx[i] + 2f * dx[i - 1]
            m[i] = (w1 + w2) / (w1 / dPrev + w2 / dNext)
        }
    }

    for (i in 0 until n - 1) {
        val d = delta[i]
        if (abs(d) < 1e-5f) {
            m[i] = 0f
            m[i + 1] = 0f
        } else {
            val alpha = m[i] / d
            val beta = m[i + 1] / d
            val sq = alpha * alpha + beta * beta
            if (sq > 9f) {
                val tau = 3f / sqrt(sq)
                m[i] = tau * alpha * d
                m[i + 1] = tau * beta * d
            }
        }
    }

    path.moveTo(startX, points[0].y)
    path.lineTo(points[0].x, points[0].y)
    for (i in 0 until n - 1) {
        val h = dx[i] / 3f
        val p0 = points[i]
        val p1 = points[i + 1]
        path.cubicTo(
            p0.x + h, p0.y + m[i] * h,
            p1.x - h, p1.y - m[i + 1] * h,
            p1.x, p1.y
        )
    }
    path.lineTo(width, points[n - 1].y)
    return path
}

private fun freqToLogNorm(freqHz: Float): Float {
    val minLog = ln(20f)
    val maxLog = ln(20000f)
    return ((ln(freqHz.coerceIn(20f, 20000f)) - minLog) / (maxLog - minLog)).coerceIn(0f, 1f)
}

private fun logNormToFreq(norm: Float): Float {
    val minLog = ln(20f)
    val maxLog = ln(20000f)
    return exp(minLog + norm.coerceIn(0f, 1f) * (maxLog - minLog)).coerceIn(20f, 20000f)
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment
    } catch (_: Exception) {
        uri.lastPathSegment
    }
}
