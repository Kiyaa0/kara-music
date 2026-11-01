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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.settings.AccentPreset
import com.kana.settings.AppearanceMode
import com.kana.settings.CornerStyle
import com.kana.settings.MiniPlayerStyle
import com.kana.settings.NowPlayingCoverStyle
import com.kana.ui.theme.KanaTheme

/**
 * Menu Personalisasi & Tampilan Lengkap:
 * - Menyesuaikan tema antarmuka secara adaptif (Light, Dark, AMOLED, Frosted Glass)
 * - Pratinjau Langsung (Live Preview) dock player di bagian atas
 * - Pemilih tema, warna aksen, gaya mini player, gaya now playing, dan radius sudut
 */
@Composable
fun AppearanceMenuView(
    currentMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit,
    isGlassEnabled: Boolean,
    onToggleGlass: (Boolean) -> Unit,
    accentPreset: AccentPreset = AccentPreset.DYNAMIC,
    onAccentPresetSelected: (AccentPreset) -> Unit = {},
    miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.BANNER,
    onMiniPlayerStyleSelected: (MiniPlayerStyle) -> Unit = {},
    nowPlayingCoverStyle: NowPlayingCoverStyle = NowPlayingCoverStyle.CARD,
    onNowPlayingCoverStyleSelected: (NowPlayingCoverStyle) -> Unit = {},
    cornerStyle: CornerStyle = CornerStyle.ROUNDED_PILL,
    onCornerStyleSelected: (CornerStyle) -> Unit = {},
    fullCoverArtEnabled: Boolean = nowPlayingCoverStyle == NowPlayingCoverStyle.FULL_BLEED,
    onToggleFullCoverArt: (Boolean) -> Unit = {},
    currentSongAccent: Color = KanaTheme.colors.accent,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLight = currentMode == AppearanceMode.LIGHT
    val isAmoled = currentMode == AppearanceMode.AMOLED

    // Warna aksen aktif yang sedang dipilih atau adaptif
    val effectiveAccent = accentPreset.color ?: currentSongAccent

    // Adaptasi visual section terhadap tema aktif
    val sectionBg = remember(isGlassEnabled, isLight, currentMode) {
        if (isGlassEnabled) {
            if (isLight) Color.White.copy(alpha = 0.52f) else Color(0xFF141726).copy(alpha = 0.42f)
        } else {
            when (currentMode) {
                AppearanceMode.LIGHT -> Color.White
                AppearanceMode.DARK -> Color(0xFF181B28)
                AppearanceMode.AMOLED -> Color(0xFF0A0A0A)
            }
        }
    }

    val sectionBorder = remember(isGlassEnabled, isLight, isAmoled) {
        if (isGlassEnabled) {
            BorderStroke(
                1.dp,
                if (isLight) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.14f)
            )
        } else if (isAmoled) {
            BorderStroke(1.dp, Color(0xFF1F1F1F))
        } else if (isLight) {
            BorderStroke(1.dp, Color(0x12000000))
        } else {
            BorderStroke(1.dp, Color(0x1AFFFFFF))
        }
    }

    val sectionShape = RoundedCornerShape(20.dp)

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
        // Header dengan Tombol Back & Subtitle
        item(key = "header", contentType = "header") {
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
                        .background(
                            if (isGlassEnabled) Color.White.copy(alpha = if (isLight) 0.65f else 0.15f)
                            else KanaTheme.colors.surfaceElevated
                        )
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
                        text = "Personalisasi tema, aksen, tata letak, & efek kaca",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
            }
        }

        // Section 0: PRATINJAU LANGSUNG (LIVE INTERACTIVE PREVIEW)
        item(key = "live_preview", contentType = "preview") {
            LiveAppearancePreview(
                mode = currentMode,
                isGlass = isGlassEnabled,
                accent = effectiveAccent,
                miniPlayerStyle = miniPlayerStyle,
                cornerStyle = cornerStyle
            )
        }

        // Section 1: TEMA WARNA DASAR (LIGHT, DARK, AMOLED)
        item(key = "theme_mode", contentType = "section") {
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
                    color = effectiveAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                ThemeCard(
                    title = stringResource(id = R.string.mode_dark),
                    subtitle = "Abu-abu gelap modern yang nyaman di mata",
                    isSelected = currentMode == AppearanceMode.DARK,
                    previewBgColor = Color(0xFF10121C),
                    previewCardColor = Color(0xFF181B28),
                    accentColor = effectiveAccent,
                    onClick = { onModeSelected(AppearanceMode.DARK) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeCard(
                    title = "AMOLED Pure Black",
                    subtitle = "Hitam pekat 100% #000000, hemat baterai layar OLED",
                    isSelected = currentMode == AppearanceMode.AMOLED,
                    previewBgColor = Color(0xFF000000),
                    previewCardColor = Color(0xFF0A0A0A),
                    accentColor = effectiveAccent,
                    onClick = { onModeSelected(AppearanceMode.AMOLED) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeCard(
                    title = stringResource(id = R.string.mode_light),
                    subtitle = "Putih bersih segar dengan kontras jernih di siang hari",
                    isSelected = currentMode == AppearanceMode.LIGHT,
                    previewBgColor = Color(0xFFF7F8FC),
                    previewCardColor = Color(0xFFFFFFFF),
                    accentColor = effectiveAccent,
                    onClick = { onModeSelected(AppearanceMode.LIGHT) }
                )
            }
        }

        // Section 2: GAYA TAMPILAN ANTARMUKA (GLASS VS SOLID)
        item(key = "interface_style", contentType = "section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "EFEK ANTARMUKA",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = effectiveAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                UiStyleCard(
                    title = "Tampilan Glass (Frosted Glass)",
                    subtitle = "Kaca transparan dengan specular sheen & refleksi cahaya",
                    isSelected = isGlassEnabled,
                    isGlass = true,
                    accentColor = effectiveAccent,
                    onClick = { onToggleGlass(true) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UiStyleCard(
                    title = "Tampilan Biasa (Solid Standard)",
                    subtitle = "Desain solid elegan klasik, kontras tinggi & performa maksimal",
                    isSelected = !isGlassEnabled,
                    isGlass = false,
                    accentColor = effectiveAccent,
                    onClick = { onToggleGlass(false) }
                )
            }
        }

        // Section 3: WARNA AKSEN APLIKASI (ACCENT COLOR SWATCHES)
        item(key = "accent_colors", contentType = "section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WARNA AKSEN APLIKASI",
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 11.sp
                        ),
                        color = effectiveAccent
                    )
                    Text(
                        text = accentPreset.title,
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        color = effectiveAccent
                    )
                }

                Text(
                    text = "Pilih warna aksen tombol, slider, dan indikator lagu",
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                // Grid Kotak-Kotak Padat ke Bawah (4 kolom per baris)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val rows = AccentPreset.entries.chunked(4)
                    rows.forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                val isSelected = preset == accentPreset
                                val swatchColor = preset.color ?: currentSongAccent

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (preset == AccentPreset.DYNAMIC) {
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        swatchColor,
                                                        swatchColor.copy(alpha = 0.75f),
                                                        if (isLight) Color(0xFF6366F1) else Color(0xFF4F46E5)
                                                    )
                                                )
                                            } else {
                                                SolidColor(swatchColor)
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                Color.White
                                            } else {
                                                if (isLight) Color.Black.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.15f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onAccentPresetSelected(preset) }
                                ) {
                                    // Bottom gradient scrim agar teks label selalu terbaca kontras & tajam
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.20f),
                                                        Color.Black.copy(alpha = 0.65f)
                                                    )
                                                )
                                            )
                                    )

                                    // Ikon Tengah (Checkmark jika terpilih, atau Sync jika Dinamis)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(bottom = 16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.45f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_check),
                                                    contentDescription = "Selected",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        } else if (preset == AccentPreset.DYNAMIC) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_sync),
                                                contentDescription = "Dynamic",
                                                tint = Color.White.copy(alpha = 0.90f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    // Label Nama Aksen di Bagian Bawah Kotak
                                    Text(
                                        text = preset.shortTitle,
                                        style = KanaTheme.typography.caption.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(bottom = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 4: GAYA MINI PLAYER (BANNER VS CLASSIC)
        item(key = "mini_player_style", contentType = "section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "GAYA MINI PLAYER DOCK",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = effectiveAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                CustomOptionCard(
                    title = MiniPlayerStyle.BANNER.title,
                    subtitle = MiniPlayerStyle.BANNER.description,
                    isSelected = miniPlayerStyle == MiniPlayerStyle.BANNER,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_play,
                    onClick = { onMiniPlayerStyleSelected(MiniPlayerStyle.BANNER) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                CustomOptionCard(
                    title = MiniPlayerStyle.CLASSIC.title,
                    subtitle = MiniPlayerStyle.CLASSIC.description,
                    isSelected = miniPlayerStyle == MiniPlayerStyle.CLASSIC,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_music_note,
                    onClick = { onMiniPlayerStyleSelected(MiniPlayerStyle.CLASSIC) }
                )
            }
        }

        // Section 5: GAYA COVER ART NOW PLAYING
        item(key = "cover_style", contentType = "section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "GAYA COVER NOW PLAYING",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = effectiveAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                CustomOptionCard(
                    title = NowPlayingCoverStyle.FULL_BLEED.title,
                    subtitle = NowPlayingCoverStyle.FULL_BLEED.description,
                    isSelected = nowPlayingCoverStyle == NowPlayingCoverStyle.FULL_BLEED,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_equalizer,
                    onClick = {
                        onNowPlayingCoverStyleSelected(NowPlayingCoverStyle.FULL_BLEED)
                        onToggleFullCoverArt(true)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                CustomOptionCard(
                    title = NowPlayingCoverStyle.CARD.title,
                    subtitle = NowPlayingCoverStyle.CARD.description,
                    isSelected = nowPlayingCoverStyle == NowPlayingCoverStyle.CARD,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_library,
                    onClick = {
                        onNowPlayingCoverStyleSelected(NowPlayingCoverStyle.CARD)
                        onToggleFullCoverArt(false)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                CustomOptionCard(
                    title = NowPlayingCoverStyle.VINYL.title,
                    subtitle = NowPlayingCoverStyle.VINYL.description,
                    isSelected = nowPlayingCoverStyle == NowPlayingCoverStyle.VINYL,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_music_note,
                    onClick = {
                        onNowPlayingCoverStyleSelected(NowPlayingCoverStyle.VINYL)
                        onToggleFullCoverArt(false)
                    }
                )
            }
        }

        // Section 6: KELENGKUNGAN SUDUT DOCK (CORNER RADIUS)
        item(key = "corner_style", contentType = "section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
                    .clip(sectionShape)
                    .background(sectionBg)
                    .padding(16.dp)
            ) {
                Text(
                    text = "KELENGKUNGAN SUDUT DOCK",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = effectiveAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                CornerStyle.entries.forEachIndexed { index, style ->
                    if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                    CustomOptionCard(
                        title = style.title,
                        subtitle = "Sudut lengkung ${style.cornerRadiusDp}dp untuk tampilan mengambang",
                        isSelected = cornerStyle == style,
                        accentColor = effectiveAccent,
                        iconRes = R.drawable.ic_home,
                        onClick = { onCornerStyleSelected(style) }
                    )
                }
            }
        }
    }
}

/**
 * Kartu Pratinjau Interaktif Langsung (Live Preview)
 */
@Composable
private fun LiveAppearancePreview(
    mode: AppearanceMode,
    isGlass: Boolean,
    accent: Color,
    miniPlayerStyle: MiniPlayerStyle,
    cornerStyle: CornerStyle
) {
    val isLight = mode == AppearanceMode.LIGHT
    val isAmoled = mode == AppearanceMode.AMOLED
    val previewRadius = cornerStyle.cornerRadiusDp.dp

    val dockBackground = if (isGlass) {
        if (isLight) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.92f),
                    Color(0xFFF2F5FB).copy(alpha = 0.84f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF161928).copy(alpha = 0.90f),
                    Color(0xFF0C0E18).copy(alpha = 0.84f)
                )
            )
        }
    } else {
        SolidColor(
            when (mode) {
                AppearanceMode.LIGHT -> Color.White
                AppearanceMode.DARK -> Color(0xFF181B28)
                AppearanceMode.AMOLED -> Color(0xFF0A0A0A)
            }
        )
    }

    val previewCanvasBg = when (mode) {
        AppearanceMode.LIGHT -> Color(0xFFE8ECF5)
        AppearanceMode.DARK -> Color(0xFF0C0D14)
        AppearanceMode.AMOLED -> Color(0xFF000000)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(previewCanvasBg)
            .border(
                1.dp,
                if (isGlass) Color.White.copy(alpha = if (isLight) 0.6f else 0.15f)
                else Color.White.copy(alpha = 0.08f),
                RoundedCornerShape(22.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PRATINJAU LANGSUNG",
                style = KanaTheme.typography.caption.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp
                ),
                color = accent
            )
            Text(
                text = "Perubahan Terlihat Seketika",
                style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                color = if (isLight) Color(0xFF6E7182) else Color(0x99FFFFFF)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Miniatur Floating Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isGlass) 12.dp else 6.dp,
                    shape = RoundedCornerShape(previewRadius),
                    spotColor = if (isGlass) accent.copy(alpha = 0.35f) else Color.Black
                )
                .clip(RoundedCornerShape(previewRadius))
                .border(
                    width = 1.dp,
                    brush = if (isGlass) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isLight) 0.85f else 0.40f),
                                accent.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        )
                    } else SolidColor(if (isAmoled) Color(0xFF222222) else Color.Transparent),
                    shape = RoundedCornerShape(previewRadius)
                )
                .background(dockBackground)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Mini Player Preview Section
                if (miniPlayerStyle == MiniPlayerStyle.BANNER) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF2B1D38),
                                        accent.copy(alpha = 0.5f),
                                        Color(0xFF1E2640)
                                    )
                                )
                            )
                    ) {
                        // Scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.85f),
                                        0.45f to Color.Black.copy(alpha = 0.65f),
                                        1.0f to Color.Black.copy(alpha = 0.15f)
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.4f))
                                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_pause),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Kana Symphony - Serenade",
                                    style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Aimer",
                                    style = KanaTheme.typography.caption.copy(fontSize = 10.sp),
                                    color = Color.White.copy(alpha = 0.75f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape((cornerStyle.cornerRadiusDp / 3).coerceAtLeast(6).dp))
                                .background(accent.copy(alpha = 0.4f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_music_note),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kana Symphony - Serenade",
                                style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                color = if (isLight) Color(0xFF1A1C24) else Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "Aimer",
                                style = KanaTheme.typography.caption.copy(fontSize = 10.sp),
                                color = if (isLight) Color(0xFF6E7182) else Color(0x99FFFFFF),
                                maxLines = 1
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f))
                                .border(1.dp, accent.copy(alpha = 0.5f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_pause),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = 0.45f)
                            .fillMaxHeight()
                            .background(accent)
                    )
                }

                // Nav Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_home),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_library),
                        contentDescription = null,
                        tint = if (isLight) Color(0xFF888E9E) else Color(0x66FFFFFF),
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = null,
                        tint = if (isLight) Color(0xFF888E9E) else Color(0x66FFFFFF),
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_equalizer),
                        contentDescription = null,
                        tint = if (isLight) Color(0xFF888E9E) else Color(0x66FFFFFF),
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_settings),
                        contentDescription = null,
                        tint = if (isLight) Color(0xFF888E9E) else Color(0x66FFFFFF),
                        modifier = Modifier.size(18.dp)
                    )
                }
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
    val borderColor = if (isSelected) accentColor else Color.Transparent
    val backgroundColor = if (isSelected) {
        accentColor.copy(alpha = 0.09f)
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
                selectedColor = accentColor,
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
    accentColor: Color,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) accentColor else Color.Transparent
    val backgroundColor = if (isSelected) {
        accentColor.copy(alpha = 0.09f)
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
                                accentColor.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.15f),
                                accentColor.copy(alpha = 0.20f)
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
                selectedColor = accentColor,
                unselectedColor = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun CustomOptionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    accentColor: Color,
    iconRes: Int,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) accentColor else Color.Transparent
    val backgroundColor = if (isSelected) {
        accentColor.copy(alpha = 0.09f)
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
                .background(accentColor.copy(alpha = if (isSelected) 0.22f else 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (isSelected) accentColor else KanaTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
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
