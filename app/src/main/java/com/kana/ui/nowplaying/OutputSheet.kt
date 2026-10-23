package com.kana.ui.nowplaying

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.audio.OutputState
import com.kana.ui.theme.KanaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OutputSheet(
    outputState: OutputState,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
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
                        tint = KanaTheme.colors.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Output Details
            val deviceText = when (outputState) {
                is OutputState.BitPerfectActive -> outputState.dacName
                is OutputState.DacStandard -> outputState.dacName
                is OutputState.NoDac -> stringResource(id = R.string.device_output)
            }

            val statusText = when (outputState) {
                is OutputState.BitPerfectActive -> stringResource(id = R.string.bit_perfect)
                is OutputState.DacStandard -> stringResource(id = R.string.standard)
                is OutputState.NoDac -> "—"
            }

            OutputRow(label = "Device", value = deviceText)
            OutputRow(label = "Status", value = statusText)

            if (outputState is OutputState.BitPerfectActive) {
                val sampleRate = outputState.mixerAttributes.format.sampleRate
                val bitDepthStr = if (outputState.sourceInfo.bitDepth != null) "${outputState.sourceInfo.bitDepth}-bit" else "Direct PCM"
                OutputRow(
                    label = "Output",
                    value = "$sampleRate Hz · $bitDepthStr"
                )
            } else if (outputState is OutputState.DacStandard) {
                val reasonText = when (outputState.reason) {
                    com.kana.audio.StandardDacReason.UNSUPPORTED_SOURCE -> "Unsupported source audio"
                    com.kana.audio.StandardDacReason.NO_SUPPORTED_MIXER -> "No supported mixer attributes"
                    com.kana.audio.StandardDacReason.NO_FORMAT_MATCH -> "No matching output format"
                    com.kana.audio.StandardDacReason.SET_FAILED -> "Failed to set mixer attributes"
                    com.kana.audio.StandardDacReason.TRACK_FORMAT_MISMATCH -> "Track format mismatch"
                    com.kana.audio.StandardDacReason.ERROR -> "Output configuration error"
                }
                OutputRow(label = "Reason", value = reasonText)
            }
        }
    }
}

@Composable
private fun OutputRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = KanaTheme.typography.body,
            color = KanaTheme.colors.onSurfaceVariant
        )
        Text(
            text = value,
            style = KanaTheme.typography.titleItem,
            color = KanaTheme.colors.onBackground
        )
    }
}
