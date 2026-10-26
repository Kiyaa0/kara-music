package com.kana.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.kana.library.Song
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlayerController(private val context: Context) {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _currentQueue = MutableStateFlow<List<Song>>(emptyList())
    val currentQueue: StateFlow<List<Song>> = _currentQueue.asStateFlow()

    private var originalSongs: List<Song> = emptyList()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var originalQueue: List<MediaItem> = emptyList()

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    init {
        connect()
    }

    private fun connect() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener(
            {
                try {
                    val controller = controllerFuture?.get() ?: return@addListener
                    controller.volume = 0.95f
                    mediaController = controller
                    setupPlayerListener(controller)
                    updateUiState(controller)
                    if (controller.isPlaying) {
                        startProgressPolling(controller)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            MoreExecutors.directExecutor()
        )
    }

    private fun setupPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _uiState.update { it.copy(shuffleModeEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _uiState.update { it.copy(repeatMode = repeatMode) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _uiState.update { it.copy(errorMessage = null) }
                updateUiState(controller)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    val repeatMode = controller.repeatMode
                    val shuffleOn = _uiState.value.shuffleModeEnabled
                    Log.d("Kana", "Playback ended. repeatMode=$repeatMode, shuffleOn=$shuffleOn, count=${controller.mediaItemCount}")

                    if (repeatMode == Player.REPEAT_MODE_ONE) {
                        controller.seekTo(0L)
                        controller.prepare()
                        controller.play()
                    } else if (repeatMode == Player.REPEAT_MODE_ALL || shuffleOn) {
                        if (shuffleOn && originalSongs.isNotEmpty()) {
                            val currentMediaUri = controller.currentMediaItem?.localConfiguration?.uri
                            val reshuffled = originalSongs.filter { it.mediaUri != currentMediaUri }.shuffled()
                            val currentSong = originalSongs.find { it.mediaUri == currentMediaUri }
                            val newQueue = if (currentSong != null) listOf(currentSong) + reshuffled else originalSongs.shuffled()
                            _currentQueue.value = newQueue
                            controller.setMediaItems(newQueue.map { toMediaItem(it) }, 0, 0L)
                        } else if (shuffleOn && originalQueue.isNotEmpty()) {
                            val currentMediaId = controller.currentMediaItem?.mediaId
                            val reshuffled = originalQueue.filter { it.mediaId != currentMediaId }.shuffled()
                            val newQueue = if (controller.currentMediaItem != null) {
                                listOf(controller.currentMediaItem!!) + reshuffled
                            } else {
                                originalQueue.shuffled()
                            }
                            controller.setMediaItems(newQueue, 0, 0L)
                        } else {
                            controller.seekToDefaultPosition(0)
                        }
                        controller.prepare()
                        controller.play()
                    } else {
                        Log.d("Kana", "Playback completed: reached end of queue")
                    }
                }
                updateUiState(controller)
            }

            override fun onPlayerError(error: PlaybackException) {
                val failedTitle = controller.currentMediaItem?.mediaMetadata?.title?.toString()
                    ?: controller.currentMediaItem?.localConfiguration?.uri?.lastPathSegment
                    ?: "Track"
                Log.e("Kana", "Player error for '$failedTitle': ${error.errorCodeName} (${error.errorCode}) - ${error.message}", error)
                val userMsg = "Gagal memutar: $failedTitle"
                _uiState.update { it.copy(errorMessage = userMsg, isPlaying = false) }

                // Jika ada track berikutnya di antrean, lewati file yang rusak dan lanjutkan
                if (controller.hasNextMediaItem()) {
                    Log.d("Kana", "Skipping to next item in queue after error")
                    controller.seekToNextMediaItem()
                    controller.prepare()
                    controller.play()
                }
            }

            override fun onEvents(player: Player, events: Player.Events) {
                updateUiState(controller)
                if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) || events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)) {
                    if (controller.isPlaying || controller.playWhenReady) {
                        startProgressPolling(controller)
                    } else {
                        progressJob?.cancel()
                    }
                }
            }
        })
    }

    private fun startProgressPolling(controller: MediaController) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && controller.isPlaying) {
                delay(250)
                updateUiState(controller)
            }
        }
    }

    private fun updateUiState(controller: MediaController) {
        val mediaItem = controller.currentMediaItem
        val metadata = mediaItem?.mediaMetadata
        val duration = controller.duration.coerceAtLeast(0L)
        val position = controller.currentPosition.coerceAtLeast(0L)
        val isPlayingOrBuffering = controller.isPlaying || (controller.playWhenReady && controller.playbackState == Player.STATE_BUFFERING)

        _uiState.update { current ->
            current.copy(
                currentItemTitle = metadata?.title?.toString() ?: mediaItem?.localConfiguration?.uri?.lastPathSegment,
                currentItemArtist = metadata?.artist?.toString(),
                isPlaying = isPlayingOrBuffering,
                mediaUri = mediaItem?.localConfiguration?.uri,
                currentPositionMs = position,
                durationMs = duration,
                shuffleModeEnabled = current.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                hasNext = controller.hasNextMediaItem() || (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 1) || (current.shuffleModeEnabled && controller.mediaItemCount > 1),
                hasPrevious = controller.hasPreviousMediaItem() || (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 1) || (current.shuffleModeEnabled && controller.mediaItemCount > 1)
            )
        }
    }

    fun playSingleMedia(uri: Uri, title: String? = null, artist: String? = null) {
        val controller = mediaController ?: return
        val mediaItem = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title ?: uri.lastPathSegment)
                    .setArtist(artist)
                    .build()
            )
            .build()
        originalQueue = listOf(mediaItem)
        _currentQueue.value = emptyList()
        originalSongs = emptyList()
        controller.setMediaItem(mediaItem)
        controller.prepare()
        controller.play()
    }

    private fun toMediaItem(song: Song): MediaItem {
        return MediaItem.Builder()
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

    fun playSongList(songs: List<Song>, startIndex: Int = 0) {
        val controller = mediaController ?: return
        if (songs.isEmpty()) return
        val validIndex = startIndex.coerceIn(0, songs.lastIndex)
        originalSongs = songs
        val currentShuffle = _uiState.value.shuffleModeEnabled
        val currentRepeat = _uiState.value.repeatMode

        val activeSongs = if (currentShuffle) {
            val selected = songs[validIndex]
            val rest = songs.filterIndexed { idx, _ -> idx != validIndex }.shuffled()
            listOf(selected) + rest
        } else {
            songs
        }
        _currentQueue.value = activeSongs

        val mediaItems = activeSongs.map { toMediaItem(it) }
        originalQueue = songs.map { toMediaItem(it) }
        val targetIndex = if (currentShuffle) 0 else validIndex

        val selectedSong = activeSongs[targetIndex]
        _uiState.update { current ->
            current.copy(
                currentItemTitle = selectedSong.title,
                currentItemArtist = selectedSong.artist,
                isPlaying = true,
                mediaUri = selectedSong.mediaUri,
                currentPositionMs = 0L,
                durationMs = selectedSong.durationMs
            )
        }

        controller.setMediaItems(mediaItems, targetIndex, 0L)
        controller.repeatMode = currentRepeat
        controller.prepare()
        controller.play()
        updateUiState(controller)
    }

    fun addToQueue(song: Song) {
        val controller = mediaController ?: return
        if (_currentQueue.value.isEmpty() || controller.currentMediaItem == null) {
            playSongList(listOf(song), 0)
            return
        }
        _currentQueue.update { it + song }
        originalSongs = originalSongs + song
        val mediaItem = toMediaItem(song)
        originalQueue = originalQueue + mediaItem
        controller.addMediaItem(mediaItem)
        updateUiState(controller)
    }

    fun addToQueue(songs: List<Song>) {
        if (songs.isEmpty()) return
        val controller = mediaController ?: return
        if (_currentQueue.value.isEmpty() || controller.currentMediaItem == null) {
            playSongList(songs, 0)
            return
        }
        _currentQueue.update { it + songs }
        originalSongs = originalSongs + songs
        val mediaItems = songs.map { toMediaItem(it) }
        originalQueue = originalQueue + mediaItems
        controller.addMediaItems(mediaItems)
        updateUiState(controller)
    }

    fun playNext(song: Song) {
        val controller = mediaController ?: return
        if (_currentQueue.value.isEmpty() || controller.currentMediaItem == null) {
            playSongList(listOf(song), 0)
            return
        }
        val currentIdx = controller.currentMediaItemIndex
        val insertIdx = (currentIdx + 1).coerceIn(0, controller.mediaItemCount)
        _currentQueue.update { current ->
            val list = current.toMutableList()
            list.add(insertIdx.coerceIn(0, list.size), song)
            list
        }
        originalSongs = originalSongs.toMutableList().apply {
            add(insertIdx.coerceIn(0, size), song)
        }
        val mediaItem = toMediaItem(song)
        controller.addMediaItem(insertIdx, mediaItem)
        updateUiState(controller)
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        _currentQueue.update { current ->
            if (index in current.indices) current.filterIndexed { idx, _ -> idx != index } else current
        }
        controller.removeMediaItem(index)
        updateUiState(controller)
    }

    fun playQueue(items: List<MediaItem>, startIndex: Int = 0) {
        val controller = mediaController ?: return
        if (items.isEmpty()) return
        val validIndex = startIndex.coerceIn(0, items.lastIndex)
        originalQueue = items
        val currentShuffle = _uiState.value.shuffleModeEnabled
        val currentRepeat = _uiState.value.repeatMode

        if (currentShuffle) {
            val selectedItem = items[validIndex]
            val remainingItems = items.filterIndexed { idx, _ -> idx != validIndex }.shuffled()
            val activeQueue = listOf(selectedItem) + remainingItems

            val metadata = selectedItem.mediaMetadata
            _uiState.update { current ->
                current.copy(
                    currentItemTitle = metadata.title?.toString() ?: selectedItem.localConfiguration?.uri?.lastPathSegment,
                    currentItemArtist = metadata.artist?.toString(),
                    isPlaying = true,
                    mediaUri = selectedItem.localConfiguration?.uri,
                    currentPositionMs = 0L,
                    durationMs = 0L
                )
            }

            controller.setMediaItems(activeQueue, 0, 0L)
        } else {
            val selectedItem = items[validIndex]
            val metadata = selectedItem.mediaMetadata
            _uiState.update { current ->
                current.copy(
                    currentItemTitle = metadata.title?.toString() ?: selectedItem.localConfiguration?.uri?.lastPathSegment,
                    currentItemArtist = metadata.artist?.toString(),
                    isPlaying = true,
                    mediaUri = selectedItem.localConfiguration?.uri,
                    currentPositionMs = 0L,
                    durationMs = 0L
                )
            }

            controller.setMediaItems(items, validIndex, 0L)
        }

        controller.repeatMode = currentRepeat
        controller.prepare()
        controller.play()
        updateUiState(controller)
    }

    fun seekToNext() {
        val controller = mediaController ?: return
        val repeatMode = controller.repeatMode
        val shuffleOn = _uiState.value.shuffleModeEnabled

        if (repeatMode == Player.REPEAT_MODE_ONE) {
            controller.seekTo(0L)
            controller.play()
        } else if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            controller.play()
        } else if (repeatMode == Player.REPEAT_MODE_ALL || shuffleOn) {
            if (shuffleOn && originalSongs.isNotEmpty()) {
                val reshuffled = originalSongs.shuffled()
                _currentQueue.value = reshuffled
                controller.setMediaItems(reshuffled.map { toMediaItem(it) }, 0, 0L)
            } else if (shuffleOn && originalQueue.isNotEmpty()) {
                val reshuffled = originalQueue.shuffled()
                controller.setMediaItems(reshuffled, 0, 0L)
            } else {
                controller.seekToDefaultPosition(0)
            }
            controller.prepare()
            controller.play()
        }
        _uiState.update { it.copy(isPlaying = true) }
        updateUiState(controller)
    }

    fun seekToPrevious(forcePreviousTrack: Boolean = false) {
        val controller = mediaController ?: return
        if (!forcePreviousTrack && controller.currentPosition > 3000L) {
            controller.seekTo(0L)
            controller.play()
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            controller.play()
        } else if (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(controller.mediaItemCount - 1)
            controller.play()
        } else {
            controller.seekTo(0L)
            controller.play()
        }
        _uiState.update { it.copy(isPlaying = true) }
        updateUiState(controller)
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val currentMediaItem = controller.currentMediaItem
        val currentPos = controller.currentPosition
        val isCurrentlyPlaying = controller.isPlaying || controller.playWhenReady
        val newShuffle = !_uiState.value.shuffleModeEnabled

        if (newShuffle) {
            // Turning Shuffle ON: Keep current playing song at index 0, shuffle the rest
            if (originalSongs.isNotEmpty() && currentMediaItem != null) {
                val currentUri = currentMediaItem.localConfiguration?.uri
                val currentSong = originalSongs.find { it.mediaUri == currentUri }
                val remainingShuffled = originalSongs.filter { it.mediaUri != currentUri }.shuffled()
                val newActiveQueue = if (currentSong != null) listOf(currentSong) + remainingShuffled else originalSongs.shuffled()
                _currentQueue.value = newActiveQueue
                controller.setMediaItems(newActiveQueue.map { toMediaItem(it) }, 0, currentPos)
            } else if (originalQueue.isNotEmpty() && currentMediaItem != null) {
                val remainingShuffled = originalQueue.filter { it.mediaId != currentMediaItem.mediaId }.shuffled()
                val newActiveQueue = listOf(currentMediaItem) + remainingShuffled
                controller.setMediaItems(newActiveQueue, 0, currentPos)
            }
        } else {
            // Turning Shuffle OFF: Revert to original sequential order
            if (originalSongs.isNotEmpty() && currentMediaItem != null) {
                val currentUri = currentMediaItem.localConfiguration?.uri
                val originalIndex = originalSongs.indexOfFirst { it.mediaUri == currentUri }.coerceAtLeast(0)
                _currentQueue.value = originalSongs
                controller.setMediaItems(originalSongs.map { toMediaItem(it) }, originalIndex, currentPos)
            } else if (originalQueue.isNotEmpty() && currentMediaItem != null) {
                val originalIndex = originalQueue.indexOfFirst { it.mediaId == currentMediaItem.mediaId }.coerceAtLeast(0)
                controller.setMediaItems(originalQueue, originalIndex, currentPos)
            }
        }

        if (isCurrentlyPlaying) {
            controller.prepare()
            controller.play()
        }
        _uiState.update { it.copy(shuffleModeEnabled = newShuffle) }
        updateUiState(controller)
    }

    fun toggleRepeat() {
        val controller = mediaController ?: return
        val currentMode = _uiState.value.repeatMode
        val nextMode = when (currentMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = nextMode
        _uiState.update { it.copy(repeatMode = nextMode) }
    }

    fun playPause() {
        val controller = mediaController ?: return
        val willPlay = !controller.isPlaying
        if (willPlay) {
            controller.play()
        } else {
            controller.pause()
        }
        _uiState.update { it.copy(isPlaying = willPlay) }
    }

    fun play() {
        mediaController?.play()
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val wasPlaying = controller.playWhenReady || _uiState.value.isPlaying
        controller.seekTo(positionMs)
        if (wasPlaying) {
            controller.play()
        }
        _uiState.update { current ->
            current.copy(
                currentPositionMs = positionMs,
                isPlaying = wasPlaying || current.isPlaying
            )
        }
        updateUiState(controller)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun release() {
        progressJob?.cancel()
        scope.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
