package com.kana.ui.library

import android.net.Uri
import kotlin.math.roundToInt
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kana.R
import com.kana.library.Album
import com.kana.library.CustomPlaylist
import com.kana.library.GenreHelper
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
import com.kana.ui.components.MainNavTab
import com.kana.ui.theme.KanaTheme
import com.kana.util.TimeFormat

sealed class LibrarySubView {
    object Root : LibrarySubView()
    object Playlists : LibrarySubView()
    object Artists : LibrarySubView()
    object Albums : LibrarySubView()
    object Genres : LibrarySubView()
    object Folders : LibrarySubView()
    data class PlaylistDetail(val playlist: CustomPlaylist) : LibrarySubView()
    data class ArtistDetail(val artistName: String) : LibrarySubView()
    data class GenreDetail(val genreName: String) : LibrarySubView()
    data class FolderDetail(val folderName: String) : LibrarySubView()
}

@Composable
fun LibraryScreen(
    currentTab: MainNavTab,
    songs: List<Song>,
    albums: List<Album>,
    customPlaylists: List<CustomPlaylist> = emptyList(),
    recentlyPlayedSongs: List<Song> = emptyList(),
    mostPlayedSongs: List<Song> = emptyList(),
    isLoading: Boolean,
    hasPermission: Boolean,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onRequestPermission: () -> Unit,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onNavigateToTab: (MainNavTab) -> Unit,
    onPlaySongList: (List<Song>, Int) -> Unit = { list, idx -> onSongClick(list[idx]) },
    onCreatePlaylist: (String) -> Unit = {},
    onDeletePlaylist: (String) -> Unit = {},
    onAddSongToPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveSongFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var librarySubView by remember { mutableStateOf<LibrarySubView>(LibrarySubView.Root) }

    // Intercept back navigation when browsing inside Library sub-views
    BackHandler(enabled = librarySubView != LibrarySubView.Root) {
        librarySubView = when (librarySubView) {
            is LibrarySubView.PlaylistDetail -> LibrarySubView.Playlists
            is LibrarySubView.ArtistDetail -> LibrarySubView.Artists
            is LibrarySubView.GenreDetail -> LibrarySubView.Genres
            is LibrarySubView.FolderDetail -> LibrarySubView.Folders
            else -> LibrarySubView.Root
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KanaTheme.colors.background)
            .statusBarsPadding()
    ) {
        when {
            !hasPermission -> {
                PermissionRequiredView(onRequestPermission = onRequestPermission)
            }
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = KanaTheme.colors.accent)
                }
            }
            else -> {
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val slideOffset = { width: Int -> (width * 0.10f).roundToInt() }
                        val enterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
                        val exitEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

                        if (targetState.ordinal > initialState.ordinal) {
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = 320, easing = enterEasing),
                                initialOffsetX = slideOffset
                            ) + fadeIn(animationSpec = tween(durationMillis = 240))).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 260, easing = exitEasing),
                                    targetOffsetX = { -slideOffset(it) }
                                ) + fadeOut(animationSpec = tween(durationMillis = 180))
                            )
                        } else {
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = 320, easing = enterEasing),
                                initialOffsetX = { -slideOffset(it) }
                            ) + fadeIn(animationSpec = tween(durationMillis = 240))).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 260, easing = exitEasing),
                                    targetOffsetX = slideOffset
                                ) + fadeOut(animationSpec = tween(durationMillis = 180))
                            )
                        }
                    },
                    label = "TabContentDirectionalTransition"
                ) { tab ->
                    when (tab) {
                        MainNavTab.LISTEN_NOW -> {
                            ListenNowHomeView(
                                songs = songs,
                                albums = albums,
                                currentPlayingUri = currentPlayingUri,
                                thumbnailLoader = thumbnailLoader,
                                onSongClick = { s ->
                                    val idx = songs.indexOf(s).coerceAtLeast(0)
                                    onPlaySongList(songs, idx)
                                },
                                onAlbumClick = onAlbumClick,
                                onOpenProfile = onOpenProfile
                            )
                        }
                        MainNavTab.LIBRARY -> {
                            AnimatedContent(
                                targetState = librarySubView,
                                transitionSpec = {
                                    val isEnteringDetail = targetState != LibrarySubView.Root &&
                                        (initialState == LibrarySubView.Root ||
                                         (targetState is LibrarySubView.PlaylistDetail && initialState is LibrarySubView.Playlists) ||
                                         (targetState is LibrarySubView.ArtistDetail && initialState is LibrarySubView.Artists) ||
                                         (targetState is LibrarySubView.GenreDetail && initialState is LibrarySubView.Genres) ||
                                         (targetState is LibrarySubView.FolderDetail && initialState is LibrarySubView.Folders))

                                    val enterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
                                    val exitEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

                                    if (isEnteringDetail) {
                                        (slideInHorizontally(
                                            animationSpec = tween(320, easing = enterEasing),
                                            initialOffsetX = { fullWidth -> (fullWidth * 0.18f).roundToInt() }
                                        ) + fadeIn(animationSpec = tween(240))).togetherWith(
                                            slideOutHorizontally(
                                                animationSpec = tween(260, easing = exitEasing),
                                                targetOffsetX = { fullWidth -> -(fullWidth * 0.10f).roundToInt() }
                                            ) + fadeOut(animationSpec = tween(180))
                                        )
                                    } else {
                                        (slideInHorizontally(
                                            animationSpec = tween(300, easing = enterEasing),
                                            initialOffsetX = { fullWidth -> -(fullWidth * 0.10f).roundToInt() }
                                        ) + fadeIn(animationSpec = tween(240))).togetherWith(
                                            slideOutHorizontally(
                                                animationSpec = tween(260, easing = exitEasing),
                                                targetOffsetX = { fullWidth -> (fullWidth * 0.18f).roundToInt() }
                                            ) + fadeOut(animationSpec = tween(180))
                                        )
                                    }
                                },
                                label = "LibrarySubViewTransition"
                            ) { sub ->
                                when (sub) {
                                    LibrarySubView.Root -> {
                                        LibraryHomeView(
                                            songs = songs,
                                            albums = albums,
                                            customPlaylists = customPlaylists,
                                            recentlyPlayedSongs = recentlyPlayedSongs,
                                            mostPlayedSongs = mostPlayedSongs,
                                            currentPlayingUri = currentPlayingUri,
                                            thumbnailLoader = thumbnailLoader,
                                            onSongClick = { s ->
                                                val idx = songs.indexOf(s).coerceAtLeast(0)
                                                onPlaySongList(songs, idx)
                                            },
                                            onRecentlyPlayedClick = { s ->
                                                val idx = recentlyPlayedSongs.indexOf(s).coerceAtLeast(0)
                                                onPlaySongList(recentlyPlayedSongs, idx)
                                            },
                                            onMostPlayedClick = { s ->
                                                val idx = mostPlayedSongs.indexOf(s).coerceAtLeast(0)
                                                onPlaySongList(mostPlayedSongs, idx)
                                            },
                                            onAlbumClick = onAlbumClick,
                                            onOpenSubView = { librarySubView = it },
                                            onOpenProfile = onOpenProfile
                                        )
                                    }
                                    LibrarySubView.Playlists -> {
                                        PlaylistsView(
                                            playlists = customPlaylists,
                                            songs = songs,
                                            thumbnailLoader = thumbnailLoader,
                                            onBackClick = { librarySubView = LibrarySubView.Root },
                                            onPlaylistClick = { librarySubView = LibrarySubView.PlaylistDetail(it) },
                                            onCreatePlaylist = onCreatePlaylist,
                                            onDeletePlaylist = onDeletePlaylist
                                        )
                                    }
                                    is LibrarySubView.PlaylistDetail -> {
                                        val currentPl = customPlaylists.find { it.id == sub.playlist.id } ?: sub.playlist
                                        val plSongs = remember(currentPl.songUris, songs) {
                                            val songMap = songs.associateBy { it.mediaUri.toString() }
                                            currentPl.songUris.mapNotNull { songMap[it] }
                                        }
                                        PlaylistDetailView(
                                            playlist = currentPl,
                                            allSongs = songs,
                                            currentPlayingUri = currentPlayingUri,
                                            thumbnailLoader = thumbnailLoader,
                                            onBackClick = { librarySubView = LibrarySubView.Playlists },
                                            onSongClick = { s ->
                                                val idx = plSongs.indexOf(s).coerceAtLeast(0)
                                                onPlaySongList(plSongs, idx)
                                            },
                                            onPlayAll = { plList ->
                                                if (plList.isNotEmpty()) onPlaySongList(plList, 0)
                                            },
                                            onAddSong = { uri -> onAddSongToPlaylist(currentPl.id, uri) },
                                            onRemoveSong = { uri -> onRemoveSongFromPlaylist(currentPl.id, uri) }
                                        )
                                    }
                                    LibrarySubView.Artists -> {
                                        ArtistsListView(
                                            songs = songs,
                                            albums = albums,
                                            onBackClick = { librarySubView = LibrarySubView.Root },
                                            onArtistClick = { librarySubView = LibrarySubView.ArtistDetail(it) }
                                        )
                                    }
                                    is LibrarySubView.ArtistDetail -> {
                                        val artistSongs = remember(songs, sub.artistName) {
                                            songs.filter { it.artist == sub.artistName }
                                        }
                                        ArtistDetailView(
                                            artistName = sub.artistName,
                                            songs = artistSongs,
                                            albums = albums.filter { it.artist == sub.artistName },
                                            currentPlayingUri = currentPlayingUri,
                                            thumbnailLoader = thumbnailLoader,
                                            onBackClick = { librarySubView = LibrarySubView.Artists },
                                            onSongClick = { s ->
                                                val idx = artistSongs.indexOf(s).coerceAtLeast(0)
                                                onPlaySongList(artistSongs, idx)
                                            },
                                            onAlbumClick = onAlbumClick
                                        )
                                    }
                                    LibrarySubView.Albums -> {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            SubViewHeader(title = stringResource(id = R.string.albums), onBackClick = { librarySubView = LibrarySubView.Root })
                                            AlbumsView(albums = albums, thumbnailLoader = thumbnailLoader, onAlbumClick = onAlbumClick)
                                        }
                                    }
                                    LibrarySubView.Genres -> {
                                        GenresListView(
                                            songs = songs,
                                            albums = albums,
                                            thumbnailLoader = thumbnailLoader,
                                            onBackClick = { librarySubView = LibrarySubView.Root },
                                            onGenreClick = { librarySubView = LibrarySubView.GenreDetail(it) }
                                        )
                                    }
                                    is LibrarySubView.GenreDetail -> {
                                        val genreSongs = remember(songs, sub.genreName) {
                                            songs.filter { GenreHelper.songMatchesGenre(it, sub.genreName) }
                                        }
                                        val genreAlbums = remember(albums, genreSongs) {
                                            val albumIds = genreSongs.map { it.albumId }.toSet()
                                            albums.filter { it.id in albumIds }
                                        }
                                        val genreArtists = remember(genreSongs) {
                                            genreSongs.map { it.artist }.distinct().sorted()
                                        }
                                        GenreDetailView(
                                            genreName = sub.genreName,
                                            songs = genreSongs,
                                            albums = genreAlbums,
                                            artists = genreArtists,
                                            currentPlayingUri = currentPlayingUri,
                                            thumbnailLoader = thumbnailLoader,
                                            onBackClick = { librarySubView = LibrarySubView.Genres },
                                            onSongClick = { s ->
                                                val idx = genreSongs.indexOf(s).coerceAtLeast(0)
                                                onPlaySongList(genreSongs, idx)
                                            },
                                            onPlayAll = {
                                                if (genreSongs.isNotEmpty()) onPlaySongList(genreSongs, 0)
                                            },
                                            onShuffleAll = {
                                                if (genreSongs.isNotEmpty()) onPlaySongList(genreSongs.shuffled(), 0)
                                            },
                                            onAlbumClick = onAlbumClick,
                                            onArtistClick = { artistName ->
                                                librarySubView = LibrarySubView.ArtistDetail(artistName)
                                            }
                                        )
                                    }
                                    LibrarySubView.Folders -> {
                                        FoldersListView(
                                            songs = songs,
                                            onBackClick = { librarySubView = LibrarySubView.Root },
                                            onFolderClick = { librarySubView = LibrarySubView.FolderDetail(it) }
                                        )
                                    }
                                    is LibrarySubView.FolderDetail -> {
                                        val folderSongs = remember(songs, sub.folderName) {
                                            songs.filter { it.folder == sub.folderName }
                                        }
                                        SimpleSongsListView(
                                            title = sub.folderName,
                                            songs = folderSongs,
                                            currentPlayingUri = currentPlayingUri,
                                            thumbnailLoader = thumbnailLoader,
                                            onBackClick = { librarySubView = LibrarySubView.Folders },
                                            onSongClick = { s ->
                                                val idx = folderSongs.indexOf(s).coerceAtLeast(0)
                                                onPlaySongList(folderSongs, idx)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        MainNavTab.SEARCH -> {
                            SongsAndSearchView(
                                songs = songs,
                                albums = albums,
                                currentPlayingUri = currentPlayingUri,
                                thumbnailLoader = thumbnailLoader,
                                onSongClick = { s ->
                                    val idx = songs.indexOf(s).coerceAtLeast(0)
                                    onPlaySongList(songs, idx)
                                },
                                onAlbumClick = onAlbumClick
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryHomeView(
    songs: List<Song>,
    albums: List<Album>,
    customPlaylists: List<CustomPlaylist>,
    recentlyPlayedSongs: List<Song>,
    mostPlayedSongs: List<Song>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onRecentlyPlayedClick: (Song) -> Unit = onSongClick,
    onMostPlayedClick: (Song) -> Unit = onSongClick,
    onAlbumClick: (Album) -> Unit,
    onOpenSubView: (LibrarySubView) -> Unit,
    onOpenProfile: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // 1. Header: "Library" + Profile avatar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.library),
                    style = KanaTheme.typography.titleScreen.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.accent)
                        .clickable(onClick = onOpenProfile),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_person),
                        contentDescription = stringResource(id = R.string.profile),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Category Rows: Playlists, Artists, Albums, Genres, Folders
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_playlist,
                    title = stringResource(id = R.string.playlists),
                    badgeCount = customPlaylists.size,
                    onClick = { onOpenSubView(LibrarySubView.Playlists) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_person,
                    title = stringResource(id = R.string.artists),
                    badgeCount = songs.map { it.artist }.distinct().size,
                    onClick = { onOpenSubView(LibrarySubView.Artists) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_album,
                    title = stringResource(id = R.string.albums),
                    badgeCount = albums.size,
                    onClick = { onOpenSubView(LibrarySubView.Albums) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_genre,
                    title = stringResource(id = R.string.genres),
                    badgeCount = songs.flatMap { GenreHelper.splitGenres(it.genre) }.filter { it.isNotBlank() && it != "Unknown Genre" }.distinct().size.let { if (it == 0 && songs.isNotEmpty()) 1 else it },
                    onClick = { onOpenSubView(LibrarySubView.Genres) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_folder,
                    title = stringResource(id = R.string.folders),
                    badgeCount = songs.map { it.folder }.distinct().size,
                    onClick = { onOpenSubView(LibrarySubView.Folders) }
                )
            }
        }

        // Divider
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(0.5.dp)
                    .background(KanaTheme.colors.outline)
            )
        }

        // 3. Section: Recently Added
        if (albums.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(id = R.string.recently_added),
                    style = KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(albums.take(10)) { album ->
                        AlbumCarouselItem(
                            album = album,
                            thumbnailLoader = thumbnailLoader,
                            onClick = { onAlbumClick(album) }
                        )
                    }
                }
            }
        }

        // 4. Section: Recently Played
        if (recentlyPlayedSongs.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(id = R.string.recently_played),
                    style = KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(recentlyPlayedSongs.take(10)) { song ->
                        SongCarouselItem(
                            song = song,
                            currentPlayingUri = currentPlayingUri,
                            thumbnailLoader = thumbnailLoader,
                            onClick = { onRecentlyPlayedClick(song) }
                        )
                    }
                }
            }
        }

        // 5. Section: Most Played
        if (mostPlayedSongs.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(id = R.string.most_played),
                    style = KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(mostPlayedSongs.take(10)) { song ->
                        SongCarouselItem(
                            song = song,
                            currentPlayingUri = currentPlayingUri,
                            thumbnailLoader = thumbnailLoader,
                            onClick = { onMostPlayedClick(song) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryCategoryRow(
    iconRes: Int,
    title: String,
    badgeCount: Int,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = KanaTheme.colors.accent,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = title,
                style = KanaTheme.typography.titleItem.copy(fontSize = 17.sp),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.weight(1f)
            )

            if (badgeCount > 0) {
                Text(
                    text = badgeCount.toString(),
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
            }

            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = KanaTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(KanaTheme.colors.outline)
        )
    }
}

@Composable
private fun SubViewHeader(
    title: String,
    onBackClick: () -> Unit,
    actionIconRes: Int? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_back),
                contentDescription = "Back to Library",
                tint = KanaTheme.colors.accent,
                modifier = Modifier.size(24.dp)
            )
        }

        Text(
            text = title,
            style = KanaTheme.typography.titleNowPlaying.copy(fontWeight = FontWeight.Bold),
            color = KanaTheme.colors.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (actionIconRes != null && onActionClick != null) {
            IconButton(onClick = onActionClick) {
                Icon(
                    painter = painterResource(id = actionIconRes),
                    contentDescription = null,
                    tint = KanaTheme.colors.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun PlaylistsView(
    playlists: List<CustomPlaylist>,
    songs: List<Song>,
    thumbnailLoader: ThumbnailLoader?,
    onBackClick: () -> Unit,
    onPlaylistClick: (CustomPlaylist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(text = stringResource(id = R.string.new_playlist)) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text(stringResource(id = R.string.playlist_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName.trim())
                            newPlaylistName = ""
                            showCreateDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent)
                ) {
                    Text(stringResource(id = R.string.create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(id = R.string.cancel))
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            SubViewHeader(
                title = stringResource(id = R.string.playlists),
                onBackClick = onBackClick,
                actionIconRes = R.drawable.ic_add,
                onActionClick = { showCreateDialog = true }
            )
        }

        // New playlist card button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCreateDialog = true }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KanaTheme.colors.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = "New Playlist",
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = stringResource(id = R.string.new_playlist),
                    style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                    color = KanaTheme.colors.accent
                )
            }
        }

        if (playlists.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No custom playlists created yet",
                        style = KanaTheme.typography.body,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
            }
        } else {
            items(playlists) { playlist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlaylistClick(playlist) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(KanaTheme.colors.surfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_playlist),
                            contentDescription = null,
                            tint = KanaTheme.colors.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.name,
                            style = KanaTheme.typography.titleItem,
                            color = KanaTheme.colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${playlist.songUris.size} tracks",
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_delete),
                            contentDescription = "Delete Playlist",
                            tint = KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: CustomPlaylist,
    allSongs: List<Song>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onAddSong: (String) -> Unit,
    onRemoveSong: (String) -> Unit
) {
    var showAddSongsDialog by remember { mutableStateOf(false) }

    val playlistSongs = remember(playlist.songUris, allSongs) {
        val songMap = allSongs.associateBy { it.mediaUri.toString() }
        playlist.songUris.mapNotNull { songMap[it] }
    }

    if (showAddSongsDialog) {
        AlertDialog(
            onDismissRequest = { showAddSongsDialog = false },
            title = { Text(text = "Add Songs to Playlist") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    val available = allSongs.filterNot { playlist.songUris.contains(it.mediaUri.toString()) }
                    if (available.isEmpty()) {
                        item { Text("All available songs are already in this playlist.") }
                    } else {
                        items(available) { song ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddSong(song.mediaUri.toString())
                                        showAddSongsDialog = false
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = song.title,
                                    style = KanaTheme.typography.body,
                                    color = KanaTheme.colors.onBackground,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_add),
                                    contentDescription = "Add",
                                    tint = KanaTheme.colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddSongsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            SubViewHeader(
                title = playlist.name,
                onBackClick = onBackClick,
                actionIconRes = R.drawable.ic_add,
                onActionClick = { showAddSongsDialog = true }
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { onPlayAll(playlistSongs) },
                    enabled = playlistSongs.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(painter = painterResource(id = R.drawable.ic_play), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play All")
                }

                Button(
                    onClick = { onPlayAll(playlistSongs.shuffled()) },
                    enabled = playlistSongs.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = KanaTheme.colors.surfaceElevated),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(painter = painterResource(id = R.drawable.ic_shuffle), contentDescription = null, tint = KanaTheme.colors.onBackground, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Shuffle", color = KanaTheme.colors.onBackground)
                }
            }
        }

        if (playlistSongs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(id = R.string.empty_playlist),
                            style = KanaTheme.typography.body,
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { showAddSongsDialog = true }) {
                            Text(stringResource(id = R.string.add_to_playlist))
                        }
                    }
                }
            }
        } else {
            items(playlistSongs) { song ->
                val isPlaying = song.mediaUri == currentPlayingUri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSongClick(song) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        artworkUri = song.mediaUri,
                        thumbnailLoader = thumbnailLoader,
                        cornerRadius = 8.dp,
                        sizeDp = 48,
                        modifier = Modifier.size(44.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = KanaTheme.typography.titleItem,
                            color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${song.artist} · ${song.album}",
                            style = KanaTheme.typography.body,
                            color = KanaTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(onClick = { onRemoveSong(song.mediaUri.toString()) }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Remove from playlist",
                            tint = KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsListView(
    songs: List<Song>,
    albums: List<Album>,
    onBackClick: () -> Unit,
    onArtistClick: (String) -> Unit
) {
    val artists = remember(songs) {
        songs.map { it.artist }.distinct().sorted()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            SubViewHeader(title = stringResource(id = R.string.artists), onBackClick = onBackClick)
        }

        items(artists) { artist ->
            val artistSongsCount = songs.count { it.artist == artist }
            val artistAlbumsCount = albums.count { it.artist == artist }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onArtistClick(artist) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_person),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist,
                        style = KanaTheme.typography.titleItem,
                        color = KanaTheme.colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$artistAlbumsCount albums · $artistSongsCount songs",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }

                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ArtistDetailView(
    artistName: String,
    songs: List<Song>,
    albums: List<Album>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            SubViewHeader(title = artistName, onBackClick = onBackClick)
        }

        if (albums.isNotEmpty()) {
            item {
                Text(
                    text = "Albums",
                    style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(albums) { album ->
                        AlbumCarouselItem(album = album, thumbnailLoader = thumbnailLoader, onClick = { onAlbumClick(album) })
                    }
                }
            }
        }

        item {
            Text(
                text = "Songs",
                style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        items(songs) { song ->
            val isPlaying = song.mediaUri == currentPlayingUri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSongClick(song) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    artworkUri = song.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 8.dp,
                    sizeDp = 48,
                    modifier = Modifier.size(44.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = KanaTheme.typography.titleItem,
                        color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = song.album,
                        style = KanaTheme.typography.body,
                        color = KanaTheme.colors.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Text(
                    text = TimeFormat.formatMs(song.durationMs),
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GenresListView(
    songs: List<Song>,
    albums: List<Album>,
    thumbnailLoader: ThumbnailLoader?,
    onBackClick: () -> Unit,
    onGenreClick: (String) -> Unit
) {
    val genres = remember(songs) {
        val all = songs.flatMap { GenreHelper.splitGenres(it.genre) }
            .filter { it.isNotBlank() && it != "Unknown Genre" }
            .distinct()
            .sorted()
            .toMutableList()
        if (songs.any { GenreHelper.splitGenres(it.genre).contains("Unknown Genre") }) {
            all.add("Unknown Genre")
        }
        if (all.isEmpty() && songs.isNotEmpty()) {
            all.add("General")
        }
        all
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubViewHeader(
            title = stringResource(id = R.string.genres),
            onBackClick = onBackClick
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(genres) { genre ->
                val genreSongs = songs.filter { GenreHelper.songMatchesGenre(it, genre) }
                val topSong = genreSongs.firstOrNull()
                val albumCount = genreSongs.map { it.albumId }.distinct().size

                GenreGridCard(
                    genre = genre,
                    songCount = genreSongs.size,
                    albumCount = albumCount,
                    topArtworkUri = topSong?.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    onClick = { onGenreClick(genre) }
                )
            }
        }
    }
}

@Composable
private fun GenreGridCard(
    genre: String,
    songCount: Int,
    albumCount: Int,
    topArtworkUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onClick: () -> Unit
) {
    val gradientColors = remember(genre) { GenreHelper.getGenreGradient(genre) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(gradientColors))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        // Thumbnail preview peeking from bottom-right corner
        if (topArtworkUri != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(62.dp)
                    .graphicsLayer {
                        rotationZ = -8f
                        translationX = 8f
                        translationY = 8f
                    }
                    .shadow(10.dp, RoundedCornerShape(10.dp))
            ) {
                CoverArt(
                    artworkUri = topArtworkUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 10.dp,
                    sizeDp = 80,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth(0.72f)
        ) {
            Text(
                text = genre,
                style = KanaTheme.typography.titleNowPlaying.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "$songCount ${if (songCount > 1) "tracks" else "track"}",
                style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
            if (albumCount > 0) {
                Text(
                    text = "$albumCount ${if (albumCount > 1) "albums" else "album"}",
                    style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GenreDetailView(
    genreName: String,
    songs: List<Song>,
    albums: List<Album>,
    artists: List<String>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (String) -> Unit
) {
    val gradientColors = remember(genreName) { GenreHelper.getGenreGradient(genreName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(gradientColors.first().copy(alpha = 0.35f), Color.Transparent)))
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                tint = KanaTheme.colors.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = genreName,
                        style = KanaTheme.typography.titleScreen.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                        color = KanaTheme.colors.onBackground
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${songs.size} ${if (songs.size > 1) "songs" else "song"} · ${albums.size} ${if (albums.size > 1) "albums" else "album"} · ${artists.size} ${if (artists.size > 1) "artists" else "artist"}",
                        style = KanaTheme.typography.body,
                        color = KanaTheme.colors.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                contentDescription = "Play All",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Play", style = KanaTheme.typography.titleItem)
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
                                contentDescription = "Shuffle",
                                tint = KanaTheme.colors.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Shuffle",
                                style = KanaTheme.typography.titleItem,
                                color = KanaTheme.colors.onBackground
                            )
                        }
                    }
                }
            }
        }

        // Section 1: Albums in this Genre
        if (albums.isNotEmpty()) {
            item {
                Text(
                    text = "Albums",
                    style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(albums) { album ->
                        AlbumCarouselItem(
                            album = album,
                            thumbnailLoader = thumbnailLoader,
                            onClick = { onAlbumClick(album) }
                        )
                    }
                }
            }
        }

        // Section 2: Artists in this Genre
        if (artists.isNotEmpty()) {
            item {
                Text(
                    text = "Artists",
                    style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    items(artists) { artist ->
                        GenreArtistChip(
                            artist = artist,
                            onClick = { onArtistClick(artist) }
                        )
                    }
                }
            }
        }

        // Section 3: Songs in this Genre
        item {
            Text(
                text = "Songs",
                style = KanaTheme.typography.titleNowPlaying.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        itemsIndexed(songs) { index, song ->
            val isPlaying = song.mediaUri == currentPlayingUri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSongClick(song) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${index + 1}",
                    style = KanaTheme.typography.body,
                    color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.width(32.dp)
                )

                CoverArt(
                    artworkUri = song.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 8.dp,
                    sizeDp = 48,
                    modifier = Modifier.size(44.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = KanaTheme.typography.titleItem,
                        color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.artist} · ${song.album}",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = TimeFormat.formatMs(song.durationMs),
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GenreArtistChip(
    artist: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(KanaTheme.colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(KanaTheme.colors.accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_person),
                contentDescription = null,
                tint = KanaTheme.colors.accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = artist,
            style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
            color = KanaTheme.colors.onBackground,
            maxLines = 1
        )
    }
}

@Composable
private fun FoldersListView(
    songs: List<Song>,
    onBackClick: () -> Unit,
    onFolderClick: (String) -> Unit
) {
    val folders = remember(songs) {
        songs.map { it.folder }.distinct().sorted()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            SubViewHeader(title = stringResource(id = R.string.folders), onBackClick = onBackClick)
        }

        items(folders) { folder ->
            val folderSongsCount = songs.count { it.folder == folder }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onFolderClick(folder) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_folder),
                    contentDescription = null,
                    tint = KanaTheme.colors.accent,
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder,
                        style = KanaTheme.typography.titleItem,
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = "$folderSongsCount tracks",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }

                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SimpleSongsListView(
    title: String,
    songs: List<Song>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            SubViewHeader(title = title, onBackClick = onBackClick)
        }

        items(songs) { song ->
            val isPlaying = song.mediaUri == currentPlayingUri
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSongClick(song) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    artworkUri = song.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 8.dp,
                    sizeDp = 48,
                    modifier = Modifier.size(44.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = KanaTheme.typography.titleItem,
                        color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${song.artist} · ${song.album}",
                        style = KanaTheme.typography.body,
                        color = KanaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = TimeFormat.formatMs(song.durationMs),
                    style = KanaTheme.typography.caption,
                    color = KanaTheme.colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AlbumCarouselItem(
    album: Album,
    thumbnailLoader: ThumbnailLoader?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
    ) {
        CoverArt(
            artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
            thumbnailLoader = thumbnailLoader,
            cornerRadius = 12.dp,
            sizeDp = 136,
            modifier = Modifier.size(136.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = album.title,
            style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
            color = KanaTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = album.artist,
            style = KanaTheme.typography.caption,
            color = KanaTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SongCarouselItem(
    song: Song,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onClick: () -> Unit
) {
    val isPlaying = song.mediaUri == currentPlayingUri
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
    ) {
        CoverArt(
            artworkUri = song.mediaUri,
            thumbnailLoader = thumbnailLoader,
            cornerRadius = 12.dp,
            sizeDp = 136,
            modifier = Modifier.size(136.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = song.title,
            style = KanaTheme.typography.titleItem.copy(fontSize = 14.sp),
            color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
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
}

@Composable
fun AlbumsView(
    albums: List<Album>,
    thumbnailLoader: ThumbnailLoader?,
    onAlbumClick: (Album) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(albums) { album ->
            AlbumGridCell(
                album = album,
                thumbnailLoader = thumbnailLoader,
                onAlbumClick = onAlbumClick
            )
        }
    }
}

@Composable
fun AlbumGridCell(
    album: Album,
    thumbnailLoader: ThumbnailLoader?,
    onAlbumClick: (Album) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAlbumClick(album) }
    ) {
        CoverArt(
            artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
            thumbnailLoader = thumbnailLoader,
            cornerRadius = 12.dp,
            sizeDp = 180,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = album.title,
            style = KanaTheme.typography.titleItem,
            color = KanaTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = album.artist,
            style = KanaTheme.typography.caption,
            color = KanaTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SongsAndSearchView(
    songs: List<Song>,
    albums: List<Album>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredSongs = remember(searchQuery, songs) {
        if (searchQuery.isBlank()) songs else {
            songs.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.artist.contains(searchQuery, ignoreCase = true) ||
                    it.album.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    val filteredAlbums = remember(searchQuery, albums) {
        if (searchQuery.isBlank()) emptyList() else {
            albums.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.artist.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(id = R.string.search),
            style = KanaTheme.typography.titleScreen,
            color = KanaTheme.colors.onBackground,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(KanaTheme.colors.surfaceElevated)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = KanaTheme.typography.body.copy(color = KanaTheme.colors.onBackground),
                    cursorBrush = SolidColor(KanaTheme.colors.accent),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.search_placeholder),
                                style = KanaTheme.typography.body,
                                color = KanaTheme.colors.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 120.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (filteredAlbums.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(id = R.string.albums),
                        style = KanaTheme.typography.titleNowPlaying,
                        color = KanaTheme.colors.onBackground,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                items(filteredAlbums) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAlbumClick(album) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(
                            artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                            thumbnailLoader = thumbnailLoader,
                            cornerRadius = 8.dp,
                            sizeDp = 48,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = album.title,
                                style = KanaTheme.typography.titleItem,
                                color = KanaTheme.colors.onBackground
                            )
                            Text(
                                text = album.artist,
                                style = KanaTheme.typography.body,
                                color = KanaTheme.colors.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            if (filteredSongs.isNotEmpty()) {
                item {
                    if (searchQuery.isNotBlank()) {
                        Text(
                            text = stringResource(id = R.string.songs),
                            style = KanaTheme.typography.titleNowPlaying,
                            color = KanaTheme.colors.onBackground,
                            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                        )
                    }
                }

                items(filteredSongs) { song ->
                    val isPlaying = song.mediaUri == currentPlayingUri
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSongClick(song) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(
                            artworkUri = song.mediaUri,
                            thumbnailLoader = thumbnailLoader,
                            cornerRadius = 8.dp,
                            sizeDp = 48,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = KanaTheme.typography.titleItem,
                                color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground
                            )
                            Text(
                                text = "${song.artist} · ${song.album}",
                                style = KanaTheme.typography.body,
                                color = KanaTheme.colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = TimeFormat.formatMs(song.durationMs),
                            style = KanaTheme.typography.caption,
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }
                }
            } else if (searchQuery.isNotBlank()) {
                item {
                    EmptyView(message = "No matching songs found")
                }
            }
        }
    }
}

@Composable
private fun ListenNowHomeView(
    songs: List<Song>,
    albums: List<Album>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onOpenProfile: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.listen_now),
                    style = KanaTheme.typography.titleScreen.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground
                )

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KanaTheme.colors.accent)
                        .clickable(onClick = onOpenProfile),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_person),
                        contentDescription = stringResource(id = R.string.profile),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(id = R.string.stations_by_genre),
                style = KanaTheme.typography.titleNowPlaying.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                item {
                    StationCard(
                        watermark = "Hits",
                        title = stringResource(id = R.string.hits_station),
                        subtitle = "Kana Music Hits",
                        gradient = Brush.verticalGradient(
                            listOf(Color(0xFFFFB300), Color(0xFFF57F17))
                        ),
                        onClick = {
                            if (songs.isNotEmpty()) onSongClick(songs.first())
                        }
                    )
                }

                item {
                    StationCard(
                        watermark = "Chill",
                        title = stringResource(id = R.string.chill_station),
                        subtitle = "Kana Music Chill",
                        gradient = Brush.verticalGradient(
                            listOf(Color(0xFF26A69A), Color(0xFF004D40))
                        ),
                        onClick = {
                            if (songs.isNotEmpty()) onSongClick(songs.last())
                        }
                    )
                }

                item {
                    StationCard(
                        watermark = "Hi-Res",
                        title = "Bit-Perfect Output",
                        subtitle = "Studio Master Mix",
                        gradient = Brush.verticalGradient(
                            listOf(Color(0xFFFA243C), Color(0xFF880E4F))
                        ),
                        onClick = {
                            if (songs.isNotEmpty()) onSongClick(songs.shuffled().first())
                        }
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(id = R.string.top_songs_by_city),
                style = KanaTheme.typography.titleNowPlaying.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                item {
                    CityTopCard(
                        cityName = "New York City",
                        badge = "Top 25",
                        gradient = Brush.verticalGradient(
                            listOf(Color(0xFF3F51B5), Color(0xFF1A237E))
                        ),
                        onClick = {
                            if (songs.isNotEmpty()) onSongClick(songs.first())
                        }
                    )
                }
                item {
                    CityTopCard(
                        cityName = "Los Angeles",
                        badge = "Top 25",
                        gradient = Brush.verticalGradient(
                            listOf(Color(0xFFE91E63), Color(0xFF880E4F))
                        ),
                        onClick = {
                            if (songs.size > 1) onSongClick(songs[1])
                        }
                    )
                }
            }
        }

        if (songs.isNotEmpty()) {
            item {
                Text(
                    text = "Quick Picks",
                    style = KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            items(songs.take(10)) { song ->
                val isPlaying = song.mediaUri == currentPlayingUri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clickable { onSongClick(song) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        artworkUri = song.mediaUri,
                        thumbnailLoader = thumbnailLoader,
                        cornerRadius = 8.dp,
                        sizeDp = 48,
                        modifier = Modifier.size(44.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = KanaTheme.typography.titleItem,
                            color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${song.artist} · ${song.album}",
                            style = KanaTheme.typography.body,
                            color = KanaTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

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

@Composable
private fun StationCard(
    watermark: String,
    title: String,
    subtitle: String,
    gradient: Brush,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(160.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(gradient)
                .padding(14.dp)
        ) {
            Text(
                text = "Kana Music",
                style = KanaTheme.typography.caption.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopEnd)
            )

            Text(
                text = watermark,
                style = KanaTheme.typography.titleScreen.copy(
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black
                ),
                color = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.align(Alignment.CenterStart)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = title,
            style = KanaTheme.typography.titleItem.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = KanaTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = subtitle,
            style = KanaTheme.typography.caption,
            color = KanaTheme.colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CityTopCard(
    cityName: String,
    badge: String,
    gradient: Brush,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(160.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(gradient)
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .align(Alignment.TopStart)
            ) {
                Text(
                    text = badge,
                    style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Text(
                text = cityName,
                style = KanaTheme.typography.titleNowPlaying.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "$badge: $cityName",
            style = KanaTheme.typography.titleItem.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            ),
            color = KanaTheme.colors.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PermissionRequiredView(onRequestPermission: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(KanaTheme.spacing.screenHorizontalLibrary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(id = R.string.allow_access),
                style = KanaTheme.typography.titleItem,
                color = KanaTheme.colors.onBackground
            )
            Spacer(modifier = Modifier.height(KanaTheme.spacing.s16))
            Button(onClick = onRequestPermission) {
                Text(
                    text = stringResource(id = R.string.grant_access),
                    style = KanaTheme.typography.body
                )
            }
        }
    }
}

@Composable
private fun EmptyView(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = KanaTheme.typography.body,
            color = KanaTheme.colors.onSurfaceVariant
        )
    }
}
