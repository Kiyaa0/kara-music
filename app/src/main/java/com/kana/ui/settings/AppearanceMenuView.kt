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
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline

/**
 * Menu Personalisasi & Tampilan Lengkap:
 * - Menyesuaikan tema antarmuka secara adaptif (Light, Dark, AMOLED, Frosted Glass)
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
    audioVisualizerEnabled: Boolean = true,
    onToggleAudioVisualizer: (Boolean) -> Unit = {},
    currentSongAccent: Color = KanaTheme.colors.accent,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isKawaii = currentMode == AppearanceMode.KAWAII_POP
    val isLight = currentMode == AppearanceMode.LIGHT || currentMode == AppearanceMode.WARM_SEPIA || isKawaii
    val isAmoled = currentMode == AppearanceMode.AMOLED

    val context = androidx.compose.ui.platform.LocalContext.current
    // Warna aksen aktif yang sedang dipilih atau adaptif
    val effectiveAccent = when (accentPreset) {
        AccentPreset.MATERIAL_YOU -> {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                if (isLight) {
                    androidx.compose.material3.dynamicLightColorScheme(context).primary
                } else {
                    androidx.compose.material3.dynamicDarkColorScheme(context).primary
                }
            } else {
                Color(0xFF3B82F6)
            }
        }
        AccentPreset.DYNAMIC -> currentSongAccent
        else -> accentPreset.color ?: currentSongAccent
    }

    // Adaptasi visual section terhadap tema aktif
    val sectionBrush = remember(isGlassEnabled, isLight, currentMode, effectiveAccent) {
        if (isGlassEnabled) {
            Glassmorphism.cardFillBrush(isLight = isLight, accentColor = effectiveAccent)
        } else {
            val solid = when (currentMode) {
                AppearanceMode.LIGHT -> Color.White
                AppearanceMode.DARK -> Color(0xFF181B28)
                AppearanceMode.AMOLED -> Color(0xFF0A0A0A)
                AppearanceMode.MIDNIGHT_NAVY -> Color(0xFF131826)
                AppearanceMode.CYBERPUNK -> Color(0xFF140D28)
                AppearanceMode.WARM_SEPIA -> Color(0xFFFFFFFF)
                AppearanceMode.KAWAII_POP -> BerryPopTokens.Paper
            }
            SolidColor(solid)
        }
    }

    val sectionBorder = remember(isGlassEnabled, isLight, isAmoled, effectiveAccent) {
        if (isGlassEnabled) {
            Glassmorphism.specularBorder(isLight = isLight, accentColor = effectiveAccent)
        } else if (isAmoled) {
            BorderStroke(1.dp, Color(0xFF1F1F1F))
        } else if (isLight) {
            BorderStroke(1.dp, Color(0x12000000))
        } else {
            BorderStroke(1.dp, Color(0x1AFFFFFF))
        }
    }

    val sectionShape = RoundedCornerShape(20.dp)
    val sectionModifier = if (isKawaii) {
        Modifier
            .fillMaxWidth()
            .padding(bottom = BerryPopTokens.ShadowOffset)
            .stickerOutline(
                shape = sectionShape,
                fill = BerryPopTokens.Paper,
                strokeWidth = BerryPopTokens.StrokeWidth,
                shadowOffset = BerryPopTokens.ShadowOffset,
                outlineColor = BerryPopTokens.Ink,
                shadowColor = BerryPopTokens.Ink
            )
            .padding(16.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .then(if (sectionBorder != null) Modifier.border(sectionBorder, sectionShape) else Modifier)
            .clip(sectionShape)
            .background(sectionBrush)
            .padding(16.dp)
    }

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
                        contentDescription = "Kembali ke Pengaturan",
                        tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onBackground,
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


        // Section 1: TEMA UTAMA (DARK, AMOLED, LIGHT)
        item(key = "core_theme_mode", contentType = "section") {
            Column(modifier = sectionModifier) {
                Text(
                    text = "TEMA UTAMA",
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
                    isSelected = currentMode == AppearanceMode.DARK,
                    isGlassEnabled = isGlassEnabled,
                    previewBgColor = Color(0xFF10121C),
                    previewCardColor = Color(0xFF181B28),
                    accentColor = effectiveAccent,
                    onClick = { onModeSelected(AppearanceMode.DARK) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeCard(
                    title = "AMOLED Black",
                    isSelected = currentMode == AppearanceMode.AMOLED,
                    isGlassEnabled = isGlassEnabled,
                    previewBgColor = Color(0xFF000000),
                    previewCardColor = Color(0xFF0A0A0A),
                    accentColor = effectiveAccent,
                    onClick = { onModeSelected(AppearanceMode.AMOLED) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeCard(
                    title = stringResource(id = R.string.mode_light),
                    isSelected = currentMode == AppearanceMode.LIGHT,
                    isGlassEnabled = isGlassEnabled,
                    previewBgColor = Color(0xFFF7F8FC),
                    previewCardColor = Color(0xFFFFFFFF),
                    accentColor = effectiveAccent,
                    onClick = { onModeSelected(AppearanceMode.LIGHT) }
                )
            }
        }

        // Section 2: TEMA TAMBAHAN (MIDNIGHT NAVY, CYBERPUNK, WARM SEPIA)
        item(key = "additional_theme_mode", contentType = "section") {
            Column(modifier = sectionModifier) {
                Text(
                    text = "TEMA LAINYA",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = effectiveAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                ThemeCard(
                    title = "Midnight Navy (Deep Sapphire)",
                    isSelected = currentMode == AppearanceMode.MIDNIGHT_NAVY,
                    isGlassEnabled = isGlassEnabled,
                    previewBgColor = Color(0xFF0B0E17),
                    previewCardColor = Color(0xFF131826),
                    accentColor = Color(0xFF38BDF8),
                    onClick = { onModeSelected(AppearanceMode.MIDNIGHT_NAVY) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeCard(
                    title = "Cyberpunk Synthwave",
                    isSelected = currentMode == AppearanceMode.CYBERPUNK,
                    isGlassEnabled = isGlassEnabled,
                    previewBgColor = Color(0xFF090514),
                    previewCardColor = Color(0xFF140D28),
                    accentColor = Color(0xFFA855F7),
                    onClick = { onModeSelected(AppearanceMode.CYBERPUNK) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                ThemeCard(
                    title = "Warm Sepia (Vintage Coffee)",
                    isSelected = currentMode == AppearanceMode.WARM_SEPIA,
                    isGlassEnabled = isGlassEnabled,
                    previewBgColor = Color(0xFFFBF7F0),
                    previewCardColor = Color(0xFFFFFFFF),
                    accentColor = Color(0xFFD97706),
                    onClick = { onModeSelected(AppearanceMode.WARM_SEPIA) }
                )
            }
        }

        // Section 2: GAYA TAMPILAN ANTARMUKA (BIASA, GLASS, KAWAII POP)
        item(key = "interface_style", contentType = "section") {
            Column(modifier = sectionModifier) {
                Text(
                    text = "GAYA TAMPILAN ANTARMUKA",
                    style = KanaTheme.typography.caption.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    ),
                    color = effectiveAccent,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )

                UiStyleCard(
                    title = "Tampilan Biasa",
                    isSelected = currentMode != AppearanceMode.KAWAII_POP && !isGlassEnabled,
                    isGlassEnabled = isGlassEnabled,
                    styleType = UiStyleType.STANDARD,
                    accentColor = effectiveAccent,
                    onClick = {
                        onToggleGlass(false)
                        if (currentMode == AppearanceMode.KAWAII_POP) {
                            onModeSelected(AppearanceMode.DARK)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UiStyleCard(
                    title = "Tampilan Glass",
                    isSelected = currentMode != AppearanceMode.KAWAII_POP && isGlassEnabled,
                    isGlassEnabled = isGlassEnabled,
                    styleType = UiStyleType.GLASS,
                    accentColor = effectiveAccent,
                    onClick = {
                        onToggleGlass(true)
                        if (currentMode == AppearanceMode.KAWAII_POP) {
                            onModeSelected(AppearanceMode.DARK)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UiStyleCard(
                    title = "Berry Pop",
                    isSelected = currentMode == AppearanceMode.KAWAII_POP,
                    isGlassEnabled = isGlassEnabled,
                    styleType = UiStyleType.KAWAII_POP,
                    accentColor = BerryPopTokens.Accent,
                    onClick = {
                        onModeSelected(AppearanceMode.KAWAII_POP)
                        onToggleGlass(false)
                    }
                )
            }
        }

        // Section 3: WARNA AKSEN APLIKASI (ACCENT COLOR SWATCHES)
        item(key = "accent_colors", contentType = "section") {
            Column(modifier = sectionModifier) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WARNA AKSEN",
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

                Spacer(modifier = Modifier.height(10.dp))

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
                                            } else if (preset == AccentPreset.MATERIAL_YOU) {
                                                Brush.sweepGradient(
                                                    colors = listOf(
                                                        Color(0xFF38BDF8),
                                                        Color(0xFFA855F7),
                                                        Color(0xFFFF2D73),
                                                        Color(0xFF10B981),
                                                        Color(0xFF38BDF8)
                                                    )
                                                )
                                            } else {
                                                SolidColor(swatchColor)
                                            }
                                        )
                                        .border(
                                            width = if (isSelected) 2.5.dp else if (isKawaii) 1.5.dp else 1.dp,
                                            color = when {
                                                isKawaii && isSelected -> BerryPopTokens.Ink
                                                isKawaii -> BerryPopTokens.Ink.copy(alpha = 0.45f)
                                                isSelected -> Color.White
                                                isLight -> Color.Black.copy(alpha = 0.12f)
                                                else -> Color.White.copy(alpha = 0.15f)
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

                                    // Ikon Tengah (Checkmark jika terpilih, Sync jika Dinamis, Palette jika Material You)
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
                                        } else if (preset == AccentPreset.MATERIAL_YOU) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_palette),
                                                contentDescription = "Material You",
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
                            repeat(4 - rowPresets.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Section 4: GAYA MINI PLAYER (BANNER VS CLASSIC)
        item(key = "mini_player_style", contentType = "section") {
            Column(modifier = sectionModifier) {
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
                    isSelected = miniPlayerStyle == MiniPlayerStyle.BANNER,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_play,
                    isGlassEnabled = isGlassEnabled,
                    onClick = { onMiniPlayerStyleSelected(MiniPlayerStyle.BANNER) }
                )

                Spacer(modifier = Modifier.height(10.dp))

                CustomOptionCard(
                    title = MiniPlayerStyle.CLASSIC.title,
                    isSelected = miniPlayerStyle == MiniPlayerStyle.CLASSIC,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_music_note,
                    isGlassEnabled = isGlassEnabled,
                    onClick = { onMiniPlayerStyleSelected(MiniPlayerStyle.CLASSIC) }
                )
            }
        }

        // Section 5: GAYA COVER ART NOW PLAYING
        item(key = "cover_style", contentType = "section") {
            Column(modifier = sectionModifier) {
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
                    isSelected = nowPlayingCoverStyle == NowPlayingCoverStyle.FULL_BLEED,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_equalizer,
                    isGlassEnabled = isGlassEnabled,
                    onClick = {
                        onNowPlayingCoverStyleSelected(NowPlayingCoverStyle.FULL_BLEED)
                        onToggleFullCoverArt(true)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                CustomOptionCard(
                    title = NowPlayingCoverStyle.CARD.title,
                    isSelected = nowPlayingCoverStyle == NowPlayingCoverStyle.CARD,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_library,
                    isGlassEnabled = isGlassEnabled,
                    onClick = {
                        onNowPlayingCoverStyleSelected(NowPlayingCoverStyle.CARD)
                        onToggleFullCoverArt(false)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                CustomOptionCard(
                    title = NowPlayingCoverStyle.VINYL.title,
                    isSelected = nowPlayingCoverStyle == NowPlayingCoverStyle.VINYL,
                    accentColor = effectiveAccent,
                    iconRes = R.drawable.ic_music_note,
                    isGlassEnabled = isGlassEnabled,
                    onClick = {
                        onNowPlayingCoverStyleSelected(NowPlayingCoverStyle.VINYL)
                        onToggleFullCoverArt(false)
                    }
                )
            }
        }


        // Section 6: KELENGKUNGAN SUDUT DOCK (CORNER RADIUS)
        item(key = "corner_style", contentType = "section") {
            Column(modifier = sectionModifier) {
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
                        isSelected = cornerStyle == style,
                        accentColor = effectiveAccent,
                        iconRes = R.drawable.ic_home,
                        isGlassEnabled = isGlassEnabled,
                        onClick = { onCornerStyleSelected(style) }
                    )
                }
            }
        }
    }
}



@Composable
private fun ThemeCard(
    title: String,
    isSelected: Boolean,
    previewBgColor: Color,
    previewCardColor: Color,
    accentColor: Color,
    isGlassEnabled: Boolean = false,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val cardShape = RoundedCornerShape(16.dp)
    val borderColor = when {
        isKawaii && isSelected -> BerryPopTokens.Ink
        isKawaii -> BerryPopTokens.Ink.copy(alpha = 0.25f)
        isSelected -> accentColor
        isGlassEnabled -> Color.White.copy(alpha = if (isLight) 0.70f else 0.14f)
        else -> Color.Transparent
    }
    val backgroundColor = when {
        isKawaii && isSelected -> BerryPopTokens.Blush
        isKawaii -> BerryPopTokens.Paper
        isSelected -> accentColor.copy(alpha = if (isGlassEnabled) 0.16f else 0.09f)
        isGlassEnabled -> Color.White.copy(alpha = if (isLight) 0.44f else 0.07f)
        else -> KanaTheme.colors.surfaceElevated
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(backgroundColor)
            .border(
                width = when {
                    isKawaii && isSelected -> 2.dp
                    isKawaii -> 1.5.dp
                    isSelected -> 1.5.dp
                    isGlassEnabled -> 0.8.dp
                    else -> 0.dp
                },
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
                .border(
                    width = if (isKawaii) 1.5.dp else 1.dp,
                    color = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.outline,
                    shape = RoundedCornerShape(10.dp)
                ),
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
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        RadioButton(
            selected = isSelected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = if (isKawaii) BerryPopTokens.Accent else accentColor,
                unselectedColor = if (isKawaii) BerryPopTokens.InkSoft.copy(alpha = 0.65f) else KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

private enum class UiStyleType {
    STANDARD,
    GLASS,
    KAWAII_POP
}

@Composable
private fun UiStyleCard(
    title: String,
    isSelected: Boolean,
    styleType: UiStyleType,
    accentColor: Color,
    isGlassEnabled: Boolean = false,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaiiTheme = KanaTheme.isKawaiiPop
    val borderColor = when {
        isKawaiiTheme && isSelected -> BerryPopTokens.Ink
        isKawaiiTheme -> BerryPopTokens.Ink.copy(alpha = 0.25f)
        isSelected -> accentColor
        isGlassEnabled -> Color.White.copy(alpha = if (isLight) 0.70f else 0.14f)
        else -> Color.Transparent
    }
    val backgroundColor = when {
        isKawaiiTheme && isSelected -> BerryPopTokens.Blush
        isKawaiiTheme -> BerryPopTokens.Paper
        isSelected -> accentColor.copy(alpha = if (isGlassEnabled) 0.16f else 0.09f)
        isGlassEnabled -> Color.White.copy(alpha = if (isLight) 0.44f else 0.07f)
        else -> KanaTheme.colors.surfaceElevated
    }

    val isGlass = styleType == UiStyleType.GLASS
    val isKawaii = styleType == UiStyleType.KAWAII_POP
    val cardShape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(backgroundColor)
            .border(
                width = when {
                    isKawaiiTheme && isSelected -> 2.dp
                    isKawaiiTheme -> 1.5.dp
                    isSelected -> 1.5.dp
                    isGlassEnabled -> 0.8.dp
                    else -> 0.dp
                },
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
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        isKawaii -> Brush.verticalGradient(
                            listOf(BerryPopTokens.Lavender, BerryPopTokens.Pink)
                        )
                        isGlass -> Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.15f),
                                accentColor.copy(alpha = 0.20f)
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
                    width = if (isKawaii || isKawaiiTheme) 1.8.dp else 1.dp,
                    color = if (isKawaii || isKawaiiTheme) BerryPopTokens.Ink else Color.Transparent,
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
                    isKawaii -> BerryPopTokens.Ink
                    isGlass -> Color.White
                    else -> if (isKawaiiTheme) BerryPopTokens.Paper else KanaTheme.colors.onSurfaceVariant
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
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        RadioButton(
            selected = isSelected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = if (isKawaiiTheme) BerryPopTokens.Accent else accentColor,
                unselectedColor = if (isKawaiiTheme) BerryPopTokens.InkSoft.copy(alpha = 0.65f) else KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
private fun CustomOptionCard(
    title: String,
    isSelected: Boolean,
    accentColor: Color,
    iconRes: Int,
    isGlassEnabled: Boolean = false,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val cardShape = RoundedCornerShape(16.dp)
    val borderColor = when {
        isKawaii && isSelected -> BerryPopTokens.Ink
        isKawaii -> BerryPopTokens.Ink.copy(alpha = 0.25f)
        isSelected -> accentColor
        isGlassEnabled -> Color.White.copy(alpha = if (isLight) 0.70f else 0.14f)
        else -> Color.Transparent
    }
    val backgroundColor = when {
        isKawaii && isSelected -> BerryPopTokens.Blush
        isKawaii -> BerryPopTokens.Paper
        isSelected -> accentColor.copy(alpha = if (isGlassEnabled) 0.16f else 0.09f)
        isGlassEnabled -> Color.White.copy(alpha = if (isLight) 0.44f else 0.07f)
        else -> KanaTheme.colors.surfaceElevated
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(backgroundColor)
            .border(
                width = when {
                    isKawaii && isSelected -> 2.dp
                    isKawaii -> 1.5.dp
                    isSelected -> 1.5.dp
                    isGlassEnabled -> 0.8.dp
                    else -> 0.dp
                },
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
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        isKawaii && isSelected -> BerryPopTokens.Accent
                        isKawaii -> BerryPopTokens.Blush
                        else -> accentColor.copy(alpha = if (isSelected) 0.22f else 0.10f)
                    }
                )
                .then(
                    if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp))
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = when {
                    isKawaii && isSelected -> BerryPopTokens.Paper
                    isKawaii -> BerryPopTokens.Ink
                    isSelected -> accentColor
                    else -> KanaTheme.colors.onSurfaceVariant
                },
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
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        RadioButton(
            selected = isSelected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = if (isKawaii) BerryPopTokens.Accent else accentColor,
                unselectedColor = if (isKawaii) BerryPopTokens.InkSoft.copy(alpha = 0.65f) else KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}
