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
import com.kana.audio.DacType
import com.kana.audio.OutputState
import com.kana.audio.StandardDacReason
import com.kana.library.Song
import com.kana.playback.PlayerUiState
import com.kana.ui.theme.KanaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutputSheet(
    outputState: OutputState,
    bpLogs: List<String> = emptyList(),
    currentSong: Song? = null,
    playerUiState: PlayerUiState? = null,
    safeVolumeEnabled: Boolean = true,
    onToggleSafeVolume: (Boolean) -> Unit = {},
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

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.output),
                    style = KanaTheme.typography.titleScreen,
                    color = KanaTheme.colors.onBackground
                )

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                        contentDescription = "Close",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val dacInfo: DacInfo? = when (outputState) {
                is OutputState.BitPerfectActive -> outputState.dacInfo
                is OutputState.DacStandard -> outputState.dacInfo
                is OutputState.NoDac -> null
            }

            val internalDac = remember { DacChipDetector.detectInternalDac() }
            val activeDacChip: DacChipInfo = dacInfo?.dacChip ?: internalDac

            val deviceText = when (outputState) {
                is OutputState.BitPerfectActive -> outputState.dacName
                is OutputState.DacStandard -> outputState.dacName
                is OutputState.NoDac -> stringResource(id = R.string.device_output)
            }

            // 1. Ringkasan Perangkat Aktif
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(KanaTheme.colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (outputState is OutputState.NoDac) R.drawable.ic_speaker else R.drawable.ic_usb
                            ),
                            contentDescription = null,
                            tint = KanaTheme.colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deviceText,
                            style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold),
                            color = KanaTheme.colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeDacChip.chipName,
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Status Tag
                    val (badgeText, isHighlight) = when (outputState) {
                        is OutputState.BitPerfectActive -> "BIT-PERFECT" to true
                        is OutputState.DacStandard -> (if (outputState.reason == StandardDacReason.DISCOVERY_MODE) "USB DAC" else "STANDARD") to true
                        is OutputState.NoDac -> (activeDacChip.brand?.uppercase() ?: "INTERNAL SoC") to false
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isHighlight) KanaTheme.colors.accent.copy(alpha = 0.18f)
                                else KanaTheme.colors.onBackground.copy(alpha = 0.08f)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = KanaTheme.typography.caption.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = if (isHighlight) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Kartu Detail Spesifikasi Hardware DAC / Audio Processor
            DacHardwareCard(
                chip = activeDacChip,
                dacInfo = dacInfo,
                isUsbDac = outputState !is OutputState.NoDac
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Alur Suara Real-time (Ringkas secara default, menampilkan detail teknis & log [BP] jika diklik)
            var isAlurExpanded by remember { mutableStateOf(false) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { isAlurExpanded = !isAlurExpanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alur Sinyal Audio",
                    style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = KanaTheme.colors.onBackground
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isAlurExpanded) "Tutup Detail" else "Ketuk untuk Detail & Log",
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = KanaTheme.colors.accent
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        painter = painterResource(
                            id = if (isAlurExpanded) R.drawable.ic_keyboard_arrow_down else R.drawable.ic_chevron_right
                        ),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .clickable { isAlurExpanded = !isAlurExpanded }
                    .padding(14.dp)
            ) {
                Column {
                    // Step 1: Sumber / File
                    val sampleRateStr = audioSpecs.sampleRateHz?.let {
                        if (it >= 1000) "${it / 1000.0} kHz" else "$it Hz"
                    } ?: "44.1 kHz"
                    val bitDepthStr = audioSpecs.bitDepth ?: (if (audioSpecs.isLossless) "16-bit Lossless" else "16-bit")
                    val formatStr = if (audioSpecs.format != "Unknown") audioSpecs.format else "FLAC / PCM"

                    SimplePipelineRow(
                        nodeIndex = "1",
                        nodeLabel = "SUMBER",
                        mainText = "$formatStr · $sampleRateStr · $bitDepthStr",
                        subText = currentSong?.title?.let { "\"$it\"" } ?: "File audio lokal (${audioSpecs.channels})",
                        isHighlighted = audioSpecs.isLossless,
                        iconRes = R.drawable.ic_music_note
                    )

                    PipelineDotDivider(label = "Linear PCM")

                    // Step 2: Decoder PCM
                    SimplePipelineRow(
                        nodeIndex = "2",
                        nodeLabel = "DECODER",
                        mainText = "MediaCodec PCM (Passthrough 1:1)",
                        subText = "Didekode tanpa DSP, tanpa EQ, gain murni 100%",
                        isHighlighted = true,
                        iconRes = R.drawable.ic_sync
                    )

                    val mixerLabel = when (outputState) {
                        is OutputState.BitPerfectActive -> "Direct Bypass"
                        is OutputState.DacStandard -> "Routing USB Driver"
                        is OutputState.NoDac -> "System Mixer"
                    }
                    PipelineDotDivider(label = mixerLabel)

                    // Step 3: Mixer Android
                    val (mixerTitle, mixerSub, isMixerBypassed) = when (outputState) {
                        is OutputState.BitPerfectActive -> Triple(
                            "Bypass Android AudioMixer",
                            "Bit-Perfect: Langsung ke USB tanpa resampling AudioFlinger",
                            true
                        )
                        is OutputState.DacStandard -> Triple(
                            "USB Audio Driver (API 34)",
                            "Audio dialirkan langsung ke DAC hardware",
                            true
                        )
                        is OutputState.NoDac -> Triple(
                            "AudioFlinger System Mixer",
                            "Di-resample ke 48 kHz & di-mix dengan suara sistem HP",
                            false
                        )
                    }

                    SimplePipelineRow(
                        nodeIndex = "3",
                        nodeLabel = "MIXER",
                        mainText = mixerTitle,
                        subText = mixerSub,
                        isHighlighted = isMixerBypassed,
                        iconRes = R.drawable.ic_settings
                    )

                    PipelineDotDivider(label = "D/A Conversion")

                    // Step 4: DAC Output
                    val dacTitle = activeDacChip.chipName
                    val dacSub = if (outputState !is OutputState.NoDac) {
                        "${activeDacChip.architecture} · 3.5mm/4.4mm Audio Out"
                    } else {
                        "${activeDacChip.architecture} · Speaker / Earphone Internal"
                    }

                    SimplePipelineRow(
                        nodeIndex = "4",
                        nodeLabel = "OUTPUT",
                        mainText = dacTitle,
                        subText = dacSub,
                        isHighlighted = outputState !is OutputState.NoDac,
                        iconRes = if (outputState !is OutputState.NoDac) R.drawable.ic_usb else R.drawable.ic_speaker
                    )

                    // DETAIL TEKNIS & LOG [BP] YANG MUNCUL KETIKA ALUR DIKLIK
                    AnimatedVisibility(
                        visible = isAlurExpanded,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(KanaTheme.colors.onBackground.copy(alpha = 0.08f))
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Rincian Teknis Sinyal (Real-Time)",
                                style = KanaTheme.typography.caption.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = KanaTheme.colors.accent
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Kartu Detail Teknis Hardware & File
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(KanaTheme.colors.surface)
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TechSpecRow(label = "Format & MIME", value = audioSpecs.format)
                                    TechSpecRow(
                                        label = "Sample Rate Asli",
                                        value = audioSpecs.sampleRateHz?.let { "$it Hz" } ?: "44100 Hz"
                                    )
                                    TechSpecRow(label = "Bit Depth", value = bitDepthStr)
                                    TechSpecRow(label = "Saluran Kanal", value = audioSpecs.channels)
                                    TechSpecRow(
                                        label = "Mode Routing",
                                        value = if (outputState is OutputState.BitPerfectActive || outputState is OutputState.DacStandard) {
                                            "Direct AudioTrack / Bypass Mixer"
                                        } else {
                                            "AudioFlinger Android Mixer"
                                        }
                                    )
                                    TechSpecRow(label = "Model Chip DAC", value = activeDacChip.chipName)
                                    TechSpecRow(label = "Tipe Hardware", value = activeDacChip.dacType.label)
                                    activeDacChip.brand?.let { TechSpecRow(label = "Brand / Vendor", value = it) }
                                    TechSpecRow(label = "Arsitektur Audio", value = activeDacChip.architecture)
                                    TechSpecRow(label = "Maksimum Resolusi", value = "${activeDacChip.maxBitDepth} / ${activeDacChip.maxSamplingRate}")
                                    activeDacChip.snr?.let { TechSpecRow(label = "SNR / Dynamic Range", value = it) }
                                    activeDacChip.thdPlusN?.let { TechSpecRow(label = "THD+N (Distorsi)", value = it) }
                                    activeDacChip.outputPower?.let { TechSpecRow(label = "Daya Keluaran (Power)", value = it) }
                                    activeDacChip.dsdSupport?.let { TechSpecRow(label = "Dukungan DSD", value = it) }
                                    if (dacInfo?.vendorId != null) {
                                        TechSpecRow(
                                            label = "USB VID : PID",
                                            value = "0x%04X : 0x%04X".format(dacInfo.vendorId, dacInfo.productId ?: 0)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Terminal Mini Log [BP]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Log Diagnostik",
                                    style = KanaTheme.typography.caption.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = KanaTheme.colors.accent
                                )

                                if (bpLogs.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(KanaTheme.colors.accent.copy(alpha = 0.16f))
                                            .clickable {
                                                val logText = bpLogs.joinToString("\n")
                                                clipboardManager.setText(AnnotatedString(logText))
                                                Toast
                                                    .makeText(context, "Log disalin!", Toast.LENGTH_SHORT)
                                                    .show()
                                            }
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "SALIN LOG",
                                            style = KanaTheme.typography.caption.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            ),
                                            color = KanaTheme.colors.accent
                                        )
                                    }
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
                                        text = "[BP] Menunggu event inisialisasi audio routing atau koneksi DAC...",
                                        fontSize = 10.sp,
                                        color = Color(0xFF8B949E),
                                        lineHeight = 14.sp
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        bpLogs.takeLast(15).forEach { logLine ->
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

            Spacer(modifier = Modifier.height(14.dp))

            // 3. FITUR SAFE GUARD: Proteksi Telinga / Anti-Jail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .border(
                        1.dp,
                        if (safeVolumeEnabled) KanaTheme.colors.accent.copy(alpha = 0.35f)
                        else KanaTheme.colors.onBackground.copy(alpha = 0.08f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (safeVolumeEnabled) KanaTheme.colors.accent.copy(alpha = 0.16f)
                                else KanaTheme.colors.onBackground.copy(alpha = 0.08f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_volume_up),
                            contentDescription = null,
                            tint = if (safeVolumeEnabled) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Proteksi Volume Aman (Safe Guard)",
                            style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                            color = KanaTheme.colors.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Kunci volume maksimal di 75%.",
                            style = KanaTheme.typography.caption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Switch(
                        checked = safeVolumeEnabled,
                        onCheckedChange = onToggleSafeVolume,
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
    }
}

/**
 * Baris alur sinyal yang ringkas dan informatif.
 */
@Composable
private fun SimplePipelineRow(
    nodeIndex: String,
    nodeLabel: String,
    mainText: String,
    subText: String,
    isHighlighted: Boolean,
    iconRes: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon Circle
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (isHighlighted) KanaTheme.colors.accent.copy(alpha = 0.16f)
                    else KanaTheme.colors.onBackground.copy(alpha = 0.08f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (isHighlighted) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$nodeIndex. $nodeLabel",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = if (isHighlighted) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant
                )
            }
            Text(
                text = mainText,
                style = KanaTheme.typography.body.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                ),
                color = KanaTheme.colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subText,
                style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                color = KanaTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Pemisah alur sinyal yang minimalis.
 */
@Composable
private fun PipelineDotDivider(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(14.dp)
                .background(KanaTheme.colors.accent.copy(alpha = 0.30f))
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = "↓ $label",
            style = KanaTheme.typography.caption.copy(
                fontSize = 10.sp,
                color = KanaTheme.colors.accent.copy(alpha = 0.70f)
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

@Composable
private fun DacHardwareCard(
    chip: DacChipInfo,
    dacInfo: DacInfo?,
    isUsbDac: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(KanaTheme.colors.surfaceElevated)
            .border(
                1.dp,
                KanaTheme.colors.accent.copy(alpha = 0.25f),
                RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
    ) {
        Column {
            // Header: Category label & DAC Type Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(KanaTheme.colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_equalizer),
                            contentDescription = null,
                            tint = KanaTheme.colors.accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "HARDWARE DAC & CHIPSET",
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp
                        ),
                        color = KanaTheme.colors.accent
                    )
                }

                // Type badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(KanaTheme.colors.accent.copy(alpha = 0.15f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = chip.dacType.label,
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        ),
                        color = KanaTheme.colors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Chip Name
            Text(
                text = chip.chipName,
                style = KanaTheme.typography.titleItem.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                color = KanaTheme.colors.onBackground
            )

            Spacer(modifier = Modifier.height(3.dp))

            // Architecture & Brand
            val archText = listOfNotNull(chip.brand, chip.architecture).joinToString(" · ")
            Text(
                text = archText,
                style = KanaTheme.typography.caption.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = KanaTheme.colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Specs Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(KanaTheme.colors.surface)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpecItemRow(
                    label = "Resolusi Maksimum",
                    value = "${chip.maxBitDepth} / ${chip.maxSamplingRate}"
                )
                chip.snr?.let {
                    SpecItemRow(label = "SNR / Dynamic Range", value = it)
                }
                chip.thdPlusN?.let {
                    SpecItemRow(label = "THD+N (Distorsi)", value = it)
                }
                chip.outputPower?.let {
                    SpecItemRow(label = "Daya Output", value = it)
                }
                chip.dsdSupport?.let {
                    SpecItemRow(label = "Dukungan DSD", value = it)
                }
                if (isUsbDac && dacInfo != null) {
                    val vidPid = if (dacInfo.vendorId != null) {
                        "VID 0x%04X · PID 0x%04X".format(dacInfo.vendorId, dacInfo.productId ?: 0)
                    } else "USB Audio Class Device"
                    SpecItemRow(label = "Koneksi USB", value = vidPid)
                }
            }

            // Bit-Perfect capability badge if applicable
            if (dacInfo?.isBitPerfectCapable == true) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(KanaTheme.colors.accent.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_flash),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hardware mendukung Bit-Perfect Direct Playback (Bypass Mixer)",
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        ),
                        color = KanaTheme.colors.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun SpecItemRow(label: String, value: String) {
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

