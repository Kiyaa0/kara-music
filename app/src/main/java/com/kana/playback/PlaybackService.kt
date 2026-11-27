package com.kana.playback

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.LibraryParams
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.kana.KanaApp
import com.kana.R
import com.kana.audio.FileFormatProbe
import com.kana.audio.OutputState
import com.kana.library.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    companion object {
        private const val ROOT_ID = "[root]"
        private const val ID_RECENT = "category_recent"
        private const val ID_TRACKS = "category_tracks"
        private const val ID_ALBUMS = "category_albums"
        private const val ID_ARTISTS = "category_artists"
        private const val ID_PLAYLISTS = "category_playlists"
    }

    override fun onCreate() {
        super.onCreate()
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 50_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 2_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val appContainer = (application as? KanaApp)?.container
        val eqController = appContainer?.eqController

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParameters: Boolean
            ): AudioSink {
                val builder = DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParameters)
                if (eqController != null) {
                    builder.setAudioProcessors(arrayOf(eqController.audioProcessor))
                }
                return builder.build()
            }
        }

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(AudioConfig.audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .setLoadControl(loadControl)
            .build().apply {
                val isBp = appContainer?.outputStateHolder?.outputState?.value is OutputState.BitPerfectActive
                volume = if (isBp) 1.0f else (appContainer?.playerController?.effectiveTargetVolume() ?: 0.95f)
            }

        if (eqController != null) {
            serviceScope.launch {
                eqController.bitPerfectBypassFlow.drop(1).collect { bpBypass ->
                    Log.d("Kana", "[BP] DSP bypass changed -> $bpBypass")
                    val isBp = appContainer.outputStateHolder.outputState.value is OutputState.BitPerfectActive
                    player.volume = if (isBp) 1.0f else appContainer.playerController.effectiveTargetVolume()
                    if (player.playbackState != Player.STATE_IDLE && player.currentMediaItem != null) {
                        player.seekTo(player.currentPosition.coerceAtLeast(0L))
                    }
                }
            }
        }

        player.addListener(object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                for (trackGroup in tracks.groups) {
                    if (trackGroup.type == C.TRACK_TYPE_AUDIO) {
                        for (i in 0 until trackGroup.length) {
                            if (trackGroup.isTrackSelected(i)) {
                                val format = trackGroup.getTrackFormat(i)
                                Log.d(
                                    "Kana",
                                    "Track format: mime=${format.sampleMimeType}, " +
                                            "sampleRate=${format.sampleRate}, " +
                                            "channelCount=${format.channelCount}, " +
                                            "pcmEncoding=${format.pcmEncoding}"
                                )
                                (application as? KanaApp)?.container?.bitPerfectManager?.verifyAudioTrackFormat(
                                    format.sampleRate,
                                    format.pcmEncoding,
                                    format.channelCount
                                )
                            }
                        }
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val uri = mediaItem?.localConfiguration?.uri
                if (uri != null) {
                    val app = application as? KanaApp
                    app?.container?.playHistoryRepository?.recordPlay(uri.toString())
                    val bitPerfectManager = app?.container?.bitPerfectManager
                    if (bitPerfectManager != null) {
                        serviceScope.launch(Dispatchers.IO) {
                            val audioInfo = FileFormatProbe.probe(this@PlaybackService, uri)
                            withContext(Dispatchers.Main) {
                                bitPerfectManager.onTrackSelected(audioInfo)
                            }
                        }
                    }
                    // Preload artwork into thumbnail cache immediately so notification and MediaSession can display it without delay
                    val artUri = mediaItem.mediaMetadata.artworkUri ?: uri
                    val loader = app?.container?.thumbnailLoader
                    if (loader != null) {
                        serviceScope.launch(Dispatchers.IO) {
                            loader.loadThumbnail(artUri, sizeDp = 320)
                        }
                    }
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                when (reason) {
                    Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> {
                        Log.d("Kana", "Playback paused: Audio becoming noisy (headset/DAC unplugged)")
                    }
                    Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> {
                        Log.d("Kana", "Playback paused: Audio focus lost (call/alarm/notification)")
                    }
                    Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> {
                        Log.d("Kana", "Playback playWhenReady changed by user: $playWhenReady")
                    }
                    Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> {
                        Log.d("Kana", "Playback reached end of media item")
                    }
                    Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE -> {
                        Log.d("Kana", "Playback playWhenReady changed remotely")
                    }
                    Player.PLAY_WHEN_READY_CHANGE_REASON_SUPPRESSED_TOO_LONG -> {
                        Log.d("Kana", "Playback playWhenReady suppressed too long")
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e("Kana", "ExoPlayer error in PlaybackService: ${error.errorCodeName} (${error.errorCode}) - ${error.message}", error)
            }
        })

        val libraryCallback = object : MediaLibrarySession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().build()
                val playerCommands = Player.Commands.Builder()
                    .addAllCommands()
                    .build()
                return MediaSession.ConnectionResult.accept(sessionCommands, playerCommands)
            }

            override fun onGetLibraryRoot(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val rootItem = MediaItem.Builder()
                    .setMediaId(ROOT_ID)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(getString(R.string.app_name))
                            .setIsBrowsable(true)
                            .setIsPlayable(false)
                            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                            .build()
                    )
                    .build()
                return Futures.immediateFuture(LibraryResult.ofItem(rootItem, params))
            }

            override fun onGetChildren(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                parentId: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                val app = application as? KanaApp
                val songs = app?.container?.mediaStoreRepository?.songs?.value.orEmpty()
                val albums = app?.container?.mediaStoreRepository?.albums?.value.orEmpty()
                val playlists = app?.container?.playlistRepository?.playlists?.value.orEmpty()
                val recentUris = app?.container?.playHistoryRepository?.recentlyPlayedUris?.value.orEmpty()

                val items: List<MediaItem> = when {
                    parentId == ROOT_ID -> {
                        listOf(
                            buildCategoryItem(ID_RECENT, getString(R.string.recently_added)),
                            buildCategoryItem(ID_TRACKS, getString(R.string.songs)),
                            buildCategoryItem(ID_ALBUMS, getString(R.string.albums)),
                            buildCategoryItem(ID_ARTISTS, getString(R.string.artists)),
                            buildCategoryItem(ID_PLAYLISTS, getString(R.string.playlists))
                        )
                    }
                    parentId == ID_TRACKS -> {
                        songs.map { songToMediaItem(it) }
                    }
                    parentId == ID_ALBUMS -> {
                        albums.map { album ->
                            MediaItem.Builder()
                                .setMediaId("album_${album.id}")
                                .setMediaMetadata(
                                    MediaMetadata.Builder()
                                        .setTitle(album.title)
                                        .setArtist(album.artist)
                                        .setArtworkUri(album.artworkUri ?: album.songs.firstOrNull()?.mediaUri)
                                        .setIsBrowsable(true)
                                        .setIsPlayable(false)
                                        .setMediaType(MediaMetadata.MEDIA_TYPE_ALBUM)
                                        .build()
                                )
                                .build()
                        }
                    }
                    parentId.startsWith("album_") -> {
                        val albumId = parentId.removePrefix("album_").toLongOrNull()
                        songs.filter { it.albumId == albumId }.map { songToMediaItem(it) }
                    }
                    parentId == ID_ARTISTS -> {
                        val grouped = songs.groupBy { it.artist }
                        grouped.map { (artistName, artistSongs) ->
                            MediaItem.Builder()
                                .setMediaId("artist_${Uri.encode(artistName)}")
                                .setMediaMetadata(
                                    MediaMetadata.Builder()
                                        .setTitle(artistName)
                                        .setSubtitle("${artistSongs.size} ${getString(R.string.songs).lowercase()}")
                                        .setIsBrowsable(true)
                                        .setIsPlayable(false)
                                        .setMediaType(MediaMetadata.MEDIA_TYPE_ARTIST)
                                        .build()
                                )
                                .build()
                        }
                    }
                    parentId.startsWith("artist_") -> {
                        val artistName = Uri.decode(parentId.removePrefix("artist_"))
                        songs.filter { it.artist.equals(artistName, ignoreCase = true) }
                            .map { songToMediaItem(it) }
                    }
                    parentId == ID_PLAYLISTS -> {
                        playlists.map { pl ->
                            MediaItem.Builder()
                                .setMediaId("playlist_${pl.id}")
                                .setMediaMetadata(
                                    MediaMetadata.Builder()
                                        .setTitle(pl.name)
                                        .setSubtitle("${pl.songUris.size} ${getString(R.string.songs).lowercase()}")
                                        .setIsBrowsable(true)
                                        .setIsPlayable(false)
                                        .setMediaType(MediaMetadata.MEDIA_TYPE_PLAYLIST)
                                        .build()
                                )
                                .build()
                        }
                    }
                    parentId.startsWith("playlist_") -> {
                        val playlistId = parentId.removePrefix("playlist_")
                        val pl = playlists.firstOrNull { it.id == playlistId }
                        val uris = pl?.songUris.orEmpty()
                        uris.mapNotNull { uriStr -> songs.firstOrNull { it.mediaUri.toString() == uriStr } }
                            .map { songToMediaItem(it) }
                    }
                    parentId == ID_RECENT -> {
                        recentUris.mapNotNull { uriStr -> songs.firstOrNull { it.mediaUri.toString() == uriStr } }
                            .map { songToMediaItem(it) }
                    }
                    else -> emptyList()
                }

                val paginated = paginate(items, page, pageSize)
                return Futures.immediateFuture(LibraryResult.ofItemList(paginated, params))
            }

            override fun onGetItem(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                mediaId: String
            ): ListenableFuture<LibraryResult<MediaItem>> {
                val app = application as? KanaApp
                val songs = app?.container?.mediaStoreRepository?.songs?.value.orEmpty()
                val cleanId = mediaId.removePrefix("song_")
                val song = songs.firstOrNull { (it.id.toString() == cleanId) || (it.mediaUri.toString() == cleanId) }
                return if (song != null) {
                    Futures.immediateFuture(LibraryResult.ofItem(songToMediaItem(song), null))
                } else {
                    Futures.immediateFuture(LibraryResult.ofError(SessionError.ERROR_BAD_VALUE))
                }
            }

            override fun onSearch(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<Void>> {
                val app = application as? KanaApp
                val songs = app?.container?.mediaStoreRepository?.songs?.value.orEmpty()
                val matchCount = songs.count {
                    it.title.contains(query, ignoreCase = true) ||
                            it.artist.contains(query, ignoreCase = true) ||
                            it.album.contains(query, ignoreCase = true)
                }
                session.notifySearchResultChanged(browser, query, matchCount, params)
                return Futures.immediateFuture(LibraryResult.ofVoid(params))
            }

            override fun onGetSearchResult(
                session: MediaLibrarySession,
                browser: MediaSession.ControllerInfo,
                query: String,
                page: Int,
                pageSize: Int,
                params: LibraryParams?
            ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
                val app = application as? KanaApp
                val songs = app?.container?.mediaStoreRepository?.songs?.value.orEmpty()
                val matching = songs.filter {
                    it.title.contains(query, ignoreCase = true) ||
                            it.artist.contains(query, ignoreCase = true) ||
                            it.album.contains(query, ignoreCase = true)
                }.map { songToMediaItem(it) }
                return Futures.immediateFuture(
                    LibraryResult.ofItemList(paginate(matching, page, pageSize), params)
                )
            }

            override fun onAddMediaItems(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>
            ): ListenableFuture<MutableList<MediaItem>> {
                val app = application as? KanaApp
                val songs = app?.container?.mediaStoreRepository?.songs?.value.orEmpty()
                val resolved = mediaItems.map { item ->
                    if (item.localConfiguration?.uri != null) {
                        item
                    } else {
                        val cleanId = item.mediaId.removePrefix("song_")
                        val match = songs.firstOrNull {
                            it.id.toString() == cleanId ||
                                    it.mediaUri.toString() == cleanId ||
                                    "song_${it.id}" == item.mediaId
                        }
                        match?.let { songToMediaItem(it) } ?: item
                    }
                }.toMutableList()
                return Futures.immediateFuture(resolved)
            }

            @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
            override fun onPlaybackResumption(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo,
                isForPlayback: Boolean
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                val player = mediaSession.player
                if (player.mediaItemCount > 0) {
                    val currentIdx = player.currentMediaItemIndex.coerceAtLeast(0)
                    val currentPos = player.currentPosition.coerceAtLeast(0L)
                    val items = (0 until player.mediaItemCount).map { player.getMediaItemAt(it) }
                    return Futures.immediateFuture(
                        MediaSession.MediaItemsWithStartPosition(items, currentIdx, currentPos)
                    )
                }
                val app = application as? KanaApp
                val songs = app?.container?.mediaStoreRepository?.songs?.value.orEmpty()
                if (songs.isNotEmpty()) {
                    val recentUris = app?.container?.playHistoryRepository?.recentlyPlayedUris?.value.orEmpty()
                    val firstSong = songs.firstOrNull { it.mediaUri.toString() == recentUris.firstOrNull() } ?: songs.first()
                    val mediaItems = listOf(songToMediaItem(firstSong))
                    return Futures.immediateFuture(
                        MediaSession.MediaItemsWithStartPosition(mediaItems, 0, 0L)
                    )
                }
                return super.onPlaybackResumption(mediaSession, controller, isForPlayback)
            }
        }

        val thumbnailLoader = (application as? KanaApp)?.container?.thumbnailLoader ?: com.kana.library.ThumbnailLoader(this)
        val bitmapLoader = KanaBitmapLoader(thumbnailLoader)

        val notificationProvider = androidx.media3.session.DefaultMediaNotificationProvider.Builder(this)
            .build()
        setMediaNotificationProvider(notificationProvider)

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, libraryCallback)
            .setBitmapLoader(bitmapLoader)
            .build()
    }

    private fun songToMediaItem(song: Song): MediaItem {
        val artUri = song.artworkUri ?: song.mediaUri
        return MediaItem.Builder()
            .setMediaId("song_${song.id}")
            .setUri(song.mediaUri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(artUri)
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .build()
            )
            .build()
    }

    private fun buildCategoryItem(id: String, title: String, subtitle: String? = null): MediaItem {
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .apply {
                        if (subtitle != null) setSubtitle(subtitle)
                    }
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                    .build()
            )
            .build()
    }

    private fun <T> paginate(list: List<T>, page: Int, pageSize: Int): ImmutableList<T> {
        if (pageSize <= 0 || page < 0) return ImmutableList.copyOf(list)
        val fromIndex = page * pageSize
        if (fromIndex >= list.size) return ImmutableList.of()
        val toIndex = (fromIndex + pageSize).coerceAtMost(list.size)
        return ImmutableList.copyOf(list.subList(fromIndex, toIndex))
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onDestroy() {
        serviceScope.cancel()
        (application as? KanaApp)?.container?.bitPerfectManager?.clearBitPerfect()
        mediaLibrarySession?.run {
            player.release()
            release()
        }
        mediaLibrarySession = null
        super.onDestroy()
    }
}
