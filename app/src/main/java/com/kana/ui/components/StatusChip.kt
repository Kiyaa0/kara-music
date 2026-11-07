package com.kana.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.kana.audio.OutputState
import com.kana.ui.theme.KanaTheme

@Composable
fun StatusChip(
    outputState: OutputState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(percent = 50)

    val (label, isBitPerfect) = when (outputState) {
        is OutputState.BitPerfectActive -> "Bit-perfect" to true
        is OutputState.DacStandard -> "USB DAC · Standard" to false
        is OutputState.NoDac -> "Device output" to false
    }

    val backgroundColor = if (isBitPerfect) {
        KanaTheme.colors.success.copy(alpha = 0.18f)
    } else {
        KanaTheme.colors.onBackground.copy(alpha = 0.08f)
    }

    val textColor = if (isBitPerfect) {
        KanaTheme.colors.success
    } else {
        KanaTheme.colors.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .height(28.dp)
            .clip(shape)
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isBitPerfect) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.success)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = KanaTheme.typography.caption,
                color = textColor
            )
        }
    }
}
