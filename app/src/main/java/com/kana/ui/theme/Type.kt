package com.kana.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.settings.AppearanceMode

// Font Inter dapat ditambahkan ke res/font (inter_regular, inter_medium, inter_semibold)
val KanaFontFamily = FontFamily.Default

@OptIn(ExperimentalTextApi::class)
val BerryPopTitleFontFamily = FontFamily(
    Font(
        resId = R.font.fredoka,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.width(100f)
        )
    ),
    Font(
        resId = R.font.m_plus_rounded_1c_medium,
        weight = FontWeight.Medium
    )
)

val BerryPopBodyFontFamily = FontFamily(
    Font(resId = R.font.m_plus_rounded_1c_medium, weight = FontWeight.Normal),
    Font(resId = R.font.m_plus_rounded_1c_medium, weight = FontWeight.Medium),
    Font(resId = R.font.m_plus_rounded_1c_medium, weight = FontWeight.SemiBold),
    Font(resId = R.font.m_plus_rounded_1c_medium, weight = FontWeight.Bold)
)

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
            titleScreen = TextStyle(
                fontFamily = BerryPopTitleFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                lineHeight = 36.sp
            ),
            titleNowPlaying = TextStyle(
                fontFamily = BerryPopTitleFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 30.sp
            ),
            artistNowPlaying = TextStyle(
                fontFamily = BerryPopBodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 22.sp
            ),
            titleItem = TextStyle(
                fontFamily = BerryPopBodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
                lineHeight = 22.sp
            ),
            body = TextStyle(
                fontFamily = BerryPopBodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            caption = TextStyle(
                fontFamily = BerryPopBodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp
            ),
            timeLabel = TextStyle(
                fontFamily = BerryPopBodyFontFamily,
                fontWeight = FontWeight.Medium,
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
