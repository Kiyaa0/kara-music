package com.kana.audio

enum class AudioContainer {
    FLAC,
    WAV,
    OTHER
}

data class TrackAudioInfo(
    val container: AudioContainer,
    val sampleRateHz: Int,
    val bitDepth: Int?,
    val channelCount: Int,
    val isFloat: Boolean = false
)
