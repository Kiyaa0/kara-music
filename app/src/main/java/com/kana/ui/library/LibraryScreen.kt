package com.kana.ui.library

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    onOpenProfile: () -> Unit = {},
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
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        val animDuration = 300
                        if (targetState.ordinal > initialState.ordinal) {
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> fullWidth }
                            ) + fadeIn(animationSpec = tween(durationMillis = animDuration))).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth -> -fullWidth }
                                ) + fadeOut(animationSpec = tween(durationMillis = animDuration))
                            )
                        } else {
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> -fullWidth }
                            ) + fadeIn(animationSpec = tween(durationMillis = animDuration))).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = animDuration, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth -> fullWidth }
                                ) + fadeOut(animationSpec = tween(durationMillis = animDuration))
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
                                onSongClick = onSongClick,
                                onAlbumClick = onAlbumClick,
                                onOpenProfile = onOpenProfile
                            )
                        }
                        MainNavTab.BROWSE -> {
                            AlbumsView(
                                albums = albums,
                                thumbnailLoader = thumbnailLoader,
                                onAlbumClick = onAlbumClick
                            )
                        }
                        MainNavTab.RADIO -> {
                            RadioStationsView(
                                songs = songs,
                                onSongClick = onSongClick
                            )
                        }
                        MainNavTab.LIBRARY -> {
                            LibraryHomeView(
                                songs = songs,
                                albums = albums,
                                currentPlayingUri = currentPlayingUri,
                                thumbnailLoader = thumbnailLoader,
                                onSongClick = onSongClick,
                                onAlbumClick = onAlbumClick,
                                onNavigateToTab = onNavigateToTab
                            )
                        }
                        MainNavTab.SEARCH -> {
                            SongsAndSearchView(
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
}

@Composable
private fun LibraryHomeView(
    songs: List<Song>,
    albums: List<Album>,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onNavigateToTab: (MainNavTab) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s16),
        verticalArrangement = Arrangement.spacedBy(KanaTheme.spacing.s16),
        modifier = Modifier.fillMaxSize()
    ) {
        // Header
        item(span = { GridItemSpan(2) }) {
            Text(
                text = stringResource(id = R.string.library),
                style = KanaTheme.typography.titleScreen,
                color = KanaTheme.colors.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
                    .padding(top = KanaTheme.spacing.s16, bottom = KanaTheme.spacing.s8)
            )
        }

        // Category Rows
        item(span = { GridItemSpan(2) }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
            ) {
                CategoryRow(
                    title = stringResource(id = R.string.albums),
                    onClick = { onNavigateToTab(MainNavTab.ALBUMS) }
                )
                CategoryRow(
                    title = stringResource(id = R.string.songs),
                    onClick = { onNavigateToTab(MainNavTab.SONGS_SEARCH) }
                )
            }
        }

        // Section: "Songs"
        if (songs.isNotEmpty()) {
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = stringResource(id = R.string.songs),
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

            items(songs, span = { GridItemSpan(2) }) { song ->
                val isPlaying = song.mediaUri == currentPlayingUri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .clickable { onSongClick(song) }
                        .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        artworkUri = song.mediaUri,
                        thumbnailLoader = thumbnailLoader,
                        cornerRadius = 8.dp,
                        sizeDp = 48,
                        modifier = Modifier.size(44.dp)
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

        // Section Title: "Recently Added Albums"
        if (albums.isNotEmpty()) {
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
                            top = KanaTheme.spacing.s24,
                            bottom = KanaTheme.spacing.s4
                        )
                )
            }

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

@Composable
private fun AlbumsView(
    albums: List<Album>,
    thumbnailLoader: ThumbnailLoader?,
    onAlbumClick: (Album) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(id = R.string.albums),
            style = KanaTheme.typography.titleScreen,
            color = KanaTheme.colors.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KanaTheme.spacing.screenHorizontalLibrary)
                .padding(top = KanaTheme.spacing.s16, bottom = KanaTheme.spacing.s12)
        )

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
 * Combined Songs & Search View: Full Song List with Instant Search Input
 */
@Composable
private fun SongsAndSearchView(
    songs: List<Song>,
    albums: List<Album>,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredSongs = remember(searchQuery, songs) {
        if (searchQuery.isBlank()) songs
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
            text = stringResource(id = R.string.songs),
            style = KanaTheme.typography.titleScreen,
            color = KanaTheme.colors.onBackground,
            modifier = Modifier.padding(top = KanaTheme.spacing.s16, bottom = KanaTheme.spacing.s12)
        )

        // Instant Search Input Box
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

        LazyColumn(
            contentPadding = PaddingValues(bottom = 120.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (searchQuery.isNotBlank() && filteredAlbums.isNotEmpty()) {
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
                if (searchQuery.isNotBlank()) {
                    item {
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

@Composable
private fun ListenNowHomeView(
    songs: List<Song>,
    albums: List<Album>,
    currentPlayingUri: android.net.Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onOpenProfile: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // 1. Top Header with Large Title "Listen Now" and Profile Button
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

        // 2. Section: Stations by Genre (Matching Figma Screen 3)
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
                // Hits Station Card (Yellow Gradient)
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

                // Chill Station Card (Teal Gradient)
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

                // Hi-Res Bit-Perfect Station Card (Crimson Gradient)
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

        // 3. Section: Top Songs by City (Matching Figma Screen 3)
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

        // 4. Section: Quick Picks from Library Songs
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
            // Watermark Logo Text in top right
            Text(
                text = "Kana Music",
                style = KanaTheme.typography.caption.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopEnd)
            )

            // Large Watermark in Center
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
            // Badge in top start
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
private fun RadioStationsView(
    songs: List<Song>,
    onSongClick: (Song) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    ) {
        item {
            Text(
                text = stringResource(id = R.string.radio),
                style = KanaTheme.typography.titleScreen.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        item {
            StationCard(
                watermark = "Radio",
                title = "Endless Kana Radio",
                subtitle = "Nonstop music from your library",
                gradient = Brush.verticalGradient(
                    listOf(Color(0xFFE91E63), Color(0xFF673AB7))
                ),
                onClick = {
                    if (songs.isNotEmpty()) onSongClick(songs.shuffled().first())
                }
            )
        }
    }
}
