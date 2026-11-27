package com.kana

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import com.kana.util.ColorUtils
import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.kana.library.Album
import com.kana.library.CustomPlaylist
import com.kana.library.Song
import com.kana.ui.components.KanaBottomNav
import com.kana.ui.components.MainNavTab
import com.kana.ui.components.MiniTrackInfo
import com.kana.ui.components.SongActionSheet
import com.kana.ui.library.AlbumDetailScreen
import com.kana.ui.library.LibraryScreen
import com.kana.ui.library.LibrarySubView
import com.kana.ui.lyrics.LyricsScreen
import com.kana.ui.nowplaying.NowPlayingScreen
import com.kana.ui.nowplaying.PlayerMorphAnchors
import com.kana.ui.nowplaying.OutputSheet
import com.kana.ui.nowplaying.QueueSheet
import com.kana.ui.nowplaying.SongInfoSheet
import com.kana.ui.settings.SettingsSheet
import com.kana.ui.settings.LibraryFilterModalSheet
import com.kana.ui.settings.TagEditorModalSheet
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.kana.settings.AppLanguage
import com.kana.settings.AppearanceMode
import com.kana.settings.AccentPreset
import com.kana.settings.MiniPlayerStyle
import com.kana.settings.NowPlayingCoverStyle
import com.kana.settings.CornerStyle
import java.util.Locale
import com.kana.ui.theme.KanaTheme
import com.kana.ui.theme.baseGradientBottom
import com.kana.ui.theme.baseGradientTop
import com.kana.ui.theme.isLight
import com.kana.ui.theme.themeOverlayColor

sealed class PlaybackOrigin {
    object None : PlaybackOrigin()
    data class FromAlbum(val album: Album) : PlaybackOrigin()
    data class FromPlaylist(val playlist: CustomPlaylist) : PlaybackOrigin()
    data class FromArtist(val artistName: String) : PlaybackOrigin()
    data class FromGenre(val genreName: String) : PlaybackOrigin()
    data class FromFolder(val folderName: String) : PlaybackOrigin()
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as KanaApp
        val settingsRepo = app.container.settingsRepository
        val playerController = app.container.playerController
        val mediaStoreRepo = app.container.mediaStoreRepository
        val outputStateHolder = app.container.outputStateHolder
        val usbDacMonitor = app.container.usbDacMonitor
        val bitPerfectManager = app.container.bitPerfectManager
        val thumbnailLoader = app.container.thumbnailLoader
        val playlistRepo = app.container.playlistRepository
        val playHistoryRepo = app.container.playHistoryRepository
        val lyricsRepo = app.container.lyricsRepository
        val eqController = app.container.eqController

        usbDacMonitor.start()
        bitPerfectManager.start()

        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        var hasPermission by mutableStateOf(
            ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED
        )

