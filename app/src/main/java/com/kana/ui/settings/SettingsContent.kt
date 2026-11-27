package com.kana.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kana.KanaApp
import com.kana.R
import com.kana.audio.OutputState
import com.kana.settings.AppearanceMode
import com.kana.settings.AppLanguage
import com.kana.settings.EqDspSettings
import com.kana.settings.EqEngineMode
import com.kana.util.AppDiagnosticHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Konten Layar Pengaturan Utama Kana Music:
 * Didesain simpel, tenang, dan terstruktur rapi (ala iOS / Spotify / Poweramp).
 * Bebas dari ubin ikon berwarna, tanpa badge pil, dengan tipe info audio yang nyata.
 *
 * 1. Audio & Pemutaran (Direct Output, Bit-Perfect Engine, Status Output, Transisi)
 * 2. Tampilan (Gaya Tampilan, Visualisasi Audio)
 * 3. Pustaka (Filter Pustaka & Blacklist, Editor Tag & Cover Art)
 * 4. Notifikasi (Notifikasi Pemutar)
 * 5. Lainnya (Bahasa, Bersihkan Cache, Log & Laporan Bug, Pengembang, Tentang)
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
    audioVisualizerEnabled: Boolean = true,
    onToggleAudioVisualizer: (Boolean) -> Unit = {},
    isGlassEnabled: Boolean = false,
    onToggleGlass: (Boolean) -> Unit = {},
    onOpenAppearanceMenu: () -> Unit = {},
    onOpenAudioPlaybackMenu: () -> Unit = {},
    onOpenEqualizerMenu: () -> Unit = {},
    eqSettings: EqDspSettings = EqDspSettings(),
    outputState: OutputState? = null,
    onOpenOutputSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showDeveloperSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showBugLogSheet by remember { mutableStateOf(false) }

    var cacheSizeBytes by remember { mutableLongStateOf(0L) }

    var bitPerfectToggle by remember { mutableStateOf(true) }

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val size = AppDiagnosticHelper.getAppCacheSizeBytes(context)
            withContext(Dispatchers.Main) {
                cacheSizeBytes = size
            }
        }
    }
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

    // Format status perangkat keluaran nyata (mis. "USB DAC · 96 kHz · 24-bit" atau "Speaker / Otomatis")
    val outputDisplayString = remember(outputState) {
        when (outputState) {
            is OutputState.BitPerfectActive -> {
                val sr = outputState.sourceInfo.sampleRateHz.let {
                    if (it >= 1000) "${it / 1000.0} kHz" else "$it Hz"
                }
                val bd = outputState.sourceInfo.bitDepth?.let { "$it-bit" } ?: "24-bit"
                "${outputState.dacName} · $sr · $bd"
            }
            is OutputState.DacStandard -> {
                val dac = outputState.dacInfo
                val sr = dac?.supportedSampleRates?.maxOrNull()?.let {
                    if (it >= 1000) "${it / 1000} kHz" else "$it Hz"
                }
                val enc = dac?.supportedEncodings?.firstOrNull()?.replace(" PCM", "")?.replace(" (packed)", "")
                listOfNotNull(outputState.dacName, sr, enc).joinToString(" · ")
            }
            else -> "Speaker / Otomatis"
        }
    }

    val appearanceModeLabel = when {
        isGlassEnabled -> stringResource(id = R.string.mode_adaptive)
        currentMode == AppearanceMode.LIGHT -> stringResource(id = R.string.mode_light)
        currentMode == AppearanceMode.DARK -> stringResource(id = R.string.mode_dark)
        currentMode == AppearanceMode.AMOLED -> "AMOLED"
        currentMode == AppearanceMode.MIDNIGHT_NAVY -> "Midnight Navy"
        currentMode == AppearanceMode.CYBERPUNK -> "Cyberpunk"
        currentMode == AppearanceMode.WARM_SEPIA -> "Warm Sepia"
        currentMode == AppearanceMode.KAWAII_POP -> "Kawaii Pop"
        else -> stringResource(id = R.string.mode_adaptive)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // ==========================================
        // 1. AUDIO & PEMUTARAN
        // ==========================================
        SettingsSectionHeader(
            text = stringResource(id = R.string.audio_playback),
            topPadding = 4.dp
        )
        SettingsGroup(isGlass = isGlassEnabled) {
            SettingsSwitchRow(
                title = stringResource(id = R.string.direct_output),
                subtitle = "Bypass Android audio flinger untuk latensi rendah & kemurnian audio",
                checked = directOutputEnabled,
                onCheckedChange = onToggleDirectOutput
            )

            SettingsDivider()

            SettingsSwitchRow(
                title = stringResource(id = R.string.bit_perfect_engine),
                subtitle = "Keluaran murni 1:1 tanpa resample",
                checked = bitPerfectToggle,
                onCheckedChange = { bitPerfectToggle = it }
            )

            SettingsDivider()

            SettingsRow(
                title = stringResource(id = R.string.output),
                value = outputDisplayString,
                showChevron = true,
                onClick = {
                    if (onOpenOutputSheet != null) {
                        onOpenOutputSheet()
                    } else {
                        showDeveloperSheet = true
                    }
                }
            )

            SettingsDivider()

            SettingsRow(
                title = "Transisi & Normalisasi Audio",
                subtitle = "Crossfade, gapless playback, dan ReplayGain",
                showChevron = true,
                onClick = onOpenAudioPlaybackMenu
            )

            SettingsDivider()

            SettingsRow(
                title = stringResource(id = R.string.eq_settings_title),
                subtitle = stringResource(id = R.string.eq_settings_subtitle),
                value = when (eqSettings.defaultMode) {
                    EqEngineMode.GRAPHIC_10 -> "10-Band"
                    EqEngineMode.PARAMETRIC_8 -> "${eqSettings.parametricBandsCount}B PEQ"
                },
                showChevron = true,
                onClick = onOpenEqualizerMenu
            )
        }

        // ==========================================
        // 2. TAMPILAN
        // ==========================================
        SettingsSectionHeader(text = stringResource(id = R.string.appearance))
        SettingsGroup(isGlass = isGlassEnabled) {
            SettingsRow(
                title = "Tampilan & Gaya",
                value = appearanceModeLabel,
                showChevron = true,
                onClick = onOpenAppearanceMenu
            )

            SettingsDivider()

            SettingsSwitchRow(
                title = "Visualisasi Audio",
                subtitle = "Tampilkan spektrum gelombang di Now Playing",
                checked = audioVisualizerEnabled,
                onCheckedChange = onToggleAudioVisualizer
            )
        }

        // ==========================================
        // 3. PUSTAKA
        // ==========================================
        SettingsSectionHeader(text = stringResource(id = R.string.library))
        SettingsGroup(isGlass = isGlassEnabled) {
            SettingsRow(
                title = "Filter Pustaka & Blacklist",
                subtitle = "Durasi minimum lagu dan folder yang disembunyikan",
                showChevron = true,
                onClick = onOpenFilterSheet
            )

            SettingsDivider()

            SettingsRow(
                title = "Editor Tag & Cover Art",
                subtitle = "Ubah metadata judul, artis, album, dan gambar sampul",
                showChevron = true,
                onClick = onOpenTagEditor
            )
        }

        // ==========================================
        // 4. NOTIFIKASI
        // ==========================================
        SettingsSectionHeader(text = "Notifikasi")
        SettingsGroup(isGlass = isGlassEnabled) {
            SettingsRow(
                title = "Notifikasi Pemutar",
                subtitle = "Kontrol pemutaran di panel notifikasi & layar kunci",
                value = if (hasNotificationPermission) "Aktif" else "Nonaktif",
                showChevron = true,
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
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }
            )
        }

        // ==========================================
        // 5. LAINNYA
        // ==========================================
        SettingsSectionHeader(text = stringResource(id = R.string.more))
        SettingsGroup(isGlass = isGlassEnabled) {
            SettingsRow(
                title = stringResource(id = R.string.language),
                value = when (currentLanguage) {
                    AppLanguage.INDONESIAN -> stringResource(id = R.string.language_indonesian)
                    AppLanguage.ENGLISH -> stringResource(id = R.string.language_english)
                },
                showChevron = true,
                onClick = { showLanguageSheet = true }
            )

            SettingsDivider()

            SettingsRow(
                title = "Bersihkan Cache",
                subtitle = "Hapus cache lirik, gambar sampul, dan file sementara",
                value = AppDiagnosticHelper.formatBytes(cacheSizeBytes),
                showChevron = true,
                onClick = { showClearCacheDialog = true }
            )

            SettingsDivider()

            SettingsRow(
                title = "Log & Laporan Bug",
                subtitle = "Salin log sistem dan informasi perangkat untuk pengembang",
                showChevron = true,
                onClick = { showBugLogSheet = true }
            )

            SettingsDivider()

            SettingsRow(
                title = stringResource(id = R.string.developer),
                subtitle = "Diagnostik audio engine dan status sistem",
                showChevron = true,
                onClick = { showDeveloperSheet = true }
            )

            SettingsDivider()

            SettingsRow(
                title = stringResource(id = R.string.about),
                value = "v1.0",
                showChevron = true,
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

    if (showClearCacheDialog) {
        val app = context.applicationContext as? KanaApp
        ClearCacheConfirmationDialog(
            cacheSizeBytes = cacheSizeBytes,
            onConfirm = {
                showClearCacheDialog = false
                val freed = AppDiagnosticHelper.clearAppCache(
                    context = context,
                    thumbnailLoader = app?.container?.thumbnailLoader,
                    lyricsRepo = app?.container?.lyricsRepository
                )
                cacheSizeBytes = 0L
                Toast.makeText(
                    context,
                    "Cache sebesar ${AppDiagnosticHelper.formatBytes(freed)} berhasil dibersihkan",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismissRequest = { showClearCacheDialog = false }
        )
    }

    if (showBugLogSheet) {
        BugLogModalSheet(onDismissRequest = { showBugLogSheet = false })
    }

    if (showDeveloperSheet) {
        DeveloperModalSheet(onDismissRequest = { showDeveloperSheet = false })
    }

    if (showAboutSheet) {
        AboutModalSheet(onDismissRequest = { showAboutSheet = false })
    }
}
