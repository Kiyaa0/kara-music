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
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
    onOpenAppearanceMenu: () -> Unit = {},
    onOpenAudioPlaybackMenu: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showSettingsEditorSheet by remember { mutableStateOf(false) }
    var showDeveloperSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }

    var bitPerfectToggle by remember { mutableStateOf(true) }

    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (!isGranted) {
            try {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(intent)
            } catch (_: Exception) {}
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // ==========================================
        // 1. KATEGORI UMUM (BAHASA & TAMPILAN)
        // ==========================================
        SettingsCategoryGroup(
            title = stringResource(id = R.string.general),
            isGlass = isGlassEnabled
        ) {
            // Bahasa
            SettingMenuItem(
                title = stringResource(id = R.string.language),
                badgeText = when (currentLanguage) {
                    AppLanguage.INDONESIAN -> stringResource(id = R.string.language_indonesian)
                    AppLanguage.ENGLISH -> stringResource(id = R.string.language_english)
                },
                iconRes = R.drawable.ic_sync,
                onClick = { showLanguageSheet = true }
            )

            SettingDivider()

            // Tampilan & Gaya
            SettingMenuItem(
                title = "Tampilan & Gaya",
                iconRes = R.drawable.ic_palette,
                onClick = onOpenAppearanceMenu
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SettingDivider()

                // Notifikasi Pemutar Musik
                SettingMenuItem(
                    title = stringResource(id = R.string.notification_permission),
                    badgeText = if (hasNotificationPermission) {
                        stringResource(id = R.string.permission_active)
                    } else {
                        stringResource(id = R.string.permission_inactive)
                    },
                    iconRes = R.drawable.ic_speaker,
                    onClick = {
                        if (hasNotificationPermission) {
                            try {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Izin notifikasi aktif", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
        }

        // ==========================================
        // 2. KATEGORI PUSTAKA & METADATA
        // ==========================================
        SettingsCategoryGroup(
            title = "Pustaka Musik & Metadata",
            isGlass = isGlassEnabled
        ) {
            // Filter Pustaka & Blacklist
            SettingMenuItem(
                title = "Filter Pustaka & Blacklist",
                iconRes = R.drawable.ic_browse,
                onClick = onOpenFilterSheet
            )

            SettingDivider()

            // Editor Tag & Cover Art
            SettingMenuItem(
                title = "Editor Tag & Cover Art",
                iconRes = R.drawable.ic_edit,
                onClick = onOpenTagEditor
            )
        }

        // ==========================================
        // 3. KATEGORI AUDIO & PEMUTARAN (AUDIOPHILE)
        // ==========================================
        SettingsCategoryGroup(
            title = stringResource(id = R.string.audio_playback),
            isGlass = isGlassEnabled
        ) {
            // Opsi Output Tanpa Mixer
            SettingMenuItem(
                title = stringResource(id = R.string.direct_output),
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
                iconRes = R.drawable.ic_usb,
                badgeText = "Hi-Res",
                onClick = { showDeveloperSheet = true }
            )

            SettingDivider()

            // Transisi & Normalisasi Audio (Crossfade, Gapless, ReplayGain)
            SettingMenuItem(
                title = "Transisi & Normalisasi Audio",
                iconRes = R.drawable.ic_equalizer,
                onClick = onOpenAudioPlaybackMenu
            )
        }

        // ==========================================
        // 4. KATEGORI LAINNYA & SISTEM (MORE)
        // ==========================================
        SettingsCategoryGroup(
            title = stringResource(id = R.string.more),
            isGlass = isGlassEnabled
        ) {
            // Editor Pengaturan
            SettingMenuItem(
                title = stringResource(id = R.string.settings_editor),
                iconRes = R.drawable.ic_edit,
                onClick = { showSettingsEditorSheet = true }
            )

            SettingDivider()

            // Diagnostik Audio & Developer
            SettingMenuItem(
                title = stringResource(id = R.string.developer),
                iconRes = R.drawable.ic_bug,
                onClick = { showDeveloperSheet = true }
            )

            SettingDivider()

            // Tentang Kana Music
            SettingMenuItem(
                title = stringResource(id = R.string.about),
                badgeText = "v1.0",
                iconRes = R.drawable.ic_info,
                onClick = { showAboutSheet = true }
            )
        }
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

