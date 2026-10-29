package com.kana.ui.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.settings.AppearanceMode
import com.kana.ui.theme.KanaTheme

/**
 * Menu Tampilan & Gaya sebagai halaman menu dedicated (bukan modal bottom sheet).
 */
@Composable
fun AppearanceMenuView(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    isGlassEnabled: Boolean,
    onToggleGlass: (Boolean) -> Unit,
    fullCoverArtEnabled: Boolean,
    onToggleFullCoverArt: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = 16.dp,
            bottom = KanaTheme.spacing.bottomListScrollPadding,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header dengan Tombol Back
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.surfaceElevated)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = "Kembali ke Pengaturan",
                        tint = KanaTheme.colors.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = "Tampilan & Gaya",
                        style = KanaTheme.typography.titleScreen.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = "Tema warna, efek antarmuka, dan gaya cover art",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
            }
        }

        val isLight = KanaTheme.colors.isLight
        val sectionBg = if (isGlassEnabled) {
            if (isLight) Color.White.copy(alpha = 0.42f) else Color(0xFF121420).copy(alpha = 0.30f)
        } else {
            KanaTheme.colors.surface
        }
        val sectionBorder = if (isGlassEnabled) {
            BorderStroke(
                1.dp,
                if (isLight) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.12f)
            )
        } else null
        val sectionShape = RoundedCornerShape(20.dp)

        // Section 1: TEMA WARNA DASAR
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "TEMA WARNA DASAR",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = KanaTheme.colors.accent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                ThemeCard(
                    title = stringResource(id = R.string.mode_light),
                    subtitle = stringResource(id = R.string.desc_light),
                    isSelected = currentMode == AppearanceMode.LIGHT,
                    previewBgColor = Color(0xFFF7F8FC),
                    previewCardColor = Color(0xFFFFFFFF),
                    accentColor = Color(0xFFFF2D65),
                    onClick = { onModeSelected(AppearanceMode.LIGHT) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeCard(
                    title = stringResource(id = R.string.mode_dark),
                    subtitle = stringResource(id = R.string.desc_dark),
                    isSelected = currentMode == AppearanceMode.DARK,
                    previewBgColor = Color(0xFF000000),
                    previewCardColor = Color(0xFF121212),
                    accentColor = Color(0xFFFF2D73),
                    onClick = { onModeSelected(AppearanceMode.DARK) }
                )
            }
        }

        // Section 2: GAYA TAMPILAN ANTARMUKA
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "GAYA TAMPILAN ANTARMUKA",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = KanaTheme.colors.accent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                UiStyleCard(
                    title = "Tampilan Glass (Frosted Glass)",
                    subtitle = "Kaca transparan dengan pantulan gradien adaptif dari lagu yang diputar",
                    isSelected = isGlassEnabled,
                    isGlass = true,
                    onClick = { onToggleGlass(true) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UiStyleCard(
                    title = "Tampilan Biasa (Standard)",
                    subtitle = "Desain solid elegan klasik, kontras tinggi & jernih",
                    isSelected = !isGlassEnabled,
                    isGlass = false,
                    onClick = { onToggleGlass(false) }
                )
            }
        }

        // Section 3: GAYA COVER ART PEMUTAR
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "GAYA COVER ART PEMUTAR",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = KanaTheme.colors.accent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                CoverStyleCard(
                    title = "Cover Art Penuh",
                    subtitle = "Sampul membentang penuh ke atas tanpa celah dengan background lagu blur",
                    isSelected = fullCoverArtEnabled,
                    isFullBleed = true,
                    onClick = { onToggleFullCoverArt(true) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                CoverStyleCard(
                    title = "Kartu Standar (Default)",
                    subtitle = "Sampul kotak melayang dengan sudut membulat proporsional",
                    isSelected = !fullCoverArtEnabled,
                    isFullBleed = false,
                    onClick = { onToggleFullCoverArt(false) }
                )
            }
        }
    }
}

@Composable
private fun ThemeCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    previewBgColor: Color,
    previewCardColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val borderColor = if (isSelected) KanaTheme.colors.accent else Color.Transparent
    val backgroundColor = if (isSelected) {
        KanaTheme.colors.accent.copy(alpha = 0.08f)
    } else {
        KanaTheme.colors.surfaceElevated
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(backgroundColor)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = borderColor,
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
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
private fun UiStyleCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isGlass: Boolean,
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
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isGlass) {
                        Brush.linearGradient(
                            listOf(
                                KanaTheme.colors.accent.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.15f),
                                KanaTheme.colors.accent.copy(alpha = 0.20f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF2A2D3A),
                                Color(0xFF1E2028)
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    brush = if (isGlass) {
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.6f),
                                Color.Transparent,
                                Color.White.copy(alpha = 0.2f)
                            )
                        )
                    } else {
                        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    },
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = if (isGlass) R.drawable.ic_equalizer else R.drawable.ic_home),
                contentDescription = null,
                tint = if (isGlass) Color.White else KanaTheme.colors.onSurfaceVariant,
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
                selectedColor = KanaTheme.colors.accent,
                unselectedColor = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun CoverStyleCard(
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
                .size(44.dp)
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
