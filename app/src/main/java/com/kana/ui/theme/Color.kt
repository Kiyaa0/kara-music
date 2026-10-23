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
    val error: Color,
    val isLight: Boolean
)

val DarkKanaColors = KanaColors(
    background = Color(0xFF000000),
    surface = Color(0xFF121212),
    surfaceElevated = Color(0xFF1A1A1A),
    onBackground = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0x99FFFFFF), // 60% alpha
    onSurfaceDisabled = Color(0x61FFFFFF), // 38% alpha
    outline = Color(0x1FFFFFFF), // 12% alpha
    accent = Color(0xFF8AB4FF),
    error = Color(0xFFFF6B6B),
    isLight = false
)

val LightKanaColors = KanaColors(
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F4F4),
    surfaceElevated = Color(0xFFEDEDED),
    onBackground = Color(0xFF111111),
    onSurfaceVariant = Color(0x99111111), // 60% alpha
    onSurfaceDisabled = Color(0x61111111), // 38% alpha
    outline = Color(0x1F111111), // 12% alpha
    accent = Color(0xFF2563EB),
    error = Color(0xFFC62828),
    isLight = true
)

val LocalKanaColors = staticCompositionLocalOf { DarkKanaColors }
