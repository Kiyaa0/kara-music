package com.kana.settings

import androidx.compose.ui.graphics.Color

enum class AccentPreset(
    val title: String,
    val shortTitle: String,
    val color: Color?
) {
    DYNAMIC("Adaptif Cover", "Dinamis", null),
    MATERIAL_YOU("Material You", "Sistem", null),
    NEON_PINK("Radiant Pink", "Pink", Color(0xFFFF2D73)),
    ELECTRIC_CYAN("Electric Cyan", "Cyan", Color(0xFF00E5FF)),
    VIOLET_PURPLE("Royal Purple", "Ungu", Color(0xFFA855F7)),
    EMERALD_GREEN("Mint Emerald", "Mint", Color(0xFF10B981)),
    SUNSET_ORANGE("Sunset Orange", "Oranye", Color(0xFFF59E0B)),
    CRIMSON_RED("Crimson Red", "Merah", Color(0xFFEF4444)),
    OCEAN_BLUE("Ocean Blue", "Biru", Color(0xFF3B82F6))
}
