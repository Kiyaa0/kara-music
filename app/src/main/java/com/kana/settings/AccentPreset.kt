package com.kana.settings

import androidx.compose.ui.graphics.Color

enum class AccentPreset(val title: String, val color: Color?) {
    DYNAMIC("Adaptif Cover", null),
    NEON_PINK("Radiant Pink", Color(0xFFFF2D73)),
    ELECTRIC_CYAN("Electric Cyan", Color(0xFF00E5FF)),
    VIOLET_PURPLE("Royal Purple", Color(0xFFA855F7)),
    EMERALD_GREEN("Mint Emerald", Color(0xFF10B981)),
    SUNSET_ORANGE("Sunset Orange", Color(0xFFF59E0B)),
    CRIMSON_RED("Crimson Red", Color(0xFFEF4444)),
    OCEAN_BLUE("Ocean Blue", Color(0xFF3B82F6))
}
