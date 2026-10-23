package com.kana.ui.library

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kana.R
import com.kana.library.Album
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
import com.kana.ui.components.MainNavTab
import com.kana.ui.theme.KanaTheme
import com.kana.util.TimeFormat

@Composable
fun LibraryScreen(
    currentTab: MainNavTab,
    songs: List<Song>,
    albums: List<Album>,
    isLoading: Boolean,
    hasPermission: Boolean,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onRequestPermission: () -> Unit,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onNavigateToTab: (MainNavTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                when (currentTab) {
                    MainNavTab.LIBRARY -> {
                        AppleMusicLibraryHome(
                            songs = songs,
                            albums = albums,
                            thumbnailLoader = thumbnailLoader,
                            onSongClick = onSongClick,
                            onAlbumClick = onAlbumClick,
                            onNavigateToTab = onNavigateToTab,
                            onOpenSettings = onOpenSettings
                        )
                    }
                    MainNavTab.ALBUMS -> {
                        AlbumsView(
                            albums = albums,
                            thumbnailLoader = thumbnailLoader,
                            onAlbumClick = onAlbumClick,
                            onOpenSettings = onOpenSettings
                        )
                    }
                    MainNavTab.SONGS -> {
                        SongsView(
                            songs = songs,
                            currentPlayingUri = currentPlayingUri,
                            thumbnailLoader = thumbnailLoader,
                            onSongClick = onSongClick,
                            onOpenSettings = onOpenSettings
                        )
                    }
                    MainNavTab.SEARCH -> {
                        SearchView(
                            songs = songs,
                            albums = albums,
                            currentPlayingUri = currentPlayingUri,
                            thumbnailLoader = thumbnailLoader,
                            onSongClick = onSongClick,
                            onAlbumClick = onAlbumClick
                        )
                    }
                }
            }
        }
    }
}

/**
 * Apple Music Library Hub:
 * - Header: Library + Settings
 * - Category Rows: Playlists, Artists, Albums, Songs
 * - Section: Recently Added (2-column album grid)
 */
@Composable
private fun AppleMusicLibraryHome(
    songs: List<Song>,
    albums: List<Album>,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onNavigateToTab: (MainNavTab) -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s16),
        verticalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s16),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Header
        item(span = { GridItemSpan(2) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
                    .padding(top = KanaTheme.spacing.s16, bottom = KanaTheme.spacing.s8),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.library),
                    style = KanaTheme.typography.titleScreen,
                    color = KanaTheme.colors.onBackground
                )

                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_settings),
                        contentDescription = stringResource(id = R.string.settings),
                        tint = KanaTheme.colors.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 2. Navigation Rows (Apple Music Category Items)
        item(span = { GridItemSpan(2) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
            ) {
                CategoryRow(
                    title = stringResource(id = R.string.playlists),
                    onClick = { onNavigateToTab(MainNavTab.ALBUMS) }
                )
                CategoryRow(
                    title = stringResource(id = R.string.artists),
                    onClick = { onNavigateToTab(MainNavTab.SONGS) }
                )
                CategoryRow(
                    title = stringResource(id = R.string.albums),
                    onClick = { onNavigateToTab(MainNavTab.ALBUMS) }
                )
                CategoryRow(
                    title = stringResource(id = R.string.songs),
                    onClick = { onNavigateToTab(MainNavTab.SONGS) }
                )
            }
        }

        // 3. Section Title: "Recently Added"
        item(span = { GridItemSpan(2) }) {
            Text(
                text = stringResource(id = R.string.recently_added),
                style = KanaTheme.typography.titleNowPlaying,
                color = KanaTheme.colors.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = KanaTheme.spacing.screenHorizontalLibrary,
                        end = KanaTheme.spacing.screenHorizontalLibrary,
                        top = KanaTheme.spacing.s16,
                        bottom = KanaTheme.spacing.s4
                    )
            )
        }

        // 4. Recently Added Albums Grid
        items(albums) { album ->
            Box(modifier = Modifier.padding(horizontal = KanaTheme.spacing.s8)) {
                AlbumGridCell(
                    album = album,
                    thumbnailLoader = thumbnailLoader,
                    onAlbumClick = onAlbumClick
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    title: String,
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = KanaTheme.typography.titleItem,
                color = KanaTheme.colors.onBackground
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = KanaTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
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

/**
 * Albums Screen: Full Grid of Albums
 */
@Composable
private fun AlbumsView(
    albums: List<Album>,
    thumbnailLoader: ThumbnailLoader?,
    onAlbumClick: (Album) -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
                .padding(top = KanaTheme.spacing.s16, bottom = KanaTheme.spacing.s12),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = R.string.albums),
                style = KanaTheme.typography.titleScreen,
                color = KanaTheme.colors.onBackground
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_settings),
                    contentDescription = stringResource(id = R.string.settings),
                    tint = KanaTheme.colors.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (albums.isEmpty()) {
            EmptyView(message = "No albums found")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(
                    start = KanaTheme.spacing.screenHorizontalLibrary,
                    end = KanaTheme.spacing.screenHorizontalLibrary,
                    top = KanaTheme.spacing.s8,
                    bottom = 120.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s16),
                verticalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s16),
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
    }
}

