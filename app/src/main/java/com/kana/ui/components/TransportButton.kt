package com.kana.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
    contentColor: Color? = null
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
        isPrimary -> KanaTheme.colors.onBackground
        else -> KanaTheme.colors.onBackground.copy(alpha = 0.12f)
    }

    val resolvedContentColor = contentColor ?: when {
        hasCircularDisc && isPrimary -> KanaTheme.colors.background
        else -> KanaTheme.colors.onBackground
    }

    val discModifier = if (hasCircularDisc) {
        val shadowMod = if (isPrimary) {
            Modifier.shadow(elevation = 6.dp, shape = CircleShape)
        } else {
            Modifier
        }
        shadowMod
            .clip(CircleShape)
            .background(resolvedContainerColor)
    } else {
        Modifier
    }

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
                onClick = onClick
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
