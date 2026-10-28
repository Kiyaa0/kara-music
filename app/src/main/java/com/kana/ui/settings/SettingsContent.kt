package com.kana.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
 * Modular Settings Content containing organized category cards:
 * 1. General (Language, Appearance/Theme)
 * 2. Audio & Playback (Direct Output, Bit-Perfect Engine, Hardware Routing)
 * 3. More (Settings Editor, Developer Diagnostics, About)
 */
@Composable
fun SettingsContent(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    directOutputEnabled: Boolean = true,
    onToggleDirectOutput: (Boolean) -> Unit = {},
    minDurationSeconds: Int = 0,
    isFolderBlacklistEnabled: Boolean = true,
    onOpenFilterSheet: () -> Unit = {},
    onOpenTagEditor: () -> Unit = {},
    sleepTimerRemainingSeconds: Long? = null,
    sleepTimerTotalMinutes: Int? = null,
    onSetSleepTimer: (Int) -> Unit = {},
    onAddSleepTimerMinutes: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    fullCoverArtEnabled: Boolean = false,
    onToggleFullCoverArt: (Boolean) -> Unit = {},
    isGlassEnabled: Boolean = false,
    onToggleGlass: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showSettingsEditorSheet by remember { mutableStateOf(false) }
    var showDeveloperSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    var bitPerfectToggle by remember { mutableStateOf(true) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // ==========================================
        // 1. KATEGORI UMUM (BAHASA & TAMPILAN)
        // ==========================================
        SettingsCategoryGroup(
            title = stringResource(id = R.string.general)
        ) {
            // Bahasa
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

            // Tampilan & Gaya (Menu Appearance Lengkap)
            val themeSubtitle = when (currentMode) {
                AppearanceMode.LIGHT -> stringResource(id = R.string.mode_light)
                AppearanceMode.DARK -> stringResource(id = R.string.mode_dark)
            }
            val glassSubtitle = if (isGlassEnabled) "Glass" else "Biasa"
            val coverStyleSubtitle = if (fullCoverArtEnabled) "Cover Full" else "Cover Standar"
            SettingMenuItem(
                title = "Tampilan & Gaya",
                subtitle = "$themeSubtitle · $glassSubtitle · $coverStyleSubtitle",
                iconRes = R.drawable.ic_palette,
                onClick = { showAppearanceSheet = true }
            )
        }

        // ==========================================
        // 2. KATEGORI PUSTAKA & METADATA
        // ==========================================
        SettingsCategoryGroup(
            title = "Pustaka Musik & Metadata"
        ) {
            // Filter Pustaka & Blacklist
            SettingMenuItem(
                title = "Filter Pustaka & Blacklist",
                subtitle = if (minDurationSeconds > 0) "Durasi >${minDurationSeconds}s · Folder blacklist aktif" else "Saring lagu pendek & folder rekaman/WA",
                iconRes = R.drawable.ic_browse,
                onClick = onOpenFilterSheet
            )

            SettingDivider()

            // Editor Tag & Cover Art
            SettingMenuItem(
                title = "Editor Tag & Cover Art",
                subtitle = "Ubah judul, artis, album, tahun, dan sematkan gambar album",
                iconRes = R.drawable.ic_edit,
                onClick = onOpenTagEditor
            )
        }

        // ==========================================
        // 2. KATEGORI AUDIO & PEMUTARAN (AUDIOPHILE)
        // ==========================================
        SettingsCategoryGroup(
            title = stringResource(id = R.string.audio_playback)
        ) {
            // Opsi Output Tanpa Mixer (Bypass Android Mixer / Direct Output Murni)
            SettingMenuItem(
                title = stringResource(id = R.string.direct_output),
                subtitle = stringResource(id = R.string.direct_output_desc),
                iconRes = R.drawable.ic_flash,
                badgeText = if (directOutputEnabled) stringResource(id = R.string.direct_pure) else stringResource(id = R.string.mixer),
                showChevron = false,
                trailingContent = {
                    Switch(
                        checked = directOutputEnabled,
                        onCheckedChange = onToggleDirectOutput,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = KanaTheme.colors.accent,
                            uncheckedThumbColor = KanaTheme.colors.onSurfaceVariant,
                            uncheckedTrackColor = KanaTheme.colors.surface
                        )
                    )
                }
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

            SettingDivider()

            // Status Hardware Routing Output
            SettingMenuItem(
                title = stringResource(id = R.string.output),
                subtitle = "Bit-Perfect Direct USB DAC Hardware Routing",
                iconRes = R.drawable.ic_usb,
                badgeText = "Hi-Res",
                onClick = { showDeveloperSheet = true }
            )

            SettingDivider()

            // Pengatur Waktu Tidur (Sleep Timer)
            val sleepBadge = when {
                sleepTimerRemainingSeconds != null && sleepTimerRemainingSeconds > 0 -> {
                    val m = sleepTimerRemainingSeconds / 60
                    val s = sleepTimerRemainingSeconds % 60
                    String.format("%02d:%02d", m, s)
                }
                sleepTimerRemainingSeconds == -1L -> "Akhir Lagu"
                else -> null
            }
            SettingMenuItem(
                title = "Pengatur Waktu Tidur",
                subtitle = if (sleepBadge != null) "Otomatis berhenti dalam $sleepBadge (fade out halus)" else "Atur waktu berhenti otomatis (15 - 60 menit)",
                iconRes = R.drawable.ic_repeat,
                badgeText = sleepBadge ?: "Mati",
                onClick = { showSleepTimerSheet = true }
            )
        }

        // ==========================================
        // 3. KATEGORI LAINNYA & SISTEM (MORE)
        // ==========================================
        SettingsCategoryGroup(
            title = stringResource(id = R.string.more)
        ) {
            // Editor Pengaturan
            SettingMenuItem(
                title = stringResource(id = R.string.settings_editor),
                subtitle = stringResource(id = R.string.settings_editor_desc),
                iconRes = R.drawable.ic_edit,
                onClick = { showSettingsEditorSheet = true }
            )

            SettingDivider()

            // Diagnostik Audio & Developer
            SettingMenuItem(
                title = stringResource(id = R.string.developer),
                subtitle = stringResource(id = R.string.developer_desc),
                iconRes = R.drawable.ic_bug,
                onClick = { showDeveloperSheet = true }
            )

            SettingDivider()

            // Tentang Kana Music
            SettingMenuItem(
                title = stringResource(id = R.string.about),
                subtitle = "Kana Music v1.0 · Music Player",
                iconRes = R.drawable.ic_info,
                onClick = { showAboutSheet = true }
            )
        }
    }

    // Modal Bottom Sheets
    if (showAppearanceSheet) {
        AppearanceModalSheet(
            currentMode = currentMode,
            onModeSelected = { onModeSelected(it) },
            isGlassEnabled = isGlassEnabled,
            onToggleGlass = onToggleGlass,
            fullCoverArtEnabled = fullCoverArtEnabled,
            onToggleFullCoverArt = onToggleFullCoverArt,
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

    if (showSleepTimerSheet) {
        SleepTimerModalSheet(
            remainingSeconds = sleepTimerRemainingSeconds,
            totalMinutes = sleepTimerTotalMinutes,
            onSetTimer = onSetSleepTimer,
            onAddMinutes = onAddSleepTimerMinutes,
            onCancelTimer = onCancelSleepTimer,
            onDismissRequest = { showSleepTimerSheet = false }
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

