package com.kana.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
 * Features categorized grouped cards with section sub-headers (General, Audio & Playback, More)
 * matching modern modular settings architecture.
 */
@Composable
fun SettingsView(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var showTopInfoSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = KanaTheme.spacing.bottomListScrollPadding,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top header with title and info button (matching AxManager / Modern M3 settings style)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.settings),
                    style = KanaTheme.typography.titleScreen.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground
                )

                IconButton(
                    onClick = { showTopInfoSheet = true },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.surfaceElevated)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_info),
                        contentDescription = "Settings Info",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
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

    if (showTopInfoSheet) {
        AboutModalSheet(onDismissRequest = { showTopInfoSheet = false })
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(id = R.string.settings),
                style = KanaTheme.typography.titleScreen,
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(bottom = 16.dp)
            )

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
 * Modular Settings Content containing grouped category cards:
 * 1. General (Language, Bit-Perfect Engine toggle)
 * 2. Audio & Playback (Direct Hardware Routing)
 * 3. More (Settings Editor, Appearance, Developer, About)
 */
@Composable
fun SettingsContent(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showSettingsEditorSheet by remember { mutableStateOf(false) }
    var showDeveloperSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    var bitPerfectToggle by remember { mutableStateOf(true) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // --- 1. GENERAL CATEGORY ---
        SettingsCategoryGroup(
            title = stringResource(id = R.string.general)
        ) {
            // Language Item
            SettingMenuItem(
                title = stringResource(id = R.string.language),
                subtitle = when (currentLanguage) {
                    AppLanguage.INDONESIAN -> stringResource(id = R.string.language_indonesian)
                    AppLanguage.ENGLISH -> stringResource(id = R.string.language_english)
                },
                iconRes = R.drawable.ic_sync,
                onClick = { showLanguageSheet = true }
            )

            SettingDivider()

            // Bit-Perfect Engine Switch Item
            SettingMenuItem(
                title = stringResource(id = R.string.bit_perfect_engine),
                subtitle = stringResource(id = R.string.bit_perfect_desc),
                iconRes = R.drawable.ic_speaker,
                showChevron = false,
                trailingContent = {
                    Switch(
                        checked = bitPerfectToggle,
                        onCheckedChange = { bitPerfectToggle = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = KanaTheme.colors.accent,
                            uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                            uncheckedTrackColor = KanaTheme.colors.surface
                        )
                    )
                }
            )
        }

        // --- 2. AUDIO & PLAYBACK CATEGORY ---
        SettingsCategoryGroup(
            title = stringResource(id = R.string.audio_playback)
        ) {
            SettingMenuItem(
                title = stringResource(id = R.string.output),
                subtitle = "Bit-Perfect Direct USB DAC Hardware Routing",
                iconRes = R.drawable.ic_usb,
                badgeText = "Hi-Res",
                onClick = { showDeveloperSheet = true }
            )
        }

        // --- 3. MORE CATEGORY (Sub-header More with Appearance moved to bottom) ---
        SettingsCategoryGroup(
            title = stringResource(id = R.string.more)
        ) {
            // Settings Editor Item
            SettingMenuItem(
                title = stringResource(id = R.string.settings_editor),
                subtitle = stringResource(id = R.string.settings_editor_desc),
                iconRes = R.drawable.ic_edit,
                badgeIconRes = R.drawable.ic_flash,
                onClick = { showSettingsEditorSheet = true }
            )

            SettingDivider()

            // Appearance Item (Tampilan) moved here under More
            SettingMenuItem(
                title = stringResource(id = R.string.appearance),
                subtitle = when (currentMode) {
                    AppearanceMode.LIGHT -> stringResource(id = R.string.mode_light)
                    AppearanceMode.DARK -> stringResource(id = R.string.mode_dark)
                },
                iconRes = R.drawable.ic_palette,
                onClick = { showAppearanceSheet = true }
            )

            SettingDivider()

            // Developer Item
            SettingMenuItem(
                title = stringResource(id = R.string.developer),
                subtitle = stringResource(id = R.string.developer_desc),
                iconRes = R.drawable.ic_bug,
                onClick = { showDeveloperSheet = true }
            )

            SettingDivider()

            // About Item
            SettingMenuItem(
                title = stringResource(id = R.string.about),
                subtitle = "Kana Music v1.0 · Audiophile Hi-Res Player",
                iconRes = R.drawable.ic_info,
                onClick = { showAboutSheet = true }
            )
        }
    }

    // Modal Bottom Sheets for sub-menu selections
    if (showAppearanceSheet) {
        AppearanceModalSheet(
            currentMode = currentMode,
            onModeSelected = {
                onModeSelected(it)
            },
            onDismissRequest = { showAppearanceSheet = false }
        )
    }

    if (showLanguageSheet) {
        LanguageModalSheet(
            currentLanguage = currentLanguage,
            onLanguageSelected = {
                onLanguageSelected(it)
                showLanguageSheet = false
            },
            onDismissRequest = { showLanguageSheet = false }
        )
    }

    if (showSettingsEditorSheet) {
        SettingsEditorModalSheet(onDismissRequest = { showSettingsEditorSheet = false })
    }

    if (showDeveloperSheet) {
        DeveloperModalSheet(onDismissRequest = { showDeveloperSheet = false })
    }

    if (showAboutSheet) {
        AboutModalSheet(onDismissRequest = { showAboutSheet = false })
    }
}

