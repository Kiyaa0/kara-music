package com.kana.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.ui.theme.KanaTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

enum class MainNavTab(val titleRes: Int, val iconRes: Int) {
    HOME(R.string.home, R.drawable.ic_home),
    LIBRARY(R.string.library, R.drawable.ic_library),
    SEARCH(R.string.search, R.drawable.ic_search),
    EQUALIZER(R.string.equalizer, R.drawable.ic_equalizer),
    SETTINGS(R.string.settings, R.drawable.ic_settings);

    companion object {
        val LISTEN_NOW = HOME
        val ALBUMS = LIBRARY
        val SONGS_SEARCH = SEARCH
    }
}

@Composable
fun KanaBottomNav(
    selectedTab: MainNavTab,
    onTabSelected: (MainNavTab) -> Unit,
    onTabReselected: ((MainNavTab) -> Unit)? = null,
    isGlassEnabled: Boolean = false,
    songAccent: Color = KanaTheme.colors.accent,
    modifier: Modifier = Modifier
) {
    val navShape = RoundedCornerShape(30.dp)
    val haptic = LocalHapticFeedback.current
    val isLight = KanaTheme.colors.isLight

    // Glass dynamic border brush
    val glassBorderModifier = if (isGlassEnabled) {
        Modifier.border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = if (isLight) {
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        songAccent.copy(alpha = 0.35f),
                        Color.White.copy(alpha = 0.25f)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        songAccent.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.08f)
                    )
                }
            ),
            shape = navShape
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .shadow(
                elevation = if (isGlassEnabled) 16.dp else 12.dp,
                shape = navShape,
                ambientColor = if (isGlassEnabled) songAccent.copy(alpha = 0.35f) else Color.Black,
                spotColor = if (isGlassEnabled) songAccent.copy(alpha = 0.45f) else Color.Black
            )
            .clip(navShape)
            .then(glassBorderModifier)
            .background(
                if (isGlassEnabled) {
                    if (isLight) {
                        Color.White.copy(alpha = 0.76f)
                    } else {
                        Color(0xFF131520).copy(alpha = 0.70f)
                    }
                } else {
                    if (isLight) {
                        KanaTheme.colors.surface.copy(alpha = 0.96f)
                    } else {
                        KanaTheme.colors.surfaceElevated.copy(alpha = 0.96f)
                    }
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val activeTabColor = if (isGlassEnabled) songAccent else KanaTheme.colors.accent
                val inactiveTabColor = if (isGlassEnabled) {
                    if (isLight) Color(0xFF5A6075).copy(alpha = 0.65f) else Color(0xFF9DA4B9).copy(alpha = 0.60f)
                } else {
                    KanaTheme.colors.accent.copy(alpha = 0.48f)
                }

                val animatedTint by animateColorAsState(
                    targetValue = if (isSelected) activeTabColor else inactiveTabColor,
                    animationSpec = tween(durationMillis = 160),
                    label = "NavTabTint"
                )
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val itemScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.88f else 1.0f,
                    animationSpec = tween(durationMillis = 80),
                    label = "NavItemScale"
                )
                val tabScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.06f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "NavTabSelectionScale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = itemScale * tabScale
                            scaleY = itemScale * tabScale
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isSelected) {
                                    onTabReselected?.invoke(tab)
                                } else {
                                    onTabSelected(tab)
                                }
                            }
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = tab.iconRes),
                        contentDescription = stringResource(id = tab.titleRes),
                        tint = animatedTint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(id = tab.titleRes),
                        style = KanaTheme.typography.caption.copy(
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = animatedTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
