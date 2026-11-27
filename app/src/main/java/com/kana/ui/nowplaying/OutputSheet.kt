package com.kana.ui.nowplaying

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.audio.DacChipDetector
import com.kana.audio.DacChipInfo
import com.kana.audio.DacInfo
import com.kana.audio.OutputState
import com.kana.audio.StandardDacReason
import com.kana.library.Song
import com.kana.playback.PlayerUiState
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutputSheet(
    outputState: OutputState,
    bpLogs: List<String> = emptyList(),
    currentSong: Song? = null,
    playerUiState: PlayerUiState? = null,
    safeVolumeEnabled: Boolean = true,
    onToggleSafeVolume: (Boolean) -> Unit = {},
    onRefreshDac: () -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    var audioSpecs by remember { mutableStateOf(DetailedAudioInfo()) }
    LaunchedEffect(currentSong?.mediaUri) {
        audioSpecs = extractAudioSpecs(context, currentSong?.mediaUri)
    }

    // Auto-refresh connected DAC on sheet open
    LaunchedEffect(Unit) {
        onRefreshDac()
    }

    val dacInfo: DacInfo? = when (outputState) {
        is OutputState.BitPerfectActive -> outputState.dacInfo
        is OutputState.DacStandard -> outputState.dacInfo
        is OutputState.NoDac -> null
    }

    val isUsbDac = outputState !is OutputState.NoDac
    val internalDac = remember { DacChipDetector.detectInternalDac() }
    val activeDacChip: DacChipInfo = dacInfo?.dacChip ?: internalDac

    val deviceTitle = when (outputState) {
        is OutputState.BitPerfectActive -> outputState.dacName
        is OutputState.DacStandard -> outputState.dacName
        is OutputState.NoDac -> stringResource(id = R.string.device_output)
    }

    var isDiagnostikExpanded by remember { mutableStateOf(false) }
    val isKawaii = KanaTheme.isKawaiiPop

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header: Title, Refresh Button, Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Output Audio",
                        style = KanaTheme.typography.titleScreen,
                        color = KanaTheme.colors.onBackground
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isUsbDac) Color(0xFF10B981) else KanaTheme.colors.accent.copy(alpha = 0.5f))
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = {
                            onRefreshDac()
                            Toast.makeText(context, "Memindai perangkat USB DAC...", Toast.LENGTH_SHORT).show()
                        },
                        modifier = if (isKawaii) {
                            Modifier
                                .size(36.dp)
                                .padding(bottom = 2.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = CircleShape,
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 2.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        } else Modifier
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sync),
                            contentDescription = "Pindai Ulang DAC",
                            tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = if (isKawaii) {
                            Modifier
                                .size(36.dp)
                                .padding(bottom = 2.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = CircleShape,
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 2.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        } else Modifier
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                            contentDescription = "Close",
                            tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 1. HERO CARD: Perangkat Output Aktif (Clean, Unified & Modern)
            CleanOutputHeroCard(
                isUsbDac = isUsbDac,
                deviceTitle = deviceTitle,
                activeChip = activeDacChip,
                dacInfo = dacInfo,
                outputState = outputState,
                isKawaii = isKawaii
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 2. ALUR SINYAL AUDIO (Visual, Clean Pipeline)
            Text(
                text = "Alur Sinyal Audio",
                style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                color = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isKawaii) {
                            Modifier
                                .padding(bottom = 3.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = RoundedCornerShape(16.dp),
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 3.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(KanaTheme.colors.surfaceElevated)
                        }
                    )
                    .padding(14.dp)
            ) {
                Column {
                    // Step 1: Sumber / File
                    val sampleRateStr = audioSpecs.sampleRateHz?.let {
                        if (it >= 1000) "${it / 1000.0} kHz" else "$it Hz"
                    } ?: "44.1 kHz"
                    val bitDepthStr = audioSpecs.bitDepth ?: (if (audioSpecs.isLossless) "16-bit Lossless" else "16-bit")
                    val formatStr = if (audioSpecs.format != "Unknown") audioSpecs.format else "FLAC / PCM"

                    CleanPipelineRow(
                        nodeIndex = "1",
                        nodeLabel = "SUMBER",
                        mainText = "$formatStr · $sampleRateStr · $bitDepthStr",
                        subText = currentSong?.title?.let { "\"$it\"" } ?: "Audio lokal (${audioSpecs.channels})",
                        isHighlighted = audioSpecs.isLossless,
                        iconRes = R.drawable.ic_music_note
                    )

                    CleanPipelineConnector(label = "Linear PCM")

                    // Step 2: Decoder PCM
                    CleanPipelineRow(
                        nodeIndex = "2",
                        nodeLabel = "DECODER",
                        mainText = "MediaCodec PCM (Bit-for-Bit)",
                        subText = "Passthrough murni tanpa manipulasi EQ/DSP",
                        isHighlighted = true,
                        iconRes = R.drawable.ic_sync
                    )

                    val (mixerLabel, mixerTitle, mixerSub, isMixerBypassed) = when (outputState) {
                        is OutputState.BitPerfectActive -> Quadruple(
                            "Direct Bypass",
                            "Bypass Android AudioMixer",
                            "Bit-Perfect: Langsung ke hardware USB DAC",
                            true
                        )
                        is OutputState.DacStandard -> Quadruple(
                            "Direct AudioTrack",
                            "USB Audio Driver Passthrough",
                            "Audio dialirkan langsung ke hardware DAC",
                            true
                        )
                        is OutputState.NoDac -> Quadruple(
                            "System Mixer",
                            "AudioFlinger Android Mixer",
                            "Di-resample ke 48 kHz oleh sistem HP",
                            false
                        )
                    }

                    CleanPipelineConnector(label = mixerLabel)

                    // Step 3: Mixer
                    CleanPipelineRow(
                        nodeIndex = "3",
                        nodeLabel = "ROUTING",
                        mainText = mixerTitle,
                        subText = mixerSub,
                        isHighlighted = isMixerBypassed,
                        iconRes = R.drawable.ic_settings
                    )

                    CleanPipelineConnector(label = "D/A Conversion")

                    // Step 4: DAC Output
                    val dacOutputTitle = if (isUsbDac) {
                        activeDacChip.chipName
                    } else {
                        deviceTitle
                    }
                    val dacOutputSub = if (isUsbDac) {
                        "${activeDacChip.architecture} · 3.5mm/4.4mm Output"
                    } else {
                        "Speaker Internal HP"
                    }

                    CleanPipelineRow(
                        nodeIndex = "4",
                        nodeLabel = "OUTPUT",
                        mainText = dacOutputTitle,
                        subText = dacOutputSub,
                        isHighlighted = isUsbDac,
                        iconRes = if (isUsbDac) R.drawable.ic_usb else R.drawable.ic_speaker
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. SAFE GUARD: Proteksi Volume Aman
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isKawaii) {
                            Modifier
                                .padding(bottom = 3.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = RoundedCornerShape(16.dp),
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 3.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        } else {
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(KanaTheme.colors.surfaceElevated)
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isKawaii && safeVolumeEnabled -> BerryPopTokens.Blush
                                    isKawaii -> BerryPopTokens.Paper
                                    safeVolumeEnabled -> KanaTheme.colors.accent.copy(alpha = 0.16f)
                                    else -> KanaTheme.colors.onBackground.copy(alpha = 0.08f)
                                }
                            )
                            .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_volume_up),
                            contentDescription = null,
                            tint = when {
                                isKawaii -> BerryPopTokens.Ink
                                safeVolumeEnabled -> KanaTheme.colors.accent
                                else -> KanaTheme.colors.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Proteksi Volume Aman",
                            style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                            color = KanaTheme.colors.onBackground
                        )
                        Text(
                            text = "Kunci volume maksimal di 75% saat output aktif.",
                            style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Switch(
                        checked = safeVolumeEnabled,
                        onCheckedChange = onToggleSafeVolume,
                        colors = if (isKawaii) {
                            SwitchDefaults.colors(
                                checkedThumbColor = BerryPopTokens.Paper,
                                checkedTrackColor = BerryPopTokens.Accent,
                                checkedBorderColor = BerryPopTokens.Ink,
                                uncheckedThumbColor = BerryPopTokens.Ink,
                                uncheckedTrackColor = BerryPopTokens.Blush,
                                uncheckedBorderColor = BerryPopTokens.Ink
                            )
                        } else {
                            SwitchDefaults.colors(
                                checkedThumbColor = KanaTheme.colors.surface,
                                checkedTrackColor = KanaTheme.colors.accent,
                                uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                                uncheckedTrackColor = KanaTheme.colors.surface
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. DIAGNOSTIK & LOG (Minimalist Collapsible Dropdown)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { isDiagnostikExpanded = !isDiagnostikExpanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Diagnostik & Detail Teknis",
                    style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                    color = KanaTheme.colors.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isDiagnostikExpanded) "Tutup" else "Lihat Detail",
                        style = KanaTheme.typography.caption.copy(fontSize = 11.sp, color = KanaTheme.colors.accent)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(
                            id = if (isDiagnostikExpanded) R.drawable.ic_keyboard_arrow_down else R.drawable.ic_chevron_right
                        ),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isDiagnostikExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    // Rincian Teknis Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isKawaii) {
                                    Modifier
                                        .padding(bottom = 2.dp, end = 2.dp)
                                        .stickerOutline(
                                            shape = RoundedCornerShape(12.dp),
                                            fill = BerryPopTokens.Paper,
                                            strokeWidth = 1.8.dp,
                                            shadowOffset = 2.dp,
                                            outlineColor = BerryPopTokens.Ink,
                                            shadowColor = BerryPopTokens.Ink
                                        )
                                } else {
                                    Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KanaTheme.colors.surfaceElevated)
                                }
                            )
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TechSpecRow(label = "Format & MIME", value = audioSpecs.format)
                            TechSpecRow(
                                label = "Sample Rate Asli",
                                value = audioSpecs.sampleRateHz?.let { "$it Hz" } ?: "44100 Hz"
                            )
                            TechSpecRow(label = "Saluran Kanal", value = audioSpecs.channels)
                            TechSpecRow(
                                label = "Mode Routing",
                                value = if (isUsbDac) "Direct AudioTrack / Bypass Mixer" else "AudioFlinger System Mixer"
                            )
                            TechSpecRow(label = "Model Chip DAC", value = activeDacChip.chipName)
                            TechSpecRow(label = "Arsitektur Audio", value = activeDacChip.architecture)
                            activeDacChip.brand?.let { TechSpecRow(label = "Brand / Vendor", value = it) }
                            TechSpecRow(label = "Max Resolusi", value = "${activeDacChip.maxBitDepth} / ${activeDacChip.maxSamplingRate}")
                            activeDacChip.snr?.let { TechSpecRow(label = "SNR / Dynamic Range", value = it) }
                            activeDacChip.thdPlusN?.let { TechSpecRow(label = "THD+N (Distorsi)", value = it) }
                            activeDacChip.outputPower?.let { TechSpecRow(label = "Daya Output", value = it) }
                            if (dacInfo?.vendorId != null) {
                                TechSpecRow(
                                    label = "USB VID : PID",
                                    value = "0x%04X : 0x%04X".format(dacInfo.vendorId, dacInfo.productId ?: 0)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Log Diagnostik Terminal
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Log [BP] Routing",
                            style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                            color = KanaTheme.colors.onSurfaceVariant
                        )

                        if (bpLogs.isNotEmpty()) {
                            Text(
                                text = "SALIN LOG",
                                style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                color = KanaTheme.colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable {
                                        clipboardManager.setText(AnnotatedString(bpLogs.joinToString("\n")))
                                        Toast.makeText(context, "Log disalin!", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0C1017))
                            .border(1.dp, KanaTheme.colors.accent.copy(alpha = 0.20f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        if (bpLogs.isEmpty()) {
                            Text(
                                text = "[BP] Menunggu event inisialisasi koneksi DAC...",
                                fontSize = 10.sp,
                                color = Color(0xFF8B949E),
                                lineHeight = 14.sp
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                bpLogs.takeLast(12).forEach { logLine ->
                                    Text(
                                        text = logLine,
                                        fontSize = 10.sp,
                                        color = if (logLine.contains("DISCOVERY") || logLine.contains("Bit-Perfect Capable: true")) {
                                            Color(0xFF58A6FF)
                                        } else if (logLine.contains("DAC Chip Detected")) {
                                            Color(0xFF7EE787)
                                        } else {
                                            Color(0xFFC9D1D9)
                                        },
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Single Unified Clean Hero Card for Audio Output.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CleanOutputHeroCard(
    isUsbDac: Boolean,
    deviceTitle: String,
    activeChip: DacChipInfo,
    dacInfo: DacInfo?,
    outputState: OutputState,
    isKawaii: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isKawaii) {
                    Modifier
                        .padding(bottom = 3.dp, end = 2.dp)
                        .stickerOutline(
                            shape = RoundedCornerShape(20.dp),
                            fill = BerryPopTokens.Blush,
                            strokeWidth = 2.dp,
                            shadowOffset = 3.dp,
                            outlineColor = BerryPopTokens.Ink,
                            shadowColor = BerryPopTokens.Ink
                        )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(KanaTheme.colors.surfaceElevated)
                        .border(
                            1.dp,
                            if (isUsbDac) Color(0xFF10B981).copy(alpha = 0.40f)
                            else KanaTheme.colors.accent.copy(alpha = 0.18f),
                            RoundedCornerShape(20.dp)
                        )
                }
            )
            .padding(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icon
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isKawaii -> BerryPopTokens.Paper
                                isUsbDac -> Color(0xFF10B981).copy(alpha = 0.16f)
                                else -> KanaTheme.colors.accent.copy(alpha = 0.14f)
                            }
                        )
                        .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = if (isUsbDac) R.drawable.ic_usb else R.drawable.ic_speaker),
                        contentDescription = null,
                        tint = when {
                            isKawaii && isUsbDac -> Color(0xFF10B981)
                            isKawaii -> BerryPopTokens.Ink
                            isUsbDac -> Color(0xFF10B981)
                            else -> KanaTheme.colors.accent
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isUsbDac) deviceTitle else "Speaker Perangkat",
                        style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                        color = KanaTheme.colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = if (isUsbDac) activeChip.chipName else "AudioFlinger System Output",
                        style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                        color = if (isUsbDac) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Badge
                val (badgeText, badgeColor) = when {
                    outputState is OutputState.BitPerfectActive -> "BIT-PERFECT" to Color(0xFF10B981)
                    isUsbDac -> "USB DAC" to KanaTheme.colors.accent
                    else -> "INTERNAL" to KanaTheme.colors.onSurfaceVariant
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isKawaii) BerryPopTokens.Paper else badgeColor.copy(alpha = 0.16f))
                        .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, RoundedCornerShape(8.dp)) else Modifier)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = if (isKawaii) BerryPopTokens.Ink else badgeColor
                    )
                }
            }

            if (isUsbDac) {
                Spacer(modifier = Modifier.height(12.dp))

                // Architecture description
                Text(
                    text = listOfNotNull(activeChip.brand, activeChip.architecture).joinToString(" · "),
                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                    color = KanaTheme.colors.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Clean Specs Chips Row
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpecPill(text = "${activeChip.maxBitDepth} / ${activeChip.maxSamplingRate}", isKawaii = isKawaii)
                    activeChip.snr?.let { SpecPill(text = "SNR $it", isKawaii = isKawaii) }
                    activeChip.thdPlusN?.let { SpecPill(text = "THD $it", isKawaii = isKawaii) }
                    activeChip.outputPower?.let { SpecPill(text = it, isKawaii = isKawaii) }
                    activeChip.dsdSupport?.let { SpecPill(text = it, isKawaii = isKawaii) }
                    SpecPill(text = activeChip.dacType.label, isKawaii = isKawaii)
                }

                if (dacInfo?.isBitPerfectCapable == true) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.10f))
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_flash),
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Passthrough Ready",
                            style = KanaTheme.typography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF10B981)
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Di-mix ke 48 kHz oleh Android. Sambungkan USB DAC.",
                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SpecPill(text: String, isKawaii: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surface)
            .then(if (isKawaii) Modifier.border(1.2.dp, BerryPopTokens.Ink, RoundedCornerShape(6.dp)) else Modifier)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = KanaTheme.typography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
            color = KanaTheme.colors.onBackground
        )
    }
}

