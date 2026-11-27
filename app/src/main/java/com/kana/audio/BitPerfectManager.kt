package com.kana.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.kana.playback.AudioConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Manages Bit-Perfect audio subsystem state, format matching, and mixer attributes activation.
 * Implements Phase 4 (4.2 - 4.6) per BITPERFECT.md:
 * - Discovers and logs USB DAC capabilities via AudioMixerAttributes
 * - Matches source TrackAudioInfo (FLAC/WAV) to supported bit-perfect mixer attributes
 * - Applies setPreferredMixerAttributes BEFORE AudioTrack creation
 * - Verifies getPreferredMixerAttributes and tracks AudioTrack output format
 * - Handles fallback reasons (StandardDacReason) and disconnects
 */
class BitPerfectManager(
    private val context: Context,
    private val usbDacMonitor: UsbDacMonitor,
    private val outputStateHolder: OutputStateHolder
) {
    private var scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _bpLogs = MutableStateFlow<List<String>>(emptyList())
    val bpLogs: StateFlow<List<String>> = _bpLogs.asStateFlow()

    fun isBitPerfectActive(): Boolean = outputStateHolder.outputState.value is OutputState.BitPerfectActive

    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private var currentTrackInfo: TrackAudioInfo? = null

    private val listenerExecutor = Executors.newSingleThreadExecutor()

    fun start() {
        scope.cancel()
        scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

        scope.launch {
            usbDacMonitor.currentDac.collect { dac ->
                if (dac != null) {
                    onDacConnected(dac)
                } else {
                    onDacDisconnected()
                }
            }
        }
    }

    fun stop() {
        clearBitPerfect()
        scope.cancel()
        listenerExecutor.shutdown()
    }

    private fun onDacConnected(dac: DacInfo) {
        val vidStr = dac.vendorId?.let { "0x%04X".format(it) } ?: "N/A"
        val pidStr = dac.productId?.let { "0x%04X".format(it) } ?: "N/A"
        val chipDesc = dac.dacChip?.let { "${it.chipName} (${it.architecture})" } ?: "Generic USB Audio DAC"

        logBp("=================== [BP] DAC DISCOVERY ===================")
        logBp("[BP] Device Name: ${dac.productName} (ID: ${dac.deviceId})")
        logBp("[BP] Manufacturer: ${dac.manufacturer ?: "N/A"}")
        logBp("[BP] USB VID:PID = $vidStr:$pidStr")
        logBp("[BP] DAC Chip Detected: $chipDesc")
        logBp("[BP] Bit-Perfect Capable: ${dac.isBitPerfectCapable}")
        logBp("[BP] Supported Mixer Attributes Count: ${dac.supportedMixerAttributes.size}")

        if (dac.supportedMixerAttributes.isEmpty()) {
            logBp("[BP]   (No AudioMixerAttributes returned by system for this device)")
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            dac.supportedMixerAttributes.forEachIndexed { index, attr ->
                val rate = attr.format.sampleRate
                val enc = formatEncodingName(attr.format.encoding)
                val chMask = formatChannelMask(attr.format.channelMask)
                val behaviorStr = when (attr.mixerBehavior) {
                    AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT -> "BIT_PERFECT"
                    AudioMixerAttributes.MIXER_BEHAVIOR_DEFAULT -> "DEFAULT"
                    else -> "BEHAVIOR_${attr.mixerBehavior}"
                }
                logBp("[BP]   [%02d/%02d] %d Hz · %s · %s · behavior=%s".format(
                    index + 1,
                    dac.supportedMixerAttributes.size,
                    rate,
                    enc,
                    chMask,
                    behaviorStr
                ))
            }
        }
        logBp("==========================================================")

        // If there is an active track already playing or queued, apply bit-perfect configuration
        val activeTrack = currentTrackInfo
        if (activeTrack != null) {
            onTrackSelected(activeTrack)
        } else {
            outputStateHolder.update(
                OutputState.DacStandard(
                    dacName = dac.productName,
                    reason = StandardDacReason.DISCOVERY_MODE,
                    dacInfo = dac
                )
            )
        }
    }

    private fun onDacDisconnected() {
        logBp("[BP] DAC disconnected. Output restored to Internal/NoDac.")
        clearBitPerfect()
        outputStateHolder.update(OutputState.NoDac)
    }

    /**
     * Called before AudioTrack is created when a track is chosen or transitioned.
     * Evaluates format match and activates bit-perfect mixer attributes when supported.
     */
    fun onTrackSelected(sourceInfo: TrackAudioInfo) {
        currentTrackInfo = sourceInfo
        val dac = usbDacMonitor.currentDac.value

        if (dac == null) {
            outputStateHolder.update(OutputState.NoDac)
            return
        }

        if (sourceInfo.container == AudioContainer.OTHER || sourceInfo.sampleRateHz <= 0) {
            clearBitPerfect(dac)
            logBp("[BP] Source is ${sourceInfo.container} (lossy/unsupported for bit-perfect). Operating in Standard DAC mode.")
            outputStateHolder.update(
                OutputState.DacStandard(
                    dacName = dac.productName,
                    reason = StandardDacReason.UNSUPPORTED_SOURCE,
                    dacInfo = dac
                )
            )
            return
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            logBp("[BP] Android version < 14 (API 34). AudioMixerAttributes bit-perfect is not supported on this OS version.")
            outputStateHolder.update(
                OutputState.DacStandard(
                    dacName = dac.productName,
                    reason = StandardDacReason.NO_SUPPORTED_MIXER,
                    dacInfo = dac
                )
            )
            return
        }

        val device = dac.audioDeviceInfo
        if (device == null || dac.supportedMixerAttributes.isEmpty()) {
            clearBitPerfect(dac)
            logBp("[BP] No AudioDeviceInfo or no supported mixer attributes for ${dac.productName}.")
            outputStateHolder.update(
                OutputState.DacStandard(
                    dacName = dac.productName,
                    reason = StandardDacReason.NO_SUPPORTED_MIXER,
                    dacInfo = dac
                )
            )
            return
        }

        val matchedAttr = findMatchingMixerAttributes(dac, sourceInfo)
        if (matchedAttr == null) {
            clearBitPerfect(dac)
            logBp("[BP] No matching bit-perfect mixer attributes for ${sourceInfo.sampleRateHz} Hz / ${sourceInfo.bitDepth}-bit.")
            outputStateHolder.update(
                OutputState.DacStandard(
                    dacName = dac.productName,
                    reason = StandardDacReason.NO_FORMAT_MATCH,
                    dacInfo = dac
                )
            )
            return
        }

        try {
            logBp("[BP] Requesting setPreferredMixerAttributes: ${matchedAttr.format.sampleRate} Hz · ${formatEncodingName(matchedAttr.format.encoding)} (behavior=BIT_PERFECT)")
            val success = audioManager.setPreferredMixerAttributes(
                AudioConfig.frameworkAudioAttributes,
                device,
                matchedAttr
            )

            if (!success) {
                logBp("[BP] setPreferredMixerAttributes returned FALSE.")
                outputStateHolder.update(
                    OutputState.DacStandard(
                        dacName = dac.productName,
                        reason = StandardDacReason.SET_FAILED,
                        dacInfo = dac
                    )
                )
                return
            }

            val verifiedAttr = audioManager.getPreferredMixerAttributes(
                AudioConfig.frameworkAudioAttributes,
                device
            )

            if (verifiedAttr != null &&
                verifiedAttr.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT &&
                verifiedAttr.format.sampleRate == matchedAttr.format.sampleRate
            ) {
                logBp("[BP] Verified Bit-Perfect Active! (${verifiedAttr.format.sampleRate} Hz · ${formatEncodingName(verifiedAttr.format.encoding)})")
                outputStateHolder.update(
                    OutputState.BitPerfectActive(
                        dacName = dac.productName,
                        mixerAttributes = verifiedAttr,
                        sourceInfo = sourceInfo,
                        dacInfo = dac
                    )
                )
            } else {
                logBp("[BP] Verification mismatch: getPreferredMixerAttributes returned $verifiedAttr")
                outputStateHolder.update(
                    OutputState.DacStandard(
                        dacName = dac.productName,
                        reason = StandardDacReason.TRACK_FORMAT_MISMATCH,
                        dacInfo = dac
                    )
                )
            }
        } catch (e: Exception) {
            logBp("[BP] Exception setting preferred mixer attributes: ${e.message}")
            outputStateHolder.update(
                OutputState.DacStandard(
                    dacName = dac.productName,
                    reason = StandardDacReason.ERROR,
                    dacInfo = dac
                )
            )
        }
    }

    /**
     * Matches source TrackAudioInfo against supported mixer attributes (BITPERFECT.md §5).
     */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    fun findMatchingMixerAttributes(
        dac: DacInfo,
        sourceInfo: TrackAudioInfo
    ): AudioMixerAttributes? {
        if (sourceInfo.container == AudioContainer.OTHER || sourceInfo.sampleRateHz <= 0) {
            return null
        }

        val bitPerfectAttrs = dac.supportedMixerAttributes.filter {
            it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
        }

        if (bitPerfectAttrs.isEmpty()) return null

        // 1. Exact sample rate match
        val matchingSampleRate = bitPerfectAttrs.filter {
            it.format.sampleRate == sourceInfo.sampleRateHz
        }
        if (matchingSampleRate.isEmpty()) return null

        // 2. Channel count match
        val matchingChannels = matchingSampleRate.filter { attr ->
            val chCount = attr.format.channelCount
            chCount == sourceInfo.channelCount || (sourceInfo.channelCount == 2 && attr.format.channelMask == AudioFormat.CHANNEL_OUT_STEREO)
        }
        val channelCandidates = if (matchingChannels.isNotEmpty()) matchingChannels else matchingSampleRate

        // 3. Priority match on encoding (§5 BITPERFECT.md)
        val sourceBits = sourceInfo.bitDepth ?: 16
        val isFloat = sourceInfo.isFloat

        return channelCandidates.minByOrNull { attr ->
            val enc = attr.format.encoding
            when {
                isFloat && enc == AudioFormat.ENCODING_PCM_FLOAT -> 0
                !isFloat && sourceBits <= 16 && enc == AudioFormat.ENCODING_PCM_16BIT -> 1
                !isFloat && sourceBits in 17..24 && enc == AudioFormat.ENCODING_PCM_24BIT_PACKED -> 1
                !isFloat && sourceBits in 17..24 && enc == AudioFormat.ENCODING_PCM_32BIT -> 2
                !isFloat && sourceBits > 24 && enc == AudioFormat.ENCODING_PCM_32BIT -> 1
                !isFloat && sourceBits <= 16 && enc == AudioFormat.ENCODING_PCM_32BIT -> 3
                !isFloat && sourceBits > 16 && enc == AudioFormat.ENCODING_PCM_16BIT -> 100
                else -> 50
            }
        }?.takeIf { attr ->
            // Reject if candidate would truncate bit depth
            val enc = attr.format.encoding
            !(sourceBits > 16 && enc == AudioFormat.ENCODING_PCM_16BIT)
        }
    }

    /**
     * Validates initialized AudioTrack format against active Bit-Perfect configuration.
     */
    fun verifyAudioTrackFormat(actualSampleRate: Int, actualEncoding: Int, actualChannelCount: Int) {
        logBp("[BP] AudioTrack initialized: sampleRate=$actualSampleRate Hz, encoding=${formatEncodingName(actualEncoding)}, channels=$actualChannelCount")
        val currentState = outputStateHolder.outputState.value
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && currentState is OutputState.BitPerfectActive) {
            val expectedRate = currentState.mixerAttributes.format.sampleRate
            if (actualSampleRate > 0 && expectedRate > 0 && actualSampleRate != expectedRate) {
                logBp("[BP] Track format mismatch! Actual AudioTrack rate ($actualSampleRate Hz) != Bit-Perfect mixer rate ($expectedRate Hz)")
                outputStateHolder.update(
                    OutputState.DacStandard(
                        dacName = currentState.dacName,
                        reason = StandardDacReason.TRACK_FORMAT_MISMATCH,
                        dacInfo = currentState.dacInfo
                    )
                )
            }
        }
    }

    fun clearBitPerfect(dac: DacInfo? = usbDacMonitor.currentDac.value) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val device = dac?.audioDeviceInfo
            if (device != null) {
                try {
                    logBp("[BP] Clearing preferred mixer attributes for ${dac.productName}")
                    audioManager.clearPreferredMixerAttributes(
                        AudioConfig.frameworkAudioAttributes,
                        device
                    )
                } catch (e: Exception) {
                    logBp("[BP] Error clearing preferred mixer attributes: ${e.message}")
                }
            }
        }
    }

    fun logBp(message: String) {
        val timestamp = timeFormat.format(Date())
        val formatted = "[$timestamp] $message"
        Log.i(TAG, message)

        val current = _bpLogs.value
        val updated = (current + formatted).takeLast(MAX_LOGS)
        _bpLogs.value = updated
    }

    fun formatEncodingName(encoding: Int): String = when (encoding) {
        AudioFormat.ENCODING_PCM_16BIT -> "PCM_16BIT"
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> "PCM_24BIT_PACKED"
        AudioFormat.ENCODING_PCM_32BIT -> "PCM_32BIT"
        AudioFormat.ENCODING_PCM_FLOAT -> "PCM_FLOAT"
        AudioFormat.ENCODING_DEFAULT -> "DEFAULT"
        else -> "ENCODING_0x%X".format(encoding)
    }

    private fun formatChannelMask(channelMask: Int): String = when (channelMask) {
        AudioFormat.CHANNEL_OUT_STEREO -> "STEREO"
        AudioFormat.CHANNEL_OUT_MONO -> "MONO"
        AudioFormat.CHANNEL_OUT_QUAD -> "QUAD"
        AudioFormat.CHANNEL_OUT_5POINT1 -> "5.1"
        AudioFormat.CHANNEL_OUT_7POINT1_SURROUND -> "7.1"
        else -> "MASK_0x%X".format(channelMask)
    }

    companion object {
        private const val TAG = "Kana[BP]"
        private const val MAX_LOGS = 40
    }
}
