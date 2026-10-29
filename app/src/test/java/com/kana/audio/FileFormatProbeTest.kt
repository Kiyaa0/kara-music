package com.kana.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class FileFormatProbeTest {

    private fun createFlacHeader(sampleRate: Int, channels: Int, bitDepth: Int): ByteArray {
        val streamInfo = ByteArray(34)
        // offset 10..13
        val b10 = ((sampleRate ushr 12) and 0xFF).toByte()
        val b11 = ((sampleRate ushr 4) and 0xFF).toByte()
        val b12 = (((sampleRate and 0x0F) shl 4) or
                (((channels - 1) and 0x07) shl 1) or
                (((bitDepth - 1) ushr 4) and 0x01)).toByte()
        val b13 = (((bitDepth - 1) and 0x0F) shl 4).toByte()

        streamInfo[10] = b10
        streamInfo[11] = b11
        streamInfo[12] = b12
        streamInfo[13] = b13

        val flacHeader = ByteArray(4 + 4 + 34)
        // Magic "fLaC"
        flacHeader[0] = 0x66.toByte()
        flacHeader[1] = 0x4C.toByte()
        flacHeader[2] = 0x61.toByte()
        flacHeader[3] = 0x43.toByte()

        // Metadata block header: STREAMINFO type 0, length 34
        flacHeader[4] = 0x00.toByte()
        flacHeader[5] = 0x00.toByte()
        flacHeader[6] = 0x00.toByte()
        flacHeader[7] = 34.toByte()

        System.arraycopy(streamInfo, 0, flacHeader, 8, 34)
        return flacHeader
    }

    private fun createWavPcmHeader(
        sampleRate: Int,
        channels: Int,
        bitDepth: Int,
        isFloat: Boolean = false
    ): ByteArray {
        val bb = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(36) // file size - 8
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))

        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16) // chunk size
        bb.putShort((if (isFloat) 3 else 1).toShort()) // audio format (1 = PCM, 3 = IEEE Float)
        bb.putShort(channels.toShort())
        bb.putInt(sampleRate)
        val byteRate = sampleRate * channels * (bitDepth / 8)
        bb.putInt(byteRate)
        val blockAlign = (channels * (bitDepth / 8)).toShort()
        bb.putShort(blockAlign)
        bb.putShort(bitDepth.toShort())

        return bb.array()
    }

    private fun createWavExtensibleHeader(
        sampleRate: Int,
        channels: Int,
        containerBits: Int,
        validBits: Int,
        isFloat: Boolean = false
    ): ByteArray {
        val bb = ByteBuffer.allocate(68).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(60)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))

        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(40) // chunk size for WAVE_FORMAT_EXTENSIBLE
        bb.putShort(0xFFFE.toShort()) // WAVE_FORMAT_EXTENSIBLE
        bb.putShort(channels.toShort())
        bb.putInt(sampleRate)
        val byteRate = sampleRate * channels * (containerBits / 8)
        bb.putInt(byteRate)
        val blockAlign = (channels * (containerBits / 8)).toShort()
        bb.putShort(blockAlign)
        bb.putShort(containerBits.toShort())
        bb.putShort(22.toShort()) // cbSize
        bb.putShort(validBits.toShort()) // validBitsPerSample
        bb.putInt(3) // channel mask: stereo
        // SubFormat GUID: first 2 bytes: 1 = PCM, 3 = Float
        bb.putShort((if (isFloat) 3 else 1).toShort())
        // Remaining 14 bytes of standard PCM/Float GUID
        bb.put(byteArrayOf(0x00, 0x00, 0x00, 0x00, 0x10, 0x00, 0x80.toByte(), 0x00, 0x00, 0xAA.toByte(), 0x00, 0x38, 0x9B.toByte(), 0x71))

        return bb.array()
    }

    @Test
    fun probe_flac_standard16Bit44100() {
        val bytes = createFlacHeader(sampleRate = 44100, channels = 2, bitDepth = 16)
        val info = FileFormatProbe.probe(bytes)

        assertEquals(AudioContainer.FLAC, info.container)
        assertEquals(44100, info.sampleRateHz)
        assertEquals(16, info.bitDepth)
        assertEquals(2, info.channelCount)
        assertFalse(info.isFloat)
    }

    @Test
    fun probe_flac_hiRes24Bit96000() {
        val bytes = createFlacHeader(sampleRate = 96000, channels = 2, bitDepth = 24)
        val info = FileFormatProbe.probe(bytes)

        assertEquals(AudioContainer.FLAC, info.container)
        assertEquals(96000, info.sampleRateHz)
        assertEquals(24, info.bitDepth)
        assertEquals(2, info.channelCount)
        assertFalse(info.isFloat)
    }

    @Test
    fun probe_flac_hiRes24Bit192000_surround() {
        val bytes = createFlacHeader(sampleRate = 192000, channels = 6, bitDepth = 24)
        val info = FileFormatProbe.probe(bytes)

        assertEquals(AudioContainer.FLAC, info.container)
        assertEquals(192000, info.sampleRateHz)
        assertEquals(24, info.bitDepth)
        assertEquals(6, info.channelCount)
        assertFalse(info.isFloat)
    }

    @Test
    fun probe_wav_pcm16Bit44100() {
        val bytes = createWavPcmHeader(sampleRate = 44100, channels = 2, bitDepth = 16)
        val info = FileFormatProbe.probe(bytes)

        assertEquals(AudioContainer.WAV, info.container)
        assertEquals(44100, info.sampleRateHz)
        assertEquals(16, info.bitDepth)
        assertEquals(2, info.channelCount)
        assertFalse(info.isFloat)
    }

    @Test
    fun probe_wav_pcm24Bit96000() {
        val bytes = createWavPcmHeader(sampleRate = 96000, channels = 2, bitDepth = 24)
        val info = FileFormatProbe.probe(bytes)

        assertEquals(AudioContainer.WAV, info.container)
        assertEquals(96000, info.sampleRateHz)
        assertEquals(24, info.bitDepth)
        assertEquals(2, info.channelCount)
        assertFalse(info.isFloat)
    }

    @Test
    fun probe_wav_float32Bit48000() {
        val bytes = createWavPcmHeader(sampleRate = 48000, channels = 2, bitDepth = 32, isFloat = true)
        val info = FileFormatProbe.probe(bytes)

        assertEquals(AudioContainer.WAV, info.container)
        assertEquals(48000, info.sampleRateHz)
        assertEquals(32, info.bitDepth)
        assertEquals(2, info.channelCount)
        assertTrue(info.isFloat)
    }

    @Test
    fun probe_wav_extensible24BitIn32BitContainer() {
        val bytes = createWavExtensibleHeader(
            sampleRate = 96000,
            channels = 2,
            containerBits = 32,
            validBits = 24,
            isFloat = false
        )
        val info = FileFormatProbe.probe(bytes)

        assertEquals(AudioContainer.WAV, info.container)
        assertEquals(96000, info.sampleRateHz)
        assertEquals(24, info.bitDepth)
        assertEquals(2, info.channelCount)
        assertFalse(info.isFloat)
    }

    @Test
    fun probe_unknownOrCorruptedData_returnsOther() {
        val randomBytes = byteArrayOf(0x00, 0x12, 0x45, 0x78, 0x11)
        val info = FileFormatProbe.probe(randomBytes)

        assertEquals(AudioContainer.OTHER, info.container)
        assertEquals(0, info.sampleRateHz)
        assertEquals(null, info.bitDepth)
        assertEquals(0, info.channelCount)
    }

    @Test
    fun probe_id3Mp3Header_returnsOther() {
        // ID3 header
        val id3 = "ID3\u0003\u0000\u0000\u0000\u0000\u0000\u0000".toByteArray(Charsets.ISO_8859_1)
        val info = FileFormatProbe.probe(id3)

        assertEquals(AudioContainer.OTHER, info.container)
    }
}