@Composable
private fun AlbumGridCell(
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
            artworkUri = album.songs.firstOrNull()?.mediaUri,
            thumbnailLoader = thumbnailLoader,
            cornerRadius = 12.dp,
            sizeDp = 180,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )

        Spacer(modifier = Modifier.height(KanaTheme.spacing.s8))

        Text(
            text = album.title,
            style = KanaTheme.typography.body,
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

/**
 * Songs Screen: List of Songs
 */
@Composable
private fun SongsView(
    songs: List<Song>,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
                .padding(top = KanaTheme.spacing.s16, bottom = KanaTheme.spacing.s12),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = R.string.songs),
                style = KanaTheme.typography.titleScreen,
                color = KanaTheme.colors.onBackground
            )
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_settings),
                    contentDescription = stringResource(id = R.string.settings),
                    tint = KanaTheme.colors.onBackground,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (songs.isEmpty()) {
            EmptyView(message = "No music found")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = KanaTheme.spacing.screenHorizontalLibrary,
                    end = KanaTheme.spacing.screenHorizontalLibrary,
                    bottom = 120.dp
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                items(songs) { song ->
                    val isPlaying = song.mediaUri == currentPlayingUri
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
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

                        Spacer(modifier = Modifier.width(KanaTheme.spacing.s12))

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
}

/**
 * Search Screen: Instant Search for Songs & Albums
 */
@Composable
private fun SearchView(
    songs: List<Song>,
    albums: List<Album>,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredSongs = remember(searchQuery, songs) {
        if (searchQuery.isBlank()) emptyList()
        else songs.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.artist.contains(searchQuery, ignoreCase = true) ||
            it.album.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredAlbums = remember(searchQuery, albums) {
        if (searchQuery.isBlank()) emptyList()
        else albums.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.artist.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
    ) {
        Text(
            text = stringResource(id = R.string.search),
            style = KanaTheme.typography.titleScreen,
            color = KanaTheme.colors.onBackground,
            modifier = Modifier.padding(top = KanaTheme.spacing.s16, bottom = KanaTheme.spacing.s12)
        )

        // Search Input Box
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
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.search_placeholder),
                            style = KanaTheme.typography.body,
                            color = KanaTheme.colors.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        textStyle = KanaTheme.typography.body.copy(color = KanaTheme.colors.onBackground),
                        cursorBrush = SolidColor(KanaTheme.colors.accent),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Search Results List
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
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(filteredAlbums) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAlbumClick(album) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(
                            artworkUri = album.songs.firstOrNull()?.mediaUri,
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
                                style = KanaTheme.typography.caption,
                                color = KanaTheme.colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (filteredSongs.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(id = R.string.songs),
                        style = KanaTheme.typography.titleNowPlaying,
                        color = KanaTheme.colors.onBackground,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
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
            }
        }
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
