package com.kana

import android.content.Context
import com.kana.audio.OutputStateHolder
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

    override val playerController: PlayerController by lazy {
        PlayerController(context)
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
