package com.kana.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.Album
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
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
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KanaTheme.colors.background)
    ) {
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
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(KanaTheme.colors.surfaceElevated)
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
                                contentColor = KanaTheme.colors.background
                            ),
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_play),
                                contentDescription = "Play Album",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(KanaTheme.spacing.s8))
                            Text(
                                text = "Play",
                                style = KanaTheme.typography.titleItem
                            )
                        }

                        OutlinedButton(
                            onClick = onShuffleAll,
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
                            .background(KanaTheme.colors.outline)
                    )
                }
            }

            // Track List
            itemsIndexed(album.songs) { index, song ->
                val isPlayingThis = song.mediaUri == currentPlayingUri

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { onSongClick(index, song) }
                        .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${index + 1}",
                        style = KanaTheme.typography.body,
                        color = if (isPlayingThis) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                        modifier = Modifier.width(32.dp)
                    )

                    Spacer(modifier = Modifier.width(KanaTheme.spacing.s8))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = KanaTheme.typography.titleItem,
                            color = if (isPlayingThis) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = song.artist,
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(KanaTheme.spacing.s8))

                    Text(
                        text = TimeFormat.formatMs(song.durationMs),
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
