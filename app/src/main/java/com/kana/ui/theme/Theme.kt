package com.kana.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.kana.settings.AppearanceMode

private fun KanaColors.toMaterialColorScheme(): ColorScheme {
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

@Composable
fun KanaTheme(
    mode: AppearanceMode = AppearanceMode.ADAPTIVE,
    content: @Composable () -> Unit
) {
    // DESIGN.md §2.4:
    // LIGHT memakai token Light; DARK dan ADAPTIVE memakai token Dark.
    val colors = when (mode) {
        AppearanceMode.LIGHT -> LightKanaColors
        AppearanceMode.DARK, AppearanceMode.ADAPTIVE -> DarkKanaColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            
            WindowCompat.setDecorFitsSystemWindows(window, false)

            // Warna ikon: Light -> ikon gelap (true); Dark & Adaptive -> ikon terang (false)
            val isLightMode = (mode == AppearanceMode.LIGHT)
            insetsController.isAppearanceLightStatusBars = isLightMode
            insetsController.isAppearanceLightNavigationBars = isLightMode
        }
    }

    val typography = KanaTypography()
    val shapes = KanaShapes()
    val spacing = KanaSpacing()

    CompositionLocalProvider(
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

object KanaTheme {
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
