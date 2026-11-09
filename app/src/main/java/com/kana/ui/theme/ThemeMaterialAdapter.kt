package com.kana.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/**
 * Adapter untuk memetakan token warna desain sistem Kana ([KanaColors])
 * ke Material 3 [ColorScheme] agar komponen Material 3 internal
 * tetap konsisten secara visual.
 */
fun KanaColors.toMaterialColorScheme(): ColorScheme {
    return if (isLight) {
        lightColorScheme(
            primary = accent,
            onPrimary = background,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            error = error,
            onError = background
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = background,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onBackground,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            error = error,
            onError = background
        )
    }
}
