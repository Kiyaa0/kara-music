package com.kana.audio

import android.content.Context
import android.net.Uri
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Fast header probe for FLAC (STREAMINFO) and WAV (fmt chunk) audio files.
 * Extracts native container, sample rate (Hz), bit depth, channel count, and float encoding
 * directly from binary headers without decoding audio samples.
 */
object FileFormatProbe {

    private const val MAX_PROBE_HEADER_BYTES = 8192

    fun probe(context: Context, uri: Uri): TrackAudioInfo {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                probe(stream)
            } ?: TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
        } catch (_: Exception) {
            TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
        }
    }

    fun probe(bytes: ByteArray): TrackAudioInfo {
        return probe(ByteArrayInputStream(bytes))
    }

    fun probe(inputStream: InputStream): TrackAudioInfo {
        val buffer = ByteArray(MAX_PROBE_HEADER_BYTES)
        var totalRead = 0
        while (totalRead < buffer.size) {
            val bytesRead = inputStream.read(buffer, totalRead, buffer.size - totalRead)
            if (bytesRead == -1) break
            totalRead += bytesRead
        }

        if (totalRead < 12) {
            return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
        }

        // Check FLAC
        if (buffer[0] == 0x66.toByte() &&
            buffer[1] == 0x4C.toByte() &&
            buffer[2] == 0x61.toByte() &&
            buffer[3] == 0x43.toByte()
        ) {
            return parseFlacStreamInfo(buffer, totalRead)
        }

        // Check WAV (RIFF ... WAVE)
        if (buffer[0] == 'R'.code.toByte() &&
            buffer[1] == 'I'.code.toByte() &&
            buffer[2] == 'F'.code.toByte() &&
            buffer[3] == 'F'.code.toByte() &&
            buffer[8] == 'W'.code.toByte() &&
            buffer[9] == 'A'.code.toByte() &&
            buffer[10] == 'V'.code.toByte() &&
            buffer[11] == 'E'.code.toByte()
        ) {
            return parseWavFmt(buffer, totalRead)
        }

        return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
    }

    private fun parseFlacStreamInfo(buffer: ByteArray, totalLength: Int): TrackAudioInfo {
        // FLAC header: 4 bytes magic "fLaC"
        // Followed by metadata block header: 1 byte (lastBlock + type) + 3 bytes length
        if (totalLength < 4 + 4 + 34) {
            return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
        }

        val blockHeader = buffer[4].toInt() and 0xFF
        val blockType = blockHeader and 0x7F
        // The first metadata block must be STREAMINFO (type 0)
        if (blockType != 0) {
            return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
        }

        val blockLength = ((buffer[5].toInt() and 0xFF) shl 16) or
                ((buffer[6].toInt() and 0xFF) shl 8) or
                (buffer[7].toInt() and 0xFF)

        if (blockLength < 34) {
            return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
        }

        // Inside STREAMINFO:
        // offset 0..1: min block size
        // offset 2..3: max block size
        // offset 4..6: min frame size
        // offset 7..9: max frame size
        // offset 10..17 (8 bytes): sampleRate(20), channels(3), bitsPerSample(5), totalSamples(36)
        val dataOffset = 8 // 4 bytes magic + 4 bytes block header
        val b10 = buffer[dataOffset + 10].toInt() and 0xFF
        val b11 = buffer[dataOffset + 11].toInt() and 0xFF
        val b12 = buffer[dataOffset + 12].toInt() and 0xFF
        val b13 = buffer[dataOffset + 13].toInt() and 0xFF

        val sampleRate = (b10 shl 12) or (b11 shl 4) or ((b12 and 0xF0) ushr 4)
        val channels = ((b12 and 0x0E) ushr 1) + 1
        val bitDepth = (((b12 and 0x01) shl 4) or ((b13 and 0xF0) ushr 4)) + 1

        if (sampleRate <= 0 || channels <= 0 || bitDepth <= 0) {
            return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
        }

        return TrackAudioInfo(
            container = AudioContainer.FLAC,
            sampleRateHz = sampleRate,
            bitDepth = bitDepth,
            channelCount = channels,
            isFloat = false
        )
    }

    private fun parseWavFmt(buffer: ByteArray, totalLength: Int): TrackAudioInfo {
        var offset = 12 // right after "RIFF" + size + "WAVE"
        val byteBuffer = ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN)

        while (offset + 8 <= totalLength) {
            val chunkId = String(buffer, offset, 4, Charsets.US_ASCII)
            val chunkSize = byteBuffer.getInt(offset + 4).toLong() and 0xFFFFFFFFL
            val chunkDataOffset = offset + 8

            if (chunkId == "fmt ") {
                if (chunkSize < 14 || chunkDataOffset + 14 > totalLength) {
                    return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
                }

                val audioFormat = byteBuffer.getShort(chunkDataOffset).toInt() and 0xFFFF
                val numChannels = byteBuffer.getShort(chunkDataOffset + 2).toInt() and 0xFFFF
                val sampleRate = byteBuffer.getInt(chunkDataOffset + 4)
                val bitsPerSample = if (chunkSize >= 16 && chunkDataOffset + 16 <= totalLength) {
                    byteBuffer.getShort(chunkDataOffset + 14).toInt() and 0xFFFF
                } else null

                var isFloat = audioFormat == 3 // WAVE_FORMAT_IEEE_FLOAT
                var effectiveBitDepth = bitsPerSample

                // Handle WAVE_FORMAT_EXTENSIBLE (0xFFFE = 65534)
                if (audioFormat == 0xFFFE && chunkSize >= 40 && chunkDataOffset + 40 <= totalLength) {
                    val validBitsPerSample = byteBuffer.getShort(chunkDataOffset + 18).toInt() and 0xFFFF
                    if (validBitsPerSample in 1..32) {
                        effectiveBitDepth = validBitsPerSample
                    }
                    // First 2 bytes of SubFormat GUID: 1 = PCM, 3 = IEEE Float
                    val subFormatCode = byteBuffer.getShort(chunkDataOffset + 24).toInt() and 0xFFFF
                    if (subFormatCode == 3) {
                        isFloat = true
                    }
                }

                val isPcmOrFloat = audioFormat == 1 || audioFormat == 3 ||
                        (audioFormat == 0xFFFE && (byteBuffer.getShort(chunkDataOffset + 24).toInt() and 0xFFFF in listOf(1, 3)))

                if (!isPcmOrFloat || sampleRate <= 0 || numChannels <= 0) {
                    return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
                }

                return TrackAudioInfo(
                    container = AudioContainer.WAV,
                    sampleRateHz = sampleRate,
                    bitDepth = effectiveBitDepth,
                    channelCount = numChannels,
                    isFloat = isFloat
                )
            }

            // Skip to next chunk (aligned to 2 bytes)
            val paddedChunkSize = if (chunkSize % 2L != 0L) chunkSize + 1 else chunkSize
            offset = chunkDataOffset + paddedChunkSize.toInt()
        }

        return TrackAudioInfo(AudioContainer.OTHER, 0, null, 0)
    }
}
