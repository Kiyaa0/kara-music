package com.kana

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.kana.library.Song
import com.kana.ui.components.KanaBottomNav
import com.kana.ui.components.MainNavTab
import com.kana.ui.components.MiniPlayer
import com.kana.ui.library.LibraryScreen
import com.kana.ui.nowplaying.NowPlayingScreen
import com.kana.ui.nowplaying.OutputSheet
import com.kana.ui.nowplaying.QueueSheet
import com.kana.ui.settings.SettingsSheet
import com.kana.ui.theme.KanaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as KanaApp
        val settingsRepo = app.container.settingsRepository
        val playerController = app.container.playerController
        val mediaStoreRepo = app.container.mediaStoreRepository
        val outputStateHolder = app.container.outputStateHolder
        val thumbnailLoader = app.container.thumbnailLoader

        val permissionToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        var hasPermission by mutableStateOf(
            ContextCompat.checkSelfPermission(this, permissionToRequest) == PackageManager.PERMISSION_GRANTED
        )

        val requestPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            hasPermission = isGranted
        }

        if (!hasPermission) {
            requestPermissionLauncher.launch(permissionToRequest)
        }

        setContent {
            val mode by settingsRepo.appearanceMode.collectAsStateWithLifecycle()
            val songs by mediaStoreRepo.songs.collectAsStateWithLifecycle()
            val albums by mediaStoreRepo.albums.collectAsStateWithLifecycle()
            val isLoading by mediaStoreRepo.isLoading.collectAsStateWithLifecycle()
            val playerState by playerController.uiState.collectAsStateWithLifecycle()
            val outputState by outputStateHolder.outputState.collectAsStateWithLifecycle()

            var currentTab by remember { mutableStateOf(MainNavTab.LIBRARY) }
            var showNowPlaying by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var showQueue by remember { mutableStateOf(false) }
            var showOutput by remember { mutableStateOf(false) }
            var currentQueue by remember { mutableStateOf<List<Song>>(emptyList()) }

            LaunchedEffect(hasPermission) {
                if (hasPermission) {
                    mediaStoreRepo.loadLibrary()
                }
            }

            fun playSongList(list: List<Song>, startIndex: Int) {
                currentQueue = list
                val mediaItems = list.map { song ->
                    MediaItem.Builder()
                        .setMediaId(song.id.toString())
                        .setUri(song.mediaUri)
                        .setMediaMetadata(
                            MediaMetadata.Builder()
                                .setTitle(song.title)
                                .setArtist(song.artist)
                                .setAlbumTitle(song.album)
                                .build()
                        )
                        .build()
                }
                playerController.playQueue(mediaItems, startIndex)
            }

            KanaTheme(mode = mode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Main Content Pages (Library / Albums / Songs / Search)
                    LibraryScreen(
                        currentTab = currentTab,
                        songs = songs,
                        albums = albums,
                        isLoading = isLoading,
                        hasPermission = hasPermission,
                        currentPlayingUri = playerState.mediaUri,
                        thumbnailLoader = thumbnailLoader,
                        onRequestPermission = {
                            requestPermissionLauncher.launch(permissionToRequest)
                        },
                        onSongClick = { song ->
                            val index = songs.indexOf(song).coerceAtLeast(0)
                            playSongList(songs, index)
                        },
                        onAlbumClick = { album ->
                            playSongList(album.songs, 0)
                        },
                        onNavigateToTab = { tab ->
                            currentTab = tab
                        },
                        onOpenSettings = {
                            showSettings = true
                        }
                    )

                    // Bottom Section: Floating MiniPlayer + Bottom Navigation Bar
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                    ) {
                        if (playerState.mediaUri != null && !showNowPlaying) {
                            val progress = if (playerState.durationMs > 0) {
                                playerState.currentPositionMs.toFloat() / playerState.durationMs
                            } else 0f

                            MiniPlayer(
                                title = playerState.currentItemTitle,
                                artist = playerState.currentItemArtist,
                                artworkUri = playerState.mediaUri,
                                thumbnailLoader = thumbnailLoader,
                                isPlaying = playerState.isPlaying,
                                progressFraction = progress,
                                onPlayPause = { playerController.playPause() },
                                onNext = { playerController.seekToNext() },
                                onClick = { showNowPlaying = true },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        KanaBottomNav(
                            selectedTab = currentTab,
                            onTabSelected = { currentTab = it }
                        )
                    }

                    // Fullscreen NowPlaying Overlay
                    AnimatedVisibility(
                        visible = showNowPlaying,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it })
                    ) {
                        NowPlayingScreen(
                            playerUiState = playerState,
                            outputState = outputState,
                            thumbnailLoader = thumbnailLoader,
                            onPlayPause = { playerController.playPause() },
                            onNext = { playerController.seekToNext() },
                            onPrevious = { playerController.seekToPrevious() },
                            onClose = { showNowPlaying = false },
                            onSeekTo = { pos -> playerController.seekTo(pos) },
                            onShuffleToggle = { playerController.toggleShuffle() },
                            onRepeatToggle = { playerController.toggleRepeat() },
                            onOpenQueue = { showQueue = true },
                            onOpenOutput = { showOutput = true },
                            appearanceMode = mode
                        )
                    }

                    // Queue Sheet (Up Next)
                    if (showQueue) {
                        val activeIndex = currentQueue.indexOfFirst { it.mediaUri == playerState.mediaUri }.coerceAtLeast(0)
                        QueueSheet(
                            queue = if (currentQueue.isNotEmpty()) currentQueue else songs,
                            currentPlayingIndex = activeIndex,
                            thumbnailLoader = thumbnailLoader,
                            onSongClick = { idx, _ ->
                                val list = if (currentQueue.isNotEmpty()) currentQueue else songs
                                playSongList(list, idx)
                            },
                            onDismissRequest = { showQueue = false }
                        )
                    }

                    // Output Sheet
                    if (showOutput) {
                        OutputSheet(
                            outputState = outputState,
                            onDismissRequest = { showOutput = false }
                        )
                    }

                    // Settings Bottom Sheet
                    if (showSettings) {
                        SettingsSheet(
                            currentMode = mode,
                            onModeSelected = { newMode ->
                                settingsRepo.setAppearanceMode(newMode)
                            },
                            onDismissRequest = { showSettings = false }
                        )
                    }
                }
            }
        }
    }
}
