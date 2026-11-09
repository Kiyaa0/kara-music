package com.kana.ui.theme

import androidx.compose.ui.graphics.Color
import com.kana.settings.AppearanceMode

/**
 * Menentukan apakah sebuah [AppearanceMode] berbasis tema terang (memerlukan ikon gelap pada system bar).
 */
val AppearanceMode.isLight: Boolean
    get() = this == AppearanceMode.LIGHT || this == AppearanceMode.WARM_SEPIA || this == AppearanceMode.KAWAII_POP

/**
 * Mengembalikan palet warna bawaan ([KanaColors]) untuk setiap [AppearanceMode].
 */
val AppearanceMode.baseColors: KanaColors
    get() = when (this) {
        AppearanceMode.LIGHT -> LightKanaColors
        AppearanceMode.DARK -> DarkKanaColors
        AppearanceMode.AMOLED -> AmoledKanaColors
        AppearanceMode.MIDNIGHT_NAVY -> MidnightNavyKanaColors
        AppearanceMode.CYBERPUNK -> CyberpunkKanaColors
        AppearanceMode.WARM_SEPIA -> WarmSepiaKanaColors
        AppearanceMode.KAWAII_POP -> KawaiiPopKanaColors
    }

/**
 * Warna gradien bagian atas untuk background latar belakang utama.
 */
val AppearanceMode.baseGradientTop: Color
    get() = when (this) {
        AppearanceMode.LIGHT -> Color(0xFFF7F8FD)
        AppearanceMode.AMOLED -> Color(0xFF000000)
        AppearanceMode.DARK -> Color(0xFF10121D)
        AppearanceMode.MIDNIGHT_NAVY -> Color(0xFF0B0E17)
        AppearanceMode.CYBERPUNK -> Color(0xFF090514)
        AppearanceMode.WARM_SEPIA -> Color(0xFFFBF7F0)
        AppearanceMode.KAWAII_POP -> Color(0xFF9AA0FF) // Anime Lavender Blue
    }

/**
 * Warna gradien bagian bawah untuk background latar belakang utama.
 */
val AppearanceMode.baseGradientBottom: Color
    get() = when (this) {
        AppearanceMode.LIGHT -> Color(0xFFE9EDF5)
        AppearanceMode.AMOLED -> Color(0xFF000000)
        AppearanceMode.DARK -> Color(0xFF06070B)
        AppearanceMode.MIDNIGHT_NAVY -> Color(0xFF04060B)
        AppearanceMode.CYBERPUNK -> Color(0xFF05020B)
        AppearanceMode.WARM_SEPIA -> Color(0xFFEFE7DB)
        AppearanceMode.KAWAII_POP -> Color(0xFFFF9DB5) // Anime Pastel Pink
    }

/**
 * Warna overlay semi-transparan untuk lapisan di atas cover art background.
 */
val AppearanceMode.themeOverlayColor: Color
    get() = when (this) {
        AppearanceMode.LIGHT -> Color.White.copy(alpha = 0.72f)
        AppearanceMode.AMOLED -> Color.Black.copy(alpha = 0.70f)
        AppearanceMode.DARK -> Color(0xFF0F111A).copy(alpha = 0.60f)
        AppearanceMode.MIDNIGHT_NAVY -> Color(0xFF090C14).copy(alpha = 0.65f)
        AppearanceMode.CYBERPUNK -> Color(0xFF080410).copy(alpha = 0.65f)
        AppearanceMode.WARM_SEPIA -> Color(0xFFF7F2E8).copy(alpha = 0.72f)
        AppearanceMode.KAWAII_POP -> Color(0xFFFFF4F8).copy(alpha = 0.78f)
    }

/**
 * Menyelesaikan palet warna [KanaColors] berdasarkan mode tampilan yang dipilih
 * dan menyematkan warna aksen dinamis/kustom jika ada.
 */
fun resolveKanaColors(
    mode: AppearanceMode,
    customAccent: Color? = null
): KanaColors {
    val base = mode.baseColors
    return if (customAccent != null) {
        base.copy(
            accent = customAccent,
            icon = customAccent,
            glow = customAccent.copy(alpha = 0.38f)
        )
    } else {
        base
    }
}
