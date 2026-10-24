package com.kana.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.settings.AppearanceMode
import com.kana.settings.AppLanguage
import com.kana.ui.theme.KanaTheme

/**
 * Full-page Settings screen displayed when the Settings tab is selected in the bottom navigation.
 * Modular and extensible: new setting sections and items can be added directly here.
 */
@Composable
fun SettingsView(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = 120.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = stringResource(id = R.string.settings),
                style = KanaTheme.typography.titleScreen.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = KanaTheme.colors.onBackground
            )
        }

        item {
            SettingsContent(
                currentMode = currentMode,
                onModeSelected = onModeSelected,
                currentLanguage = currentLanguage,
                onLanguageSelected = onLanguageSelected
            )
        }
    }
}

/**
 * Bottom Sheet modal for Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(id = R.string.settings),
                style = KanaTheme.typography.titleScreen,
                color = KanaTheme.colors.onBackground
            )

            Spacer(modifier = Modifier.height(16.dp))

            SettingsContent(
                currentMode = currentMode,
                onModeSelected = onModeSelected,
                currentLanguage = currentLanguage,
                onLanguageSelected = onLanguageSelected
            )
        }
    }
}

/**
 * Modular Settings Content containing grouped menu options.
 * Easily add new setting categories and rows here in the future.
 */
@Composable
fun SettingsContent(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. APPEARANCE SETTING SECTION ---
        SettingsSectionCard(
            title = stringResource(id = R.string.appearance),
            iconRes = R.drawable.ic_browse
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OptionPill(
                    label = stringResource(id = R.string.mode_light),
                    isSelected = currentMode == AppearanceMode.LIGHT,
                    onClick = { onModeSelected(AppearanceMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                OptionPill(
                    label = stringResource(id = R.string.mode_dark),
                    isSelected = currentMode == AppearanceMode.DARK,
                    onClick = { onModeSelected(AppearanceMode.DARK) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val appearanceDescRes = when (currentMode) {
                AppearanceMode.LIGHT -> R.string.desc_light
                AppearanceMode.DARK -> R.string.desc_dark
            }

            Text(
                text = stringResource(id = appearanceDescRes),
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )
        }

        // --- 2. LANGUAGE SETTING SECTION ---
        SettingsSectionCard(
            title = stringResource(id = R.string.language),
            iconRes = R.drawable.ic_sync
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OptionPill(
                    label = stringResource(id = R.string.language_english),
                    isSelected = currentLanguage == AppLanguage.ENGLISH,
                    onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                OptionPill(
                    label = stringResource(id = R.string.language_indonesian),
                    isSelected = currentLanguage == AppLanguage.INDONESIAN,
                    onClick = { onLanguageSelected(AppLanguage.INDONESIAN) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(id = R.string.desc_language),
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )
        }

        // --- 3. AUDIO & PLAYBACK ENGINE SECTION ---
        SettingsSectionCard(
            title = stringResource(id = R.string.audio_playback),
            iconRes = R.drawable.ic_speaker
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingRowItem(
                    title = stringResource(id = R.string.bit_perfect_engine),
                    subtitle = stringResource(id = R.string.bit_perfect_desc),
                    badge = "ACTIVE"
                )
            }
        }

        // --- 4. ABOUT SECTION ---
        SettingsSectionCard(
            title = stringResource(id = R.string.about),
            iconRes = R.drawable.ic_info
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SettingRowItem(
                    title = stringResource(id = R.string.app_name),
                    subtitle = stringResource(id = R.string.app_description),
                    badge = "v1.0"
                )
            }
        }
    }
}

/**
 * Reusable Container Card for a group of related settings.
 */
@Composable
fun SettingsSectionCard(
    title: String,
    iconRes: Int? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(KanaTheme.colors.surfaceElevated)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            if (iconRes != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = title,
                style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                color = KanaTheme.colors.onBackground
            )
        }

        content()
    }
}

/**
 * Reusable Row Item inside a settings section.
 */
@Composable
fun SettingRowItem(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else Modifier
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                color = KanaTheme.colors.onBackground
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(KanaTheme.colors.accent.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badge,
                    style = KanaTheme.typography.caption.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.accent
                )
            }
        }
    }
}

@Composable
private fun OptionPill(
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
