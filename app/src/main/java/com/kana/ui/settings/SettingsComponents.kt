package com.kana.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme

val LocalIsGlassSettings = compositionLocalOf { false }

/**
 * Header judul kategori pengaturan bergaya iOS / Spotify yang tenang dan minimalis.
 * Teks 13sp medium dengan warna abu onSurfaceVariant (bukan aksen).
 */
@Composable
fun SettingsSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 24.dp
) {
    Text(
        text = text,
        style = KanaTheme.typography.caption.copy(
            fontFamily = KanaTheme.typography.body.fontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        ),
        color = KanaTheme.colors.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = topPadding, bottom = 8.dp)
    )
}

/**
 * Satu container per kelompok pengaturan dengan radius 16dp.
 * Di tema adaptif menggunakan surface semi-transparan ber-alpha tinggi agar teks
 * selalu kontras dan mudah dibaca pada wallpaper cover terang maupun gelap.
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    isGlass: Boolean = LocalIsGlassSettings.current,
    content: @Composable ColumnScope.() -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val groupShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isGlass) {
                    Modifier.border(
                        Glassmorphism.specularBorder(isLight = isLight),
                        groupShape
                    )
                } else Modifier
            )
            .clip(groupShape)
            .then(
                if (isGlass) {
                    Modifier.background(Glassmorphism.cardFillBrush(isLight = isLight))
                } else {
                    Modifier.background(KanaTheme.colors.surfaceElevated)
                }
            )
    ) {
        content()
    }
}

/**
 * Baris pengaturan utama (varian navigasi, nilai, dan switch).
 * - Tinggi minimal 52dp, padding horizontal 16dp
 * - Judul 16sp
 * - Keterangan 13sp onSurfaceVariant alpha 0.7
 * - Nilai kanan 15sp onSurfaceVariant
 * - Chevron 18dp abu alpha 0.4
 * - Tanpa ubin ikon squircle berwarna
 */
@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = if (value != null || trailingContent != null || showChevron) 12.dp else 0.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = KanaTheme.typography.body.copy(
                    fontFamily = KanaTheme.typography.body.fontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = KanaTheme.colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = KanaTheme.typography.caption.copy(
                        fontFamily = KanaTheme.typography.body.fontFamily,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (value != null) {
            Text(
                text = value,
                style = KanaTheme.typography.body.copy(
                    fontFamily = KanaTheme.typography.body.fontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = KanaTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = if (showChevron) 8.dp else 0.dp)
            )
        }

        if (trailingContent != null) {
            trailingContent()
        } else if (showChevron) {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Baris pengaturan khusus toggle switch.
 */
@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val isGlass = LocalIsGlassSettings.current
    val isLight = KanaTheme.colors.isLight
    SettingsRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        onClick = { onCheckedChange(!checked) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = KanaTheme.colors.accent,
                    uncheckedThumbColor = if (isGlass && !isLight) Color.White.copy(alpha = 0.78f) else KanaTheme.colors.onSurfaceVariant,
                    uncheckedTrackColor = if (isGlass) {
                        if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.16f)
                    } else KanaTheme.colors.surface
                )
            )
        }
    )
}

/**
 * Pemisah tipis 0.5dp ber-alpha 0.12 dengan indent sejajar teks (16dp).
 */
@Composable
fun SettingsDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 16.dp
) {
    val isLight = KanaTheme.colors.isLight
    val dividerColor = if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.12f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .height(0.5.dp)
            .background(dividerColor)
    )
}

// =========================================================================
// KOMPATIBILITAS (Mendukung pemanggil sebelumnya seperti AudioPlaybackMenuView)
// =========================================================================

@Composable
fun SettingsCategoryGroup(
    title: String,
    modifier: Modifier = Modifier,
    isGlass: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionHeader(text = title)
        SettingsGroup(isGlass = isGlass, content = content)
    }
}

@Composable
fun SettingMenuItem(
    title: String,
    subtitle: String? = null,
    iconRes: Int? = null,
    badgeText: String? = null,
    showChevron: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    SettingsRow(
        title = title,
        subtitle = subtitle ?: badgeText,
        value = if (trailingContent == null && !showChevron) badgeText else null,
        showChevron = showChevron,
        trailingContent = trailingContent,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun SettingDivider(
    modifier: Modifier = Modifier,
    isGlass: Boolean = LocalIsGlassSettings.current
) {
    SettingsDivider(modifier = modifier, startIndent = 16.dp)
}

/**
 * Komponen kapsul (pill) pilihan untuk modal dialog.
 */
@Composable
fun OptionPill(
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
                if (!isSelected) Modifier.border(1.dp, KanaTheme.colors.outline, pillShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = KanaTheme.typography.body.copy(
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = textColor
        )
    }
}
