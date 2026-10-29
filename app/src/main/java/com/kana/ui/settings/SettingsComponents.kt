package com.kana.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.ui.theme.KanaTheme

val LocalIsGlassSettings = compositionLocalOf { false }

/**
 * Container grup kategori dengan judul sub-header di atas kartu bersudut membulat.
 * Di tema glass, latar belakang menyatu halus (translucent frosted glass) dengan wallpaper lagu.
 */
@Composable
fun SettingsCategoryGroup(
    title: String,
    modifier: Modifier = Modifier,
    isGlass: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val containerBg = if (isGlass) {
        if (isLight) Color.White.copy(alpha = 0.42f) else Color(0xFF121420).copy(alpha = 0.30f)
    } else {
        KanaTheme.colors.surfaceElevated
    }
    val containerBorder = if (isGlass) {
        BorderStroke(
            1.dp,
            if (isLight) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.12f)
        )
    } else null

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

        CompositionLocalProvider(LocalIsGlassSettings provides isGlass) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (containerBorder != null) {
                            Modifier.border(containerBorder, RoundedCornerShape(22.dp))
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(containerBg)
            ) {
                content()
            }
        }
    }
}

/**
 * Baris item tunggal di dalam kartu pengaturan dengan ikon squircle, teks judul,
 * deskripsi opsional, badge status opsional, dan aksi/chevron di sebelah kanan.
 */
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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

        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(KanaTheme.colors.accent.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = KanaTheme.colors.accent
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        if (trailingContent != null) {
            trailingContent()
        } else if (showChevron) {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Garis pemisah tipis sekitar 2px yang memisahkan antar menu dan menyatu halus di semua tema.
 */
@Composable
fun SettingDivider(
    modifier: Modifier = Modifier,
    isGlass: Boolean = LocalIsGlassSettings.current
) {
    val isLight = KanaTheme.colors.isLight
    val dividerColor = if (isGlass) {
        if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
    } else {
        if (isLight) Color.Black.copy(alpha = 0.07f) else KanaTheme.colors.outline.copy(alpha = 0.35f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(2.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(dividerColor)
    )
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
