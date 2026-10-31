package com.kana.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class KanaSpacing(
    val s4: Dp = 4.dp,
    val s8: Dp = 8.dp,
    val s12: Dp = 12.dp,
    val s16: Dp = 16.dp,
    val s20: Dp = 20.dp,
    val s24: Dp = 24.dp,
    val s32: Dp = 32.dp,
    val s48: Dp = 48.dp,
    
    // Screen paddings
    val screenHorizontalNowPlaying: Dp = 24.dp,
    val screenHorizontalLibrary: Dp = 16.dp,
    val screenHorizontalSheet: Dp = 16.dp,
    
    // Touch target
    val minTouchTarget: Dp = 48.dp,

    // Bottom padding for scrollable lists so the last item is never hidden behind floating MiniPlayer + KanaBottomNav
    val bottomListScrollPadding: Dp = 210.dp
)

val LocalKanaSpacing = staticCompositionLocalOf { KanaSpacing() }