        val requestPermissionsLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            hasPermission = permissions[audioPermission]
                ?: (ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED)
        }

        val initialPermissionsToRequest = buildList {
            if (!hasPermission) {
                add(audioPermission)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasNotif = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasNotif) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        if (initialPermissionsToRequest.isNotEmpty()) {
            requestPermissionsLauncher.launch(initialPermissionsToRequest.toTypedArray())
        }


        setContent {
            val scope = rememberCoroutineScope()
            val mode by settingsRepo.appearanceMode.collectAsStateWithLifecycle()
            val fullCoverArtEnabled by settingsRepo.fullCoverArtEnabled.collectAsStateWithLifecycle()
            val isGlassEnabled by settingsRepo.glassEnabled.collectAsStateWithLifecycle()
            val songs by mediaStoreRepo.songs.collectAsStateWithLifecycle()
            val albums by mediaStoreRepo.albums.collectAsStateWithLifecycle()
            val isLoading by mediaStoreRepo.isLoading.collectAsStateWithLifecycle()
            val playerState by playerController.uiState.collectAsStateWithLifecycle()
            val outputState by outputStateHolder.outputState.collectAsStateWithLifecycle()
            val bpLogs by bitPerfectManager.bpLogs.collectAsStateWithLifecycle()
            val safeVolumeEnabled by settingsRepo.safeVolumeEnabled.collectAsStateWithLifecycle()
            val directOutputEnabled by settingsRepo.directOutputEnabled.collectAsStateWithLifecycle()
            val minDurationSeconds by settingsRepo.minDurationSeconds.collectAsStateWithLifecycle()
            val isFolderBlacklistEnabled by settingsRepo.isFolderBlacklistEnabled.collectAsStateWithLifecycle()
            val blacklistedFolders by settingsRepo.blacklistedFolders.collectAsStateWithLifecycle()
            val allSongs by mediaStoreRepo.allSongs.collectAsStateWithLifecycle()

            val customPlaylists by playlistRepo.playlists.collectAsStateWithLifecycle()
            val lastPlayedPlaylistId by playlistRepo.lastPlayedPlaylistId.collectAsStateWithLifecycle()
            val recentlyPlayedUris by playHistoryRepo.recentlyPlayedUris.collectAsStateWithLifecycle()
            val playCounts by playHistoryRepo.playCounts.collectAsStateWithLifecycle()

            val accentPreset by settingsRepo.accentPreset.collectAsStateWithLifecycle()
            val miniPlayerStyle by settingsRepo.miniPlayerStyle.collectAsStateWithLifecycle()
            val nowPlayingCoverStyle by settingsRepo.nowPlayingCoverStyle.collectAsStateWithLifecycle()
            val cornerStyle by settingsRepo.cornerStyle.collectAsStateWithLifecycle()
            val crossfadeEnabled by settingsRepo.crossfadeEnabled.collectAsStateWithLifecycle()
            val crossfadeDurationSeconds by settingsRepo.crossfadeDurationSeconds.collectAsStateWithLifecycle()
            val gaplessEnabled by settingsRepo.gaplessEnabled.collectAsStateWithLifecycle()
            val replayGainEnabled by settingsRepo.replayGainEnabled.collectAsStateWithLifecycle()
            val replayGainMode by settingsRepo.replayGainMode.collectAsStateWithLifecycle()
            val replayGainPreAmpDb by settingsRepo.replayGainPreAmpDb.collectAsStateWithLifecycle()
            val replayGainPreventClipping by settingsRepo.replayGainPreventClipping.collectAsStateWithLifecycle()
            val audioVisualizerEnabled by settingsRepo.audioVisualizerEnabled.collectAsStateWithLifecycle()
            val eqDspSettings by settingsRepo.eqDspSettings.collectAsStateWithLifecycle()

            val defaultAccent = KanaTheme.colors.accent
            val isLightMode = mode.isLight
            var currentSongAccent by remember { mutableStateOf(defaultAccent) }
            val currentPlayingUri = playerState.mediaUri
            var currentSongCoverBitmap by remember(currentPlayingUri, thumbnailLoader) {
                mutableStateOf(
                    if (currentPlayingUri != null) thumbnailLoader.getCachedThumbnail(currentPlayingUri, sizeDp = 320)
                    else null
                )
            }

            LaunchedEffect(currentPlayingUri, thumbnailLoader, isLightMode) {
                if (currentPlayingUri != null && thumbnailLoader != null) {
                    val bm = thumbnailLoader.getCachedThumbnail(currentPlayingUri, sizeDp = 320)
                        ?: thumbnailLoader.loadThumbnail(currentPlayingUri, sizeDp = 320)
                    currentSongCoverBitmap = bm
                    currentSongAccent = if (bm != null) {
                        ColorUtils.extractAccentColor(bm, isLightMode, defaultAccent)
                    } else {
                        defaultAccent
                    }
                } else {
                    currentSongCoverBitmap = null
                    currentSongAccent = defaultAccent
                }
            }

            val targetAccentColor = accentPreset.color ?: currentSongAccent
            val animatedSongAccent by animateColorAsState(
                targetValue = targetAccentColor,
                animationSpec = tween(durationMillis = 350),
                label = "MainSongAccent"
            )

            val recentlyPlayedSongs = remember(songs, recentlyPlayedUris) {
                val songMap = songs.associateBy { it.mediaUri.toString() }
                recentlyPlayedUris.mapNotNull { songMap[it] }
            }

            val mostPlayedSongs = remember(songs, playCounts) {
                if (playCounts.isEmpty()) emptyList()
                else {
                    val songMap = songs.associateBy { it.mediaUri.toString() }
                    playCounts.entries
                        .sortedByDescending { it.value }
                        .mapNotNull { songMap[it.key] }
                }
            }

            val favoritePlaylist = remember(customPlaylists) {
                customPlaylists.find { it.name.equals("Favorit", ignoreCase = true) || it.name.equals("Favorites", ignoreCase = true) }
            }

            val isCurrentSongFavorited = remember(favoritePlaylist, playerState.mediaUri) {
                val uriStr = playerState.mediaUri?.toString()
                if (uriStr != null && favoritePlaylist != null) {
                    favoritePlaylist.songUris.contains(uriStr)
                } else false
            }

            val toggleFavoriteSong: (Song?) -> Unit = { targetSong ->
                val songUri = targetSong?.mediaUri?.toString() ?: playerState.mediaUri?.toString()
                val songTitle = targetSong?.title ?: playerState.currentItemTitle ?: "Lagu"
                if (songUri != null) {
                    val currentFav = customPlaylists.find { it.name.equals("Favorit", ignoreCase = true) || it.name.equals("Favorites", ignoreCase = true) }
                    if (currentFav != null) {
                        val isFav = currentFav.songUris.contains(songUri)
                        if (isFav) {
                            playlistRepo.removeSongFromPlaylist(currentFav.id, songUri)
                            Toast.makeText(this@MainActivity, "\"$songTitle\" dihapus dari Favorit", Toast.LENGTH_SHORT).show()
                        } else {
                            playlistRepo.addSongToPlaylist(currentFav.id, songUri)
                            Toast.makeText(this@MainActivity, "\"$songTitle\" ditambahkan ke Favorit", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val newFav = playlistRepo.createPlaylist("Favorit")
                        playlistRepo.addSongToPlaylist(newFav.id, songUri)
                        Toast.makeText(this@MainActivity, "\"$songTitle\" ditambahkan ke Favorit", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            var currentTab by remember { mutableStateOf(MainNavTab.HOME) }
            var librarySubView by remember { mutableStateOf<LibrarySubView>(LibrarySubView.Root) }
            var activePlaylistId by remember { mutableStateOf<String?>(null) }
            val activePlaylist = remember(customPlaylists, activePlaylistId, lastPlayedPlaylistId) {
                customPlaylists.find { it.id == (activePlaylistId ?: lastPlayedPlaylistId) }
            }
            var showNowPlaying by remember { mutableStateOf(false) }
            var showLyrics by remember { mutableStateOf(false) }
            var showSongInfo by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var showFilterSheet by remember { mutableStateOf(false) }
            val mainHazeState = rememberHazeState()
            var showTagEditor by remember { mutableStateOf(false) }
            var songForTagEditor by remember { mutableStateOf<Song?>(null) }
            var showQueue by remember { mutableStateOf(false) }
            var showOutput by remember { mutableStateOf(false) }
            var selectedAlbum by remember { mutableStateOf<Album?>(null) }
            var playbackOrigin by remember { mutableStateOf<PlaybackOrigin>(PlaybackOrigin.None) }
            val currentQueue by playerController.currentQueue.collectAsStateWithLifecycle()
            var songForActionSheet by remember { mutableStateOf<Song?>(null) }
            var actionSheetPlaylistContext by remember { mutableStateOf<String?>(null) }
            val playerMorphAnchors = remember { PlayerMorphAnchors() }

            val isBerryPopMode = mode == AppearanceMode.KAWAII_POP
            val reduceMotionEnabled = remember(isBerryPopMode) {
                try {
                    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
                } catch (_: Exception) {
                    false
                }
            }
            var hasVinylSpun by remember { mutableStateOf(false) }

            // Continuous shared rotation for vinyl records across Now Playing and Mini Player
            LaunchedEffect(playerState.isPlaying, isBerryPopMode, reduceMotionEnabled) {
                if (isBerryPopMode && reduceMotionEnabled) {
                    return@LaunchedEffect
                }
                val baseSpeedDegPerSec = 360f / 14f
                if (playerState.isPlaying) {
                    hasVinylSpun = true
                    var lastFrameNanos = 0L
                    while (true) {
                        withFrameNanos { frameTimeNanos ->
                            if (lastFrameNanos != 0L) {
                                val dtSeconds = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
                                playerMorphAnchors.vinylRotationDegrees =
                                    (playerMorphAnchors.vinylRotationDegrees + dtSeconds * baseSpeedDegPerSec) % 360f
                            }
                            lastFrameNanos = frameTimeNanos
                        }
                    }
                } else if (isBerryPopMode && hasVinylSpun) {
                    // Ease-out smooth deceleration when paused (never reset to 0 degrees)
                    val decelDurationSec = 0.65f
                    var elapsedSec = 0f
                    var lastFrameNanos = 0L
                    while (elapsedSec < decelDurationSec) {
                        withFrameNanos { frameTimeNanos ->
                            if (lastFrameNanos != 0L) {
                                val dtSeconds = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
                                elapsedSec += dtSeconds
                                val progress = (elapsedSec / decelDurationSec).coerceIn(0f, 1f)
                                val easedRem = (1f - progress) * (1f - progress)
                                playerMorphAnchors.vinylRotationDegrees =
                                    (playerMorphAnchors.vinylRotationDegrees + dtSeconds * baseSpeedDegPerSec * easedRem) % 360f
                            }
                            lastFrameNanos = frameTimeNanos
                        }
                    }
                }
            }

            // Intercept Back button gesture so overlays/sheets close without exiting the app
            // (NowPlayingScreen manages its own BackHandler to animate dismiss smoothly)
            BackHandler(enabled = songForActionSheet != null || showLyrics || showSongInfo || showQueue || showOutput || showSettings || showFilterSheet || showTagEditor || selectedAlbum != null) {
                when {
                    showFilterSheet -> showFilterSheet = false
                    showTagEditor -> {
                        showTagEditor = false
                        songForTagEditor = null
                    }
                    songForActionSheet != null -> {
                        songForActionSheet = null
                        actionSheetPlaylistContext = null
                    }
                    showLyrics -> showLyrics = false
                    showSongInfo -> showSongInfo = false
                    showQueue -> showQueue = false
                    showOutput -> showOutput = false
                    showSettings -> showSettings = false
                    selectedAlbum != null -> selectedAlbum = null
                }
            }

            LaunchedEffect(minDurationSeconds, isFolderBlacklistEnabled, blacklistedFolders) {
                mediaStoreRepo.updateFilters(minDurationSeconds, blacklistedFolders, isFolderBlacklistEnabled)
            }

            LaunchedEffect(hasPermission) {
                if (hasPermission) {
                    mediaStoreRepo.loadLibrary()
                }
            }

            LaunchedEffect(playerState.mediaUri) {
                playerState.mediaUri?.let {
                    playHistoryRepo.recordPlay(it.toString())
                }
            }

            LaunchedEffect(playerState.errorMessage) {
                playerState.errorMessage?.let { msg ->
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    playerController.clearError()
                }
            }

            // Dismiss any open album overlay whenever tab navigation changes
            LaunchedEffect(currentTab) {
                selectedAlbum = null
            }

            fun playSongList(
                list: List<Song>,
                startIndex: Int,
                sourcePlaylist: CustomPlaylist? = null,
                sourceAlbum: Album? = null,
                sourceArtist: String? = null,
                sourceGenre: String? = null,
                sourceFolder: String? = null,
                startWithShuffle: Boolean = false
            ) {
                if (list.isEmpty()) return
                val validIndex = startIndex.coerceIn(0, list.lastIndex)
                val targetSong = if (startWithShuffle && startIndex == 0) {
                    list.random()
                } else {
                    list[validIndex]
                }
                playHistoryRepo.recordPlay(targetSong.mediaUri.toString())

                if (sourcePlaylist != null) {
                    activePlaylistId = sourcePlaylist.id
                    playlistRepo.setLastPlayedPlaylistId(sourcePlaylist.id)
                    playbackOrigin = PlaybackOrigin.FromPlaylist(sourcePlaylist)
                } else if (sourceAlbum != null) {
                    activePlaylistId = null
                    playbackOrigin = PlaybackOrigin.FromAlbum(sourceAlbum)
                } else if (sourceArtist != null) {
                    activePlaylistId = null
                    playbackOrigin = PlaybackOrigin.FromArtist(sourceArtist)
                } else if (sourceGenre != null) {
                    activePlaylistId = null
                    playbackOrigin = PlaybackOrigin.FromGenre(sourceGenre)
                } else if (sourceFolder != null) {
                    activePlaylistId = null
                    playbackOrigin = PlaybackOrigin.FromFolder(sourceFolder)
                } else {
                    activePlaylistId = null
                    playbackOrigin = PlaybackOrigin.None
                }
                val targetIdx = list.indexOf(targetSong).coerceAtLeast(0)
                playerController.playSongList(list, targetIdx, startWithShuffle = startWithShuffle)
                showNowPlaying = true
            }

            val currentLanguage by settingsRepo.appLanguage.collectAsStateWithLifecycle()

            val locale = remember(currentLanguage) {
                Locale.forLanguageTag(if (currentLanguage == AppLanguage.INDONESIAN) "id" else "en")
            }
            val context = LocalContext.current
            val configuration = LocalConfiguration.current
            val localizedContext = remember(context, locale, configuration) {
                val config = Configuration(configuration)
                config.setLocale(locale)
                config.setLayoutDirection(locale)
                Locale.setDefault(locale)
                context.createConfigurationContext(config)
            }
            val localizedConfig = remember(locale, configuration) {
                Configuration(configuration).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
            }

            val resolvedCustomAccent = when (accentPreset) {
                com.kana.settings.AccentPreset.MATERIAL_YOU -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (isLightMode) {
                            androidx.compose.material3.dynamicLightColorScheme(this@MainActivity).primary
                        } else {
                            androidx.compose.material3.dynamicDarkColorScheme(this@MainActivity).primary
                        }
                    } else {
                        Color(0xFF3B82F6)
                    }
                }
                com.kana.settings.AccentPreset.DYNAMIC -> null
                else -> accentPreset.color
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalActivityResultRegistryOwner provides this@MainActivity
            ) {
                KanaTheme(mode = mode, customAccent = resolvedCustomAccent) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // --- Main Menu Background Layer (Cover Art ~80% Clarity + Frosted Fade Scrim vs Kawaii Pop) ---
                        if (mode == com.kana.settings.AppearanceMode.KAWAII_POP) {
                            com.kana.ui.theme.KawaiiBackground(modifier = Modifier.fillMaxSize()) {}
                        } else if (isGlassEnabled) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                // 1. Base gradient
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(mode.baseGradientTop, mode.baseGradientBottom)))
                                )

                                // 2. Cover Art Background with soft optical diffusion (iPhone Glass wallpaper style)
                                Crossfade(
                                    targetState = currentSongCoverBitmap,
                                    animationSpec = tween(durationMillis = 500),
                                    label = "MainMenuCoverArtBackgroundCrossfade",
                                    modifier = Modifier.fillMaxSize()
                                ) { bmp ->
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = 1.32f
                                                    scaleY = 1.32f
                                                    alpha = 0.72f
                                                }
                                                .blur(36.dp)
                                        )
                                    }
                                }

                                // 3. Overlay opacity sesuai tema (menjaga kecerahan murni di light mode tanpa kusam)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(mode.themeOverlayColor)
                                )

                                // Subtle grounding gradient (atas dan bawah sedikit lebih tegas)
                                val fadeScrimColors = if (isLightMode) {
                                    listOf(
                                        Color.White.copy(alpha = 0.12f),
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.18f)
                                    )
                                } else {
                                    listOf(
                                        Color.Black.copy(alpha = 0.15f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.20f)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.verticalGradient(colors = fadeScrimColors))
                                )

                                // 4. Ambient Aurora & Diffuse Glow (Pendaran warna ambient dari sudut atas, memudar halus ke dasar gelap sesuai referensi)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.00f to animatedSongAccent.copy(alpha = if (isLightMode) 0.30f else 0.40f),
                                                    0.32f to animatedSongAccent.copy(alpha = if (isLightMode) 0.16f else 0.22f),
                                                    0.62f to animatedSongAccent.copy(alpha = if (isLightMode) 0.04f else 0.06f),
                                                    1.00f to Color.Transparent
                                                )
                                            )
                                        )
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    animatedSongAccent.copy(alpha = if (isLightMode) 0.24f else 0.34f),
                                                    animatedSongAccent.copy(alpha = if (isLightMode) 0.08f else 0.12f),
                                                    Color.Transparent
                                                ),
                                                radius = 1600f,
                                                center = Offset(200f, 250f)
                                            )
                                        )
                                )

                                // 5. Bottom Grounding Scrim (Menjaga area bawah tetap proporsional & bersih dengan transparansi kaca)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.00f to Color.Transparent,
                                                    0.50f to Color.Transparent,
                                                    0.82f to (if (isLightMode) Color(0xFFE9EDF5).copy(alpha = 0.12f) else Color(0xFF07080C).copy(alpha = 0.25f)),
                                                    1.00f to (if (isLightMode) Color(0xFFE9EDF5).copy(alpha = 0.25f) else Color(0xFF07080C).copy(alpha = 0.38f))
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
                                                    0.00f to Color.White.copy(alpha = if (isLightMode) 0.20f else 0.08f),
                                                    0.20f to Color.White.copy(alpha = if (isLightMode) 0.08f else 0.03f),
                                                    0.45f to Color.Transparent,
                                                    0.70f to Color.White.copy(alpha = if (isLightMode) 0.05f else 0.02f),
                                                    1.00f to Color.Transparent
                                                ),
                                                start = Offset(0f, 0f),
                                                end = Offset(1000f, 1500f)
                                            )
                                        )
                                )
                            }
                        }

                        if (mode != com.kana.settings.AppearanceMode.KAWAII_POP && !isGlassEnabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(KanaTheme.colors.background)
                            )
                        }

                        // Main Content Pages (Library / Albums / Songs & Search)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = mainHazeState)
                        ) {
                            LibraryScreen(
                            currentTab = currentTab,
                            songs = songs,
                            albums = albums,
                            customPlaylists = customPlaylists,
                            recentlyPlayedSongs = recentlyPlayedSongs,
                            mostPlayedSongs = mostPlayedSongs,
                            isLoading = isLoading,
                            isRefreshing = isLoading && songs.isNotEmpty(),
                            onRefresh = {
                                scope.launch {
                                    mediaStoreRepo.loadLibrary(forceScan = true)
                                }
                            },
                            hasPermission = hasPermission,
                        currentPlayingUri = playerState.mediaUri,
                        thumbnailLoader = thumbnailLoader,
                        onRequestPermission = {
                            val perms = buildList {
                                add(audioPermission)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val hasNotif = ContextCompat.checkSelfPermission(
                                        this@MainActivity,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!hasNotif) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            }
                            requestPermissionsLauncher.launch(perms.toTypedArray())
                        },
                        onSongClick = { song ->
                            val index = songs.indexOf(song).coerceAtLeast(0)
                            playSongList(songs, index)
                        },
                        onPlaySongList = { list, index, startWithShuffle ->
                            val currentSub = librarySubView
                            when (currentSub) {
                                is LibrarySubView.ArtistDetail -> playSongList(list, index, sourceArtist = currentSub.artistName, startWithShuffle = startWithShuffle)
                                is LibrarySubView.GenreDetail -> playSongList(list, index, sourceGenre = currentSub.genreName, startWithShuffle = startWithShuffle)
                                is LibrarySubView.FolderDetail -> playSongList(list, index, sourceFolder = currentSub.folderName, startWithShuffle = startWithShuffle)
                                else -> playSongList(list, index, startWithShuffle = startWithShuffle)
                            }
                        },
                        onPlaySongListWithPlaylist = { list, index, sourcePl, startWithShuffle ->
                            playSongList(list, index, sourcePlaylist = sourcePl, startWithShuffle = startWithShuffle)
                        },
                        onAlbumClick = { album ->
                            selectedAlbum = album
                        },
                        onNavigateToTab = { tab ->
                            selectedAlbum = null
                            currentTab = tab
                        },
                        onCreatePlaylist = { name ->
                            playlistRepo.createPlaylist(name)
                        },
                        onDeletePlaylist = { id ->
                            playlistRepo.deletePlaylist(id)
                        },
                        onAddSongToPlaylist = { plId, uri ->
                            playlistRepo.addSongToPlaylist(plId, uri)
                        },
                        onRemoveSongFromPlaylist = { plId, uri ->
                            playlistRepo.removeSongFromPlaylist(plId, uri)
                        },
                        currentMode = mode,
                        onModeSelected = { newMode ->
                            settingsRepo.setAppearanceMode(newMode)
                        },
                        fullCoverArtEnabled = fullCoverArtEnabled,
                        onToggleFullCoverArt = { settingsRepo.setFullCoverArtEnabled(it) },
                        audioVisualizerEnabled = audioVisualizerEnabled,
                        onToggleAudioVisualizer = { settingsRepo.setAudioVisualizerEnabled(it) },
                        isGlassEnabled = isGlassEnabled,
                        onToggleGlass = { settingsRepo.setGlassEnabled(it) },
                        accentPreset = accentPreset,
                        onAccentPresetSelected = { settingsRepo.setAccentPreset(it) },
                        miniPlayerStyle = miniPlayerStyle,
                        onMiniPlayerStyleSelected = { settingsRepo.setMiniPlayerStyle(it) },
                        nowPlayingCoverStyle = nowPlayingCoverStyle,
                        onNowPlayingCoverStyleSelected = { settingsRepo.setNowPlayingCoverStyle(it) },
                        cornerStyle = cornerStyle,
                        onCornerStyleSelected = { settingsRepo.setCornerStyle(it) },
                        songAccent = animatedSongAccent,
                        currentLanguage = currentLanguage,
                        onLanguageSelected = { newLang ->
                            settingsRepo.setAppLanguage(newLang)
                        },
                        crossfadeEnabled = crossfadeEnabled,
                        onToggleCrossfade = { settingsRepo.setCrossfadeEnabled(it) },
                        crossfadeDurationSeconds = crossfadeDurationSeconds,
                        onChangeCrossfadeDuration = { settingsRepo.setCrossfadeDurationSeconds(it) },
                        gaplessEnabled = gaplessEnabled,
                        onToggleGapless = { settingsRepo.setGaplessEnabled(it) },
                        replayGainEnabled = replayGainEnabled,
                        onToggleReplayGain = { settingsRepo.setReplayGainEnabled(it) },
                        replayGainMode = replayGainMode,
                        onSelectReplayGainMode = { settingsRepo.setReplayGainMode(it) },
                        replayGainPreAmpDb = replayGainPreAmpDb,
                        onChangeReplayGainPreAmpDb = { settingsRepo.setReplayGainPreAmpDb(it) },
                        replayGainPreventClipping = replayGainPreventClipping,
                        onTogglePreventClipping = { settingsRepo.setReplayGainPreventClipping(it) },
                        eqSettings = eqDspSettings,
                        onUpdateEqSettings = { settingsRepo.updateEqDspSettings(it) },
                        onResetEqSettings = { settingsRepo.resetEqDspSettings() },
                        eqController = eqController,
                        librarySubView = librarySubView,
                        onSubViewChange = { librarySubView = it },
                        activePlaylistId = activePlaylistId,
                        lastPlayedPlaylistId = lastPlayedPlaylistId,
                        directOutputEnabled = directOutputEnabled,
                        onToggleDirectOutput = { enabled ->
                            settingsRepo.setDirectOutputEnabled(enabled)
                        },
                        minDurationSeconds = minDurationSeconds,
                        isFolderBlacklistEnabled = isFolderBlacklistEnabled,
                        outputState = outputState,
                        onOpenOutputSheet = { showOutput = true },
                        onOpenFilterSheet = { showFilterSheet = true },
                        onOpenTagEditor = { song ->
                            songForTagEditor = song
                            showTagEditor = true
                        },
                        onSongOptions = { song, playlistId ->
                            songForActionSheet = song
                            actionSheetPlaylistContext = playlistId
                        },
                        onSwipeToQueue = { song ->
                            playerController.addToQueue(song)
                            Toast.makeText(
                                this@MainActivity,
                                getString(R.string.added_to_queue, song.title),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )

                    // Album Detail Screen Overlay
                    AnimatedVisibility(
                        visible = selectedAlbum != null,
                        enter = slideInVertically(
                            animationSpec = tween(340, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)),
                            initialOffsetY = { fullHeight -> (fullHeight * 0.15f).roundToInt() }
                        ) + fadeIn(animationSpec = tween(260)),
                        exit = slideOutVertically(
                            animationSpec = tween(260, easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)),
                            targetOffsetY = { fullHeight -> (fullHeight * 0.15f).roundToInt() }
                        ) + fadeOut(animationSpec = tween(200))
                    ) {
                        selectedAlbum?.let { album ->
                            AlbumDetailScreen(
                                album = album,
                                currentPlayingUri = playerState.mediaUri,
                                thumbnailLoader = thumbnailLoader,
                                isGlassEnabled = isGlassEnabled,
                                customPlaylists = customPlaylists,
                                onArtistClick = { artistName ->
                                    selectedAlbum = null
                                    currentTab = MainNavTab.LIBRARY
                                    librarySubView = LibrarySubView.ArtistDetail(artistName)
                                },
                                onAddAlbumToPlaylist = { plId, uris ->
                                    playlistRepo.addSongsToPlaylist(plId, uris)
                                },
                                onCreatePlaylist = { name ->
                                    playlistRepo.createPlaylist(name)
                                },
                                isIndonesian = currentLanguage == AppLanguage.INDONESIAN,
                                onSongClick = { idx: Int, _: Song ->
                                    playSongList(album.songs, idx, sourceAlbum = album)
                                },
                                onPlayAll = {
                                    playSongList(album.songs, 0, sourceAlbum = album)
                                },
                                onShuffleAll = {
                                    playSongList(album.songs, 0, sourceAlbum = album, startWithShuffle = true)
                                },
                                onBackClick = { selectedAlbum = null },
                                onSongOptions = { song ->
                                    songForActionSheet = song
                                    actionSheetPlaylistContext = null
                                },
                                onSwipeToQueue = { song ->
                                    playerController.addToQueue(song)
                                    Toast.makeText(
                                        this@MainActivity,
                                        getString(R.string.added_to_queue, song.title),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                }

                    // Bottom Section: Unified Floating Dock (MiniPlayer + Bar Durasi + Navigation Bar)
                    val progress = if (playerState.durationMs > 0) {
                        playerState.currentPositionMs.toFloat() / playerState.durationMs
                    } else 0f

                    val activeMiniQueue = if (currentQueue.isNotEmpty()) currentQueue else songs
                    val activeMiniIndex = remember(activeMiniQueue, playerState.mediaUri, playerState.currentItemTitle) {
                        if (playerState.mediaUri == null) -1
                        else {
                            val idx = activeMiniQueue.indexOfFirst { it.mediaUri == playerState.mediaUri }
                            if (idx != -1) idx
                            else activeMiniQueue.indexOfFirst {
                                it.title.equals(playerState.currentItemTitle, ignoreCase = true) &&
                                (playerState.currentItemArtist == null || it.artist.equals(playerState.currentItemArtist, ignoreCase = true))
                            }
                        }
                    }
                    val prevMiniSong = remember(activeMiniQueue, activeMiniIndex, playerState.prevMediaUri, songs) {
                        if (playerState.prevMediaUri != null) {
                            activeMiniQueue.find { it.mediaUri == playerState.prevMediaUri }
                                ?: songs.find { it.mediaUri == playerState.prevMediaUri }
                        } else if (activeMiniQueue.isEmpty() || activeMiniIndex == -1) null
                        else if (activeMiniIndex > 0) activeMiniQueue[activeMiniIndex - 1]
                        else if (activeMiniQueue.size > 1) activeMiniQueue.last()
                        else null
                    }
                    val nextMiniSong = remember(activeMiniQueue, activeMiniIndex, playerState.nextMediaUri, songs) {
                        if (playerState.nextMediaUri != null) {
                            activeMiniQueue.find { it.mediaUri == playerState.nextMediaUri }
                                ?: songs.find { it.mediaUri == playerState.nextMediaUri }
                        } else if (activeMiniQueue.isEmpty() || activeMiniIndex == -1) null
                        else if (activeMiniIndex < activeMiniQueue.lastIndex) activeMiniQueue[activeMiniIndex + 1]
                        else if (activeMiniQueue.size > 1) activeMiniQueue.first()
                        else null
                    }
                    val prevMiniTrack = remember(prevMiniSong) {
                        prevMiniSong?.let { MiniTrackInfo(it.mediaUri, it.title, it.artist) }
                    }
                    val nextMiniTrack = remember(nextMiniSong) {
                        nextMiniSong?.let { MiniTrackInfo(it.mediaUri, it.title, it.artist) }
                    }

                    KanaBottomNav(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        selectedTab = currentTab,
                        onTabSelected = { tab ->
                            selectedAlbum = null
                            currentTab = tab
                        },
                        onTabReselected = { tab ->
                            selectedAlbum = null
                            if (tab == MainNavTab.LIBRARY) {
                                librarySubView = when (librarySubView) {
                                    is LibrarySubView.PlaylistDetail -> LibrarySubView.Playlists
                                    is LibrarySubView.Playlists -> LibrarySubView.Root
                                    is LibrarySubView.ArtistDetail -> LibrarySubView.Artists
                                    is LibrarySubView.Albums -> LibrarySubView.Root
                                    is LibrarySubView.GenreDetail -> LibrarySubView.Genres
                                    is LibrarySubView.Genres -> LibrarySubView.Root
                                    is LibrarySubView.FolderDetail -> LibrarySubView.Folders
                                    is LibrarySubView.Folders -> LibrarySubView.Root
                                    else -> LibrarySubView.Root
                                }
                            }
                        },
                        isGlassEnabled = isGlassEnabled,
                        miniPlayerStyle = miniPlayerStyle,
                        coverStyle = nowPlayingCoverStyle,
                        cornerStyle = cornerStyle,
                        songAccent = animatedSongAccent,
                        backgroundCoverBitmap = currentSongCoverBitmap,
                        hasTrack = playerState.mediaUri != null,
                        trackTitle = playerState.currentItemTitle,
                        trackArtist = playerState.currentItemArtist,
                        trackArtworkUri = playerState.mediaUri,
                        prevTrack = prevMiniTrack,
                        nextTrack = nextMiniTrack,
                        thumbnailLoader = thumbnailLoader,
                        isPlaying = playerState.isPlaying,
                        progressFraction = progress,
                        onPlayPause = { playerController.playPause() },
                        onNext = { playerController.seekToNext() },
                        onPrevious = { playerController.seekToPrevious(forcePreviousTrack = true) },
                        onMiniPlayerClick = { showNowPlaying = true },
                        isFavorited = isCurrentSongFavorited,
                        onToggleFavorite = { toggleFavoriteSong(null) },
                        hazeState = mainHazeState,
                        morphAnchors = playerMorphAnchors
                    )

                    // Fullscreen NowPlaying Overlay with seamless morph from/to MiniPlayer
                    if (showNowPlaying) {
                        val dspTelemetry by eqController.telemetry.collectAsStateWithLifecycle()
                        NowPlayingScreen(
                            playerUiState = playerState,
                            outputState = outputState,
                            thumbnailLoader = thumbnailLoader,
                            queue = if (currentQueue.isNotEmpty()) currentQueue else songs,
                            activePlaylistName = activePlaylist?.name,
                            onPlayPause = { playerController.playPause() },
                            onNext = { playerController.seekToNext() },
                            onPrevious = { force -> playerController.seekToPrevious(forcePreviousTrack = force) },
                            onClose = { showNowPlaying = false },
                            onCoverClick = {
                                when (val origin = playbackOrigin) {
                                    is PlaybackOrigin.FromAlbum -> {
                                        selectedAlbum = origin.album
                                        currentTab = MainNavTab.LIBRARY
                                    }
                                    is PlaybackOrigin.FromPlaylist -> {
                                        selectedAlbum = null
                                        librarySubView = LibrarySubView.PlaylistDetail(origin.playlist)
                                        currentTab = MainNavTab.LIBRARY
                                    }
                                    is PlaybackOrigin.FromArtist -> {
                                        selectedAlbum = null
                                        librarySubView = LibrarySubView.ArtistDetail(origin.artistName)
                                        currentTab = MainNavTab.LIBRARY
                                    }
                                    is PlaybackOrigin.FromGenre -> {
                                        selectedAlbum = null
                                        librarySubView = LibrarySubView.GenreDetail(origin.genreName)
                                        currentTab = MainNavTab.LIBRARY
                                    }
                                    is PlaybackOrigin.FromFolder -> {
                                        selectedAlbum = null
                                        librarySubView = LibrarySubView.FolderDetail(origin.folderName)
                                        currentTab = MainNavTab.LIBRARY
                                    }
                                    is PlaybackOrigin.None -> {
                                        val currentUri = playerState.mediaUri
                                        val currentSongObj = songs.find { it.mediaUri == currentUri }
                                        val matchedAlbum = albums.find {
                                            (currentSongObj != null && it.id == currentSongObj.albumId) ||
                                            (currentSongObj != null && it.title.equals(currentSongObj.album, ignoreCase = true))
                                        }
                                        if (matchedAlbum != null && selectedAlbum == null && currentTab == MainNavTab.LIBRARY) {
                                            selectedAlbum = matchedAlbum
                                        }
                                    }
                                }
                            },
                            onSeekTo = { pos -> playerController.seekTo(pos) },
                            onShuffleToggle = { playerController.toggleShuffle() },
                            onRepeatToggle = { playerController.toggleRepeat() },
                            onToggleAbLoop = { playerController.toggleAbLoop() },
                            onOpenQueue = { showQueue = true },
                            onOpenOutput = { showOutput = true },
                            onOpenSongInfo = { showSongInfo = true },
                            onOpenLyrics = { showLyrics = true },
                            lyricsRepository = lyricsRepo,
                            appearanceMode = mode,
                            coverStyle = nowPlayingCoverStyle,
                            miniPlayerStyle = miniPlayerStyle,
                            cornerStyle = cornerStyle,
                            safeVolumeEnabled = safeVolumeEnabled,
                            fullCoverArtEnabled = fullCoverArtEnabled,
                            isGlassEnabled = isGlassEnabled,
                            audioVisualizerEnabled = audioVisualizerEnabled,
                            spectrumBins = dspTelemetry.spectrumBins,
                            isFavorited = isCurrentSongFavorited,
                            onToggleFavorite = { toggleFavoriteSong(null) },
                            onSetSleepTimer = { playerController.startSleepTimer(it) },
                            onAddSleepTimerMinutes = { playerController.addSleepTimerMinutes(it) },
                            onCancelSleepTimer = { playerController.cancelSleepTimer() },
                            morphAnchors = playerMorphAnchors
                        )
                    }

                    // Fullscreen Synced Lyrics Screen Overlay
                    AnimatedVisibility(
                        visible = showLyrics,
                        enter = slideInVertically(
                            animationSpec = tween(380, easing = CubicBezierEasing(0.05f, 0.8f, 0.15f, 1.0f)),
                            initialOffsetY = { fullHeight -> fullHeight }
                        ) + fadeIn(animationSpec = tween(260)),
                        exit = slideOutVertically(
                            animationSpec = tween(320, easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)),
                            targetOffsetY = { fullHeight -> fullHeight }
                        ) + fadeOut(animationSpec = tween(220))
                    ) {
                        val currentPlayingSong = songs.find { it.mediaUri == playerState.mediaUri }
                        LyricsScreen(
                            song = currentPlayingSong,
                            playerUiState = playerState,
                            lyricsRepository = lyricsRepo,
                            thumbnailLoader = thumbnailLoader,
                            onPlayPause = { playerController.playPause() },
                            onNext = { playerController.seekToNext() },
                            onPrevious = { playerController.seekToPrevious() },
                            onSeekTo = { pos -> playerController.seekTo(pos) },
                            onClose = { showLyrics = false },
                            isGlassEnabled = isGlassEnabled
                        )
                    }

                    // Song Details / Audio Info Sheet
                    if (showSongInfo) {
                        val currentPlayingSong = songs.find { it.mediaUri == playerState.mediaUri }
                        val playCount = playCounts[playerState.mediaUri.toString()] ?: 0
                        SongInfoSheet(
                            song = currentPlayingSong,
                            playerState = playerState,
                            thumbnailLoader = thumbnailLoader,
                            playCount = playCount,
                            outputState = outputState,
                            onDismissRequest = { showSongInfo = false }
                        )
                    }

                    // Queue Sheet (Up Next)
                    if (showQueue) {
                        val activeIndex = currentQueue.indexOfFirst { it.mediaUri == playerState.mediaUri }.coerceAtLeast(0)
                        QueueSheet(
                            queue = if (currentQueue.isNotEmpty()) currentQueue else songs,
                            currentPlayingIndex = activeIndex,
                            thumbnailLoader = thumbnailLoader,
                            activePlaylistName = activePlaylist?.name,
                            onSongClick = { idx: Int, _: Song ->
                                playerController.seekToQueueIndex(idx)
                            },
                            onMoveItem = { from: Int, to: Int ->
                                playerController.moveQueueItem(from, to)
                            },
                            onRemoveItem = { idx: Int ->
                                playerController.removeFromQueue(idx)
                            },
                            onClearQueue = {
                                playerController.clearQueue(keepCurrent = true)
                            },
                            onSongOptions = { song ->
                                songForActionSheet = song
                                actionSheetPlaylistContext = null
                            },
                            onDismissRequest = { showQueue = false }
                        )
                    }

                    // Song Action Options Modal Bottom Sheet
                    if (songForActionSheet != null) {
                        SongActionSheet(
                            song = songForActionSheet,
                            customPlaylists = customPlaylists,
                            currentPlaylistId = actionSheetPlaylistContext,
                            thumbnailLoader = thumbnailLoader,
                            onDismissRequest = {
                                songForActionSheet = null
                                actionSheetPlaylistContext = null
                            },
                            onAddToQueue = { song ->
                                playerController.addToQueue(song)
                            },
                            onPlayNext = { song ->
                                playerController.playNext(song)
                            },
                            onOpenTagEditor = { song ->
                                val target = song ?: songForActionSheet
                                songForActionSheet = null
                                actionSheetPlaylistContext = null
                                songForTagEditor = target
                                showTagEditor = true
                            },
                            onAddSongToPlaylist = { plId, uri ->
                                playlistRepo.addSongToPlaylist(plId, uri)
                            },
                            onRemoveSongFromPlaylist = { plId, uri ->
                                playlistRepo.removeSongFromPlaylist(plId, uri)
                            },
                            onCreatePlaylist = { name ->
                                playlistRepo.createPlaylist(name)
                            }
                        )
                    }

                    // Output Sheet
                    if (showOutput) {
                        val currentPlayingSong = songs.find { it.mediaUri == playerState.mediaUri }
                        OutputSheet(
                            outputState = outputState,
                            bpLogs = bpLogs,
                            currentSong = currentPlayingSong,
                            playerUiState = playerState,
                            safeVolumeEnabled = safeVolumeEnabled,
                            onToggleSafeVolume = { settingsRepo.setSafeVolumeEnabled(it) },
                            onRefreshDac = { usbDacMonitor.refreshConnectedDac() },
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
                            fullCoverArtEnabled = fullCoverArtEnabled,
                            onToggleFullCoverArt = { settingsRepo.setFullCoverArtEnabled(it) },
                            audioVisualizerEnabled = audioVisualizerEnabled,
                            onToggleAudioVisualizer = { settingsRepo.setAudioVisualizerEnabled(it) },
                            isGlassEnabled = isGlassEnabled,
                            onToggleGlass = { settingsRepo.setGlassEnabled(it) },
                            accentPreset = accentPreset,
                            onAccentPresetSelected = { settingsRepo.setAccentPreset(it) },
                            miniPlayerStyle = miniPlayerStyle,
                            onMiniPlayerStyleSelected = { settingsRepo.setMiniPlayerStyle(it) },
                            nowPlayingCoverStyle = nowPlayingCoverStyle,
                            onNowPlayingCoverStyleSelected = { settingsRepo.setNowPlayingCoverStyle(it) },
                            cornerStyle = cornerStyle,
                            onCornerStyleSelected = { settingsRepo.setCornerStyle(it) },
                            currentSongAccent = animatedSongAccent,
                            currentLanguage = currentLanguage,
                            onLanguageSelected = { newLang ->
                                settingsRepo.setAppLanguage(newLang)
                            },
                            crossfadeEnabled = crossfadeEnabled,
                            onToggleCrossfade = { settingsRepo.setCrossfadeEnabled(it) },
                            crossfadeDurationSeconds = crossfadeDurationSeconds,
                            onChangeCrossfadeDuration = { settingsRepo.setCrossfadeDurationSeconds(it) },
                            gaplessEnabled = gaplessEnabled,
                            onToggleGapless = { settingsRepo.setGaplessEnabled(it) },
                            replayGainEnabled = replayGainEnabled,
                            onToggleReplayGain = { settingsRepo.setReplayGainEnabled(it) },
                            replayGainMode = replayGainMode,
                            onSelectReplayGainMode = { settingsRepo.setReplayGainMode(it) },
                            replayGainPreAmpDb = replayGainPreAmpDb,
                            onChangeReplayGainPreAmpDb = { settingsRepo.setReplayGainPreAmpDb(it) },
                            replayGainPreventClipping = replayGainPreventClipping,
                            onTogglePreventClipping = { settingsRepo.setReplayGainPreventClipping(it) },
                            eqSettings = eqDspSettings,
                            onUpdateEqSettings = { settingsRepo.updateEqDspSettings(it) },
                            onResetEqSettings = { settingsRepo.resetEqDspSettings() },
                            eqController = eqController,
                            minDurationSeconds = minDurationSeconds,
                            isFolderBlacklistEnabled = isFolderBlacklistEnabled,
                            onOpenFilterSheet = {
                                showSettings = false
                                showFilterSheet = true
                            },
                            onOpenTagEditor = {
                                showSettings = false
                                songForTagEditor = null
                                showTagEditor = true
                            },
                            sleepTimerRemainingSeconds = playerState.sleepTimerRemainingSeconds,
                            sleepTimerTotalMinutes = playerState.sleepTimerTotalMinutes,
                            onSetSleepTimer = { playerController.startSleepTimer(it) },
                            onAddSleepTimerMinutes = { playerController.addSleepTimerMinutes(it) },
                            onCancelSleepTimer = { playerController.cancelSleepTimer() },
                            outputState = outputState,
                            onOpenOutputSheet = {
                                showSettings = false
                                showOutput = true
                            },
                            onDismissRequest = { showSettings = false }
                        )
                    }

                    // Library Filter & Folder Blacklist Sheet
                    if (showFilterSheet) {
                        val availableFolders = remember(allSongs) {
                            allSongs.groupBy {
                                val f = it.folder.ifBlank { it.folderPath.substringAfterLast('/') }
                                if (f.isBlank()) "Music" else f
                            }.mapValues { it.value.size }
                        }
                        LibraryFilterModalSheet(
                            minDurationSeconds = minDurationSeconds,
                            isFolderBlacklistEnabled = isFolderBlacklistEnabled,
                            blacklistedFolders = blacklistedFolders,
                            availableFolders = availableFolders,
                            onMinDurationChange = { seconds ->
                                settingsRepo.setMinDurationSeconds(seconds)
                            },
                            onFolderBlacklistToggle = { enabled ->
                                settingsRepo.setFolderBlacklistEnabled(enabled)
                            },
                            onToggleFolder = { folder ->
                                settingsRepo.toggleFolderBlacklist(folder)
                            },
                            onAddCustomFolder = { folder ->
                                val current = blacklistedFolders.toMutableSet()
                                current.add(folder)
                                settingsRepo.setBlacklistedFolders(current)
                            },
                            onDismissRequest = { showFilterSheet = false }
                        )
                    }

                    // ID3 Tag & Cover Art Editor Sheet
                    if (showTagEditor) {
                        TagEditorModalSheet(
                            initialSong = songForTagEditor,
                            allSongs = allSongs,
                            thumbnailLoader = thumbnailLoader,
                            onSaveMetadata = { song, title, artist, album, year, genre, coverUri ->
                                mediaStoreRepo.updateSongMetadata(
                                    songId = song.id,
                                    newTitle = title,
                                    newArtist = artist,
                                    newAlbum = album,
                                    newYear = year,
                                    newGenre = genre,
                                    newArtworkUri = coverUri
                                )
                                if (playerState.mediaUri == song.mediaUri) {
                                    playerController.updateCurrentItemMetadata(title, artist)
                                }
                            },
                            onDismissRequest = {
                                showTagEditor = false
                                songForTagEditor = null
                            }
                        )
                    }
                }
            }
        }
    }
}

    override fun onDestroy() {
        super.onDestroy()
        val app = application as KanaApp
        app.container.bitPerfectManager.stop()
        app.container.usbDacMonitor.stop()
    }
}
