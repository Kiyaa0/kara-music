package com.kana.ui.library

import android.net.Uri
import kotlin.math.roundToInt
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.math.absoluteValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.kana.library.GenreSummary
import com.kana.library.Song
import com.kana.library.ThumbnailLoader
import com.kana.ui.components.CoverArt
import com.kana.ui.components.MainNavTab
import com.kana.ui.components.SongRowItem
import com.kana.ui.theme.BerryPopTokens
import com.kana.ui.theme.Glassmorphism
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.stickerOutline
import com.kana.util.TimeFormat
import com.kana.settings.AppearanceMode
import com.kana.settings.AppLanguage
import com.kana.settings.AccentPreset
import com.kana.audio.dsp.EqController
import com.kana.settings.EqDspSettings
import com.kana.settings.MiniPlayerStyle
import com.kana.settings.NowPlayingCoverStyle
import com.kana.settings.CornerStyle
import com.kana.settings.ReplayGainMode
import com.kana.ui.equalizer.EqualizerScreen
import com.kana.ui.settings.SettingsView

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    currentTab: MainNavTab,
    songs: List<Song>,
    albums: List<Album>,
    customPlaylists: List<CustomPlaylist> = emptyList(),
    recentlyPlayedSongs: List<Song> = emptyList(),
    mostPlayedSongs: List<Song> = emptyList(),
    isLoading: Boolean,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    hasPermission: Boolean,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    onRequestPermission: () -> Unit,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onNavigateToTab: (MainNavTab) -> Unit,
    onPlaySongList: (List<Song>, Int, Boolean) -> Unit = { list, idx, _ -> onSongClick(list[idx]) },
    onPlaySongListWithPlaylist: (List<Song>, Int, CustomPlaylist?, Boolean) -> Unit = { list, idx, _, shuffle -> onPlaySongList(list, idx, shuffle) },
    onCreatePlaylist: (String) -> Unit = {},
    onDeletePlaylist: (String) -> Unit = {},
    onAddSongToPlaylist: (String, String) -> Unit = { _, _ -> },
    onRemoveSongFromPlaylist: (String, String) -> Unit = { _, _ -> },
    onSongOptions: (Song, String?) -> Unit = { _, _ -> },
    onSwipeToQueue: (Song) -> Unit = {},
    currentMode: AppearanceMode = AppearanceMode.DARK,
    onModeSelected: (AppearanceMode) -> Unit = {},
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onLanguageSelected: (AppLanguage) -> Unit = {},
    librarySubView: LibrarySubView = LibrarySubView.Root,
    onSubViewChange: (LibrarySubView) -> Unit = {},
    activePlaylistId: String? = null,
    lastPlayedPlaylistId: String? = null,
    directOutputEnabled: Boolean = true,
    onToggleDirectOutput: (Boolean) -> Unit = {},
    minDurationSeconds: Int = 0,
    isFolderBlacklistEnabled: Boolean = true,
    onOpenFilterSheet: () -> Unit = {},
    onOpenTagEditor: (Song?) -> Unit = {},
    fullCoverArtEnabled: Boolean = false,
    onToggleFullCoverArt: (Boolean) -> Unit = {},
    audioVisualizerEnabled: Boolean = true,
    onToggleAudioVisualizer: (Boolean) -> Unit = {},
    isGlassEnabled: Boolean = false,
    onToggleGlass: (Boolean) -> Unit = {},
    accentPreset: AccentPreset = AccentPreset.DYNAMIC,
    onAccentPresetSelected: (AccentPreset) -> Unit = {},
    miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.BANNER,
    onMiniPlayerStyleSelected: (MiniPlayerStyle) -> Unit = {},
    nowPlayingCoverStyle: NowPlayingCoverStyle = NowPlayingCoverStyle.CARD,
    onNowPlayingCoverStyleSelected: (NowPlayingCoverStyle) -> Unit = {},
    cornerStyle: CornerStyle = CornerStyle.ROUNDED_PILL,
    onCornerStyleSelected: (CornerStyle) -> Unit = {},
    songAccent: Color = KanaTheme.colors.accent,
    crossfadeEnabled: Boolean = false,
    onToggleCrossfade: (Boolean) -> Unit = {},
    crossfadeDurationSeconds: Int = 4,
    onChangeCrossfadeDuration: (Int) -> Unit = {},
    gaplessEnabled: Boolean = true,
    onToggleGapless: (Boolean) -> Unit = {},
    replayGainEnabled: Boolean = false,
    onToggleReplayGain: (Boolean) -> Unit = {},
    replayGainMode: ReplayGainMode = ReplayGainMode.TRACK,
    onSelectReplayGainMode: (ReplayGainMode) -> Unit = {},
    replayGainPreAmpDb: Float = 0f,
    onChangeReplayGainPreAmpDb: (Float) -> Unit = {},
    replayGainPreventClipping: Boolean = true,
    onTogglePreventClipping: (Boolean) -> Unit = {},
    eqSettings: EqDspSettings = EqDspSettings(),
    onUpdateEqSettings: ((EqDspSettings) -> EqDspSettings) -> Unit = {},
    onResetEqSettings: () -> Unit = {},
    eqController: EqController? = null,
    outputState: com.kana.audio.OutputState? = null,
    onOpenOutputSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    fun playSongs(list: List<Song>, idx: Int, shuffle: Boolean = false) {
        onPlaySongList(list, idx, shuffle)
    }
    fun playSongsWithPlaylist(list: List<Song>, idx: Int, pl: CustomPlaylist?, shuffle: Boolean = false) {
        onPlaySongListWithPlaylist(list, idx, pl, shuffle)
    }

    // Intercept back navigation when browsing inside Library sub-views
    BackHandler(enabled = currentTab == MainNavTab.LIBRARY && librarySubView != LibrarySubView.Root) {
        onSubViewChange(
            when (librarySubView) {
                is LibrarySubView.PlaylistDetail -> LibrarySubView.Playlists
                is LibrarySubView.ArtistDetail -> LibrarySubView.Artists
                is LibrarySubView.Albums -> LibrarySubView.Root
                is LibrarySubView.GenreDetail -> LibrarySubView.Genres
                is LibrarySubView.Genres -> LibrarySubView.Root
                is LibrarySubView.FolderDetail -> LibrarySubView.Folders
                is LibrarySubView.Folders -> LibrarySubView.Root
                else -> LibrarySubView.Root
            }
        )
    }

    val isLight = KanaTheme.colors.isLight
    val backgroundModifier = if (isGlassEnabled || KanaTheme.isKawaiiPop) {
        Modifier
    } else {
        Modifier.background(KanaTheme.colors.background)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(backgroundModifier)
            .statusBarsPadding()
    ) {
        when {
            !hasPermission -> {
                PermissionRequiredView(onRequestPermission = onRequestPermission)
            }
            isLoading && songs.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = KanaTheme.colors.accent)
                }
            }
            else -> {
                val pullRefreshState = rememberPullToRefreshState()
                val (genreMap, genreSummaries) = remember(songs) { GenreHelper.getGenreData(songs) }

                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    state = pullRefreshState,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        PullToRefreshDefaults.Indicator(
                            state = pullRefreshState,
                            isRefreshing = isRefreshing,
                            containerColor = if (isGlassEnabled) {
                                if (isLight) Color(0xFFF2F5FB) else Color(0xFF1A1E2E)
                            } else KanaTheme.colors.surfaceElevated,
                            color = KanaTheme.colors.accent,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            val isForward = targetState.ordinal > initialState.ordinal
                            val enterEasing = CubicBezierEasing(0.16f, 0.90f, 0.24f, 1.0f)
                            val exitEasing = FastOutLinearInEasing

                            if (isForward) {
                                (slideInHorizontally(
                                    animationSpec = tween(durationMillis = 230, easing = enterEasing),
                                    initialOffsetX = { fullWidth -> (fullWidth * 0.14f).roundToInt() }
                                ) + fadeIn(animationSpec = tween(durationMillis = 190, easing = LinearOutSlowInEasing))).togetherWith(
                                    slideOutHorizontally(
                                        animationSpec = tween(durationMillis = 160, easing = exitEasing),
                                        targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).roundToInt() }
                                    ) + fadeOut(animationSpec = tween(durationMillis = 130))
                                )
                            } else {
                                (slideInHorizontally(
                                    animationSpec = tween(durationMillis = 230, easing = enterEasing),
                                    initialOffsetX = { fullWidth -> -(fullWidth * 0.14f).roundToInt() }
                                ) + fadeIn(animationSpec = tween(durationMillis = 190, easing = LinearOutSlowInEasing))).togetherWith(
                                    slideOutHorizontally(
                                        animationSpec = tween(durationMillis = 160, easing = exitEasing),
                                        targetOffsetX = { fullWidth -> (fullWidth * 0.08f).roundToInt() }
                                    ) + fadeOut(animationSpec = tween(durationMillis = 130))
                                )
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "MainTabsAnimatedContent"
                    ) { tab ->
                        when (tab) {
                            MainNavTab.HOME -> {
                                HomeView(
                                    songs = songs,
                                    albums = albums,
                                    recentlyPlayedSongs = recentlyPlayedSongs,
                                    mostPlayedSongs = mostPlayedSongs,
                                    currentPlayingUri = currentPlayingUri,
                                    thumbnailLoader = thumbnailLoader,
                                    currentLanguage = currentLanguage,
                                    isGlassEnabled = isGlassEnabled,
                                    onSongClick = { s ->
                                        val idx = songs.indexOf(s).coerceAtLeast(0)
                                        playSongs(songs, idx)
                                    },
                                    onAlbumClick = onAlbumClick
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
                                                animationSpec = tween(190, easing = enterEasing),
                                                initialOffsetX = { fullWidth -> (fullWidth * 0.18f).roundToInt() }
                                            ) + fadeIn(animationSpec = tween(140))).togetherWith(
                                                slideOutHorizontally(
                                                    animationSpec = tween(150, easing = exitEasing),
                                                    targetOffsetX = { fullWidth -> -(fullWidth * 0.10f).roundToInt() }
                                                ) + fadeOut(animationSpec = tween(110))
                                            )
                                        } else {
                                            (slideInHorizontally(
                                                animationSpec = tween(190, easing = enterEasing),
                                                initialOffsetX = { fullWidth -> -(fullWidth * 0.10f).roundToInt() }
                                            ) + fadeIn(animationSpec = tween(140))).togetherWith(
                                                slideOutHorizontally(
                                                    animationSpec = tween(150, easing = exitEasing),
                                                    targetOffsetX = { fullWidth -> (fullWidth * 0.18f).roundToInt() }
                                                ) + fadeOut(animationSpec = tween(110))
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
                                                activePlaylistId = activePlaylistId,
                                                lastPlayedPlaylistId = lastPlayedPlaylistId,
                                                genreSummaries = genreSummaries,
                                                isGlassEnabled = isGlassEnabled,
                                                onSongClick = { s ->
                                                    val idx = songs.indexOf(s).coerceAtLeast(0)
                                                    playSongs(songs, idx)
                                                },
                                                onRecentlyPlayedClick = { s ->
                                                    val idx = recentlyPlayedSongs.indexOf(s).coerceAtLeast(0)
                                                    playSongs(recentlyPlayedSongs, idx)
                                                },
                                                onMostPlayedClick = { s ->
                                                    val idx = mostPlayedSongs.indexOf(s).coerceAtLeast(0)
                                                    playSongs(mostPlayedSongs, idx)
                                                },
                                                onAlbumClick = onAlbumClick,
                                                onOpenSubView = { onSubViewChange(it) }
                                            )
                                    }
                                    LibrarySubView.Playlists -> {
                                        PlaylistsView(
                                            playlists = customPlaylists,
                                            songs = songs,
                                            mostPlayedSongs = mostPlayedSongs,
                                            recentlyPlayedSongs = recentlyPlayedSongs,
                                            thumbnailLoader = thumbnailLoader,
                                            activePlaylistId = activePlaylistId,
                                            lastPlayedPlaylistId = lastPlayedPlaylistId,
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Root) },
                                            onPlaylistClick = { onSubViewChange(LibrarySubView.PlaylistDetail(it)) },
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
                                            activePlaylistId = activePlaylistId,
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Playlists) },
                                            onSongClick = { s ->
                                                val idx = plSongs.indexOf(s).coerceAtLeast(0)
                                                playSongsWithPlaylist(plSongs, idx, currentPl)
                                            },
                                            onPlayAll = { plList ->
                                                if (plList.isNotEmpty()) playSongsWithPlaylist(plList, 0, currentPl, false)
                                            },
                                            onShuffleAll = { plList ->
                                                if (plList.isNotEmpty()) playSongsWithPlaylist(plList, 0, currentPl, true)
                                            },
                                            onAddSong = { uri -> onAddSongToPlaylist(currentPl.id, uri) },
                                            onRemoveSong = { uri -> onRemoveSongFromPlaylist(currentPl.id, uri) },
                                            onSongOptions = { s -> onSongOptions(s, currentPl.id) },
                                            onSwipeToQueue = onSwipeToQueue
                                        )
                                    }
                                    LibrarySubView.Artists -> {
                                        ArtistsListView(
                                            songs = songs,
                                            albums = albums,
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Root) },
                                            onArtistClick = { onSubViewChange(LibrarySubView.ArtistDetail(it)) }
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
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Artists) },
                                            onSongClick = { s ->
                                                val idx = artistSongs.indexOf(s).coerceAtLeast(0)
                                                playSongs(artistSongs, idx)
                                            },
                                            onAlbumClick = onAlbumClick,
                                            onSongOptions = { s -> onSongOptions(s, null) },
                                            onSwipeToQueue = onSwipeToQueue
                                        )
                                    }
                                    LibrarySubView.Albums -> {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            SubViewHeader(
                                                title = stringResource(id = R.string.albums),
                                                onBackClick = { onSubViewChange(LibrarySubView.Root) },
                                                isGlassEnabled = isGlassEnabled
                                            )
                                            AlbumsView(albums = albums, thumbnailLoader = thumbnailLoader, onAlbumClick = onAlbumClick)
                                        }
                                    }
                                    LibrarySubView.Genres -> {
                                        GenresListView(
                                            genreSummaries = genreSummaries,
                                            thumbnailLoader = thumbnailLoader,
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Root) },
                                            onGenreClick = { onSubViewChange(LibrarySubView.GenreDetail(it)) }
                                        )
                                    }
                                    is LibrarySubView.GenreDetail -> {
                                        val genreSongs = remember(genreMap, sub.genreName) {
                                            genreMap[sub.genreName] ?: emptyList()
                                        }
                                        val genreAlbums = remember(albums, genreSongs) {
                                            if (genreSongs.isEmpty()) emptyList()
                                            else {
                                                val albumIds = genreSongs.mapTo(HashSet(genreSongs.size)) { it.albumId }
                                                albums.filter { it.id in albumIds }
                                            }
                                        }
                                        val genreArtists = remember(genreSongs) {
                                            if (genreSongs.isEmpty()) emptyList()
                                            else {
                                                genreSongs.mapTo(java.util.TreeSet()) { it.artist }.toList()
                                            }
                                        }
                                        GenreDetailView(
                                            genreName = sub.genreName,
                                            songs = genreSongs,
                                            albums = genreAlbums,
                                            artists = genreArtists,
                                            currentPlayingUri = currentPlayingUri,
                                            thumbnailLoader = thumbnailLoader,
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Genres) },
                                            onSongClick = { s ->
                                                val idx = genreSongs.indexOf(s).coerceAtLeast(0)
                                                playSongs(genreSongs, idx)
                                            },
                                            onPlayAll = {
                                                if (genreSongs.isNotEmpty()) playSongs(genreSongs, 0, false)
                                            },
                                            onShuffleAll = {
                                                if (genreSongs.isNotEmpty()) playSongs(genreSongs, 0, true)
                                            },
                                            onAlbumClick = onAlbumClick,
                                            onArtistClick = { artistName ->
                                                onSubViewChange(LibrarySubView.ArtistDetail(artistName))
                                            },
                                            onSongOptions = { s -> onSongOptions(s, null) },
                                            onSwipeToQueue = onSwipeToQueue
                                        )
                                    }
                                    LibrarySubView.Folders -> {
                                        FoldersListView(
                                            songs = songs,
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Root) },
                                            onFolderClick = { onSubViewChange(LibrarySubView.FolderDetail(it)) }
                                        )
                                    }
                                    is LibrarySubView.FolderDetail -> {
                                        val folderSongs = remember(songs, sub.folderName) {
                                            songs.filter { it.folderPath == sub.folderName || it.folder == sub.folderName }
                                        }
                                        FolderDetailView(
                                            folderName = sub.folderName,
                                            songs = folderSongs,
                                            currentPlayingUri = currentPlayingUri,
                                            thumbnailLoader = thumbnailLoader,
                                            isGlassEnabled = isGlassEnabled,
                                            onBackClick = { onSubViewChange(LibrarySubView.Folders) },
                                            onSongClick = { s ->
                                                val idx = folderSongs.indexOf(s).coerceAtLeast(0)
                                                playSongs(folderSongs, idx)
                                            },
                                            onPlayAll = {
                                                if (folderSongs.isNotEmpty()) playSongs(folderSongs, 0, false)
                                            },
                                            onShuffleAll = {
                                                if (folderSongs.isNotEmpty()) playSongs(folderSongs, 0, true)
                                            },
                                            onSongOptions = { s -> onSongOptions(s, null) },
                                            onSwipeToQueue = onSwipeToQueue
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
                                isGlassEnabled = isGlassEnabled,
                                onSongClick = { s ->
                                    val idx = songs.indexOf(s).coerceAtLeast(0)
                                    playSongs(songs, idx)
                                },
                                onAlbumClick = onAlbumClick,
                                onSongOptions = { s -> onSongOptions(s, null) },
                                onSwipeToQueue = onSwipeToQueue
                            )
                        }
                        MainNavTab.EQUALIZER -> {
                            EqualizerScreen(
                                isGlassEnabled = isGlassEnabled,
                                songAccent = songAccent,
                                eqSettings = eqSettings,
                                eqController = eqController,
                                outputState = outputState,
                                onOpenOutputSheet = onOpenOutputSheet
                            )
                        }
                        MainNavTab.SETTINGS -> {
                            SettingsView(
                                currentMode = currentMode,
                                onModeSelected = onModeSelected,
                                currentLanguage = currentLanguage,
                                onLanguageSelected = onLanguageSelected,
                                directOutputEnabled = directOutputEnabled,
                                onToggleDirectOutput = onToggleDirectOutput,
                                minDurationSeconds = minDurationSeconds,
                                isFolderBlacklistEnabled = isFolderBlacklistEnabled,
                                onOpenFilterSheet = onOpenFilterSheet,
                                onOpenTagEditor = { onOpenTagEditor(null) },
                                fullCoverArtEnabled = fullCoverArtEnabled,
                                onToggleFullCoverArt = onToggleFullCoverArt,
                                audioVisualizerEnabled = audioVisualizerEnabled,
                                onToggleAudioVisualizer = onToggleAudioVisualizer,
                                isGlassEnabled = isGlassEnabled,
                                onToggleGlass = onToggleGlass,
                                accentPreset = accentPreset,
                                onAccentPresetSelected = onAccentPresetSelected,
                                miniPlayerStyle = miniPlayerStyle,
                                onMiniPlayerStyleSelected = onMiniPlayerStyleSelected,
                                nowPlayingCoverStyle = nowPlayingCoverStyle,
                                onNowPlayingCoverStyleSelected = onNowPlayingCoverStyleSelected,
                                cornerStyle = cornerStyle,
                                onCornerStyleSelected = onCornerStyleSelected,
                                currentSongAccent = songAccent,
                                crossfadeEnabled = crossfadeEnabled,
                                onToggleCrossfade = onToggleCrossfade,
                                crossfadeDurationSeconds = crossfadeDurationSeconds,
                                onChangeCrossfadeDuration = onChangeCrossfadeDuration,
                                gaplessEnabled = gaplessEnabled,
                                onToggleGapless = onToggleGapless,
                                replayGainEnabled = replayGainEnabled,
                                onToggleReplayGain = onToggleReplayGain,
                                replayGainMode = replayGainMode,
                                onSelectReplayGainMode = onSelectReplayGainMode,
                                replayGainPreAmpDb = replayGainPreAmpDb,
                                onChangeReplayGainPreAmpDb = onChangeReplayGainPreAmpDb,
                                replayGainPreventClipping = replayGainPreventClipping,
                                onTogglePreventClipping = onTogglePreventClipping,
                                eqSettings = eqSettings,
                                onUpdateEqSettings = onUpdateEqSettings,
                                onResetEqSettings = onResetEqSettings,
                                eqController = eqController,
                                outputState = outputState,
                                onOpenOutputSheet = onOpenOutputSheet
                            )
                        }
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
    activePlaylistId: String? = null,
    lastPlayedPlaylistId: String? = null,
    genreSummaries: List<GenreSummary> = emptyList(),
    isGlassEnabled: Boolean = false,
    onSongClick: (Song) -> Unit,
    onRecentlyPlayedClick: (Song) -> Unit = onSongClick,
    onMostPlayedClick: (Song) -> Unit = onSongClick,
    onAlbumClick: (Album) -> Unit,
    onOpenSubView: (LibrarySubView) -> Unit
) {
    val activeOrLastPlayedPl = remember(customPlaylists, activePlaylistId, lastPlayedPlaylistId) {
        customPlaylists.find { it.id == activePlaylistId }
            ?: customPlaylists.find { it.id == lastPlayedPlaylistId }
    }

    val genreBadgeCount = remember(genreSummaries, songs.size) {
        if (genreSummaries.isEmpty()) {
            if (songs.isNotEmpty()) 1 else 0
        } else {
            genreSummaries.count { it.genre != "Unknown Genre" }.coerceAtLeast(if (songs.isNotEmpty()) 1 else 0)
        }
    }

    val nowPlayingPrefix = stringResource(id = R.string.now_playing_prefix)
    val lastPlayedPrefix = stringResource(id = R.string.last_played_prefix)
    val playlistSubtitle = remember(activeOrLastPlayedPl, activePlaylistId, nowPlayingPrefix, lastPlayedPrefix) {
        activeOrLastPlayedPl?.let { pl ->
            if (pl.id == activePlaylistId) {
                String.format(nowPlayingPrefix, pl.name)
            } else {
                String.format(lastPlayedPrefix, pl.name)
            }
        }
    }

    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        // 1. Header: "Library"
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.library),
                    style = KanaTheme.typography.titleScreen.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground
                )
            }
        }

        // 2. Category Rows: Playlists, Artists, Albums, Genres, Folders
        item {
            val groupShape = RoundedCornerShape(20.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .then(
                        when {
                            isKawaii -> Modifier
                                .padding(bottom = BerryPopTokens.ShadowOffset)
                                .stickerOutline(
                                    shape = groupShape,
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = BerryPopTokens.StrokeWidth,
                                    shadowOffset = BerryPopTokens.ShadowOffset,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                            isGlassEnabled -> Modifier
                                .border(Glassmorphism.specularBorder(isLight), groupShape)
                                .clip(groupShape)
                                .background(Glassmorphism.cardFillBrush(isLight))
                            else -> Modifier
                        }
                    )
            ) {
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_playlist,
                    title = stringResource(id = R.string.playlists),
                    badgeCount = customPlaylists.size,
                    subtitle = playlistSubtitle,
                    isGlassEnabled = isGlassEnabled,
                    onClick = { onOpenSubView(LibrarySubView.Playlists) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_person,
                    title = stringResource(id = R.string.artists),
                    badgeCount = songs.map { it.artist }.distinct().size,
                    isGlassEnabled = isGlassEnabled,
                    onClick = { onOpenSubView(LibrarySubView.Artists) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_album,
                    title = stringResource(id = R.string.albums),
                    badgeCount = albums.size,
                    isGlassEnabled = isGlassEnabled,
                    onClick = { onOpenSubView(LibrarySubView.Albums) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_genre,
                    title = stringResource(id = R.string.genres),
                    badgeCount = genreBadgeCount,
                    isGlassEnabled = isGlassEnabled,
                    onClick = { onOpenSubView(LibrarySubView.Genres) }
                )
                LibraryCategoryRow(
                    iconRes = R.drawable.ic_folder,
                    title = stringResource(id = R.string.folders),
                    badgeCount = songs.map { it.folder }.distinct().size,
                    isGlassEnabled = isGlassEnabled,
                    showBottomDivider = !(isGlassEnabled || isKawaii),
                    onClick = { onOpenSubView(LibrarySubView.Folders) }
                )
            }
        }

        // Divider / Spacer
        item {
            if (isGlassEnabled || isKawaii) {
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(0.5.dp)
                        .background(KanaTheme.colors.outline)
                )
            }
        }

        // 2.5 Quick Access: Currently Playing / Last Played Playlist
        if (activeOrLastPlayedPl != null) {
            item {
                ActivePlaylistBannerCard(
                    playlist = activeOrLastPlayedPl,
                    isActive = activeOrLastPlayedPl.id == activePlaylistId,
                    songs = songs,
                    thumbnailLoader = thumbnailLoader,
                    isGlassEnabled = isGlassEnabled,
                    onClick = { onOpenSubView(LibrarySubView.PlaylistDetail(activeOrLastPlayedPl)) }
                )
            }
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
                    items(albums.take(10), key = { it.id }, contentType = { "album_carousel" }) { album ->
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
                    items(recentlyPlayedSongs.take(10), key = { it.mediaUri.toString() }, contentType = { "song_carousel" }) { song ->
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
                    items(mostPlayedSongs.take(10), key = { it.mediaUri.toString() }, contentType = { "song_carousel" }) { song ->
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
    subtitle: String? = null,
    isGlassEnabled: Boolean = false,
    showBottomDivider: Boolean = true,
    onClick: () -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val isLight = KanaTheme.colors.isLight
    val useCardInsets = isGlassEnabled || isKawaii

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (useCardInsets) 16.dp else 0.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isKawaii) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BerryPopTokens.Blush)
                        .border(1.5.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = BerryPopTokens.Ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = KanaTheme.colors.accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = KanaTheme.typography.titleItem.copy(
                        fontSize = 17.sp,
                        fontWeight = if (isKawaii) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = KanaTheme.colors.onBackground
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                        color = KanaTheme.colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (badgeCount > 0) {
                if (isKawaii) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(BerryPopTokens.Blush)
                            .border(1.5.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeCount.toString(),
                            style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                            color = BerryPopTokens.Ink
                        )
                    }
                } else {
                    Text(
                        text = badgeCount.toString(),
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        if (showBottomDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (useCardInsets) Modifier.padding(start = 56.dp, end = 16.dp) else Modifier)
                    .height(if (isKawaii) 1.dp else 0.5.dp)
                    .background(
                        when {
                            isKawaii -> BerryPopTokens.Ink.copy(alpha = 0.14f)
                            isGlassEnabled -> if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.10f)
                            else -> KanaTheme.colors.outline
                        }
                    )
            )
        }
    }
}

@Composable
private fun ActivePlaylistBannerCard(
    playlist: CustomPlaylist,
    isActive: Boolean,
    songs: List<Song>,
    thumbnailLoader: ThumbnailLoader?,
    isGlassEnabled: Boolean = false,
    onClick: () -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val firstSong = remember(playlist.songUris, songs) {
        playlist.songUris.firstOrNull()?.let { uriStr ->
            songs.find { it.mediaUri.toString() == uriStr }
        }
    }
    val cardShape = RoundedCornerShape(if (isGlassEnabled || isKawaii) 18.dp else 16.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(
                when {
                    isKawaii -> Modifier
                        .padding(bottom = BerryPopTokens.ShadowOffset)
                        .stickerOutline(
                            shape = cardShape,
                            fill = BerryPopTokens.Paper,
                            strokeWidth = BerryPopTokens.StrokeWidth,
                            shadowOffset = BerryPopTokens.ShadowOffset,
                            outlineColor = BerryPopTokens.Ink,
                            shadowColor = BerryPopTokens.Ink
                        )
                    isGlassEnabled -> Modifier
                        .border(Glassmorphism.specularBorder(isLight), cardShape)
                        .clip(cardShape)
                        .background(Glassmorphism.cardFillBrush(isLight))
                    else -> Modifier
                        .clip(cardShape)
                        .background(KanaTheme.colors.surfaceElevated)
                }
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (firstSong != null) {
                CoverArt(
                    artworkUri = firstSong.artworkUri ?: firstSong.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 10.dp,
                    sizeDp = 52,
                    modifier = Modifier
                        .size(52.dp)
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp)) else Modifier)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isKawaii) BerryPopTokens.Blush else KanaTheme.colors.accent.copy(alpha = 0.15f))
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_playlist),
                        contentDescription = null,
                        tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = if (isActive) R.drawable.ic_play else R.drawable.ic_playlist),
                        contentDescription = null,
                        tint = KanaTheme.colors.accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isActive) stringResource(id = R.string.now_playing).uppercase() else stringResource(id = R.string.last_played).uppercase(),
                        style = KanaTheme.typography.caption.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = KanaTheme.colors.accent
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = playlist.name,
                    style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isActive) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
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

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = KanaTheme.colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SubViewHeader(
    title: String,
    onBackClick: () -> Unit,
    actionIconRes: Int? = null,
    onActionClick: (() -> Unit)? = null,
    isGlassEnabled: Boolean = false
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val glassBtnBg = if (isLight) Color.White.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.14f)
    val glassBtnBorder = BorderStroke(1.dp, Color.White.copy(alpha = if (isLight) 0.85f else 0.24f))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = when {
                isKawaii -> Modifier
                    .size(38.dp)
                    .padding(bottom = 2.dp, end = 2.dp)
                    .stickerOutline(
                        shape = CircleShape,
                        fill = BerryPopTokens.Paper,
                        strokeWidth = 2.dp,
                        shadowOffset = 2.dp,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink
                    )
                isGlassEnabled -> Modifier
                    .size(38.dp)
                    .border(glassBtnBorder, CircleShape)
                    .clip(CircleShape)
                    .background(glassBtnBg)
                else -> Modifier
            }
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_back),
                contentDescription = "Back to Library",
                tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                modifier = Modifier.size(if (isGlassEnabled || isKawaii) 20.dp else 24.dp)
            )
        }

        Spacer(modifier = Modifier.width(if (isGlassEnabled || isKawaii) 10.dp else 0.dp))

        Text(
            text = title,
            style = KanaTheme.typography.titleNowPlaying.copy(fontWeight = FontWeight.Bold),
            color = KanaTheme.colors.onBackground,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (actionIconRes != null && onActionClick != null) {
            IconButton(
                onClick = onActionClick,
                modifier = when {
                    isKawaii -> Modifier
                        .size(38.dp)
                        .padding(bottom = 2.dp, end = 2.dp)
                        .stickerOutline(
                            shape = CircleShape,
                            fill = BerryPopTokens.Paper,
                            strokeWidth = 2.dp,
                            shadowOffset = 2.dp,
                            outlineColor = BerryPopTokens.Ink,
                            shadowColor = BerryPopTokens.Ink
                        )
                    isGlassEnabled -> Modifier
                        .size(38.dp)
                        .border(glassBtnBorder, CircleShape)
                        .clip(CircleShape)
                        .background(glassBtnBg)
                    else -> Modifier
                }
            ) {
                Icon(
                    painter = painterResource(id = actionIconRes),
                    contentDescription = null,
                    tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                    modifier = Modifier.size(if (isGlassEnabled || isKawaii) 20.dp else 24.dp)
                )
            }
        }
    }
}