/**
 * Clean grouped category container with sub-heading directly above the rounded card,
 * exactly matching the AxManager / Modern M3 settings design from the user's reference.
 */
@Composable
fun SettingsCategoryGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = KanaTheme.typography.caption.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = KanaTheme.colors.accent,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp, top = 2.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(KanaTheme.colors.surfaceElevated)
        ) {
            content()
        }
    }
}

/**
 * Individual row item inside a settings card, featuring a squircle icon, title,
 * optional subtitle, optional badges, and a trailing chevron or action widget.
 */
@Composable
fun SettingMenuItem(
    title: String,
    subtitle: String? = null,
    iconRes: Int? = null,
    badgeText: String? = null,
    badgeIconRes: Int? = null,
    showChevron: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KanaTheme.colors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = KanaTheme.colors.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KanaTheme.typography.titleItem.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = KanaTheme.colors.onBackground
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }

        if (badgeIconRes != null) {
            Icon(
                painter = painterResource(id = badgeIconRes),
                contentDescription = null,
                tint = KanaTheme.colors.accent,
                modifier = Modifier
                    .size(18.dp)
                    .padding(end = 4.dp)
            )
        }

        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(KanaTheme.colors.accent.copy(alpha = 0.15f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    style = KanaTheme.typography.caption.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.accent
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }

        if (trailingContent != null) {
            trailingContent()
        } else if (showChevron) {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Clean hairline divider aligned with item content text.
 */
@Composable
fun SettingDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .padding(start = 70.dp, end = 16.dp)
            .background(KanaTheme.colors.outline)
    )
}

/**
 * Backward compatibility wrapper for SettingsSectionCard.
 */
