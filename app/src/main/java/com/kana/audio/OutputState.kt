package com.kana.audio

import android.media.AudioMixerAttributes

enum class StandardDacReason {
    UNSUPPORTED_SOURCE,
    NO_SUPPORTED_MIXER,
    NO_FORMAT_MATCH,
    SET_FAILED,
    TRACK_FORMAT_MISMATCH,
    ERROR
}

sealed interface OutputState {
    data object NoDac : OutputState

    data class DacStandard(
        val dacName: String,
        val reason: StandardDacReason
    ) : OutputState

    data class BitPerfectActive(
        val dacName: String,
        val mixerAttributes: AudioMixerAttributes,
        val sourceInfo: TrackAudioInfo
    ) : OutputState
}
