package com.kana.ui.theme

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.kana.settings.AppearanceMode

/**
 * Mengontrol tampilan status bar dan navigation bar sistem Android
 * agar mendukung edge-to-edge secara adaptif terhadap tema aktif.
 */
@Composable
fun UpdateSystemBarsEffect(mode: AppearanceMode) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)

            WindowCompat.setDecorFitsSystemWindows(window, false)

            val isLightMode = mode.isLight
            insetsController.isAppearanceLightStatusBars = isLightMode
            insetsController.isAppearanceLightNavigationBars = isLightMode
        }
    }
}
