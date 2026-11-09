package com.kana.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.kana.settings.AppearanceMode

val LocalKanaAppearanceMode = staticCompositionLocalOf { AppearanceMode.DARK }

/**
 * Tema utama antarmuka Kana Music.
 *
 * Menggabungkan desain sistem khusus ([KanaColors], [KanaTypography], [KanaShapes], [KanaSpacing]),
 * mengonfigurasi system bars Android secara edge-to-edge, dan menyinkronkan dengan Material 3.
 */
@Composable
fun KanaTheme(
    mode: AppearanceMode = AppearanceMode.DARK,
    customAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val colors = resolveKanaColors(mode = mode, customAccent = customAccent)

    UpdateSystemBarsEffect(mode = mode)

    val typography = resolveKanaTypography(mode = mode)
    val shapes = KanaShapes()
    val spacing = KanaSpacing()

    CompositionLocalProvider(
        LocalKanaAppearanceMode provides mode,
        LocalKanaColors provides colors,
        LocalKanaTypography provides typography,
        LocalKanaShapes provides shapes,
        LocalKanaSpacing provides spacing
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            content = content
        )
    }
}

/**
 * Objek akses cepat ke token desain sistem Kana saat ini di dalam composable.
 * Contoh pemakaian: `KanaTheme.colors.accent`, `KanaTheme.typography.titleNowPlaying`.
 */
object KanaTheme {
    val mode: AppearanceMode
        @Composable
        @ReadOnlyComposable
        get() = LocalKanaAppearanceMode.current

    val isKawaiiPop: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalKanaAppearanceMode.current == AppearanceMode.KAWAII_POP

    val colors: KanaColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKanaColors.current

    val typography: KanaTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalKanaTypography.current

    val shapes: KanaShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalKanaShapes.current

    val spacing: KanaSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalKanaSpacing.current
}
