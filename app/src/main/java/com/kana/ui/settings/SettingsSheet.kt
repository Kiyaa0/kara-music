package com.kana.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.kana.settings.AppearanceMode
import com.kana.ui.theme.KanaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaTheme.spacing.screenHorizontalSheet)
                .padding(bottom = KanaTheme.spacing.s32)
        ) {
            Text(
                text = "Settings",
                style = KanaTheme.typography.titleScreen,
                color = KanaTheme.colors.onBackground
            )

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

            Text(
                text = "Appearance",
                style = KanaTheme.typography.body,
                color = KanaTheme.colors.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s12))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppearanceOptionPill(
                    label = "Light",
                    isSelected = currentMode == AppearanceMode.LIGHT,
                    onClick = { onModeSelected(AppearanceMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.padding(horizontal = KanaTheme.spacing.s4))

                AppearanceOptionPill(
                    label = "Dark",
                    isSelected = currentMode == AppearanceMode.DARK,
                    onClick = { onModeSelected(AppearanceMode.DARK) },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.padding(horizontal = KanaTheme.spacing.s4))

                AppearanceOptionPill(
                    label = "Adaptive",
                    isSelected = currentMode == AppearanceMode.ADAPTIVE,
                    onClick = { onModeSelected(AppearanceMode.ADAPTIVE) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(KanaTheme.spacing.s12))

            val description = when (currentMode) {
                AppearanceMode.LIGHT -> "Bright background"
                AppearanceMode.DARK -> "Pure black background"
                AppearanceMode.ADAPTIVE -> "Background follows the album art"
            }

            Text(
                text = description,
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AppearanceOptionPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(percent = 50)

    val backgroundColor = if (isSelected) KanaTheme.colors.onBackground else KanaTheme.colors.surface
    val textColor = if (isSelected) KanaTheme.colors.background else KanaTheme.colors.onBackground

    Box(
        modifier = modifier
            .height(40.dp)
            .clip(pillShape)
            .background(backgroundColor)
            .then(
                if (!isSelected) {
                    Modifier.border(1.dp, KanaTheme.colors.outline, pillShape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = KanaTheme.typography.body,
            color = textColor
        )
    }
}
