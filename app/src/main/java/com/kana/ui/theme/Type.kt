package com.kana.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kana.settings.AppearanceMode

// Font Inter dapat ditambahkan ke res/font (inter_regular, inter_medium, inter_semibold)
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

fun resolveKanaTypography(mode: AppearanceMode): KanaTypography {
    return if (mode == AppearanceMode.KAWAII_POP) {
        KanaTypography(
            // Menu utama: Bersih tanpa bayangan teks agar tidak pusing/menumpuk dengan warna background
            titleScreen = TextStyle(
                fontFamily = KanaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 36.sp
            ),
            titleNowPlaying = TextStyle(
                fontFamily = KanaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 30.sp
            ),
            artistNowPlaying = TextStyle(
                fontFamily = KanaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 24.sp
            ),
            // Item list, body, caption & time label: Bersih tanpa bayangan (teks tajam & mudah dibaca)
            titleItem = TextStyle(
                fontFamily = KanaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 22.sp
            ),
            body = TextStyle(
                fontFamily = KanaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            caption = TextStyle(
                fontFamily = KanaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                lineHeight = 16.sp
            ),
            timeLabel = TextStyle(
                fontFamily = KanaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontFeatureSettings = "tnum"
            )
        )
    } else {
        KanaTypography()
    }
}

val LocalKanaTypography = staticCompositionLocalOf { KanaTypography() }
