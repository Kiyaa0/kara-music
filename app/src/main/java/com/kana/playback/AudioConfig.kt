package com.kana.playback

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C

object AudioConfig {
    val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()
}
