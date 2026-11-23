package com.kana.ui.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.settings.AppearanceMode
import com.kana.settings.AppLanguage
import com.kana.ui.theme.KanaTheme
import com.kana.util.AppDiagnosticHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Base template modal bottom sheet terpadu untuk semua sub-menu pengaturan.
 * Menghilangkan duplikasi kode sheetState, container, padding, dan header tombol close.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BaseSettingsModalSheet(
    title: String,
    iconRes: Int? = null,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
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
                    if (iconRes != null) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = iconRes),
                                contentDescription = null,
                                tint = KanaTheme.colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = title,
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

            Spacer(modifier = Modifier.height(18.dp))

            content()
        }
    }
}

/**
 * Modal Sheet Pemilihan Tema (Terang / Gelap), Gaya Tampilan (Biasa / Glass), dan Gaya Cover Art.
 */
@Composable
fun AppearanceModalSheet(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    isGlassEnabled: Boolean = false,
    onToggleGlass: (Boolean) -> Unit = {},
    fullCoverArtEnabled: Boolean = false,
    onToggleFullCoverArt: (Boolean) -> Unit = {},
    onDismissRequest: () -> Unit
) {
    BaseSettingsModalSheet(
        title = "Tampilan & Gaya",
        iconRes = R.drawable.ic_palette,
        onDismissRequest = onDismissRequest
    ) {
        Text(
            text = "TEMA UTAMA",
            style = KanaTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 11.sp
            ),
            color = KanaTheme.colors.accent,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        ThemeSelectionCard(
            title = stringResource(id = R.string.mode_dark),
            subtitle = stringResource(id = R.string.desc_dark),
            isSelected = currentMode == AppearanceMode.DARK,
            previewBgColor = Color(0xFF10121C),
            previewCardColor = Color(0xFF181B28),
            accentColor = Color(0xFFFF2D73),
            onClick = { onModeSelected(AppearanceMode.DARK) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        ThemeSelectionCard(
            title = "AMOLED Pure Black",
            subtitle = "Hitam murni pekat untuk menghemat daya baterai layar OLED",
            isSelected = currentMode == AppearanceMode.AMOLED,
            previewBgColor = Color(0xFF000000),
            previewCardColor = Color(0xFF0A0A0A),
            accentColor = Color(0xFFFF2D73),
            onClick = { onModeSelected(AppearanceMode.AMOLED) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        ThemeSelectionCard(
            title = stringResource(id = R.string.mode_light),
            subtitle = stringResource(id = R.string.desc_light),
            isSelected = currentMode == AppearanceMode.LIGHT,
            previewBgColor = Color(0xFFF7F8FC),
            previewCardColor = Color(0xFFFFFFFF),
            accentColor = Color(0xFFFF2D65),
            onClick = { onModeSelected(AppearanceMode.LIGHT) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "TEMA TAMBAHAN",
            style = KanaTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 11.sp
            ),
            color = KanaTheme.colors.accent,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        ThemeSelectionCard(
            title = "Midnight Navy (Deep Sapphire)",
            subtitle = "Biru safir malam pekat yang mewah dan tenang untuk mata",
            isSelected = currentMode == AppearanceMode.MIDNIGHT_NAVY,
            previewBgColor = Color(0xFF0B0E17),
            previewCardColor = Color(0xFF131826),
            accentColor = Color(0xFF38BDF8),
            onClick = { onModeSelected(AppearanceMode.MIDNIGHT_NAVY) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        ThemeSelectionCard(
            title = "Cyberpunk Synthwave",
            subtitle = "Palet neon gelap dengan aksen ungu royal & aksen mint cerah",
            isSelected = currentMode == AppearanceMode.CYBERPUNK,
            previewBgColor = Color(0xFF090514),
            previewCardColor = Color(0xFF140D28),
            accentColor = Color(0xFFA855F7),
            onClick = { onModeSelected(AppearanceMode.CYBERPUNK) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        ThemeSelectionCard(
            title = "Warm Sepia (Vintage Coffee)",
            subtitle = "Nuansa kertas vintage krem hangat yang menenangkan pandangan",
            isSelected = currentMode == AppearanceMode.WARM_SEPIA,
            previewBgColor = Color(0xFFFBF7F0),
            previewCardColor = Color(0xFFFFFFFF),
            accentColor = Color(0xFFD97706),
            onClick = { onModeSelected(AppearanceMode.WARM_SEPIA) }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "GAYA TAMPILAN ANTARMUKA",
            style = KanaTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 11.sp
            ),
            color = KanaTheme.colors.accent,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        UiStyleSelectionCard(
            title = "Tampilan Biasa (Standard)",
            subtitle = "Desain solid elegan klasik, kontras tinggi & jernih",
            isSelected = currentMode != AppearanceMode.KAWAII_POP && !isGlassEnabled,
            isGlass = false,
            onClick = {
                onToggleGlass(false)
                if (currentMode == AppearanceMode.KAWAII_POP) {
                    onModeSelected(AppearanceMode.DARK)
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        UiStyleSelectionCard(
            title = "Tampilan Glass (Frosted Glass)",
            subtitle = "Kaca transparan dengan pantulan gradien adaptif dari lagu yang diputar",
            isSelected = currentMode != AppearanceMode.KAWAII_POP && isGlassEnabled,
            isGlass = true,
            onClick = {
                onToggleGlass(true)
                if (currentMode == AppearanceMode.KAWAII_POP) {
                    onModeSelected(AppearanceMode.DARK)
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        UiStyleSelectionCard(
            title = "Kawaii Pop (Anime Cartoon)",
            subtitle = "Palet anime pop kartunis ceria, outline tebal, kartu equalizer, & stiker imut",
            isSelected = currentMode == AppearanceMode.KAWAII_POP,
            isGlass = false,
            isKawaii = true,
            onClick = {
                onModeSelected(AppearanceMode.KAWAII_POP)
                onToggleGlass(false)
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "GAYA COVER ART PEMUTAR",
            style = KanaTheme.typography.caption.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 11.sp
            ),
            color = KanaTheme.colors.accent,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        CoverStyleSelectionCard(
            title = "Cover Art Penuh (Fade)",
            subtitle = "Sampul membentang penuh ke atas dengan efek fade pudar halus",
            isSelected = fullCoverArtEnabled,
            isFullBleed = true,
            onClick = { onToggleFullCoverArt(true) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        CoverStyleSelectionCard(
            title = "Kartu Standar (Default)",
            subtitle = "Sampul kotak melayang dengan sudut membulat",
            isSelected = !fullCoverArtEnabled,
            isFullBleed = false,
            onClick = { onToggleFullCoverArt(false) }
        )
    }
}

@Composable
private fun UiStyleSelectionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isGlass: Boolean,
    isKawaii: Boolean = false,
    onClick: () -> Unit
) {
    val accentColor = if (isKawaii) Color(0xFFFF4F8B) else KanaTheme.colors.accent
    val borderColor = if (isSelected) accentColor else Color.Transparent
    val backgroundColor = if (isSelected) {
        accentColor.copy(alpha = 0.08f)
    } else {
        KanaTheme.colors.surfaceElevated
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        isKawaii -> Brush.verticalGradient(
                            listOf(Color(0xFF9AA0FF), Color(0xFFFF9DB5))
                        )
                        isGlass -> Brush.linearGradient(
                            listOf(
                                KanaTheme.colors.accent.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.15f),
                                KanaTheme.colors.accent.copy(alpha = 0.20f)
                            )
                        )
                        else -> Brush.linearGradient(
                            listOf(
                                Color(0xFF2A2D3A),
                                Color(0xFF1E2028)
                            )
                        )
                    }
                )
                .border(
                    width = if (isKawaii) 2.dp else 1.dp,
                    color = if (isKawaii) Color(0xFF1B1B3A) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp)
                )
                .then(
                    if (isGlass) {
                        Modifier.border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.6f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.2f)
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    id = when {
                        isKawaii -> R.drawable.ic_favorite
                        isGlass -> R.drawable.ic_equalizer
                        else -> R.drawable.ic_home
                    }
                ),
                contentDescription = null,
                tint = when {
                    isKawaii -> Color(0xFF1B1B3A)
                    isGlass -> Color.White
                    else -> KanaTheme.colors.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KanaTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                color = KanaTheme.colors.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        RadioButton(
            selected = isSelected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = accentColor,
                unselectedColor = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun CoverStyleSelectionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isFullBleed: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) KanaTheme.colors.accent else Color.Transparent
    val backgroundColor = if (isSelected) {
        KanaTheme.colors.accent.copy(alpha = 0.08f)
    } else {
        KanaTheme.colors.surfaceElevated
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            if (isFullBleed) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        KanaTheme.colors.accent.copy(alpha = 0.85f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(KanaTheme.colors.accent.copy(alpha = 0.85f))
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = KanaTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                color = KanaTheme.colors.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        RadioButton(
            selected = isSelected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = KanaTheme.colors.accent,
                unselectedColor = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun ThemeSelectionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    previewBgColor: Color,
    previewCardColor: Color,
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
                if (isSelected) Modifier.border(2.dp, KanaTheme.colors.accent, cardShape)
                else Modifier.border(1.dp, KanaTheme.colors.outline, cardShape)
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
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

/**
 * Modal Sheet Pemilihan Bahasa Aplikasi.
 */
@Composable
fun LanguageModalSheet(
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    onDismissRequest: () -> Unit
) {
    BaseSettingsModalSheet(
        title = stringResource(id = R.string.language),
        iconRes = R.drawable.ic_sync,
        onDismissRequest = onDismissRequest
    ) {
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

/**
 * Modal Sheet Editor Pengaturan (Settings Editor).
 */
@Composable
fun SettingsEditorModalSheet(onDismissRequest: () -> Unit) {
    BaseSettingsModalSheet(
        title = stringResource(id = R.string.settings_editor),
        iconRes = R.drawable.ic_edit,
        onDismissRequest = onDismissRequest
    ) {
        Text(
            text = stringResource(id = R.string.settings_customization_title),
            style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
            color = KanaTheme.colors.onBackground
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(id = R.string.settings_customization_desc),
            style = KanaTheme.typography.body,
            color = KanaTheme.colors.onSurfaceVariant
        )
    }
}

/**
 * Modal Sheet Diagnostik Audio & Developer.
 */
@Composable
fun DeveloperModalSheet(onDismissRequest: () -> Unit) {
    BaseSettingsModalSheet(
        title = stringResource(id = R.string.developer),
        iconRes = R.drawable.ic_bug,
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(KanaTheme.colors.surfaceElevated)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DevDiagRow(stringResource(id = R.string.audio_pipeline), stringResource(id = R.string.direct_pcm))
            DevDiagRow(stringResource(id = R.string.resampling_mixer), stringResource(id = R.string.bypassed))
            DevDiagRow(stringResource(id = R.string.hardware_output), stringResource(id = R.string.usb_dac_route))
            DevDiagRow(stringResource(id = R.string.theme_tokens), stringResource(id = R.string.rose_accent))
        }
    }
}

@Composable
private fun DevDiagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = KanaTheme.typography.caption,
            color = KanaTheme.colors.onSurfaceVariant
        )
        Text(
            text = value,
            style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
            color = KanaTheme.colors.accent
        )
    }
}

/**
 * Modal Sheet Informasi Aplikasi (Tentang / About) dengan icon GitHub minimalis.
 */
@Composable
fun AboutModalSheet(onDismissRequest: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    BaseSettingsModalSheet(
        title = stringResource(id = R.string.about),
        iconRes = R.drawable.ic_info,
        onDismissRequest = onDismissRequest
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(KanaTheme.colors.surfaceElevated)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = KanaTheme.typography.titleScreen.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Kana Music v1.0 · Music Player",
                    style = KanaTheme.typography.body,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Minimalist GitHub logo button
            IconButton(
                onClick = { uriHandler.openUri("https://github.com/Kiyaa0") },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(KanaTheme.colors.surface)
                    .border(1.dp, KanaTheme.colors.outline, CircleShape)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_github),
                    contentDescription = "GitHub",
                    tint = KanaTheme.colors.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Modal Sheet Pengatur Waktu Tidur (Sleep Timer).
 */
@Composable
fun SleepTimerModalSheet(
    remainingSeconds: Long?,
    totalMinutes: Int?,
    onSetTimer: (Int) -> Unit,
    onAddMinutes: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onDismissRequest: () -> Unit
) {
    BaseSettingsModalSheet(
        title = "Pengatur Waktu Tidur",
        iconRes = R.drawable.ic_timer,
        onDismissRequest = onDismissRequest
    ) {
        if (remainingSeconds != null && remainingSeconds > 0) {
            val minutes = remainingSeconds / 60
            val seconds = remainingSeconds % 60
            val formattedTime = String.format("%02d:%02d", minutes, seconds)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Musik akan otomatis berhenti dalam",
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = formattedTime,
                    style = KanaTheme.typography.titleScreen.copy(
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.accent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Akan memudar halus (fade-out) sebelum berhenti",
                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                    color = KanaTheme.colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OptionPill(
                        label = "+5 Menit",
                        isSelected = false,
                        onClick = { onAddMinutes(5) },
                        modifier = Modifier.weight(1f)
                    )
                    OptionPill(
                        label = "Batalkan",
                        isSelected = true,
                        onClick = {
                            onCancelTimer()
                            onDismissRequest()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else if (remainingSeconds == -1L) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Timer Berhenti Aktif",
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Berhenti di Akhir Lagu Ini",
                    style = KanaTheme.typography.titleItem.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.accent
                )
                Spacer(modifier = Modifier.height(16.dp))
                OptionPill(
                    label = "Batalkan Timer",
                    isSelected = true,
                    onClick = {
                        onCancelTimer()
                        onDismissRequest()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(15, 30, 45, 60).forEach { mins ->
                    OptionPill(
                        label = "$mins Menit",
                        isSelected = totalMinutes == mins,
                        onClick = {
                            onSetTimer(mins)
                            onDismissRequest()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OptionPill(
                    label = "Berhenti di Akhir Lagu Ini",
                    isSelected = totalMinutes == -1,
                    onClick = {
                        onSetTimer(-1)
                        onDismissRequest()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Dialog konfirmasi pembersihan cache aplikasi.
 */
@Composable
fun ClearCacheConfirmationDialog(
    cacheSizeBytes: Long,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val sizeText = AppDiagnosticHelper.formatBytes(cacheSizeBytes)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(24.dp),
        containerColor = KanaTheme.colors.surfaceElevated,
        icon = {
            Icon(
                painter = painterResource(id = R.drawable.ic_delete),
                contentDescription = null,
                tint = KanaTheme.colors.accent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Bersihkan Cache",
                style = KanaTheme.typography.titleScreen.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = KanaTheme.colors.onBackground
            )
        },
        text = {
            Text(
                text = "Hapus data cache aplikasi sebesar $sizeText? Berkas lirik dan gambar sampul sementara akan dibersihkan. Lagu dan playlist Anda tetap aman.",
                style = KanaTheme.typography.body,
                color = KanaTheme.colors.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
            ) {
                Text("Hapus Cache", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Batal", color = KanaTheme.colors.onSurfaceVariant)
            }
        }
    )
}

/**
 * Modal Sheet Log Sistem & Laporan Bug.
 * Memungkinkan pengguna melihat ringkasan log dan menyalinnya ke clipboard atau membagikannya ke pengembang.
 */
@Composable
fun BugLogModalSheet(onDismissRequest: () -> Unit) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var logText by remember { mutableStateOf("Memuat log sistem...") }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val report = AppDiagnosticHelper.collectLogReport(context)
            withContext(Dispatchers.Main) {
                logText = report
            }
        }
    }

    BaseSettingsModalSheet(
        title = "Log & Laporan Bug",
        iconRes = R.drawable.ic_bug,
        onDismissRequest = onDismissRequest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Log sistem berisi informasi perangkat dan riwayat aktivitas terkini untuk membantu mendiagnosis masalah atau bug.",
                style = KanaTheme.typography.caption,
                color = KanaTheme.colors.onSurfaceVariant
            )

            // Preview box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(KanaTheme.colors.surfaceElevated)
                    .border(1.dp, KanaTheme.colors.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                val scrollState = rememberScrollState()
                Text(
                    text = logText,
                    style = KanaTheme.typography.caption.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    ),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.verticalScroll(scrollState)
                )
            }

            // Action Buttons (Salin & Bagikan)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(logText))
                        Toast.makeText(context, "Log berhasil disalin ke clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Salin Log", color = Color.White)
                }

                OutlinedButton(
                    onClick = {
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Laporan Bug Kana Music")
                                putExtra(Intent.EXTRA_TEXT, logText)
                            }
                            val chooser = Intent.createChooser(shareIntent, "Kirim Log ke Pengembang").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(chooser)
                        } catch (e: Exception) {
                            Toast.makeText(context, "Gagal membagikan: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, KanaTheme.colors.outline)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share),
                        contentDescription = null,
                        tint = KanaTheme.colors.onBackground,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Bagikan", color = KanaTheme.colors.onBackground)
                }
            }
        }
    }
}

