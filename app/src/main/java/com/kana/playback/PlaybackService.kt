package com.kana.playback

import android.util.Log
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.kana.KanaApp

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioConfig.audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build().apply {
                volume = 0.95f // Attenuate master audio output by 5% for IEM / sensitive earphones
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
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                Log.e("Kana", "ExoPlayer error in PlaybackService: ${error.errorCodeName} (${error.errorCode}) - ${error.message}", error)
            }
        })

        val sessionCallback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().build()
                val playerCommands = Player.Commands.Builder()
                    .addAllCommands()
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailablePlayerCommands(playerCommands)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }
        }

        mediaSession = MediaSession.Builder(this, player)
            .setCallback(sessionCallback)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onDestroy() {
        (application as? KanaApp)?.container?.bitPerfectManager?.clearBitPerfect()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
