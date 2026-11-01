package com.kana.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kana.ui.theme.KanaTheme

@Composable
fun TransportButton(
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    targetSize: Dp = 56.dp,
    iconSize: Dp = 32.dp,
    contentDescription: String? = null,
    hasCircularDisc: Boolean = false,
    isPrimary: Boolean = false,
    containerColor: Color? = null,
    containerBrush: Brush? = null,
    contentColor: Color? = null,
    glassBorder: BorderStroke? = null,
    elevation: Dp? = null,
    spotColor: Color = Color.Black
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1.0f,
        animationSpec = tween(durationMillis = 100),
        label = "TransportButtonScale"
    )

    val resolvedContainerColor = containerColor ?: when {
        !hasCircularDisc -> Color.Transparent
        isPrimary -> KanaTheme.colors.accent
        else -> KanaTheme.colors.accent.copy(alpha = 0.16f)
    }

    val resolvedContentColor = contentColor ?: when {
        hasCircularDisc && isPrimary -> Color.White
        else -> KanaTheme.colors.accent
    }

    val discModifier = if (hasCircularDisc) {
        val shadowMod = if (elevation != null) {
            Modifier.shadow(elevation = elevation, shape = CircleShape, spotColor = spotColor, ambientColor = spotColor)
        } else if (isPrimary) {
            Modifier.shadow(elevation = 6.dp, shape = CircleShape)
        } else {
            Modifier
        }

        val backgroundMod = if (containerBrush != null) {
            Modifier.background(containerBrush)
        } else {
            Modifier.background(resolvedContainerColor)
        }

        val borderMod = if (glassBorder != null) {
            Modifier.border(glassBorder, CircleShape)
        } else {
            Modifier
        }

        shadowMod
            .clip(CircleShape)
            .then(backgroundMod)
            .then(borderMod)
    } else {
        Modifier
    }

    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .size(targetSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(discModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = resolvedContentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}
