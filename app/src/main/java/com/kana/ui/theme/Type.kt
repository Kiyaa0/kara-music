package com.kana.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Font Inter dapat ditambahkan ke res/font (inter_regular, inter_medium, inter_semibold).
// Sebelum file ada, gunakan FontFamily.Default sesuai TODO 0.5.
val KanaFontFamily = FontFamily.Default

@Immutable
data class KanaTypography(
    val titleScreen: TextStyle = TextStyle(
        fontFamily = KanaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    val titleNowPlaying: TextStyle = TextStyle(
        fontFamily = KanaFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    val artistNowPlaying: TextStyle = TextStyle(
        fontFamily = KanaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    val titleItem: TextStyle = TextStyle(
        fontFamily = KanaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    val body: TextStyle = TextStyle(
        fontFamily = KanaFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    val caption: TextStyle = TextStyle(
        fontFamily = KanaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    val timeLabel: TextStyle = TextStyle(
        fontFamily = KanaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
)

val LocalKanaTypography = staticCompositionLocalOf { KanaTypography() }
