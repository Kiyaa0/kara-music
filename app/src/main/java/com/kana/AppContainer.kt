package com.kana

import android.content.Context
import com.kana.audio.BitPerfectManager
import com.kana.audio.OutputStateHolder
import com.kana.audio.UsbDacMonitor
import com.kana.audio.dsp.EqController
import com.kana.library.MediaStoreRepository
import com.kana.library.PlayHistoryRepository
import com.kana.library.PlaylistRepository
import com.kana.library.ThumbnailLoader
import com.kana.playback.PlayerController
import com.kana.settings.SettingsRepository

import com.kana.lyrics.LyricsRepository

interface AppContainer {
    val settingsRepository: SettingsRepository
    val outputStateHolder: OutputStateHolder
    val usbDacMonitor: UsbDacMonitor
    val bitPerfectManager: BitPerfectManager
    val eqController: EqController
    val playerController: PlayerController
    val mediaStoreRepository: MediaStoreRepository
    val thumbnailLoader: ThumbnailLoader
    val playlistRepository: PlaylistRepository
    val playHistoryRepository: PlayHistoryRepository
    val lyricsRepository: LyricsRepository
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(context)
    }

    override val outputStateHolder: OutputStateHolder by lazy {
        OutputStateHolder()
    }

    override val usbDacMonitor: UsbDacMonitor by lazy {
        UsbDacMonitor(context)
    }

    override val bitPerfectManager: BitPerfectManager by lazy {
        BitPerfectManager(context, usbDacMonitor, outputStateHolder)
    }

    override val eqController: EqController by lazy {
        EqController(context, settingsRepository, outputStateHolder)
    }

    override val playerController: PlayerController by lazy {
        PlayerController(context, bitPerfectManager, settingsRepository)
    }

    override val mediaStoreRepository: MediaStoreRepository by lazy {
        MediaStoreRepository(context)
    }

    override val thumbnailLoader: ThumbnailLoader by lazy {
        ThumbnailLoader(context)
    }

    override val playlistRepository: PlaylistRepository by lazy {
        PlaylistRepository(context)
    }

    override val playHistoryRepository: PlayHistoryRepository by lazy {
        PlayHistoryRepository(context)
    }

    override val lyricsRepository: LyricsRepository by lazy {
        LyricsRepository(context)
    }
}
