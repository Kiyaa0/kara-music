package com.kana.playback

import android.content.ComponentName
import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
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
import com.kana.audio.BitPerfectManager
import com.kana.audio.FileFormatProbe
import com.kana.library.Song
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerController(
    private val context: Context,
    private val bitPerfectManager: BitPerfectManager? = null
) {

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
    private var fadeJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var sleepAtEndOfSong: Boolean = false
    private val targetVolume = 0.95f
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private fun checkUsbDacConnected(): Boolean {
        return try {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            devices.any { it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
        } catch (_: Exception) {
            false
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            _uiState.update { it.copy(isUsbDacConnected = checkUsbDacConnected()) }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            _uiState.update { it.copy(isUsbDacConnected = checkUsbDacConnected()) }
        }
    }

    init {
        try {
            audioManager.registerAudioDeviceCallback(audioDeviceCallback, null)
            _uiState.update { it.copy(isUsbDacConnected = checkUsbDacConnected()) }
        } catch (_: Exception) {}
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
                    extractAndSetAudioFormat(controller.currentTracks, controller.currentMediaItem?.localConfiguration?.uri)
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
            override fun onTracksChanged(tracks: Tracks) {
                extractAndSetAudioFormat(tracks, controller.currentMediaItem?.localConfiguration?.uri)
                for (group in tracks.groups) {
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (i in 0 until group.length) {
                            if (group.isTrackSelected(i)) {
                                val format = group.getTrackFormat(i)
                                bitPerfectManager?.verifyAudioTrackFormat(
                                    format.sampleRate,
                                    format.pcmEncoding,
                                    format.channelCount
                                )
                            }
                        }
                    }
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _uiState.update { it.copy(shuffleModeEnabled = shuffleModeEnabled) }
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _uiState.update { it.copy(repeatMode = repeatMode) }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _uiState.update { it.copy(errorMessage = null) }
                updateUiState(controller)
                val uri = mediaItem?.localConfiguration?.uri
                probeAndApplyBitPerfect(uri)
                extractAndSetAudioFormat(controller.currentTracks, uri)
                if (sleepAtEndOfSong && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    pause()
                    cancelSleepTimer()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    if (sleepAtEndOfSong) {
                        pause()
                        cancelSleepTimer()
                        return
                    }
                    val repeatMode = controller.repeatMode
                    val shuffleOn = _uiState.value.shuffleModeEnabled
                    Log.d("Kana", "Playback ended. repeatMode=$repeatMode, shuffleOn=$shuffleOn, count=${controller.mediaItemCount}")

                    if (repeatMode == Player.REPEAT_MODE_ONE) {
                        controller.seekTo(0L)
                        controller.prepare()
                        controller.play()
                    } else if (repeatMode == Player.REPEAT_MODE_ALL) {
                        // Loop entire queue with fresh reshuffle if shuffle is active
                        if (shuffleOn && originalSongs.isNotEmpty()) {
                            val reshuffled = originalSongs.shuffled()
                            _currentQueue.value = reshuffled
                            controller.setMediaItems(reshuffled.map { toMediaItem(it) }, 0, 0L)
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
                hasNext = controller.hasNextMediaItem() || (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 1),
                hasPrevious = controller.hasPreviousMediaItem() || (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 1) || controller.currentPosition > 3000L,
                audioFormat = if (mediaItem == null) null else current.audioFormat
            )
        }
    }

    private fun extractAndSetAudioFormat(tracks: Tracks?, uri: Uri?) {
        if (tracks == null) {
            _uiState.update { it.copy(audioFormat = null) }
            return
        }

        var selectedAudioFormat: Format? = null
        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    if (group.isTrackSelected(i)) {
                        selectedAudioFormat = group.getTrackFormat(i)
                        break
                    }
                }
            }
            if (selectedAudioFormat != null) break
        }

        if (selectedAudioFormat == null) {
            _uiState.update { it.copy(audioFormat = null) }
            return
        }

        val format = selectedAudioFormat
        scope.launch(Dispatchers.IO) {
            var sampleRate = format.sampleRate
            val pcmEncoding = format.pcmEncoding
            var averageBitrate = if (format.averageBitrate > 0) format.averageBitrate else format.bitrate
            var sampleMimeType = format.sampleMimeType
            val containerMimeType = format.containerMimeType
            var bitsPerSample = -1

            if (uri != null && (sampleRate <= 0 || averageBitrate <= 0 || sampleMimeType == null)) {
                try {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(context, uri)
                    if (sampleRate <= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()?.let {
                            sampleRate = it
                        }
                    }
                    if (averageBitrate <= 0) {
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.let {
                            averageBitrate = it
                        }
                    }
                    if (sampleMimeType == null) {
                        sampleMimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)?.toIntOrNull()?.let {
                            bitsPerSample = it
                        }
                    }
                    retriever.release()
                } catch (_: Exception) {}
            }

            val trackFormat = AudioTrackFormat(
                sampleRate = sampleRate,
                pcmEncoding = pcmEncoding,
                bitsPerSample = bitsPerSample,
                sampleMimeType = sampleMimeType,
                containerMimeType = containerMimeType,
                averageBitrate = averageBitrate,
                bitrate = format.bitrate
            )
            _uiState.update { it.copy(audioFormat = trackFormat) }
        }
    }

    fun probeAndApplyBitPerfect(uri: Uri?) {
        if (uri == null || bitPerfectManager == null) return
        scope.launch(Dispatchers.IO) {
            val audioInfo = FileFormatProbe.probe(context, uri)
            withContext(Dispatchers.Main) {
                bitPerfectManager.onTrackSelected(audioInfo)
            }
        }
    }

    fun playSingleMedia(uri: Uri, title: String? = null, artist: String? = null) {
        probeAndApplyBitPerfect(uri)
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

    fun playSongList(
        songs: List<Song>,
        startIndex: Int = 0,
        startWithShuffle: Boolean = false
    ) {
        val controller = mediaController ?: return
        if (songs.isEmpty()) return
        val validIndex = startIndex.coerceIn(0, songs.lastIndex)
        // Store the original list in its natural sequential order
        originalSongs = songs
        val shouldShuffle = startWithShuffle || _uiState.value.shuffleModeEnabled
        val currentRepeat = _uiState.value.repeatMode

        val activeSongs = if (shouldShuffle) {
            val selected = songs[validIndex]
            val rest = songs.filterIndexed { idx, _ -> idx != validIndex }.shuffled()
            listOf(selected) + rest
        } else {
            songs
        }
        _currentQueue.value = activeSongs

        val mediaItems = activeSongs.map { toMediaItem(it) }
        originalQueue = songs.map { toMediaItem(it) }
        val targetIndex = if (shouldShuffle) 0 else validIndex

        val selectedSong = activeSongs[targetIndex]
        probeAndApplyBitPerfect(selectedSong.mediaUri)
        _uiState.update { current ->
            current.copy(
                currentItemTitle = selectedSong.title,
                currentItemArtist = selectedSong.artist,
                isPlaying = true,
                mediaUri = selectedSong.mediaUri,
                currentPositionMs = 0L,
                durationMs = selectedSong.durationMs,
                shuffleModeEnabled = shouldShuffle
            )
        }

        controller.setMediaItems(mediaItems, targetIndex, 0L)
        controller.repeatMode = currentRepeat
        controller.prepare()
        controller.play()
        updateUiState(controller)
    }

    fun updateCurrentItemMetadata(newTitle: String, newArtist: String) {
        _uiState.update { current ->
            current.copy(
                currentItemTitle = newTitle,
                currentItemArtist = newArtist
            )
        }
    }

    fun seekToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekToDefaultPosition(index)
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
        } else if (repeatMode == Player.REPEAT_MODE_ALL) {
            if (shuffleOn && originalSongs.isNotEmpty()) {
                val reshuffled = originalSongs.shuffled()
                _currentQueue.value = reshuffled
                controller.setMediaItems(reshuffled.map { toMediaItem(it) }, 0, 0L)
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

        val songsPool = if (originalSongs.isNotEmpty()) originalSongs else _currentQueue.value

        if (songsPool.isNotEmpty()) {
            val currentUri = currentMediaItem?.localConfiguration?.uri
            val currentSong = songsPool.find { it.mediaUri == currentUri }
                ?: _currentQueue.value.find { it.mediaUri == currentUri }
                ?: songsPool.first()

            if (newShuffle) {
                // Turning Shuffle ON: Keep current playing song at index 0, shuffle the rest
                val remainingShuffled = songsPool.filter { it.mediaUri != currentSong.mediaUri }.shuffled()
                val newActiveQueue = listOf(currentSong) + remainingShuffled
                _currentQueue.value = newActiveQueue
                controller.setMediaItems(newActiveQueue.map { toMediaItem(it) }, 0, currentPos)
            } else {
                // Turning Shuffle OFF: Revert to original sequential order, keep current track position
                val originalIndex = songsPool.indexOfFirst { it.mediaUri == currentSong.mediaUri }.coerceAtLeast(0)
                _currentQueue.value = songsPool
                controller.setMediaItems(songsPool.map { toMediaItem(it) }, originalIndex, currentPos)
            }

            if (isCurrentlyPlaying) {
                controller.play()
            }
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

    private suspend fun fadeVolume(from: Float, to: Float, durationMs: Long = 120L) {
        val steps = 6
        val stepDelay = (durationMs / steps).coerceAtLeast(10L)
        val diff = to - from
        for (i in 1..steps) {
            val vol = from + (diff * (i.toFloat() / steps))
            mediaController?.volume = vol
            delay(stepDelay)
        }
        mediaController?.volume = to
    }

    fun playPause() {
        val controller = mediaController ?: return
        val willPlay = !controller.isPlaying
        fadeJob?.cancel()
        if (willPlay) {
            _uiState.update { it.copy(isPlaying = true) }
            controller.volume = 0.05f
            controller.play()
            fadeJob = scope.launch {
                fadeVolume(0.05f, targetVolume, 120L)
            }
        } else {
            fadeJob = scope.launch {
                fadeVolume(controller.volume.coerceAtLeast(0.05f), 0.05f, 120L)
                controller.pause()
                controller.volume = targetVolume
                _uiState.update { it.copy(isPlaying = false) }
            }
        }
    }

    fun play() {
        val controller = mediaController ?: return
        fadeJob?.cancel()
        _uiState.update { it.copy(isPlaying = true) }
        controller.volume = 0.05f
        controller.play()
        fadeJob = scope.launch {
            fadeVolume(0.05f, targetVolume, 120L)
        }
    }

    fun pause() {
        val controller = mediaController ?: return
        fadeJob?.cancel()
        fadeJob = scope.launch {
            fadeVolume(controller.volume.coerceAtLeast(0.05f), 0.05f, 120L)
            controller.pause()
            controller.volume = targetVolume
            _uiState.update { it.copy(isPlaying = false) }
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            // -1 represents "Akhir lagu ini" (End of current track)
            sleepAtEndOfSong = true
            _uiState.update {
                it.copy(
                    sleepTimerRemainingSeconds = -1L,
                    sleepTimerTotalMinutes = -1
                )
            }
            return
        }

        sleepAtEndOfSong = false
        var remainingSeconds = minutes * 60L
        _uiState.update {
            it.copy(
                sleepTimerRemainingSeconds = remainingSeconds,
                sleepTimerTotalMinutes = minutes
            )
        }

        sleepTimerJob = scope.launch {
            while (isActive && remainingSeconds > 0) {
                delay(1000)
                remainingSeconds--
                _uiState.update { it.copy(sleepTimerRemainingSeconds = remainingSeconds) }

                // Smooth fade-out in the last 4 seconds
                if (remainingSeconds == 4L) {
                    fadeVolume(targetVolume, 0.05f, 4000L)
                }
            }
            pause()
            cancelSleepTimer()
        }
    }

    fun addSleepTimerMinutes(extraMinutes: Int) {
        val currentRemaining = _uiState.value.sleepTimerRemainingSeconds ?: 0L
        if (currentRemaining > 0) {
            val newTotalSeconds = currentRemaining + (extraMinutes * 60L)
            val totalMins = ((newTotalSeconds + 59) / 60).toInt()
            startSleepTimer(totalMins)
        } else {
            startSleepTimer(extraMinutes)
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepAtEndOfSong = false
        mediaController?.volume = targetVolume
        _uiState.update {
            it.copy(
                sleepTimerRemainingSeconds = null,
                sleepTimerTotalMinutes = null
            )
        }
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
        try {
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        } catch (_: Exception) {}
        progressJob?.cancel()
        fadeJob?.cancel()
        sleepTimerJob?.cancel()
        scope.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