@Composable
private fun PlaylistsView(
    playlists: List<CustomPlaylist>,
    songs: List<Song>,
    mostPlayedSongs: List<Song> = emptyList(),
    recentlyPlayedSongs: List<Song> = emptyList(),
    thumbnailLoader: ThumbnailLoader?,
    activePlaylistId: String? = null,
    lastPlayedPlaylistId: String? = null,
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onPlaylistClick: (CustomPlaylist) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    val isKawaii = KanaTheme.isKawaiiPop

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

    // Smart Playlists data
    val smartTopTracks = remember(mostPlayedSongs) {
        CustomPlaylist("smart_top_tracks", "Sering Diputar", mostPlayedSongs.map { it.mediaUri.toString() })
    }
    val recentlyAddedSongs = remember(songs) {
        songs.sortedByDescending { it.id }.take(50)
    }
    val smartRecentlyAdded = remember(recentlyAddedSongs) {
        CustomPlaylist("smart_recently_added", "Baru Ditambahkan", recentlyAddedSongs.map { it.mediaUri.toString() })
    }
    val losslessSongs = remember(songs) {
        songs.filter {
            it.filePath.endsWith(".flac", ignoreCase = true) ||
            it.filePath.endsWith(".wav", ignoreCase = true) ||
            it.filePath.endsWith(".alac", ignoreCase = true) ||
            it.filePath.endsWith(".aiff", ignoreCase = true) ||
            it.filePath.endsWith(".dsf", ignoreCase = true) ||
            it.filePath.endsWith(".dff", ignoreCase = true)
        }
    }
    val smartLossless = remember(losslessSongs) {
        CustomPlaylist("smart_lossless", "Koleksi Hi-Res (Lossless)", losslessSongs.map { it.mediaUri.toString() })
    }
    val favoritePlaylist = remember(playlists) {
        playlists.find { it.name.equals("Favorit", ignoreCase = true) || it.name.equals("Favorites", ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        item {
            SubViewHeader(
                title = stringResource(id = R.string.playlists),
                onBackClick = onBackClick,
                actionIconRes = R.drawable.ic_add,
                onActionClick = { showCreateDialog = true },
                isGlassEnabled = isGlassEnabled
            )
        }

        // Section: Smart Playlists (Playlist Otomatis)
        item {
            Text(
                text = "Playlist Otomatis",
                style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 6.dp)
            )
        }

        // 1. Favorit
        item {
            val favCount = favoritePlaylist?.songUris?.size ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val pl = favoritePlaylist ?: CustomPlaylist("smart_favorites", "Favorit", emptyList())
                        onPlaylistClick(pl)
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.15f))
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_favorite),
                        contentDescription = "Favorit",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Favorit",
                        style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = "$favCount lagu",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 2. Sering Diputar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlaylistClick(smartTopTracks) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.15f))
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_flash),
                        contentDescription = "Sering Diputar",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sering Diputar",
                        style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = "${mostPlayedSongs.size} lagu paling sering didengar",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 3. Baru Ditambahkan
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlaylistClick(smartRecentlyAdded) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF10B981).copy(alpha = 0.15f))
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_sync),
                        contentDescription = "Baru Ditambahkan",
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Baru Ditambahkan",
                        style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = "${recentlyAddedSongs.size} lagu terbaru",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 4. Koleksi Hi-Res (Lossless)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlaylistClick(smartLossless) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isKawaii) BerryPopTokens.Blush else KanaTheme.colors.accent.copy(alpha = 0.15f))
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_speaker),
                        contentDescription = "Hi-Res Lossless",
                        tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Koleksi Hi-Res (Lossless)",
                        style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.SemiBold),
                        color = KanaTheme.colors.onBackground
                    )
                    Text(
                        text = "${losslessSongs.size} lagu FLAC / WAV",
                        style = KanaTheme.typography.caption,
                        color = KanaTheme.colors.onSurfaceVariant
                    )
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Section: Custom Playlists (Playlist Kustom)
        item {
            Text(
                text = "Playlist Kustom",
                style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                color = KanaTheme.colors.onBackground,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 6.dp)
            )
        }

        // New playlist card button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCreateDialog = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isKawaii) BerryPopTokens.Blush else KanaTheme.colors.accent.copy(alpha = 0.15f))
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(12.dp)) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = "New Playlist",
                        tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                        modifier = Modifier.size(26.dp)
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
                val isActive = playlist.id == activePlaylistId
                val isLastPlayed = playlist.id == lastPlayedPlaylistId
                val firstSong = remember(playlist.songUris, songs) {
                    playlist.songUris.firstOrNull()?.let { uriStr ->
                        songs.find { it.mediaUri.toString() == uriStr }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlaylistClick(playlist) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (firstSong != null) {
                        CoverArt(
                            artworkUri = firstSong.artworkUri ?: firstSong.mediaUri,
                            thumbnailLoader = thumbnailLoader,
                            cornerRadius = 10.dp,
                            sizeDp = 56,
                            modifier = Modifier
                                .size(52.dp)
                                .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp)) else Modifier)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isKawaii -> BerryPopTokens.Blush
                                        isActive -> KanaTheme.colors.accent.copy(alpha = 0.15f)
                                        else -> KanaTheme.colors.surfaceElevated
                                    }
                                )
                                .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp)) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_playlist),
                                contentDescription = null,
                                tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        if (isActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 2.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_play),
                                    contentDescription = null,
                                    tint = KanaTheme.colors.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(id = R.string.now_playing).uppercase(),
                                    style = KanaTheme.typography.caption.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = KanaTheme.colors.accent
                                )
                            }
                        } else if (isLastPlayed) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.last_played).uppercase(),
                                    style = KanaTheme.typography.caption.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = KanaTheme.colors.accent.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Text(
                            text = playlist.name,
                            style = KanaTheme.typography.titleItem.copy(fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (isActive) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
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
    activePlaylistId: String? = null,
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShuffleAll: (List<Song>) -> Unit = {},
    onAddSong: (String) -> Unit,
    onRemoveSong: (String) -> Unit,
    onSongOptions: (Song) -> Unit = {},
    onSwipeToQueue: (Song) -> Unit = {}
) {
    val isActive = playlist.id == activePlaylistId
    val isLight = KanaTheme.colors.isLight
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
                                CoverArt(
                                    artworkUri = song.artworkUri ?: song.mediaUri,
                                    thumbnailLoader = thumbnailLoader,
                                    cornerRadius = 8.dp,
                                    sizeDp = 40,
                                    modifier = Modifier.size(40.dp)
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.title,
                                        style = KanaTheme.typography.body.copy(fontWeight = FontWeight.Medium),
                                        color = KanaTheme.colors.onBackground,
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
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        item {
            SubViewHeader(
                title = playlist.name,
                onBackClick = onBackClick,
                actionIconRes = R.drawable.ic_add,
                onActionClick = { showAddSongsDialog = true },
                isGlassEnabled = isGlassEnabled
            )
        }

        if (isActive) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(KanaTheme.colors.accent.copy(alpha = 0.15f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_play),
                                contentDescription = null,
                                tint = KanaTheme.colors.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(id = R.string.now_playing),
                                style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
                                color = KanaTheme.colors.accent
                            )
                        }
                    }
                }
            }
        }

        item {
            val isKawaii = KanaTheme.isKawaiiPop
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isKawaii) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .padding(bottom = 3.dp, end = 2.dp)
                            .alpha(if (playlistSongs.isNotEmpty()) 1f else 0.5f)
                            .stickerOutline(
                                shape = RoundedCornerShape(50),
                                fill = BerryPopTokens.Accent,
                                strokeWidth = 2.dp,
                                shadowOffset = 3.dp,
                                outlineColor = BerryPopTokens.Ink,
                                shadowColor = BerryPopTokens.Ink
                            )
                            .clickable(enabled = playlistSongs.isNotEmpty()) { onPlayAll(playlistSongs) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_play), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Play All", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .padding(bottom = 3.dp, end = 2.dp)
                            .alpha(if (playlistSongs.isNotEmpty()) 1f else 0.5f)
                            .stickerOutline(
                                shape = RoundedCornerShape(50),
                                fill = BerryPopTokens.Blush,
                                strokeWidth = 2.dp,
                                shadowOffset = 3.dp,
                                outlineColor = BerryPopTokens.Ink,
                                shadowColor = BerryPopTokens.Ink
                            )
                            .clickable(enabled = playlistSongs.isNotEmpty()) { onShuffleAll(playlistSongs) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_shuffle), contentDescription = null, tint = BerryPopTokens.Ink, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Shuffle", color = BerryPopTokens.Ink, fontWeight = FontWeight.Bold)
                    }
                } else {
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
                        onClick = { onShuffleAll(playlistSongs) },
                        enabled = playlistSongs.isNotEmpty(),
                        border = if (isGlassEnabled) Glassmorphism.specularBorder(isLight) else null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGlassEnabled) {
                                if (isLight) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.12f)
                            } else KanaTheme.colors.surfaceElevated
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_shuffle), contentDescription = null, tint = KanaTheme.colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Shuffle", color = KanaTheme.colors.onBackground)
                    }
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
            items(playlistSongs, key = { it.mediaUri.toString() }, contentType = { "song_row" }) { song ->
                val isPlaying = song.mediaUri == currentPlayingUri
                SongRowItem(
                    song = song,
                    isPlaying = isPlaying,
                    thumbnailLoader = thumbnailLoader,
                    onClick = { onSongClick(song) },
                    onLongClick = { onSongOptions(song) },
                    onOptionsClick = { onSongOptions(song) },
                    onSwipeToQueue = { onSwipeToQueue(song) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ArtistsListView(
    songs: List<Song>,
    albums: List<Album>,
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onArtistClick: (String) -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val artists = remember(songs) {
        songs.map { it.artist }.distinct().sorted()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        item {
            SubViewHeader(
                title = stringResource(id = R.string.artists),
                onBackClick = onBackClick,
                isGlassEnabled = isGlassEnabled
            )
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
                        .then(
                            when {
                                isKawaii -> Modifier.border(1.8.dp, BerryPopTokens.Ink, CircleShape)
                                isGlassEnabled -> Modifier.border(Glassmorphism.specularBorder(isLight), CircleShape)
                                else -> Modifier
                            }
                        )
                        .clip(CircleShape)
                        .then(
                            when {
                                isKawaii -> Modifier.background(BerryPopTokens.Blush)
                                isGlassEnabled -> Modifier.background(Glassmorphism.cardFillBrush(isLight))
                                else -> Modifier.background(KanaTheme.colors.surfaceElevated)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_person),
                        contentDescription = null,
                        tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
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
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onSongOptions: (Song) -> Unit = {},
    onSwipeToQueue: (Song) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        item {
            SubViewHeader(
                title = artistName,
                onBackClick = onBackClick,
                isGlassEnabled = isGlassEnabled
            )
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

        items(songs, key = { it.mediaUri.toString() }, contentType = { "song_row" }) { song ->
            val isPlaying = song.mediaUri == currentPlayingUri
            SongRowItem(
                song = song,
                isPlaying = isPlaying,
                thumbnailLoader = thumbnailLoader,
                onClick = { onSongClick(song) },
                onLongClick = { onSongOptions(song) },
                onOptionsClick = { onSongOptions(song) },
                onSwipeToQueue = { onSwipeToQueue(song) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun GenresListView(
    genreSummaries: List<GenreSummary>,
    thumbnailLoader: ThumbnailLoader?,
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onGenreClick: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubViewHeader(
            title = stringResource(id = R.string.genres),
            onBackClick = onBackClick,
            isGlassEnabled = isGlassEnabled
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = KanaTheme.spacing.bottomListScrollPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(genreSummaries, key = { it.genre }) { item ->
                GenreGridCard(
                    genre = item.genre,
                    songCount = item.songCount,
                    albumCount = item.albumCount,
                    topArtworkUri = item.topArtworkUri,
                    thumbnailLoader = thumbnailLoader,
                    onClick = { onGenreClick(item.genre) }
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
    val isKawaii = KanaTheme.isKawaiiPop
    val gradientColors = remember(genre) { GenreHelper.getGenreGradient(genre) }
    val cardBrush = remember(gradientColors) { Brush.linearGradient(gradientColors) }
    val cardShape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .then(
                if (isKawaii) {
                    Modifier
                        .padding(bottom = 3.dp, end = 2.dp)
                        .stickerOutline(
                            shape = cardShape,
                            fill = null,
                            strokeWidth = 2.dp,
                            shadowOffset = 3.dp,
                            outlineColor = BerryPopTokens.Ink,
                            shadowColor = BerryPopTokens.Ink
                        )
                } else {
                    Modifier.clip(cardShape)
                }
            )
            .background(cardBrush)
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
            ) {
                CoverArt(
                    artworkUri = topArtworkUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 10.dp,
                    shadowElevation = if (isKawaii) 0.dp else 8.dp,
                    sizeDp = 80,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp)) else Modifier)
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

            val tracksText = if (songCount > 1) stringResource(id = R.string.tracks_count, songCount) else "$songCount track"
            Text(
                text = tracksText,
                style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1
            )
            if (albumCount > 0) {
                val albumsText = if (albumCount > 1) stringResource(id = R.string.albums_count, albumCount) else "$albumCount album"
                Text(
                    text = albumsText,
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
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (String) -> Unit,
    onSongOptions: (Song) -> Unit = {},
    onSwipeToQueue: (Song) -> Unit = {}
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val gradientColors = remember(genreName) { GenreHelper.getGenreGradient(genreName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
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
                        val backBg = if (isGlassEnabled) {
                            if (isLight) Color.White.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.14f)
                        } else KanaTheme.colors.surfaceElevated
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    when {
                                        isKawaii -> Modifier
                                            .padding(bottom = 2.dp, end = 2.dp)
                                            .stickerOutline(
                                                shape = CircleShape,
                                                fill = BerryPopTokens.Paper,
                                                strokeWidth = 2.dp,
                                                shadowOffset = 2.dp,
                                                outlineColor = BerryPopTokens.Ink,
                                                shadowColor = BerryPopTokens.Ink
                                            )
                                        isGlassEnabled -> Modifier
                                            .border(Glassmorphism.specularBorder(isLight), CircleShape)
                                            .clip(CircleShape)
                                            .background(backBg)
                                        else -> Modifier
                                            .clip(CircleShape)
                                            .background(backBg)
                                    }
                                )
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_back),
                                contentDescription = "Back",
                                tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                                modifier = Modifier.size(if (isGlassEnabled || isKawaii) 20.dp else 24.dp)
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
                        if (isKawaii) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .stickerOutline(
                                        shape = RoundedCornerShape(percent = 50),
                                        fill = BerryPopTokens.Accent,
                                        strokeWidth = 2.dp,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                                    .clickable(onClick = onPlayAll),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_play),
                                    contentDescription = "Play All",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "Play", style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold), color = Color.White)
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .padding(bottom = 3.dp, end = 2.dp)
                                    .stickerOutline(
                                        shape = RoundedCornerShape(percent = 50),
                                        fill = BerryPopTokens.Blush,
                                        strokeWidth = 2.dp,
                                        shadowOffset = 3.dp,
                                        outlineColor = BerryPopTokens.Ink,
                                        shadowColor = BerryPopTokens.Ink
                                    )
                                    .clickable(onClick = onShuffleAll),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_shuffle),
                                    contentDescription = "Shuffle",
                                    tint = BerryPopTokens.Ink,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Shuffle",
                                    style = KanaTheme.typography.titleItem.copy(fontWeight = FontWeight.Bold),
                                    color = BerryPopTokens.Ink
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
                                border = BorderStroke(
                                    1.dp,
                                    if (isGlassEnabled) Color.White.copy(alpha = if (isLight) 0.70f else 0.25f)
                                    else KanaTheme.colors.outline
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isGlassEnabled) {
                                        if (isLight) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)
                                    } else Color.Transparent
                                ),
                                shape = RoundedCornerShape(percent = 50),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_shuffle),
                                    contentDescription = "Shuffle",
                                    tint = KanaTheme.colors.accent,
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
                    items(albums, key = { it.id }) { album ->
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
                    items(artists, key = { it }) { artist ->
                        GenreArtistChip(
                            artist = artist,
                            isGlassEnabled = isGlassEnabled,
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

        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            val isPlaying = song.mediaUri == currentPlayingUri
            SongRowItem(
                song = song,
                isPlaying = isPlaying,
                thumbnailLoader = thumbnailLoader,
                trackNumber = index + 1,
                showCover = true,
                onClick = { onSongClick(song) },
                onLongClick = { onSongOptions(song) },
                onOptionsClick = { onSongOptions(song) },
                onSwipeToQueue = { onSwipeToQueue(song) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun GenreArtistChip(
    artist: String,
    isGlassEnabled: Boolean = false,
    onClick: () -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val chipShape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .then(
                when {
                    isKawaii -> Modifier
                        .padding(bottom = 2.dp, end = 2.dp)
                        .stickerOutline(
                            shape = chipShape,
                            fill = BerryPopTokens.Paper,
                            strokeWidth = 1.8.dp,
                            shadowOffset = 2.dp,
                            outlineColor = BerryPopTokens.Ink,
                            shadowColor = BerryPopTokens.Ink
                        )
                    isGlassEnabled -> Modifier
                        .border(Glassmorphism.specularBorder(isLight), chipShape)
                        .clip(chipShape)
                        .background(Glassmorphism.cardFillBrush(isLight))
                    else -> Modifier
                        .clip(chipShape)
                        .background(KanaTheme.colors.surfaceElevated)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (isKawaii) BerryPopTokens.Blush else KanaTheme.colors.accent.copy(alpha = 0.2f))
                .then(if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_person),
                contentDescription = null,
                tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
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
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onFolderClick: (String) -> Unit
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    var searchQuery by remember { mutableStateOf("") }

    // Map folders with path and songs
    val folderSummaries = remember(songs) {
        songs.groupBy { it.folderPath.ifBlank { it.folder } }
            .map { (path, songList) ->
                val folderName = path.substringAfterLast('/').ifBlank { path }
                Triple(folderName, path, songList)
            }
            .sortedBy { it.first }
    }

    val filteredFolders = remember(searchQuery, folderSummaries) {
        if (searchQuery.isBlank()) folderSummaries
        else folderSummaries.filter { (name, path, _) ->
            name.contains(searchQuery, ignoreCase = true) || path.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        item {
            SubViewHeader(
                title = stringResource(id = R.string.folders),
                onBackClick = onBackClick,
                isGlassEnabled = isGlassEnabled
            )
        }

        if (folderSummaries.size > 4) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari folder musik...", fontSize = 13.sp) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_search),
                            contentDescription = null,
                            tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                        unfocusedBorderColor = when {
                            isKawaii -> BerryPopTokens.Ink
                            isGlassEnabled -> Color.White.copy(alpha = if (isLight) 0.72f else 0.22f)
                            else -> KanaTheme.colors.outline
                        },
                        focusedContainerColor = when {
                            isKawaii -> BerryPopTokens.Paper
                            isGlassEnabled -> if (isLight) Color.White.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.08f)
                            else -> Color.Transparent
                        },
                        unfocusedContainerColor = when {
                            isKawaii -> BerryPopTokens.Paper
                            isGlassEnabled -> if (isLight) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f)
                            else -> Color.Transparent
                        },
                        focusedTextColor = KanaTheme.colors.onBackground,
                        unfocusedTextColor = KanaTheme.colors.onBackground
                    )
                )
            }
        }

        items(filteredFolders) { (folderName, path, songList) ->
            val totalDurationMs = songList.sumOf { it.durationMs }
            val hasHiRes = songList.any { s ->
                val f = s.filePath.lowercase()
                f.endsWith(".flac") || f.endsWith(".wav") || f.endsWith(".alac") || f.endsWith(".dsd")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onFolderClick(path) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .then(
                            when {
                                isKawaii -> Modifier.border(1.8.dp, BerryPopTokens.Ink, iconShape)
                                isGlassEnabled -> Modifier.border(Glassmorphism.specularBorder(isLight), iconShape)
                                else -> Modifier
                            }
                        )
                        .clip(iconShape)
                        .then(
                            when {
                                isKawaii -> Modifier.background(BerryPopTokens.Blush)
                                isGlassEnabled -> Modifier.background(Glassmorphism.cardFillBrush(isLight))
                                else -> Modifier.background(KanaTheme.colors.surfaceElevated)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_folder),
                        contentDescription = null,
                        tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = folderName,
                            style = KanaTheme.typography.titleItem.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = KanaTheme.colors.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasHiRes) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Hi-Res",
                                style = KanaTheme.typography.caption.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = KanaTheme.colors.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(KanaTheme.colors.accent.copy(alpha = 0.15f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = if (path != folderName) path else "Penyimpanan Perangkat",
                        style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                        color = KanaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "${songList.size} trek · ${TimeFormat.formatMs(totalDurationMs)}",
                        style = KanaTheme.typography.caption.copy(fontSize = 11.sp),
                        color = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }

                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = KanaTheme.colors.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FolderDetailView(
    folderName: String,
    songs: List<Song>,
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    isGlassEnabled: Boolean = false,
    onBackClick: () -> Unit,
    onSongClick: (Song) -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongOptions: (Song) -> Unit = {},
    onSwipeToQueue: (Song) -> Unit = {}
) {
    val isLight = KanaTheme.colors.isLight
    val isKawaii = KanaTheme.isKawaiiPop
    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }
    val displayName = remember(folderName) { folderName.substringAfterLast('/').ifBlank { folderName } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        item {
            SubViewHeader(
                title = displayName,
                onBackClick = onBackClick,
                isGlassEnabled = isGlassEnabled
            )
        }

        // Folder Path Breadcrumbs & Stats Card
        item {
            val cardShape = RoundedCornerShape(if (isGlassEnabled || isKawaii) 20.dp else 16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .then(
                        when {
                            isKawaii -> Modifier
                                .padding(bottom = BerryPopTokens.ShadowOffset)
                                .stickerOutline(
                                    shape = cardShape,
                                    fill = BerryPopTokens.Paper,
                                    strokeWidth = BerryPopTokens.StrokeWidth,
                                    shadowOffset = BerryPopTokens.ShadowOffset,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                            isGlassEnabled -> Modifier
                                .border(Glassmorphism.specularBorder(isLight), cardShape)
                                .clip(cardShape)
                                .background(Glassmorphism.cardFillBrush(isLight))
                            else -> Modifier
                                .clip(cardShape)
                                .background(KanaTheme.colors.surfaceElevated)
                        }
                    )
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_folder),
                        contentDescription = null,
                        tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = folderName,
                        style = KanaTheme.typography.caption.copy(fontSize = 12.sp),
                        color = KanaTheme.colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${songs.size} Trek · Durasi Total ${TimeFormat.formatMs(totalDurationMs)}",
                    style = KanaTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = KanaTheme.colors.accent
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Play All & Shuffle Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isKawaii) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .padding(bottom = 2.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = RoundedCornerShape(12.dp),
                                    fill = BerryPopTokens.Accent,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 2.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                                .clickable(onClick = onPlayAll),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_play),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Putar Semua", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .padding(bottom = 2.dp, end = 2.dp)
                                .stickerOutline(
                                    shape = RoundedCornerShape(12.dp),
                                    fill = BerryPopTokens.Blush,
                                    strokeWidth = 2.dp,
                                    shadowOffset = 2.dp,
                                    outlineColor = BerryPopTokens.Ink,
                                    shadowColor = BerryPopTokens.Ink
                                )
                                .clickable(onClick = onShuffleAll),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_shuffle),
                                contentDescription = null,
                                tint = BerryPopTokens.Ink,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Acak", color = BerryPopTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else {
                        Button(
                            onClick = onPlayAll,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KanaTheme.colors.accent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_play),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Putar Semua", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = onShuffleAll,
                            border = BorderStroke(
                                1.dp,
                                if (isGlassEnabled) Color.White.copy(alpha = if (isLight) 0.70f else 0.25f)
                                else KanaTheme.colors.outline
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isGlassEnabled) {
                                    if (isLight) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.10f)
                                } else Color.Transparent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_shuffle),
                                contentDescription = null,
                                tint = KanaTheme.colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Acak", color = KanaTheme.colors.onBackground, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }

        items(songs, key = { it.mediaUri.toString() }, contentType = { "song_row" }) { song ->
            val isPlaying = song.mediaUri == currentPlayingUri
            SongRowItem(
                song = song,
                isPlaying = isPlaying,
                thumbnailLoader = thumbnailLoader,
                onClick = { onSongClick(song) },
                onLongClick = { onSongOptions(song) },
                onOptionsClick = { onSongOptions(song) },
                onSwipeToQueue = { onSwipeToQueue(song) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun AlbumCarouselItem(
    album: Album,
    thumbnailLoader: ThumbnailLoader?,
    onClick: () -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
    ) {
        if (isKawaii) {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .padding(bottom = 3.dp, end = 3.dp)
                    .stickerOutline(
                        shape = RoundedCornerShape(14.dp),
                        fill = BerryPopTokens.Paper,
                        strokeWidth = 2.dp,
                        shadowOffset = 3.dp,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink
                    )
            ) {
                CoverArt(
                    artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 0.dp,
                    shadowElevation = 0.dp,
                    sizeDp = 136,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            CoverArt(
                artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                thumbnailLoader = thumbnailLoader,
                cornerRadius = 12.dp,
                sizeDp = 136,
                modifier = Modifier.size(136.dp)
            )
        }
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
    val isKawaii = KanaTheme.isKawaiiPop
    Column(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
    ) {
        if (isKawaii) {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .padding(bottom = 3.dp, end = 3.dp)
                    .stickerOutline(
                        shape = RoundedCornerShape(14.dp),
                        fill = BerryPopTokens.Paper,
                        strokeWidth = 2.dp,
                        shadowOffset = 3.dp,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink
                    )
            ) {
                CoverArt(
                    artworkUri = song.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 0.dp,
                    shadowElevation = 0.dp,
                    sizeDp = 136,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            CoverArt(
                artworkUri = song.mediaUri,
                thumbnailLoader = thumbnailLoader,
                cornerRadius = 12.dp,
                sizeDp = 136,
                modifier = Modifier.size(136.dp)
            )
        }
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = KanaTheme.spacing.bottomListScrollPadding),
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
    val isKawaii = KanaTheme.isKawaiiPop
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAlbumClick(album) }
    ) {
        if (isKawaii) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(bottom = 3.dp, end = 3.dp)
                    .stickerOutline(
                        shape = RoundedCornerShape(14.dp),
                        fill = BerryPopTokens.Paper,
                        strokeWidth = 2.dp,
                        shadowOffset = 3.dp,
                        outlineColor = BerryPopTokens.Ink,
                        shadowColor = BerryPopTokens.Ink
                    )
            ) {
                CoverArt(
                    artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                    thumbnailLoader = thumbnailLoader,
                    cornerRadius = 0.dp,
                    shadowElevation = 0.dp,
                    sizeDp = 180,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            CoverArt(
                artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                thumbnailLoader = thumbnailLoader,
                cornerRadius = 12.dp,
                sizeDp = 180,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            )
        }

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
    isGlassEnabled: Boolean = false,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onSongOptions: (Song) -> Unit = {},
    onSwipeToQueue: (Song) -> Unit = {}
) {
    val isLight = KanaTheme.colors.isLight
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    // Tutup keyboard secara otomatis ketika daftar hasil scroll digulir
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }

    // Tangani tombol back / gesture back HP: tutup keyboard dan bersihkan query pencarian
    BackHandler(enabled = isSearchFocused || searchQuery.isNotEmpty()) {
        keyboardController?.hide()
        focusManager.clearFocus()
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        }
    }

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
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                })
            }
    ) {
        Text(
            text = stringResource(id = R.string.search),
            style = KanaTheme.typography.titleScreen,
            color = KanaTheme.colors.onBackground,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
        )

        val isKawaii = KanaTheme.isKawaiiPop
        val searchBoxShape = RoundedCornerShape(
            when {
                isKawaii -> 18.dp
                isGlassEnabled -> 14.dp
                else -> 12.dp
            }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isKawaii) 49.dp else 46.dp)
                .then(
                    when {
                        isKawaii -> Modifier
                            .padding(bottom = 3.dp, end = 2.dp)
                            .stickerOutline(
                                shape = searchBoxShape,
                                fill = BerryPopTokens.Paper,
                                strokeWidth = 2.dp,
                                shadowOffset = 3.dp,
                                outlineColor = BerryPopTokens.Ink,
                                shadowColor = BerryPopTokens.Ink
                            )
                        isGlassEnabled -> Modifier
                            .border(Glassmorphism.specularBorder(isLight), searchBoxShape)
                            .clip(searchBoxShape)
                            .background(Glassmorphism.cardFillBrush(isLight))
                        else -> Modifier
                            .clip(searchBoxShape)
                            .background(KanaTheme.colors.surfaceElevated)
                    }
                )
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
                    tint = if (isKawaii) BerryPopTokens.Ink else KanaTheme.colors.accent,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = KanaTheme.typography.body.copy(color = KanaTheme.colors.onBackground),
                    cursorBrush = SolidColor(KanaTheme.colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isSearchFocused = it.isFocused },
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

                // Tombol close / clear pencarian
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            searchQuery = ""
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Clear search",
                            tint = KanaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding),
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    })
                }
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
                            .clickable {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onAlbumClick(album)
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoverArt(
                            artworkUri = album.artworkUri ?: album.songs.firstOrNull()?.mediaUri,
                            thumbnailLoader = thumbnailLoader,
                            cornerRadius = 8.dp,
                            sizeDp = 48,
                            modifier = Modifier
                                .size(48.dp)
                                .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(8.dp)) else Modifier)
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

                items(filteredSongs, key = { it.mediaUri.toString() }, contentType = { "song_row" }) { song ->
                    val isPlaying = song.mediaUri == currentPlayingUri
                    SongRowItem(
                        song = song,
                        isPlaying = isPlaying,
                        thumbnailLoader = thumbnailLoader,
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onSongClick(song)
                        },
                        onLongClick = { onSongOptions(song) },
                        onOptionsClick = { onSongOptions(song) },
                        onSwipeToQueue = { onSwipeToQueue(song) },
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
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
private fun QuickAccessCard(
    song: Song,
    isPlaying: Boolean,
    thumbnailLoader: ThumbnailLoader?,
    isGlassEnabled: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isKawaii = KanaTheme.isKawaiiPop
    val isLight = KanaTheme.colors.isLight
    val cardBg = when {
        isKawaii -> BerryPopTokens.Paper
        isLight -> Color(0xFFEFEFF2).copy(alpha = 0.92f)
        else -> Color(0xFF262628).copy(alpha = 0.75f)
    }
    val cardRadius = when {
        isKawaii -> 14.dp
        isGlassEnabled -> 12.dp
        else -> 8.dp
    }
    val cardShape = RoundedCornerShape(cardRadius)

    Row(
        modifier = modifier
            .height(if (isKawaii) 59.dp else 56.dp)
            .then(
                when {
                    isKawaii -> Modifier
                        .padding(bottom = 3.dp, end = 2.dp)
                        .stickerOutline(
                            shape = cardShape,
                            fill = BerryPopTokens.Paper,
                            strokeWidth = 2.dp,
                            shadowOffset = 3.dp,
                            outlineColor = BerryPopTokens.Ink,
                            shadowColor = BerryPopTokens.Ink
                        )
                    isGlassEnabled -> Modifier
                        .border(Glassmorphism.specularBorder(isLight), cardShape)
                        .clip(cardShape)
                        .background(Glassmorphism.cardFillBrush(isLight))
                    else -> Modifier
                        .clip(cardShape)
                        .background(cardBg)
                }
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Square cover art flush to left
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(topStart = if (isKawaii) 12.dp else cardRadius, bottomStart = if (isKawaii) 12.dp else cardRadius))
        ) {
            CoverArt(
                artworkUri = song.artworkUri ?: song.mediaUri,
                thumbnailLoader = thumbnailLoader,
                cornerRadius = 0.dp,
                shadowElevation = 0.dp,
                sizeDp = 112,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isKawaii) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(BerryPopTokens.Ink)
            )
        }

        // Title in the middle
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = song.title,
                style = KanaTheme.typography.body.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isKawaii) FontWeight.Bold else FontWeight.SemiBold,
                    lineHeight = 15.sp
                ),
                color = if (isPlaying) KanaTheme.colors.accent else KanaTheme.colors.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Instant Play Button on the right
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .size(28.dp)
                .then(
                    if (isKawaii) Modifier.border(1.5.dp, BerryPopTokens.Ink, CircleShape)
                    else Modifier
                )
                .clip(CircleShape)
                .background(
                    when {
                        isKawaii && isPlaying -> BerryPopTokens.Accent
                        isKawaii -> BerryPopTokens.Blush
                        isPlaying -> KanaTheme.colors.accent
                        isLight -> Color.Black.copy(alpha = 0.08f)
                        else -> Color.White.copy(alpha = 0.14f)
                    }
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    id = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                ),
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = when {
                    isKawaii && isPlaying -> Color.White
                    isKawaii -> BerryPopTokens.Ink
                    isPlaying -> if (isLight) Color.White else Color.Black
                    else -> KanaTheme.colors.onBackground
                },
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun HomeView(
    songs: List<Song>,
    albums: List<Album>,
    recentlyPlayedSongs: List<Song> = emptyList(),
    mostPlayedSongs: List<Song> = emptyList(),
    currentPlayingUri: Uri?,
    thumbnailLoader: ThumbnailLoader?,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    isGlassEnabled: Boolean = false,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit
) {
    val isKawaii = KanaTheme.isKawaiiPop
    // 6-Card Quick Access items (Spotify-style): prioritize most played, then recently played, fallback to songs
    val quickSongs = remember(mostPlayedSongs, recentlyPlayedSongs, songs) {
        val list = mutableListOf<Song>()
        for (s in mostPlayedSongs) {
            if (list.none { it.id == s.id }) list.add(s)
            if (list.size == 6) break
        }
        if (list.size < 6) {
            for (s in recentlyPlayedSongs) {
                if (list.none { it.id == s.id }) list.add(s)
                if (list.size == 6) break
            }
        }
        if (list.size < 6) {
            for (s in songs) {
                if (list.none { it.id == s.id }) list.add(s)
                if (list.size == 6) break
            }
        }
        list.take(6)
    }

    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val greeting = remember(currentLanguage, hour) {
        if (currentLanguage == AppLanguage.INDONESIAN) {
            when (hour) {
                in 4..11 -> "Selamat Pagi"
                in 12..14 -> "Selamat Siang"
                in 15..18 -> "Selamat Sore"
                else -> "Selamat Malam"
            }
        } else {
            when (hour) {
                in 4..11 -> "Good morning"
                in 12..17 -> "Good afternoon"
                else -> "Good evening"
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = KanaTheme.spacing.bottomListScrollPadding)
    ) {
        // 1. Header: Sapaan Waktu Spotify
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = greeting,
                    style = KanaTheme.typography.titleScreen.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground
                )
            }
        }

        // 2. Grid 6 Kartu Cepat (2 Kolom x 3 Baris) — Ciri Khas Spotify!
        if (quickSongs.isNotEmpty()) {
            val rows = quickSongs.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { song ->
                        val isPlaying = song.mediaUri == currentPlayingUri
                        QuickAccessCard(
                            song = song,
                            isPlaying = isPlaying,
                            thumbnailLoader = thumbnailLoader,
                            isGlassEnabled = isGlassEnabled,
                            onClick = { onSongClick(song) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // 3. Quick Picks
        if (songs.isNotEmpty()) {
            item {
                Text(
                    text = "Quick Picks",
                    style = KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            items(songs.drop(if (songs.size > 8) 6 else 0).take(10)) { song ->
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
                        cornerRadius = if (isKawaii) 10.dp else 8.dp,
                        sizeDp = 48,
                        modifier = Modifier
                            .size(44.dp)
                            .then(if (isKawaii) Modifier.border(1.8.dp, BerryPopTokens.Ink, RoundedCornerShape(10.dp)) else Modifier)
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

        // 4. Featured Albums section if albums exist
        if (albums.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(id = R.string.albums),
                    style = KanaTheme.typography.titleNowPlaying.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KanaTheme.colors.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(albums.take(8)) { album ->
                        AlbumCarouselItem(
                            album = album,
                            thumbnailLoader = thumbnailLoader,
                            onClick = { onAlbumClick(album) }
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


