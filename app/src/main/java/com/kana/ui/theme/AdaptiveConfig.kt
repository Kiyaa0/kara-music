package com.kana.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Nilai konstanta blur untuk Mode Adaptive (DESIGN.md §5.2).
 * Rentang yang diizinkan 75-80. 100% = 100.dp.
 */
const val ADAPTIVE_BLUR_PERCENT: Int = 78

val ADAPTIVE_BLUR_DP: Dp = ADAPTIVE_BLUR_PERCENT.dp
