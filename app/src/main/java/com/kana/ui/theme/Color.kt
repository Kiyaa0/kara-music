package com.kana.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class KanaColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val onSurfaceDisabled: Color,
    val outline: Color,
    val accent: Color,
    val icon: Color = accent,
    val error: Color,
    val isLight: Boolean
)

val DarkKanaColors = KanaColors(
    background = Color(0xFF10121C), // Deep midnight charcoal
    surface = Color(0xFF181B28),
    surfaceElevated = Color(0xFF222638),
    onBackground = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0x99FFFFFF), // 60% alpha
    onSurfaceDisabled = Color(0x61FFFFFF), // 38% alpha
    outline = Color(0x1FFFFFFF), // 12% alpha
    accent = Color(0xFFFF2D73), // Radiant Neon Pink
    icon = Color(0xFFFF2D73),
    error = Color(0xFFFF6B6B),
    isLight = false
)

val AmoledKanaColors = KanaColors(
    background = Color(0xFF000000), // Pure OLED black
    surface = Color(0xFF0A0A0A),
    surfaceElevated = Color(0xFF141414),
    onBackground = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0x99FFFFFF), // 60% alpha
    onSurfaceDisabled = Color(0x61FFFFFF), // 38% alpha
    outline = Color(0x1FFFFFFF), // 12% alpha
    accent = Color(0xFFFF2D73), // Radiant Neon Pink
    icon = Color(0xFFFF2D73),
    error = Color(0xFFFF6B6B),
    isLight = false
)

val LightKanaColors = KanaColors(
    background = Color(0xFFF7F8FC), // Soft, warm, soothing off-white (not stiff/harsh pure #FFFFFF)
    surface = Color(0xFFFFFFFF),    // Clean elevated card white
    surfaceElevated = Color(0xFFEFF1F7), // Gentle tinted elevation
    onBackground = Color(0xFF1A1C24), // Rich deep charcoal (not harsh ink black #111111)
    onSurfaceVariant = Color(0xFF6E7182), // Elegant readable slate
    onSurfaceDisabled = Color(0x611A1C24), // 38% alpha
    outline = Color(0x14000000), // Subtle hairline divider
    accent = Color(0xFFFF2D65), // Vibrant Rose Pink
    icon = Color(0xFFFF2D65),
    error = Color(0xFFE53935),
    isLight = true
)

val LocalKanaColors = staticCompositionLocalOf { DarkKanaColors }
