package com.kana.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.Album
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
import com.kana.ui.components.SongRowItem
import com.kana.ui.theme.KanaTheme
import com.kana.util.TimeFormat

@Composable
fun AlbumDetailScreen(
    album: Album,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Int, Song) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onBackClick: () -> Unit,
    onSongOptions: (Song) -> Unit = {},
    onSwipeToQueue: (Song) -> Unit = {},
    isGlassEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    val isLight = KanaTheme.colors.isLight
    val albumCoverUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri
    var coverBitmap by remember(albumCoverUri) { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(albumCoverUri, thumbnailLoader, isGlassEnabled) {
        if (isGlassEnabled && albumCoverUri != null && thumbnailLoader != null) {
            coverBitmap = thumbnailLoader.loadThumbnail(albumCoverUri, 300)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KanaTheme.colors.background)
    ) {
        if (isGlassEnabled) {
            // 1. Base Gradient
            val baseTop = if (isLight) Color(0xFFF7F8FD) else Color(0xFF10121D)
            val baseBottom = if (isLight) Color(0xFFE9EDF5) else Color(0xFF06070B)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(baseTop, baseBottom)))
            )

            // 2. Cover Art Background (80% opacity, blurred)
            if (coverBitmap != null) {
                Image(
                    bitmap = coverBitmap!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = 0.80f
                            scaleX = 1.15f
                            scaleY = 1.15f
                        }
                        .blur(26.dp)
                )
            }

            // 3. Theme overlay 60%
            val themeOverlayColor = if (isLight) {
                Color.White.copy(alpha = 0.60f)
            } else {
                Color(0xFF0F111A).copy(alpha = 0.60f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(themeOverlayColor)
            )

            // 4. Ambient Aurora & Diffuse Glow (Pendaran warna ambient dari sudut atas, memudar halus ke dasar gelap sesuai referensi)
            val albumAccent = KanaTheme.colors.accent
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to albumAccent.copy(alpha = if (isLight) 0.30f else 0.40f),
                                0.32f to albumAccent.copy(alpha = if (isLight) 0.16f else 0.22f),
                                0.62f to albumAccent.copy(alpha = if (isLight) 0.04f else 0.06f),
                                1.00f to Color.Transparent
                            )
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                albumAccent.copy(alpha = if (isLight) 0.24f else 0.34f),
                                albumAccent.copy(alpha = if (isLight) 0.08f else 0.12f),
                                Color.Transparent
                            ),
                            radius = 1600f,
                            center = Offset(200f, 250f)
                        )
                    )
            )

            // 5. Bottom Grounding Scrim (Menjaga area bawah tetap gelap pekat & bersih seperti referensi)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.82f to (if (isLight) Color(0xFFE9EDF5).copy(alpha = 0.35f) else Color(0xFF07080C).copy(alpha = 0.50f)),
                                1.00f to (if (isLight) Color(0xFFE9EDF5).copy(alpha = 0.65f) else Color(0xFF07080C).copy(alpha = 0.75f))
                            )
                        )
                    )
            )

            // 6. Frosted Glass Diagonal Specular Sheen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = if (isLight) 0.20f else 0.08f),
                                0.20f to Color.White.copy(alpha = if (isLight) 0.08f else 0.03f),
                                0.45f to Color.Transparent,
                                0.70f to Color.White.copy(alpha = if (isLight) 0.05f else 0.02f),
                                1.00f to Color.Transparent
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(1000f, 1500f)
                        )
                    )
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
        ) {
            // Hero Album Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val backBtnBg = if (isGlassEnabled) {
                            if (isLight) Color.White.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.15f)
                        } else {
                            KanaTheme.colors.surfaceElevated
                        }
                        val backBtnBorder = if (isGlassEnabled) {
                            BorderStroke(1.dp, if (isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.20f))
                        } else null

                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .then(
                                    if (backBtnBorder != null) Modifier.border(backBtnBorder, CircleShape) else Modifier
                                )
                                .clip(CircleShape)
                                .background(backBtnBg)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_back),
                                contentDescription = "Back",
                                tint = KanaTheme.colors.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s16))

                    CoverArt(
                        artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                        thumbnailLoader = thumbnailLoader,
                        cornerRadius = 20.dp,
                        shadowElevation = 16.dp,
                        sizeDp = 280,
                        modifier = Modifier.size(220.dp)
                    )

                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

                    Text(
                        text = album.title,
                        style = KanaTheme.typography.titleScreen,
                        color = KanaTheme.colors.onBackground,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s4))
                    Text(
                        text = "${album.artist} · ${album.songs.size} ${if (album.songs.size > 1) "songs" else "song"}",
                        style = KanaTheme.typography.body,
                        color = KanaTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s12),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onPlayAll,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KanaTheme.colors.accent,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_play),
                                contentDescription = "Play Album",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(KanaTheme.spacing.s8))
                            Text(
                                text = "Play",
                                style = KanaTheme.typography.titleItem,
                                color = Color.White
                            )
                        }

                        val shuffleBg = if (isGlassEnabled) {
                            if (isLight) Color.White.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.10f)
                        } else Color.Transparent
                        val shuffleBorder = BorderStroke(
                            1.dp,
                            if (isGlassEnabled) {
                                if (isLight) Color.White.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.25f)
                            } else KanaTheme.colors.outline
                        )

                        OutlinedButton(
                            onClick = onShuffleAll,
                            border = shuffleBorder,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = shuffleBg
                            ),
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_shuffle),
                                contentDescription = "Shuffle Album",
                                tint = KanaTheme.colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(KanaTheme.spacing.s8))
                            Text(
                                text = "Shuffle",
                                style = KanaTheme.typography.titleItem,
                                color = KanaTheme.colors.onBackground
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(
                                if (isGlassEnabled) {
                                    if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
                                } else KanaTheme.colors.outline
                            )
                    )
                }
            }

            // Track List
            itemsIndexed(album.songs) { index, song ->
                val isPlayingThis = song.mediaUri == currentPlayingUri

                SongRowItem(
                    song = song,
                    isPlaying = isPlayingThis,
                    thumbnailLoader = thumbnailLoader,
                    trackNumber = index + 1,
                    showCover = false,
                    onClick = { onSongClick(index, song) },
                    onLongClick = { onSongOptions(song) },
                    onOptionsClick = { onSongOptions(song) },
                    onSwipeToQueue = { onSwipeToQueue(song) },
                    modifier = Modifier.padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
                )
            }
        }
    }
}
