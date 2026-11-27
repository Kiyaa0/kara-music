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
import android.widget.Toast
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
import com.kana.audio.ReplayGainExtractor
import com.kana.audio.ReplayGainInfo
import com.kana.library.Song
import com.kana.settings.SettingsRepository
import com.kana.widget.KanaWidgetProvider
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerController(
    private val context: Context,
    private val bitPerfectManager: BitPerfectManager? = null,
    val settingsRepository: SettingsRepository? = null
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
    private val baseVolume = 0.95f
    var replayGainMultiplier: Float = 1.0f
        private set

    fun effectiveTargetVolume(): Float {
        if (bitPerfectManager?.isBitPerfectActive() == true) return 1.0f
        return (baseVolume * replayGainMultiplier).coerceIn(0.01f, 1.0f)
    }
    private val targetVolume: Float get() = effectiveTargetVolume()

    private var isCrossfadingOut: Boolean = false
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
        observeSettingsChanges()
        connect()
    }

    private fun observeSettingsChanges() {
        val repo = settingsRepository ?: return
        scope.launch {
            repo.replayGainEnabled.collect { applyReplayGainVolume() }
        }
        scope.launch {
            repo.replayGainMode.collect { applyReplayGainVolume() }
        }
        scope.launch {
            repo.replayGainPreAmpDb.collect { applyReplayGainVolume() }
        }
        scope.launch {
            repo.replayGainPreventClipping.collect { applyReplayGainVolume() }
        }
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
                clearAbLoop()
                _uiState.update { it.copy(errorMessage = null) }
                updateUiState(controller)
                val uri = mediaItem?.localConfiguration?.uri
                probeAndApplyBitPerfect(uri)
                probeAndApplyReplayGain(uri)
                extractAndSetAudioFormat(controller.currentTracks, uri)
                if (sleepAtEndOfSong && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    pause()
                    cancelSleepTimer()
                    return
                }

                // Smooth crossfade fade-in transition when switching tracks
                val crossfadeOn = settingsRepository?.crossfadeEnabled?.value ?: false
                if (crossfadeOn && (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)) {
                    val crossfadeSec = settingsRepository?.crossfadeDurationSeconds?.value ?: 4
                    val fadeInMs = (crossfadeSec * 400L).coerceIn(400L, 2000L)
                    fadeJob?.cancel()
                    controller.volume = 0.05f
                    fadeJob = scope.launch {
                        fadeVolume(0.05f, effectiveTargetVolume(), fadeInMs)
                    }
                } else {
                    controller.volume = effectiveTargetVolume()
                }
                isCrossfadingOut = false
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
                        controller.play()
                    } else if (repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 0) {
                        val firstIdx = if (shuffleOn && !controller.currentTimeline.isEmpty) {
                            controller.currentTimeline.getFirstWindowIndex(true).coerceAtLeast(0)
                        } else 0
                        controller.seekToDefaultPosition(firstIdx)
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
                val isFileNotFound = error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND
                val userMsg = if (isFileNotFound) "File lagu tidak ditemukan: $failedTitle" else "Gagal memutar: $failedTitle"
                _uiState.update { it.copy(errorMessage = userMsg, isPlaying = false) }

                // Antisipasi bila file audio fisik terhapus dari perangkat
                if (isFileNotFound) {
                    scope.launch(Dispatchers.Main) {
                        Toast.makeText(context, "Lagu tidak ditemukan di penyimpanan: $failedTitle", Toast.LENGTH_SHORT).show()
                    }
                }

                // Jika ada track berikutnya di antrean, lewati file yang rusak/hilang dan lanjutkan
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
                val delayTime = if (_uiState.value.isAbLoopActive) 100L else 200L
                delay(delayTime)
                checkAndHandleAbLoop(controller)
                updateUiState(controller)
                checkAndHandleCrossfade(controller)
            }
        }
    }

    private fun checkAndHandleAbLoop(controller: MediaController) {
        val a = _uiState.value.abLoopPointA
        val b = _uiState.value.abLoopPointB
        if (a != null && b != null && b > a) {
            val pos = controller.currentPosition
            if (pos >= b) {
                controller.seekTo(a)
                _uiState.update { it.copy(currentPositionMs = a) }
            }
        }
    }

    private fun checkAndHandleCrossfade(controller: MediaController) {
        val crossfadeOn = settingsRepository?.crossfadeEnabled?.value ?: false
        if (!crossfadeOn || (sleepTimerJob != null && sleepTimerJob?.isActive == true)) {
            if (isCrossfadingOut) {
                isCrossfadingOut = false
                controller.volume = effectiveTargetVolume()
            }
            return
        }

        val duration = controller.duration
        val position = controller.currentPosition
        if (duration <= 0L || position < 0L) return

        val crossfadeSec = settingsRepository?.crossfadeDurationSeconds?.value ?: 4
        val crossfadeMs = crossfadeSec * 1000L

        val hasNextTrack = controller.hasNextMediaItem() || (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 1)
        if (duration <= crossfadeMs * 2 || !hasNextTrack) {
            if (isCrossfadingOut) {
                isCrossfadingOut = false
                controller.volume = effectiveTargetVolume()
            }
            return
        }

        val remainingMs = duration - position
        if (remainingMs in 50L..crossfadeMs) {
            isCrossfadingOut = true
            val progress = (remainingMs.toFloat() / crossfadeMs).coerceIn(0.05f, 1f)
            controller.volume = effectiveTargetVolume() * progress
        } else if (isCrossfadingOut && remainingMs > crossfadeMs) {
            isCrossfadingOut = false
            controller.volume = effectiveTargetVolume()
        }
    }

    private fun updateUiState(controller: MediaController) {
        val mediaItem = controller.currentMediaItem
        val metadata = mediaItem?.mediaMetadata
        val duration = controller.duration.coerceAtLeast(0L)
        val position = controller.currentPosition.coerceAtLeast(0L)
        val isPlayingOrBuffering = controller.isPlaying || (controller.playWhenReady && controller.playbackState == Player.STATE_BUFFERING)

        val timeline = controller.currentTimeline
        val rawNextIdx = controller.nextMediaItemIndex
        val nextIdx = if (rawNextIdx != C.INDEX_UNSET) {
            rawNextIdx
        } else if (controller.mediaItemCount > 1 && !timeline.isEmpty) {
            timeline.getFirstWindowIndex(controller.shuffleModeEnabled)
        } else C.INDEX_UNSET
        val nextUri = if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until controller.mediaItemCount) {
            controller.getMediaItemAt(nextIdx).localConfiguration?.uri
        } else null

        val rawPrevIdx = controller.previousMediaItemIndex
        val prevIdx = if (rawPrevIdx != C.INDEX_UNSET) {
            rawPrevIdx
        } else if (controller.mediaItemCount > 1 && !timeline.isEmpty) {
            timeline.getLastWindowIndex(controller.shuffleModeEnabled)
        } else C.INDEX_UNSET
        val prevUri = if (prevIdx != C.INDEX_UNSET && prevIdx in 0 until controller.mediaItemCount) {
            controller.getMediaItemAt(prevIdx).localConfiguration?.uri
        } else null

        _uiState.update { current ->
            current.copy(
                currentItemTitle = metadata?.title?.toString() ?: mediaItem?.localConfiguration?.uri?.lastPathSegment,
                currentItemArtist = metadata?.artist?.toString(),
                isPlaying = isPlayingOrBuffering,
                mediaUri = mediaItem?.localConfiguration?.uri,
                currentPositionMs = position,
                durationMs = duration,
                shuffleModeEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                hasNext = controller.hasNextMediaItem() || (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 1),
                hasPrevious = controller.hasPreviousMediaItem() || (controller.repeatMode == Player.REPEAT_MODE_ALL && controller.mediaItemCount > 1) || controller.currentPosition > 3000L,
                audioFormat = if (mediaItem == null) null else current.audioFormat,
                nextMediaUri = nextUri,
                prevMediaUri = prevUri
            )
        }

        val widgetTitle = metadata?.title?.toString() ?: mediaItem?.localConfiguration?.uri?.lastPathSegment
        val widgetArtist = metadata?.artist?.toString()
        KanaWidgetProvider.updateWidget(
            context = context,
            title = widgetTitle,
            artist = widgetArtist,
            isPlaying = isPlayingOrBuffering,
            artworkUri = mediaItem?.localConfiguration?.uri
        )
    }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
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
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    if (sampleRate <= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
                } catch (_: Exception) {
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Exception) {}
                }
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

    var currentReplayGainInfo: ReplayGainInfo? = null
        private set

    fun probeAndApplyReplayGain(uri: Uri?) {
        if (uri == null) {
            currentReplayGainInfo = null
            replayGainMultiplier = 1.0f
            return
        }
        scope.launch(Dispatchers.IO) {
            val info = ReplayGainExtractor.extract(context, uri)
            currentReplayGainInfo = info
            withContext(Dispatchers.Main) {
                applyReplayGainVolume()
            }
        }
    }

    fun applyReplayGainVolume() {
        val repo = settingsRepository
        val isEnabled = repo?.replayGainEnabled?.value ?: false
        val info = currentReplayGainInfo
        if (!isEnabled || info == null || !info.hasReplayGain) {
            replayGainMultiplier = 1.0f
        } else {
            val mode = repo.replayGainMode.value
            val preAmp = repo.replayGainPreAmpDb.value
            val preventClipping = repo.replayGainPreventClipping.value
            replayGainMultiplier = info.computeVolumeScale(mode, preAmp, preventClipping)
        }
        val controller = mediaController ?: return
        if (!isCrossfadingOut && (fadeJob == null || !fadeJob!!.isActive)) {
            controller.volume = effectiveTargetVolume()
        }
    }

    fun playSingleMedia(uri: Uri, title: String? = null, artist: String? = null) {
        probeAndApplyBitPerfect(uri)
        probeAndApplyReplayGain(uri)
        val controller = mediaController ?: return
        val mediaItem = MediaItem.Builder()
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title ?: uri.lastPathSegment)
                    .setArtist(artist)
                    .setArtworkUri(uri)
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
        val artUri = song.artworkUri ?: song.mediaUri
        return MediaItem.Builder()
            .setMediaId(song.id.toString())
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

    fun playSongList(
        songs: List<Song>,
        startIndex: Int = 0,
        startWithShuffle: Boolean = false
    ) {
        val controller = mediaController ?: return
        if (songs.isEmpty()) return
        val shouldShuffle = startWithShuffle || _uiState.value.shuffleModeEnabled
        val validIndex = if (startWithShuffle && startIndex == 0) {
            songs.indices.random()
        } else {
            startIndex.coerceIn(0, songs.lastIndex)
        }
        originalSongs = songs
        _currentQueue.value = songs
        originalQueue = songs.map { toMediaItem(it) }

        val currentRepeat = _uiState.value.repeatMode
        val selectedSong = songs[validIndex]
        probeAndApplyBitPerfect(selectedSong.mediaUri)
        probeAndApplyReplayGain(selectedSong.mediaUri)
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

        controller.setMediaItems(originalQueue, validIndex, 0L)
        controller.shuffleModeEnabled = shouldShuffle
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
        originalSongs += song
        val mediaItem = toMediaItem(song)
        originalQueue += mediaItem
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

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) return
        _currentQueue.update { current ->
            if (fromIndex in current.indices && toIndex in current.indices) {
                val list = current.toMutableList()
                val item = list.removeAt(fromIndex)
                list.add(toIndex, item)
                list
            } else current
        }
        controller.moveMediaItem(fromIndex, toIndex)
        updateUiState(controller)
    }

    fun clearQueue(keepCurrent: Boolean = true) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (count <= 1) return
        val currentIdx = controller.currentMediaItemIndex
        if (keepCurrent && currentIdx in 0 until count) {
            val currentSong = _currentQueue.value.getOrNull(currentIdx)
            for (i in (count - 1) downTo (currentIdx + 1)) {
                controller.removeMediaItem(i)
            }
            for (i in (currentIdx - 1) downTo 0) {
                controller.removeMediaItem(i)
            }
            _currentQueue.value = if (currentSong != null) listOf(currentSong) else emptyList()
        } else {
            controller.clearMediaItems()
            _currentQueue.value = emptyList()
        }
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
        val crossfadeOn = settingsRepository?.crossfadeEnabled?.value ?: false
        if (crossfadeOn && controller.isPlaying) {
            fadeJob?.cancel()
            fadeJob = scope.launch {
                fadeVolume(controller.volume, 0.05f, 90L)
                performSeekNext(controller)
                fadeVolume(0.05f, effectiveTargetVolume(), 180L)
            }
        } else {
            performSeekNext(controller)
        }
    }

    private fun performSeekNext(controller: MediaController) {
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            controller.play()
        } else if (controller.mediaItemCount > 0) {
            val firstIdx = if (controller.shuffleModeEnabled && !controller.currentTimeline.isEmpty) {
                controller.currentTimeline.getFirstWindowIndex(true).coerceAtLeast(0)
            } else 0
            controller.seekToDefaultPosition(firstIdx)
            controller.play()
        } else {
            controller.seekTo(0L)
            controller.play()
        }
        _uiState.update { it.copy(isPlaying = true) }
        updateUiState(controller)
    }

    fun seekToPrevious(forcePreviousTrack: Boolean = false) {
        val controller = mediaController ?: return
        val crossfadeOn = settingsRepository?.crossfadeEnabled?.value ?: false
        if (crossfadeOn && controller.isPlaying) {
            fadeJob?.cancel()
            fadeJob = scope.launch {
                fadeVolume(controller.volume, 0.05f, 90L)
                performSeekPrevious(controller, forcePreviousTrack)
                fadeVolume(0.05f, effectiveTargetVolume(), 180L)
            }
        } else {
            performSeekPrevious(controller, forcePreviousTrack)
        }
    }

    private fun performSeekPrevious(controller: MediaController, forcePreviousTrack: Boolean) {
        if (!forcePreviousTrack && controller.currentPosition > 3000L) {
            controller.seekTo(0L)
            controller.play()
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            controller.play()
        } else if (controller.mediaItemCount > 0) {
            val lastIdx = if (controller.shuffleModeEnabled && !controller.currentTimeline.isEmpty) {
                controller.currentTimeline.getLastWindowIndex(true).coerceAtLeast(0)
            } else controller.mediaItemCount - 1
            controller.seekToDefaultPosition(lastIdx)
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
        val newShuffle = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = newShuffle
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

    fun setAbPointA(positionMs: Long? = null) {
        val pos = (positionMs ?: mediaController?.currentPosition ?: _uiState.value.currentPositionMs).coerceAtLeast(0L)
        _uiState.update { current ->
            val currentB = current.abLoopPointB
            val validB = if (currentB != null && currentB > pos) currentB else null
            current.copy(
                abLoopPointA = pos,
                abLoopPointB = validB,
                isAbLoopActive = validB != null
            )
        }
    }

    fun setAbPointB(positionMs: Long? = null) {
        val a = _uiState.value.abLoopPointA ?: ((mediaController?.currentPosition ?: _uiState.value.currentPositionMs) - 5000L).coerceAtLeast(0L)
        val requested = positionMs ?: mediaController?.currentPosition ?: _uiState.value.currentPositionMs
        val duration = _uiState.value.durationMs.coerceAtLeast(1L)
        val pos = if (requested > a) requested.coerceAtMost(duration) else (a + 1000L).coerceAtMost(duration)
        _uiState.update { current ->
            current.copy(
                abLoopPointA = a,
                abLoopPointB = pos,
                isAbLoopActive = true
            )
        }
        val controller = mediaController ?: return
        if (controller.currentPosition !in a until pos) {
            seekTo(a)
        }
    }

    fun toggleAbLoop() {
        val a = _uiState.value.abLoopPointA
        val b = _uiState.value.abLoopPointB
        when {
            a == null -> setAbPointA()
            b == null -> setAbPointB()
            else -> clearAbLoop()
        }
    }

    fun clearAbLoop() {
        _uiState.update { current ->
            current.copy(
                abLoopPointA = null,
                abLoopPointB = null,
                isAbLoopActive = false
            )
        }
    }

    fun adjustAbPointA(deltaMs: Long) {
        val currentA = _uiState.value.abLoopPointA ?: return
        val currentB = _uiState.value.abLoopPointB
        val maxA = if (currentB != null) (currentB - 500L).coerceAtLeast(0L) else _uiState.value.durationMs
        val newA = (currentA + deltaMs).coerceIn(0L, maxA)
        _uiState.update { it.copy(abLoopPointA = newA) }
    }

    fun adjustAbPointB(deltaMs: Long) {
        val currentB = _uiState.value.abLoopPointB ?: return
        val currentA = _uiState.value.abLoopPointA ?: 0L
        val duration = _uiState.value.durationMs.coerceAtLeast(currentA + 500L)
        val minB = currentA + 500L
        val newB = (currentB + deltaMs).coerceIn(minB, duration)
        _uiState.update { it.copy(abLoopPointB = newB) }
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
