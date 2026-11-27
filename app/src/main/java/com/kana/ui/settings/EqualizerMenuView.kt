package com.kana.ui.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.audio.dsp.EqController
import com.kana.settings.EqDspSettings
import com.kana.settings.EqEngineMode
import com.kana.settings.EqProcessingPrecision
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline

@Composable
fun EqualizerMenuView(
    eqSettings: EqDspSettings,
    onUpdateEqSettings: ((EqDspSettings) -> EqDspSettings) -> Unit,
    onResetEqSettings: () -> Unit,
    onBackClick: () -> Unit,
    eqController: EqController? = null,
    isGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showImportAutoEqDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val autoEqPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val fileName = resolveMenuDisplayName(context, uri) ?: "Imported AutoEq.txt"
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (content.isNullOrBlank()) {
                Toast.makeText(context, "Berkas AutoEq kosong", Toast.LENGTH_SHORT).show()
            } else {
                val res = eqController?.importAutoEqText(fileName, content)
                res?.onSuccess { imported ->
                    Toast.makeText(context, "Berhasil impor AutoEq: ${imported.name}", Toast.LENGTH_SHORT).show()
                }?.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Format AutoEq tidak dikenali", Toast.LENGTH_LONG).show()
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal membaca berkas: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val json = eqController?.exportBackupJson()
            if (json.isNullOrBlank()) {
                Toast.makeText(context, "Engine DSP belum siap", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
            Toast.makeText(context, "Cadangan EQ berhasil disimpan", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal mengekspor JSON: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (json.isNullOrBlank()) {
                Toast.makeText(context, "Berkas cadangan kosong", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            val res = eqController?.importBackupJson(json)
            res?.onSuccess {
                Toast.makeText(context, "Preset & profil EQ berhasil dipulihkan", Toast.LENGTH_SHORT).show()
            }?.onFailure { err ->
                Toast.makeText(context, "JSON tidak valid: ${err.message}", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal memulihkan JSON: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    CompositionLocalProvider(LocalIsGlassSettings provides isGlassEnabled) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = KanaTheme.spacing.bottomListScrollPadding,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header
            item {
                val isLight = KanaTheme.colors.isLight
                val isKawaii = KanaTheme.isKawaiiPop
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .then(if (isKawaii) Modifier.padding(end = 2.dp, bottom = 2.dp) else Modifier)
                            .size(40.dp)
                            .then(
                                when {
                                    isKawaii -> Modifier.stickerOutline(
                                        shape = CircleShape,
                                        fill = BerryPopTokens.Paper,
                                        strokeWidth = 2.dp,
                                        shadowOffset = 2.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                                    isGlassEnabled -> Modifier
                                        .border(
                                            Glassmorphism.specularBorder(isLight = isLight),
                                            CircleShape
                                        )
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = if (isLight) 0.65f else 0.15f))
                                    else -> Modifier
                                        .clip(CircleShape)
                                        .background(KanaTheme.colors.surfaceElevated)
                                }
                            )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back),
                            contentDescription = "Back",
                            tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = stringResource(id = R.string.eq_settings_title),
                        style = KanaTheme.typography.titleScreen.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = KanaTheme.colors.onBackground
                    )
                }
            }

            // ==========================================
            // 1. MESIN DSP & MODE
            // ==========================================
            item {
                SettingsSectionHeader(
                    text = stringResource(id = R.string.eq_section_engine),
                    topPadding = 16.dp
                )
                SettingsGroup(isGlass = isGlassEnabled) {
                    // Default Mode
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.eq_default_mode),
                            style = KanaTheme.typography.body.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = KanaTheme.colors.onBackground
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OptionPill(
                                label = stringResource(id = R.string.eq_mode_graphic),
                                isSelected = eqSettings.defaultMode == EqEngineMode.GRAPHIC_10,
                                onClick = {
                                    onUpdateEqSettings { it.copy(defaultMode = EqEngineMode.GRAPHIC_10) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OptionPill(
                                label = stringResource(id = R.string.eq_mode_parametric),
                                isSelected = eqSettings.defaultMode == EqEngineMode.PARAMETRIC_8,
                                onClick = {
                                    onUpdateEqSettings { it.copy(defaultMode = EqEngineMode.PARAMETRIC_8) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsDivider()

                    // Parametric Band Count
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.eq_parametric_bands),
                            style = KanaTheme.typography.body.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = KanaTheme.colors.onBackground
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 8, 10).forEach { count ->
                                OptionPill(
                                    label = "$count Band",
                                    isSelected = eqSettings.parametricBandsCount == count,
                                    onClick = {
                                        onUpdateEqSettings { it.copy(parametricBandsCount = count) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    SettingsDivider()

                    // Processing Precision
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.eq_precision),
                            style = KanaTheme.typography.body.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = KanaTheme.colors.onBackground
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OptionPill(
                                label = "32-bit Float",
                                isSelected = eqSettings.precision == EqProcessingPrecision.FLOAT_32,
                                onClick = {
                                    onUpdateEqSettings { it.copy(precision = EqProcessingPrecision.FLOAT_32) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            OptionPill(
                                label = "64-bit Double",
                                isSelected = eqSettings.precision == EqProcessingPrecision.FLOAT_64,
                                onClick = {
                                    onUpdateEqSettings { it.copy(precision = EqProcessingPrecision.FLOAT_64) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = stringResource(id = R.string.eq_target_overlay),
                        subtitle = stringResource(id = R.string.eq_target_overlay_desc),
                        checked = eqSettings.showTargetOverlay,
                        onCheckedChange = { checked ->
                            onUpdateEqSettings { it.copy(showTargetOverlay = checked) }
                        }
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = stringResource(id = R.string.eq_smooth_transition),
                        subtitle = stringResource(id = R.string.eq_smooth_transition_desc),
                        checked = eqSettings.smoothPresetTransition,
                        onCheckedChange = { checked ->
                            onUpdateEqSettings { it.copy(smoothPresetTransition = checked) }
                        }
                    )
                }
            }

            // ==========================================
            // 2. BIT-PERFECT & HEADROOM
            // ==========================================
            item {
                SettingsSectionHeader(text = stringResource(id = R.string.eq_section_headroom))
                SettingsGroup(isGlass = isGlassEnabled) {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.eq_auto_bypass_bp),
                        subtitle = stringResource(id = R.string.eq_auto_bypass_bp_desc),
                        checked = eqSettings.autoBypassBitPerfect,
                        onCheckedChange = { checked ->
                            onUpdateEqSettings { it.copy(autoBypassBitPerfect = checked) }
                        }
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = stringResource(id = R.string.eq_auto_headroom),
                        subtitle = stringResource(id = R.string.eq_auto_headroom_desc),
                        checked = eqSettings.autoHeadroomLimiter,
                        onCheckedChange = { checked ->
                            onUpdateEqSettings { it.copy(autoHeadroomLimiter = checked) }
                        }
                    )

                    SettingsDivider()

                    SettingsSwitchRow(
                        title = stringResource(id = R.string.eq_dvc),
                        subtitle = stringResource(id = R.string.eq_dvc_desc),
                        checked = eqSettings.dvcEnabled,
                        onCheckedChange = { checked ->
                            onUpdateEqSettings { it.copy(dvcEnabled = checked) }
                        }
                    )
                }
            }

            // ==========================================
            // 3. PROFIL PERANGKAT & LANJUTAN
            // ==========================================
            item {
                SettingsSectionHeader(text = stringResource(id = R.string.eq_section_profiles))
                SettingsGroup(isGlass = isGlassEnabled) {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.eq_per_device),
                        subtitle = stringResource(id = R.string.eq_per_device_desc),
                        checked = eqSettings.perDeviceProfile,
                        onCheckedChange = { checked ->
                            onUpdateEqSettings { it.copy(perDeviceProfile = checked) }
                        }
                    )

                    SettingsDivider()

                    SettingsRow(
                        title = stringResource(id = R.string.eq_import_autoeq),
                        subtitle = stringResource(id = R.string.eq_import_autoeq_desc),
                        showChevron = true,
                        onClick = { showImportAutoEqDialog = true }
                    )

                    SettingsDivider()

                    SettingsRow(
                        title = stringResource(id = R.string.eq_backup_presets),
                        subtitle = stringResource(id = R.string.eq_backup_presets_desc),
                        showChevron = true,
                        onClick = { showBackupDialog = true }
                    )

                    SettingsDivider()

                    SettingsRow(
                        title = stringResource(id = R.string.eq_reset_all),
                        subtitle = stringResource(id = R.string.eq_reset_all_desc),
                        showChevron = false,
                        onClick = { showResetConfirmDialog = true }
                    )
                }
            }
        }
    }

    if (showImportAutoEqDialog) {
        AlertDialog(
            onDismissRequest = { showImportAutoEqDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KanaTheme.colors.surfaceElevated,
            title = {
                Text(
                    text = "Impor Profil AutoEq (.txt)",
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Format yang didukung untuk integrasi DSP final (ala Wavelet & Poweramp):",
                        style = KanaTheme.typography.body,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                    Text(
                        text = "GraphicEQ: 25 -1.2; 40 -0.8; ...\nFilter 1: ON PK Fc 105 Hz Gain 2.4 dB Q 0.70",
                        style = KanaTheme.typography.caption.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        color = KanaTheme.colors.onBackground
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showImportAutoEqDialog = false
                        autoEqPickerLauncher.launch(arrayOf("text/plain", "text/*", "*/*"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                ) {
                    Text("Pilih Berkas .txt", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportAutoEqDialog = false }) {
                    Text("Tutup", color = KanaTheme.colors.onSurfaceVariant)
                }
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KanaTheme.colors.surfaceElevated,
            title = {
                Text(
                    text = "Cadangkan / Pulihkan Preset",
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Simpan seluruh preset 10-band, parametrik, AutoEq impor, dan profil per-perangkat ke berkas .json agar mudah dipindahkan.",
                        style = KanaTheme.typography.body,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            showBackupDialog = false
                            restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pulihkan dari Berkas JSON", color = KanaTheme.colors.accent)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackupDialog = false
                        exportBackupLauncher.launch("kana_eq_backup.json")
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                ) {
                    Text("Ekspor JSON", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("Batal", color = KanaTheme.colors.onSurfaceVariant)
                }
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = KanaTheme.colors.surfaceElevated,
            title = {
                Text(
                    text = "Reset Pengaturan Equalizer?",
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground
                )
            },
            text = {
                Text(
                    text = "Seluruh preset kustom, profil perangkat, dan opsi lanjutan DSP akan dikembalikan ke pengaturan awal.",
                    style = KanaTheme.typography.body,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetEqSettings()
                        eqController?.resetAllProfiles()
                        showResetConfirmDialog = false
                        Toast.makeText(context, "Pengaturan & profil Equalizer direset", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                ) {
                    Text("Reset", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Batal", color = KanaTheme.colors.onSurfaceVariant)
                }
            }
        )
    }
}

private fun resolveMenuDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment
    } catch (_: Exception) {
        uri.lastPathSegment
    }
}
