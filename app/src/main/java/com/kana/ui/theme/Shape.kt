package com.kana.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class KanaShapes(
    val coverNowPlaying: Shape = RoundedCornerShape(20.dp),
    val coverAlbumGrid: Shape = RoundedCornerShape(12.dp),
    val coverListOrMini: Shape = RoundedCornerShape(8.dp),
    val miniPlayer: Shape = RoundedCornerShape(16.dp),
    val bottomSheet: Shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    val pill: Shape = CircleShape,
    val sheetHandle: Shape = RoundedCornerShape(2.dp)
)

val LocalKanaShapes = staticCompositionLocalOf { KanaShapes() }
