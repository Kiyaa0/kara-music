package com.kana.ui.components

import android.net.Uri
import androidx.compose.foundation.background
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
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(shape)
            .background(KanaTheme.colors.surfaceElevated.copy(alpha = 0.94f))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoverArt(
                artworkUri = artworkUri,
                thumbnailLoader = thumbnailLoader,
                cornerRadius = 8.dp,
                sizeDp = 48,
                modifier = Modifier.size(48.dp)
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
                targetSize = 48.dp,
                iconSize = 28.dp,
                contentDescription = if (isPlaying) "Pause" else "Play"
            )

            TransportButton(
                iconRes = R.drawable.ic_skip_next,
                onClick = onNext,
                targetSize = 48.dp,
                iconSize = 28.dp,
                contentDescription = "Next"
            )
        }

        // Bottom progress line
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(fraction = progressFraction.coerceIn(0f, 1f))
                .height(2.dp)
                .background(KanaTheme.colors.accent)
        )
    }
}
