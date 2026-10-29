package com.kana.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.ThumbnailLoader
import com.kana.ui.theme.KanaTheme

@Composable
fun MiniPlayer(
    title: String?,
    artist: String?,
    artworkUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    isPlaying: Boolean,
    progressFraction: Float = 0f,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
    isGlassEnabled: Boolean = false,
    songAccent: Color = KanaTheme.colors.accent,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(22.dp)
    val isLight = KanaTheme.colors.isLight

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
                        Color.White.copy(alpha = 0.30f),
                        songAccent.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.08f)
                    )
                }
            ),
            shape = cardShape
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isGlassEnabled) 14.dp else 6.dp,
                shape = cardShape,
                ambientColor = if (isGlassEnabled) songAccent.copy(alpha = 0.30f) else Color.Black,
                spotColor = if (isGlassEnabled) songAccent.copy(alpha = 0.40f) else Color.Black
            )
            .clip(cardShape)
            .then(glassBorderModifier)
            .background(
                if (isGlassEnabled) {
                    if (isLight) {
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.80f),
                                Color.White.copy(alpha = 0.68f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF181B28).copy(alpha = 0.76f),
                                Color(0xFF0F1018).copy(alpha = 0.68f)
                            )
                        )
                    }
                } else {
                    SolidColor(KanaTheme.colors.surfaceElevated.copy(alpha = 0.96f))
                }
            )
            .clickable(onClick = onClick)
    ) {
        // Authentic cut-glass top highlight bevel
        if (isGlassEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isLight) 0.60f else 0.30f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoverArt(
                artworkUri = artworkUri,
                thumbnailLoader = thumbnailLoader,
                cornerRadius = 14.dp,
                sizeDp = 48,
                modifier = Modifier.size(46.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title ?: "Unknown Track",
                    style = KanaTheme.typography.titleItem,
                    color = KanaTheme.colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = artist ?: "Unknown Artist",
                    style = KanaTheme.typography.body,
                    color = KanaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            TransportButton(
                iconRes = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
                onClick = onPlayPause,
                targetSize = 44.dp,
                iconSize = 26.dp,
                hasCircularDisc = false,
                contentColor = if (isGlassEnabled) songAccent else KanaTheme.colors.onBackground,
                contentDescription = if (isPlaying) "Pause" else "Play"
            )

            Spacer(modifier = Modifier.width(2.dp))

            TransportButton(
                iconRes = R.drawable.ic_skip_next,
                onClick = onNext,
                targetSize = 44.dp,
                iconSize = 26.dp,
                hasCircularDisc = false,
                contentColor = if (isGlassEnabled) songAccent else KanaTheme.colors.onBackground,
                contentDescription = "Next"
            )
        }

        // Progress line neatly contained inside card
        if (progressFraction > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(fraction = progressFraction.coerceIn(0f, 1f))
                    .height(2.5.dp)
                    .background(if (isGlassEnabled) songAccent else KanaTheme.colors.accent)
            )
        }
    }
}
