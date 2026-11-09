package com.kana.audio

import android.media.AudioDeviceInfo
import android.media.AudioMixerAttributes
import android.os.Build

/**
 * Encapsulates detected USB DAC hardware attributes, detected DAC chip,
 * and supported mixer attributes queryable via Android 14+ AudioMixerAttributes API.
 */
data class DacInfo(
    val deviceId: Int,
    val productName: String,
    val manufacturer: String? = null,
    val vendorId: Int? = null,
    val productId: Int? = null,
    val dacChip: DacChipInfo? = null,
    val audioDeviceInfo: AudioDeviceInfo? = null,
    val supportedMixerAttributes: List<AudioMixerAttributes> = emptyList(),
    val isBitPerfectCapable: Boolean = false
) {
    val displayDacTitle: String
        get() = dacChip?.chipName ?: productName

    val displaySubtitle: String
        get() = dacChip?.architecture
            ?: if (manufacturer != null && !productName.contains(manufacturer, ignoreCase = true)) {
                "$manufacturer · $productName"
            } else {
                productName
            }

    /**
     * Set of unique supported sample rates (in Hz), sorted ascending.
     */
    val supportedSampleRates: List<Int>
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            supportedMixerAttributes
                .map { it.format.sampleRate }
                .filter { it > 0 }
                .distinct()
                .sorted()
        } else {
            emptyList()
        }

    /**
     * Set of unique supported encodings formatted as human-readable strings.
     */
    val supportedEncodings: List<String>
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            supportedMixerAttributes
                .map { formatEncoding(it.format.encoding) }
                .distinct()
        } else {
            emptyList()
        }

    companion object {
        fun formatEncoding(encoding: Int): String = when (encoding) {
            android.media.AudioFormat.ENCODING_PCM_16BIT -> "16-bit PCM"
            android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED -> "24-bit PCM (packed)"
            android.media.AudioFormat.ENCODING_PCM_32BIT -> "32-bit PCM"
            android.media.AudioFormat.ENCODING_PCM_FLOAT -> "32-bit Float"
            else -> "PCM ($encoding)"
        }
    }
}
