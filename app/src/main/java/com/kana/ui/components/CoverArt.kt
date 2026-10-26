package com.kana.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.ThumbnailLoader
import com.kana.ui.theme.KanaTheme

@Composable
fun CoverArt(
    artworkUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    shadowElevation: Dp = 0.dp,
    sizeDp: Int = 160
) {
    var bitmap by remember(artworkUri) {
        mutableStateOf(thumbnailLoader?.getCachedThumbnail(artworkUri, sizeDp))
    }

    LaunchedEffect(artworkUri) {
        if (artworkUri != null && thumbnailLoader != null) {
            val cached = thumbnailLoader.getCachedThumbnail(artworkUri, sizeDp)
            if (cached != null) {
                bitmap = cached
            } else if (!thumbnailLoader.isFailed(artworkUri, sizeDp)) {
                bitmap = thumbnailLoader.loadThumbnail(artworkUri, sizeDp)
            } else {
                bitmap = null
            }
        } else {
            bitmap = null
        }
    }

    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(shadowElevation, shape)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(KanaTheme.colors.surfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = "Cover Art",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_music_note),
                contentDescription = "Cover Art Placeholder",
                tint = KanaTheme.colors.accent.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxSize(0.4f)
            )
        }
    }
}
