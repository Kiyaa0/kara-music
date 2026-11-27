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
import android.widget.Toast
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kana.library.CustomPlaylist
import com.kana.library.Album
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
import com.kana.ui.components.SongRowItem
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.KawaiiBackground
import com.kana.ui.theme.stickerOutline
import com.kana.util.TimeFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    album: Album,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Int, Song) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onBackClick: () -> Unit,
    onArtistClick: (String) -> Unit = {},
    customPlaylists: List<CustomPlaylist> = emptyList(),
    onAddAlbumToPlaylist: (String, List<String>) -> Unit = { _, _ -> },
    onCreatePlaylist: (String) -> Unit = {},
    onSongOptions: (Song) -> Unit = {},
    onSwipeToQueue: (Song) -> Unit = {},
    isGlassEnabled: Boolean = false,
    isIndonesian: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val albumCoverUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri
    var coverBitmap by remember(albumCoverUri) { mutableStateOf<android.graphics.Bitmap?>(null) }
    val context = LocalContext.current

    val totalDurationMs = remember(album.songs) { album.songs.sumOf { it.durationMs } }
    val albumYear = remember(album.songs) {
        album.songs.firstNotNullOfOrNull { it.year.takeIf { y -> y.isNotBlank() } }
    }
    val formattedDuration = remember(totalDurationMs, isIndonesian) {
        TimeFormat.formatAlbumDuration(totalDurationMs, isIndonesian = isIndonesian)
    }
    val albumSongUris = remember(album.songs) { album.songs.map { it.mediaUri.toString() } }

    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val favoritePlaylist = remember(customPlaylists) {
        customPlaylists.find { it.name.equals("Favorit", ignoreCase = true) || it.name.equals("Favorites", ignoreCase = true) }
    }
    val isFavorited = remember(favoritePlaylist, albumSongUris) {
        favoritePlaylist != null && albumSongUris.isNotEmpty() && albumSongUris.all { favoritePlaylist.songUris.contains(it) }
    }

    fun toggleFavorite() {
        if (isFavorited) {
            favoritePlaylist?.let { pl ->
                val remainingUris = pl.songUris.filterNot { albumSongUris.contains(it) }
                onAddAlbumToPlaylist(pl.id, remainingUris)
                Toast.makeText(context, if (isIndonesian) "Dihapus dari Favorit" else "Removed from Favorites", Toast.LENGTH_SHORT).show()
            }
        } else {
            if (favoritePlaylist != null) {
                onAddAlbumToPlaylist(favoritePlaylist.id, albumSongUris)
                Toast.makeText(context, if (isIndonesian) "Album ditambahkan ke Favorit" else "Album added to Favorites", Toast.LENGTH_SHORT).show()
            } else {
                onCreatePlaylist("Favorit")
                Toast.makeText(context, if (isIndonesian) "Playlist Favorit dibuat" else "Favorites playlist created", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(albumCoverUri, thumbnailLoader, isGlassEnabled) {
        if (isGlassEnabled && albumCoverUri != null && thumbnailLoader != null) {
            coverBitmap = thumbnailLoader.loadThumbnail(albumCoverUri, 300)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (isKawaii) Modifier else Modifier.background(KanaTheme.colors.background))
    ) {
        if (isKawaii) {
            KawaiiBackground(showDots = true, modifier = Modifier.fillMaxSize()) {}
        } else if (isGlassEnabled) {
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
                                .then(if (isKawaii) Modifier.padding(end = 2.dp, bottom = 2.dp) else Modifier)
                                .then(
                                    when {
                                        isKawaii -> Modifier
                                            .size(40.dp)
                                            .stickerOutline(
                                                shape = CircleShape,
                                                fill = BerryPopTokens.Paper,
                                                strokeWidth = 2.dp,
                                                shadowOffset = 2.dp,
                                                outlineColor = BerryPopTokens.Ink,
                                                shadowColor = BerryPopTokens.Ink
                                            )
                                        backBtnBorder != null -> Modifier
                                            .border(backBtnBorder, CircleShape)
                                            .clip(CircleShape)
                                            .background(backBtnBg)
                                        else -> Modifier
                                            .clip(CircleShape)
                                            .background(backBtnBg)
                                    }
                                )
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_back),
                                contentDescription = "Back",
                                tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                                modifier = Modifier.size(if (isKawaii) 20.dp else 24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s16))

                    if (isKawaii) {
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .padding(bottom = BerryPopTokens.ShadowOffset, end = BerryPopTokens.ShadowOffset)
                                .stickerOutline(
                                    shape = RoundedCornerShape(BerryPopTokens.RadiusCover),
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = BerryPopTokens.StrokeWidth,
                                    shadowOffset = BerryPopTokens.ShadowOffset,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                        ) {
                            CoverArt(
                                artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                                thumbnailLoader = thumbnailLoader,
                                cornerRadius = 0.dp,
                                shadowElevation = 0.dp,
                                sizeDp = 280,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        CoverArt(
                            artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                            thumbnailLoader = thumbnailLoader,
                            cornerRadius = 20.dp,
                            shadowElevation = 16.dp,
                            sizeDp = 280,
                            modifier = Modifier.size(220.dp)
                        )
                    }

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

                    // Clickable Artist Name
                    Text(
                        text = album.artist,
                        style = KanaTheme.typography.titleItem.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = KanaTheme.colors.accent
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onArtistClick(album.artist) }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Metadata: Songs count · Total duration · Release year
                    val metaText = remember(album.songs, formattedDuration, albumYear, isIndonesian) {
                        buildString {
                            val count = album.songs.size
                            append("$count ${if (isIndonesian) "lagu" else if (count > 1) "songs" else "song"}")
                            if (formattedDuration.isNotBlank()) {
                                append(" · ")
                                append(formattedDuration)
                            }
                            if (albumYear != null) {
                                append(" · ")
                                append(albumYear)
                            }
                        }
                    }
                    Text(
                        text = metaText,
                        style = KanaTheme.typography.caption.copy(fontSize = 12.5.sp),
                        color = KanaTheme.colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s20))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s8),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isKawaii) {
                            Box(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .height(46.dp)
                                    .stickerOutline(
                                        shape = CircleShape,
                                        fill = BerryPopTokens.Accent,
                                        strokeWidth = BerryPopTokens.PillStrokeWidth,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                                    .clickable(onClick = onPlayAll),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_play),
                                        contentDescription = "Play Album",
                                        tint = BerryPopTokens.Paper,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Play",
                                        style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                        color = BerryPopTokens.Paper
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .height(46.dp)
                                    .stickerOutline(
                                        shape = CircleShape,
                                        fill = BerryPopTokens.Blush,
                                        strokeWidth = BerryPopTokens.PillStrokeWidth,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                                    .clickable(onClick = onShuffleAll),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_shuffle),
                                        contentDescription = "Shuffle Album",
                                        tint = BerryPopTokens.Ink,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle",
                                        style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                        color = BerryPopTokens.Ink
                                    )
                                }
                            }

                            IconButton(
                                onClick = { toggleFavorite() },
                                modifier = Modifier
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .size(46.dp)
                                    .stickerOutline(
                                        shape = CircleShape,
                                        fill = if (isFavorited) BerryPopTokens.Blush else BerryPopTokens.Paper,
                                        strokeWidth = BerryPopTokens.PillStrokeWidth,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                            ) {
                                Icon(
                                    painter = painterResource(id = if (isFavorited) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
                                    contentDescription = if (isFavorited) "Favorited" else "Favorite",
                                    tint = if (isFavorited) Color(0xFFE8334A) else BerryPopTokens.Ink,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = { showPlaylistPicker = true },
                                modifier = Modifier
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .size(46.dp)
                                    .stickerOutline(
                                        shape = CircleShape,
                                        fill = BerryPopTokens.Paper,
                                        strokeWidth = BerryPopTokens.PillStrokeWidth,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_playlist_add),
                                    contentDescription = "Add to Playlist",
                                    tint = BerryPopTokens.Ink,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = onPlayAll,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KanaTheme.colors.accent,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(percent = 50),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(46.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_play),
                                    contentDescription = "Play Album",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Play",
                                    style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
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
                                    .weight(1.15f)
                                    .height(46.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_shuffle),
                                    contentDescription = "Shuffle Album",
                                    tint = KanaTheme.colors.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Shuffle",
                                    style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
                                    color = KanaTheme.colors.onBackground
                                )
                            }

                            // Favorite Button - Tanpa border lingkaran, dipertegas di semua tema
                            IconButton(
                                onClick = { toggleFavorite() },
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = if (isFavorited) R.drawable.ic_favorite else R.drawable.ic_favorite_border),
                                    contentDescription = if (isFavorited) "Favorited" else "Favorite",
                                    tint = if (isFavorited) Color(0xFFEF4444) else KanaTheme.colors.onBackground,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // Add All to Playlist Button
                            IconButton(
                                onClick = { showPlaylistPicker = true },
                                modifier = Modifier
                                    .size(46.dp)
                                    .border(shuffleBorder, CircleShape)
                                    .clip(CircleShape)
                                    .background(shuffleBg)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_playlist_add),
                                    contentDescription = "Add to Playlist",
                                    tint = KanaTheme.colors.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(KanaTheme.spacing.s24))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isKawaii) 1.5.dp else 0.5.dp)
                            .background(
                                when {
                                    isKawaii -> BerryPopTokens.Ink.copy(alpha = 0.22f)
                                    isGlassEnabled -> if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)
                                    else -> KanaTheme.colors.outline
                                }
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
    
        if (showPlaylistPicker) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showPlaylistPicker = false },
                sheetState = sheetState,
                containerColor = if (isKawaii) BerryPopTokens.Paper else KanaTheme.colors.surface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 32.dp, top = 8.dp)
                ) {
                    Text(
                        text = if (isIndonesian) "Tambahkan Album ke Playlist" else "Add Album to Playlist",
                        style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
                        color = KanaTheme.colors.onBackground
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPlaylistPicker = false
                                showCreatePlaylistDialog = true
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_add),
                                contentDescription = null,
                                tint = KanaTheme.colors.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = if (isIndonesian) "Buat Playlist Baru" else "Create New Playlist",
                            style = KanaTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                            color = KanaTheme.colors.accent
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)
                    ) {
                        items(customPlaylists) { pl ->
                            val containsAll = albumSongUris.isNotEmpty() && albumSongUris.all { pl.songUris.contains(it) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddAlbumToPlaylist(pl.id, albumSongUris)
                                        showPlaylistPicker = false
                                        Toast.makeText(
                                            context,
                                            if (isIndonesian) "Album ditambahkan ke ${pl.name}" else "Album added to ${pl.name}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(KanaTheme.colors.surfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_playlist),
                                        contentDescription = null,
                                        tint = if (containsAll) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                                        color = KanaTheme.colors.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pl.songUris.size} ${if (isIndonesian) "lagu" else "songs"}",
                                        style = KanaTheme.typography.caption,
                                        color = KanaTheme.colors.onSurfaceVariant
                                    )
                                }
                                if (containsAll) {
                                    Text(
                                        text = if (isIndonesian) "Ditambahkan" else "Added",
                                        style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = KanaTheme.colors.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCreatePlaylistDialog) {
            AlertDialog(
                onDismissRequest = {
                    showCreatePlaylistDialog = false
                    newPlaylistName = ""
                },
                title = { Text(if (isIndonesian) "Playlist Baru" else "New Playlist") },
                text = {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text(if (isIndonesian) "Nama Playlist" else "Playlist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val trimmed = newPlaylistName.trim()
                            if (trimmed.isNotBlank()) {
                                onCreatePlaylist(trimmed)
                                showCreatePlaylistDialog = false
                                newPlaylistName = ""
                                Toast.makeText(context, if (isIndonesian) "Playlist dibuat" else "Playlist created", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                    ) {
                        Text(if (isIndonesian) "Buat" else "Create", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showCreatePlaylistDialog = false
                        newPlaylistName = ""
                    }) {
                        Text(if (isIndonesian) "Batal" else "Cancel", color = KanaTheme.colors.onSurfaceVariant)
                    }
                }
            )
        }
    }
}
