package com.kana.audio

import android.content.Context
import android.media.AudioFormat
import android.media.AudioMixerAttributes
import android.util.Log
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

/**
 * Manages Bit-Perfect audio subsystem state and DAC capabilities discovery.
 * Implements TODO 4.2:
 * Reads and logs getSupportedMixerAttributes(device) (format, sampleRate, channelMask, mixerBehavior)
 * to Logcat with tag [BP] and maintains rolling logs for in-app debug review.
 * Does NOT activate bit-perfect mixer attributes until Gate 4.2G is satisfied.
 */
class BitPerfectManager(
    private val context: Context,
    private val usbDacMonitor: UsbDacMonitor,
    private val outputStateHolder: OutputStateHolder
) {
    private var scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _bpLogs = MutableStateFlow<List<String>>(emptyList())
    val bpLogs: StateFlow<List<String>> = _bpLogs.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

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
        scope.cancel()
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
        } else {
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

        // Phase 4.2 Discovery mode: do NOT activate bit-perfect yet per spec.
        outputStateHolder.update(
            OutputState.DacStandard(
                dacName = dac.productName,
                reason = StandardDacReason.DISCOVERY_MODE,
                dacInfo = dac
            )
        )
    }

    private fun onDacDisconnected() {
        logBp("[BP] DAC disconnected. Output restored to Internal/NoDac.")
        outputStateHolder.update(OutputState.NoDac)
    }

    fun logBp(message: String) {
        val timestamp = timeFormat.format(Date())
        val formatted = "[$timestamp] $message"
        Log.i(TAG, message)

        val current = _bpLogs.value
        val updated = (current + formatted).takeLast(MAX_LOGS)
        _bpLogs.value = updated
    }

    private fun formatEncodingName(encoding: Int): String = when (encoding) {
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
