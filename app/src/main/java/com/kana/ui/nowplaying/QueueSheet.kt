package com.kana.ui.nowplaying

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import com.kana.R
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline
import com.kana.util.TimeFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    queue: List<Song>,
    currentPlayingIndex: Int,
    thumbnailLoader: ThumbnailLoader?,
    activePlaylistName: String? = null,
    onSongClick: (Int, Song) -> Unit,
    onMoveItem: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onRemoveItem: ((index: Int) -> Unit)? = null,
    onClearQueue: (() -> Unit)? = null,
    onSongOptions: (Song) -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isKawaii = KanaTheme.isKawaiiPop

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(id = R.string.up_next),
                        style = KanaTheme.typography.titleScreen,
                        color = KanaTheme.colors.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val queueSubtitle = buildString {
                        append("${queue.size} lagu")
                        if (activePlaylistName != null) {
                            append(" · ")
                            append(activePlaylistName)
                        }
                    }
                    Text(
                        text = queueSubtitle,
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.accent
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (queue.size > 1 && onClearQueue != null) {
                        IconButton(
                            onClick = onClearQueue,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_delete),
                                contentDescription = "Bersihkan Antrean",
                                tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.75f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = if (isKawaii) {
                            Modifier
                                .size(36.dp)
                                .padding(bottom = 2.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = CircleShape,
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 2.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        } else Modifier
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                            contentDescription = "Close",
                            tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Queue List
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                itemsIndexed(
                    items = queue,
                    key = { index, song -> "${song.id}_$index" },
                    contentType = { _, _ -> "queue_item" }
                ) { index, song ->
                    val isCurrent = index == currentPlayingIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clickable { onSongClick(index, song) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(
                            artworkUri = song.artworkUri ?: song.mediaUri,
                            thumbnailLoader = thumbnailLoader,
                            cornerRadius = if (isKawaii) 10.dp else 8.dp,
                            sizeDp = 48,
                            modifier = Modifier
                                .size(48.dp)
                                .then(
                                    if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp))
                                    else Modifier
                                )
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isCurrent) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_equalizer),
                                        contentDescription = "Playing",
                                        tint = KanaTheme.colors.accent,
                                        modifier = Modifier
                                            .size(13.dp)
                                            .padding(end = 4.dp)
                                    )
                                }
                                Text(
                                    text = song.title,
                                    style = KanaTheme.typography.titleItem,
                                    color = if (isCurrent) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${song.artist} · ${song.album}",
                                style = KanaTheme.typography.body,
                                color = KanaTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // Move Up Button
                        if (onMoveItem != null && index > 0) {
                            IconButton(
                                onClick = { onMoveItem(index, index - 1) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                                    contentDescription = "Pindah ke Atas",
                                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.70f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer { rotationZ = 180f }
                                )
                            }
                        }

                        // Move Down Button
                        if (onMoveItem != null && index < queue.lastIndex) {
                            IconButton(
                                onClick = { onMoveItem(index, index + 1) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_keyboard_arrow_down),
                                    contentDescription = "Pindah ke Bawah",
                                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.70f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Remove from Queue Button
                        if (onRemoveItem != null && queue.size > 1) {
                            IconButton(
                                onClick = { onRemoveItem(index) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_close),
                                    contentDescription = "Hapus dari Antrean",
                                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.60f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Options - Dipertegas di semua tema
                        IconButton(
                            onClick = { onSongOptions(song) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_more_vert),
                                contentDescription = "Opsi Lagu",
                                tint = KanaTheme.colors.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
