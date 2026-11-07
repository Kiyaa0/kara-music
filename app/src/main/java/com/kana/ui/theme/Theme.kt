package com.kana.ui.theme

import android.app.Activity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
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
    mode: AppearanceMode = AppearanceMode.DARK,
    customAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val baseColors = when (mode) {
        AppearanceMode.LIGHT -> LightKanaColors
        AppearanceMode.DARK -> DarkKanaColors
        AppearanceMode.AMOLED -> AmoledKanaColors
        AppearanceMode.MIDNIGHT_NAVY -> MidnightNavyKanaColors
        AppearanceMode.CYBERPUNK -> CyberpunkKanaColors
        AppearanceMode.WARM_SEPIA -> WarmSepiaKanaColors
    }
    val colors = if (customAccent != null) {
        baseColors.copy(
            accent = customAccent,
            icon = customAccent,
            glow = customAccent.copy(alpha = 0.38f)
        )
    } else {
        baseColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            
            WindowCompat.setDecorFitsSystemWindows(window, false)

            val isLightMode = (mode == AppearanceMode.LIGHT || mode == AppearanceMode.WARM_SEPIA)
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
