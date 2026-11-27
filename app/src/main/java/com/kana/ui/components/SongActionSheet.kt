package com.kana.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.CustomPlaylist
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.KanaTheme
import com.kana.util.TimeFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionSheet(
    song: Song?,
    customPlaylists: List<CustomPlaylist> = emptyList(),
    currentPlaylistId: String? = null,
    thumbnailLoader: ThumbnailLoader?,
    onDismissRequest: () -> Unit,
    onAddToQueue: (Song) -> Unit,
    onPlayNext: (Song) -> Unit = {},
    onAddSongToPlaylist: (String, String) -> Unit,
    onRemoveSongFromPlaylist: (String, String) -> Unit,
    onCreatePlaylist: (String) -> Unit = {},
    onOpenTagEditor: (Song) -> Unit = {}
) {
    if (song == null) return

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val isInCurrentPlaylist = remember(song, currentPlaylistId, customPlaylists) {
        if (currentPlaylistId == null) false
        else {
            val pl = customPlaylists.find { it.id == currentPlaylistId }
            pl?.songUris?.contains(song.mediaUri.toString()) == true
        }
    }

    // List of playlists that contain this song
    val containingPlaylists = remember(song, customPlaylists) {
        val uriStr = song.mediaUri.toString()
        customPlaylists.filter { it.songUris.contains(uriStr) }
    }

    val favoritePlaylist = remember(customPlaylists) {
        customPlaylists.find { it.name.equals("Favorit", ignoreCase = true) || it.name.equals("Favorites", ignoreCase = true) }
    }
    val isSongFavorited = remember(song, favoritePlaylist) {
        val uriStr = song.mediaUri.toString()
        favoritePlaylist?.songUris?.contains(uriStr) == true
    }

    val toggleFavorite: () -> Unit = {
        val uriStr = song.mediaUri.toString()
        if (isSongFavorited) {
            favoritePlaylist?.id?.let { onRemoveSongFromPlaylist(it, uriStr) }
            Toast.makeText(context, "\"${song.title}\" dihapus dari Favorit", Toast.LENGTH_SHORT).show()
        } else {
            if (favoritePlaylist != null) {
                onAddSongToPlaylist(favoritePlaylist.id, uriStr)
            } else {
                onCreatePlaylist("Favorit")
            }
            Toast.makeText(context, "\"${song.title}\" ditambahkan ke Favorit", Toast.LENGTH_SHORT).show()
        }
    }

    val addedToQueueMsg = stringResource(R.string.added_to_queue, song.title)
    val playedNextMsg = stringResource(R.string.played_next, song.title)
    val removedFromPlaylistMsg = stringResource(R.string.removed_from_playlist)
    val shareMockupMsg = stringResource(R.string.share_mockup_msg, song.title, song.artist)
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
            // Song Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    artworkUri = song.artworkUri ?: song.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 12.dp,
                    sizeDp = 56,
                    modifier = Modifier
                        .size(56.dp)
                        .then(if (isKawaii) Modifier.border(2.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp)) else Modifier)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 17.sp),
                        color = KanaTheme.colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${song.artist} · ${song.album}",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = TimeFormat.formatMs(song.durationMs),
                        style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                        color = KanaTheme.colors.accent
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = { toggleFavorite() },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        painter = painterResource(id = if (isSongFavorited) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
                        contentDescription = if (isSongFavorited) "Hapus dari Favorit" else "Tambah ke Favorit",
                        tint = if (isSongFavorited) Color(0xFFEF4444) else KanaTheme.colors.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(if (isKawaii) 1.dp else 0.5.dp)
                    .background(
                        if (isKawaii) BerryPopTokens.Ink.copy(alpha = 0.16f)
                        else KanaTheme.colors.outline
                    )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action Items
            // 1. Tambahkan ke Antrian
            ActionRowItem(
                iconRes = R.drawable.ic_queue,
                title = stringResource(id = R.string.add_to_queue),
                iconTint = KanaTheme.colors.accent,
                onClick = {
                    onAddToQueue(song)
                    Toast.makeText(
                        context,
                        addedToQueueMsg,
                        Toast.LENGTH_SHORT
                    ).show()
                    onDismissRequest()
                }
            )

            // 2. Putar Berikutnya
            ActionRowItem(
                iconRes = R.drawable.ic_skip_next,
                title = stringResource(id = R.string.play_next),
                iconTint = KanaTheme.colors.accent,
                onClick = {
                    onPlayNext(song)
                    Toast.makeText(
                        context,
                        playedNextMsg,
                        Toast.LENGTH_SHORT
                    ).show()
                    onDismissRequest()
                }
            )

            // 3. Tambahkan ke / Hapus dari Favorit (Single Track)
            ActionRowItem(
                iconRes = if (isSongFavorited) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
                title = if (isSongFavorited) "Hapus dari Favorit" else "Tambah ke Favorit",
                iconTint = if (isSongFavorited) Color(0xFFEF4444) else KanaTheme.colors.accent,
                onClick = {
                    toggleFavorite()
                    onDismissRequest()
                }
            )

            // 3. Tambahkan ke Playlist / Hapus dari Playlist
            if (isInCurrentPlaylist && currentPlaylistId != null) {
                // When opened inside a playlist where this song exists: show "Hapus dari Playlist"
                ActionRowItem(
                    iconRes = R.drawable.ic_delete,
                    title = stringResource(id = R.string.remove_from_playlist),
                    iconTint = Color(0xFFEF4444),
                    onClick = {
                        onRemoveSongFromPlaylist(currentPlaylistId, song.mediaUri.toString())
                        Toast.makeText(
                            context,
                            removedFromPlaylistMsg,
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismissRequest()
                    }
                )
            } else {
                // If song already exists in some playlists, show playlist management
                ActionRowItem(
                    iconRes = R.drawable.ic_playlist,
                    title = if (containingPlaylists.isNotEmpty()) {
                        "Kelola / Tambahkan ke Playlist (${containingPlaylists.size})"
                    } else {
                        stringResource(id = R.string.add_to_playlist)
                    },
                    iconTint = KanaTheme.colors.accent,
                    onClick = {
                        showPlaylistPicker = true
                    }
                )
            }

            // 4. Bagikan (Mockup / Intent)
            ActionRowItem(
                iconRes = R.drawable.ic_share,
                title = stringResource(id = R.string.share),
                iconTint = KanaTheme.colors.accent,
                onClick = {
                    try {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, song.title)
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Mendengarkan \"${song.title}\" oleh ${song.artist} di Kana Music"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Musik"))
                    } catch (e: Exception) {
                        Toast.makeText(
                            context,
                            shareMockupMsg,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    onDismissRequest()
                }
            )

            // 5. Edit Tag & Cover Art
            ActionRowItem(
                iconRes = R.drawable.ic_edit,
                title = "Edit Tag & Cover Art",
                iconTint = KanaTheme.colors.accent,
                onClick = {
                    val targetSong = song
                    onDismissRequest()
                    onOpenTagEditor(targetSong)
                }
            )
        }
    }

    // Playlist Picker Dialog / Sub-modal
    if (showPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
            title = {
                Text(
                    text = stringResource(id = R.string.select_playlist),
                    style = KanaTheme.typography.titleNowPlaying,
                    color = KanaTheme.colors.onBackground
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    // Create New Playlist button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showPlaylistPicker = false
                                showCreatePlaylistDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_add),
                                contentDescription = null,
                                tint = KanaTheme.colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(id = R.string.create_playlist),
                            style = KanaTheme.typography.titleItem,
                            color = KanaTheme.colors.accent
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (customPlaylists.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.empty_playlist),
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(240.dp)) {
                            items(customPlaylists) { pl ->
                                val containsThisSong = pl.songUris.contains(song.mediaUri.toString())
                                val addedToPlaylistMsg = stringResource(R.string.added_to_playlist, pl.name)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (containsThisSong) {
                                                onRemoveSongFromPlaylist(pl.id, song.mediaUri.toString())
                                                Toast.makeText(
                                                    context,
                                                    "Dihapus dari ${pl.name}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                onAddSongToPlaylist(pl.id, song.mediaUri.toString())
                                                Toast.makeText(
                                                    context,
                                                    addedToPlaylistMsg,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            showPlaylistPicker = false
                                            onDismissRequest()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = KanaTheme.typography.titleItem,
                                            color = KanaTheme.colors.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${pl.songUris.size} lagu",
                                            style = KanaTheme.typography.caption,
                                            color = KanaTheme.colors.onSurfaceVariant
                                        )
                                    }

                                    if (containsThisSong) {
                                        Text(
                                            text = "Hapus",
                                            style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                                            color = Color(0xFFEF4444)
                                        )
                                    } else {
                                        Text(
                                            text = "+ Tambah",
                                            style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                                            color = KanaTheme.colors.accent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPlaylistPicker = false }) {
                    Text(text = stringResource(id = R.string.cancel), color = KanaTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surfaceElevated,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Create New Playlist Dialog
    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.create_playlist),
                    style = KanaTheme.typography.titleNowPlaying,
                    color = KanaTheme.colors.onBackground
                )
            },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text(stringResource(id = R.string.playlist_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName.trim())
                            Toast.makeText(context, "Daftar putar dibuat", Toast.LENGTH_SHORT).show()
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                            onDismissRequest()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                ) {
                    Text(text = stringResource(id = R.string.create), color = KanaTheme.colors.background)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(text = stringResource(id = R.string.cancel), color = KanaTheme.colors.onSurfaceVariant)
                }
            },
            containerColor = if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surfaceElevated,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun ActionRowItem(
    iconRes: Int,
    title: String,
    iconTint: Color,
    onClick: () -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isKawaii && iconTint == Color(0xFFEF4444) -> Color(0xFFEF4444).copy(alpha = 0.14f)
                        isKawaii -> BerryPopTokens.Blush
                        else -> iconTint.copy(alpha = 0.12f)
                    }
                )
                .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                tint = if (isKawaii && iconTint != Color(0xFFEF4444)) BerryPopTokens.Ink else iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = title,
            style = KanaTheme.typography.titleItem.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
            color = KanaTheme.colors.onBackground,
            modifier = Modifier.weight(1f)
        )
    }
}
