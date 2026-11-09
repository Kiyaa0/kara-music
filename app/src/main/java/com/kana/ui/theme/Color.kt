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
    val isLight: Boolean,
    val success: Color = Color(0xFF10B981), // Neon Emerald untuk Bit-Perfect & Hi-Res lossless
    val shimmer: Color = Color(0x33FFFFFF), // Base & highlight efek skeleton loading cover art
    val glow: Color = accent.copy(alpha = 0.35f), // Efek specular bloom tombol transport & vinyl
    val scrim: Color = Color(0x99000000) // Lapisan overlay semi-transparan modal sheet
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
    isLight = false,
    success = Color(0xFF10B981),
    shimmer = Color(0x2EFFFFFF),
    glow = Color(0x40FF2D73),
    scrim = Color(0x99000000)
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
    isLight = false,
    success = Color(0xFF10B981),
    shimmer = Color(0x26FFFFFF),
    glow = Color(0x4DFF2D73),
    scrim = Color(0xB3000000)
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
    isLight = true,
    success = Color(0xFF059669),
    shimmer = Color(0x1F000000),
    glow = Color(0x33FF2D65),
    scrim = Color(0x4D000000)
)

val MidnightNavyKanaColors = KanaColors(
    background = Color(0xFF0B0E17), // Deep midnight sapphire navy
    surface = Color(0xFF131826),
    surfaceElevated = Color(0xFF1C2438),
    onBackground = Color(0xFFF0F4F8),
    onSurfaceVariant = Color(0x99F0F4F8),
    onSurfaceDisabled = Color(0x61F0F4F8),
    outline = Color(0x2438BDF8), // Subtle sapphire rim
    accent = Color(0xFF38BDF8), // Electric Sapphire Sky
    icon = Color(0xFF38BDF8),
    error = Color(0xFFFF6B6B),
    isLight = false,
    success = Color(0xFF10B981),
    shimmer = Color(0x2E38BDF8),
    glow = Color(0x4D38BDF8),
    scrim = Color(0x9905070D)
)

val CyberpunkKanaColors = KanaColors(
    background = Color(0xFF090514), // Neon midnight abyss
    surface = Color(0xFF140D28),
    surfaceElevated = Color(0xFF221542),
    onBackground = Color(0xFFFDF4FF),
    onSurfaceVariant = Color(0x99FDF4FF),
    onSurfaceDisabled = Color(0x61FDF4FF),
    outline = Color(0x2EF43F5E), // Neon magenta edge
    accent = Color(0xFFA855F7), // Royal Neon Purple
    icon = Color(0xFFA855F7),
    error = Color(0xFFFF0055),
    isLight = false,
    success = Color(0xFF00FF9D), // Cyber mint
    shimmer = Color(0x33A855F7),
    glow = Color(0x66A855F7),
    scrim = Color(0xB306030F)
)

val WarmSepiaKanaColors = KanaColors(
    background = Color(0xFFFBF7F0), // Warm soothing vintage parchment
    surface = Color(0xFFFFFFFF),    // Clean paper white
    surfaceElevated = Color(0xFFF3ECE0), // Soft cream parchment elevation
    onBackground = Color(0xFF2C241E), // Rich espresso charcoal
    onSurfaceVariant = Color(0xFF78695E), // Muted coffee slate
    onSurfaceDisabled = Color(0x612C241E),
    outline = Color(0x1A2C241E),
    accent = Color(0xFFD97706), // Amber Caramel / Warm Gold
    icon = Color(0xFFD97706),
    error = Color(0xFFDC2626),
    isLight = true,
    success = Color(0xFF059669),
    shimmer = Color(0x24D97706),
    glow = Color(0x38D97706),
    scrim = Color(0x4D2C241E)
)

val KawaiiPopKanaColors = KanaColors(
    background = Color(0xFFFFF4F8), // Soft Anime Cream
    surface = Color(0xFFFFFFFF),    // Clean Card White
    surfaceElevated = Color(0xFFFFE4EC), // Pastel blush pink elevation
    onBackground = Color(0xFF1B1B3A), // Bold cartoon navy
    onSurfaceVariant = Color(0xB31B1B3A), // 70% cartoon navy
    onSurfaceDisabled = Color(0x611B1B3A),
    outline = Color(0xFF1B1B3A), // Cartoon outline navy
    accent = Color(0xFFFF4F8B), // Radiant Kawaii Anime Pink
    icon = Color(0xFFFF4F8B),
    error = Color(0xFFE8334A), // Cartoon cherry red
    isLight = true,
    success = Color(0xFF10B981),
    shimmer = Color(0x33FF4F8B),
    glow = Color(0x55FF4F8B),
    scrim = Color(0x661B1B3A)
)

val LocalKanaColors = staticCompositionLocalOf { DarkKanaColors }