@Composable
private fun CleanPipelineRow(
    nodeIndex: String,
    nodeLabel: String,
    mainText: String,
    subText: String,
    isHighlighted: Boolean,
    iconRes: Int
) {
    val isKawaii = KanaTheme.isKawaiiPop
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isKawaii && isHighlighted -> BerryPopTokens.Blush
                        isKawaii -> BerryPopTokens.Paper
                        isHighlighted -> KanaTheme.colors.accent.copy(alpha = 0.16f)
                        else -> KanaTheme.colors.onBackground.copy(alpha = 0.08f)
                    }
                )
                .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = when {
                    isKawaii -> BerryPopTokens.Ink
                    isHighlighted -> KanaTheme.colors.accent
                    else -> KanaTheme.colors.onSurfaceVariant
                },
                modifier = Modifier.size(15.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$nodeIndex. $nodeLabel",
                style = KanaTheme.typography.caption.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.5.sp
                ),
                color = if (isHighlighted) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant
            )
            Text(
                text = mainText,
                style = KanaTheme.typography.body.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                color = KanaTheme.colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subText,
                style = KanaTheme.typography.caption.copy(fontSize = 10.sp),
                color = KanaTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CleanPipelineConnector(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(10.dp)
                .background(KanaTheme.colors.accent.copy(alpha = 0.25f))
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = "↓ $label",
            style = KanaTheme.typography.caption.copy(
                fontSize = 9.sp,
                color = KanaTheme.colors.accent.copy(alpha = 0.65f)
            )
        )
    }
}

@Composable
private fun TechSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
            color = KanaTheme.colors.onSurfaceVariant
        )
        Text(
            text = value,
            style = KanaTheme.typography.caption.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = KanaTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