@Composable
fun SettingsSectionCard(
    title: String,
    iconRes: Int? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    SettingsCategoryGroup(title = title, modifier = modifier) {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

/**
 * Reusable Row Item inside a settings section (backward compatibility).
 */
@Composable
fun SettingRowItem(
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    SettingMenuItem(
        title = title,
        subtitle = subtitle,
        badgeText = badge,
        onClick = onClick,
        modifier = modifier
    )
}

// ==========================================
// MODAL BOTTOM SHEETS FOR SETTING SELECTIONS
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceModalSheet(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_palette),
                            contentDescription = null,
                            tint = KanaTheme.colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(id = R.string.appearance),
                        style = KanaTheme.typography.titleScreen.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold,
                        color = KanaTheme.colors.onBackground
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Light Mode Selection Card
            ThemeSelectionCard(
                title = stringResource(id = R.string.mode_light),
                subtitle = stringResource(id = R.string.desc_light),
                isSelected = currentMode == AppearanceMode.LIGHT,
                previewBgColor = Color(0xFFF7F8FC),
                previewCardColor = Color(0xFFFFFFFF),
                previewTextColor = Color(0xFF1A1C24),
                accentColor = Color(0xFFFF2D65),
                onClick = { onModeSelected(AppearanceMode.LIGHT) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Dark Mode Selection Card
            ThemeSelectionCard(
                title = stringResource(id = R.string.mode_dark),
                subtitle = stringResource(id = R.string.desc_dark),
                isSelected = currentMode == AppearanceMode.DARK,
                previewBgColor = Color(0xFF000000),
                previewCardColor = Color(0xFF121212),
                previewTextColor = Color(0xFFFFFFFF),
                accentColor = Color(0xFFFF2D73),
                onClick = { onModeSelected(AppearanceMode.DARK) }
            )
        }
    }
}

@Composable
private fun ThemeSelectionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    previewBgColor: Color,
    previewCardColor: Color,
    previewTextColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(KanaTheme.colors.surfaceElevated)
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, KanaTheme.colors.accent, cardShape)
                } else {
                    Modifier.border(1.dp, KanaTheme.colors.outline, cardShape)
                }
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Mini Preview Swatch
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(previewBgColor)
                .border(1.dp, KanaTheme.colors.outline, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(previewCardColor),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                color = KanaTheme.colors.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )
        }

        // Radio check indicator
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (isSelected) KanaTheme.colors.accent else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (isSelected) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.4f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageModalSheet(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.language),
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.Bold,
                    color = KanaTheme.colors.onBackground
                )

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OptionPill(
                label = stringResource(id = R.string.language_english),
                isSelected = currentLanguage == AppLanguage.ENGLISH,
                onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            OptionPill(
                label = stringResource(id = R.string.language_indonesian),
                isSelected = currentLanguage == AppLanguage.INDONESIAN,
                onClick = { onLanguageSelected(AppLanguage.INDONESIAN) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsEditorModalSheet(onDismissRequest: () -> Unit) {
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_edit),
                            contentDescription = null,
                            tint = KanaTheme.colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(id = R.string.settings_editor),
                        style = KanaTheme.typography.titleScreen.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold,
                        color = KanaTheme.colors.onBackground
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Settings Customization & Ordering",
                style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                color = KanaTheme.colors.onBackground
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Modular settings architecture is now active. Sections (General, Audio & Playback, More) can easily be sorted, expanded, and customized with new setting items as the application grows.",
                style = KanaTheme.typography.body,
                color = KanaTheme.colors.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeveloperModalSheet(onDismissRequest: () -> Unit) {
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_bug),
                            contentDescription = null,
                            tint = KanaTheme.colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(id = R.string.developer),
                        style = KanaTheme.typography.titleScreen.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.Bold,
                        color = KanaTheme.colors.onBackground
                    )
                }

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DevDiagRow("Audio Pipeline", "Bit-Perfect Direct PCM")
                DevDiagRow("Resampling Mixer", "Bypassed")
                DevDiagRow("Hardware Output", "USB DAC Direct Route")
                DevDiagRow("Theme Tokens", "Pink Neon / Rose Accent")
            }
        }
    }
}

@Composable
private fun DevDiagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = KanaTheme.typography.caption, color = KanaTheme.colors.onSurfaceVariant)
        Text(text = value, style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold), color = KanaTheme.colors.accent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutModalSheet(onDismissRequest: () -> Unit) {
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.about),
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.Bold,
                    color = KanaTheme.colors.onBackground
                )

                IconButton(onClick = onDismissRequest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Close",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(id = R.string.app_name),
                style = KanaTheme.typography.titleScreen.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = KanaTheme.colors.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Version 1.0 · Audiophile Bit-Perfect Music Player",
                style = KanaTheme.typography.body,
                color = KanaTheme.colors.onSurfaceVariant
            )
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

    val backgroundColor = if (isSelected) KanaTheme.colors.accent else KanaTheme.colors.surfaceElevated
    val textColor = if (isSelected) Color.White else KanaTheme.colors.onBackground

    Box(
        modifier = modifier
            .height(44.dp)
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
            style = KanaTheme.typography.body.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium),
            color = textColor
        )
    }
}
