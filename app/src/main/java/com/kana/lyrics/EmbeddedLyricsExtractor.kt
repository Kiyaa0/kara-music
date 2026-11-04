package com.kana.lyrics

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

object EmbeddedLyricsExtractor {

    /**
     * Mengantisipasi pengambilan lirik tertanam bila lagu/file tidak ada atau URI tidak valid.
     */
    fun extractLyrics(context: Context, uri: Uri?, filePath: String? = null): String? {
        // 1. Antisipasi via direct file path jika file lokal ada dan dapat dibaca
        if (!filePath.isNullOrBlank()) {
            try {
                val file = File(filePath)
                if (file.exists() && file.isFile && file.canRead()) {
                    FileInputStream(file).use { stream ->
                        val result = extractLyrics(stream)
                        if (!result.isNullOrBlank()) return result
                    }
                }
            } catch (_: Exception) {}
        }

        // 2. Antisipasi via ContentResolver URI
        if (uri == null) return null
        return try {
            val stream = try {
                context.contentResolver.openInputStream(uri)
            } catch (_: Exception) {
                null
            } ?: if (uri.scheme == "file" || uri.path != null) {
                try {
                    val file = uri.path?.let { File(it) }
                    if (file != null && file.exists() && file.isFile && file.canRead()) {
                        FileInputStream(file)
                    } else null
                } catch (_: Exception) {
                    null
                }
            } else null

            stream?.use { s ->
                extractLyrics(s)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Antisipasi pembacaan langsung dari file path audio.
     */
    fun extractLyrics(filePath: String?): String? {
        if (filePath.isNullOrBlank()) return null
        return try {
            val file = File(filePath)
            if (!file.exists() || !file.isFile || !file.canRead()) return null
            FileInputStream(file).use { stream ->
                extractLyrics(stream)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun extractLyrics(stream: InputStream): String? {
        return try {
            val buffered = stream.buffered(65536)
            buffered.mark(16)
            val header = ByteArray(4)
            val read = buffered.read(header)
            buffered.reset()
            if (read < 4) return null

            when {
                // ID3v2 check ("ID3")
                header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte() -> {
                    extractFromId3(buffered)
                }
                // FLAC check ("fLaC")
                header[0] == 'f'.code.toByte() && header[1] == 'L'.code.toByte() && header[2] == 'a'.code.toByte() && header[3] == 'C'.code.toByte() -> {
                    extractFromFlac(buffered)
                }
                // MP4 / M4A (contains "ftyp" or atom structure)
                else -> {
                    extractFromMp4OrGeneric(buffered)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractFromId3(stream: InputStream): String? {
        try {
            val header = ByteArray(10)
            if (stream.read(header) != 10) return null
            val versionMajor = header[3].toInt() and 0xFF // 2, 3, or 4
            val tagSize = synchsafeToInt(header, 6)

            var bytesRemaining = tagSize
            val isV2 = versionMajor == 2

            while (bytesRemaining > 10) {
                val frameIdLen = if (isV2) 3 else 4
                val frameHeader = ByteArray(if (isV2) 6 else 10)
                if (stream.read(frameHeader) != frameHeader.size) break
                bytesRemaining -= frameHeader.size

                val frameId = String(frameHeader, 0, frameIdLen, StandardCharsets.ISO_8859_1)
                if (frameId.all { it == '\u0000' } || !frameId.all { it in 'A'..'Z' || it in '0'..'9' }) {
                    break // padding reached
                }

                val frameSize = if (isV2) {
                    ((frameHeader[3].toInt() and 0xFF) shl 16) or
                    ((frameHeader[4].toInt() and 0xFF) shl 8) or
                    (frameHeader[5].toInt() and 0xFF)
                } else if (versionMajor == 4) {
                    synchsafeToInt(frameHeader, 4)
                } else {
                    ((frameHeader[4].toInt() and 0xFF) shl 24) or
                    ((frameHeader[5].toInt() and 0xFF) shl 16) or
                    ((frameHeader[6].toInt() and 0xFF) shl 8) or
                    (frameHeader[7].toInt() and 0xFF)
                }

                if (frameSize <= 0 || frameSize > bytesRemaining) {
                    break
                }

                if (frameId == "USLT" || frameId == "SYLT" || frameId == "ULT") {
                    val frameData = ByteArray(frameSize)
                    var readTotal = 0
                    while (readTotal < frameSize) {
                        val r = stream.read(frameData, readTotal, frameSize - readTotal)
                        if (r <= 0) break
                        readTotal += r
                    }
                    bytesRemaining -= frameSize
                    return parseUsltPayload(frameData)
                } else {
                    var skipped = 0L
                    while (skipped < frameSize) {
                        val s = stream.skip(frameSize - skipped)
                        if (s <= 0) break
                        skipped += s
                    }
                    bytesRemaining -= frameSize
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun parseUsltPayload(data: ByteArray): String? {
        if (data.size < 5) return null
        val encodingByte = data[0].toInt() and 0xFF
        val charset: Charset = when (encodingByte) {
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> StandardCharsets.UTF_8
            else -> StandardCharsets.ISO_8859_1
        }

        // Language code is 3 bytes (e.g. data[1..3])
        var offset = 4 // skip encoding (1) + language (3)

        // Find content descriptor end (terminated by null)
        if (charset == StandardCharsets.UTF_16 || charset == StandardCharsets.UTF_16BE) {
            while (offset + 1 < data.size) {
                if (data[offset] == 0.toByte() && data[offset + 1] == 0.toByte()) {
                    offset += 2
                    break
                }
                offset += 2
            }
        } else {
            while (offset < data.size) {
                if (data[offset] == 0.toByte()) {
                    offset += 1
                    break
                }
                offset += 1
            }
        }

        if (offset >= data.size) return null
        val lyrics = String(data, offset, data.size - offset, charset).trim()
        return lyrics.ifBlank { null }
    }

    private fun extractFromFlac(stream: InputStream): String? {
        try {
            // Skip 4-byte "fLaC"
            stream.skip(4)

            var isLast = false
            while (!isLast) {
                val blockHeader = ByteArray(4)
                if (stream.read(blockHeader) != 4) break
                isLast = (blockHeader[0].toInt() and 0x80) != 0
                val blockType = blockHeader[0].toInt() and 0x7F
                val blockSize = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                                (blockHeader[3].toInt() and 0xFF)

                if (blockType == 4) { // VORBIS_COMMENT
                    val blockData = ByteArray(blockSize)
                    var readTotal = 0
                    while (readTotal < blockSize) {
                        val r = stream.read(blockData, readTotal, blockSize - readTotal)
                        if (r <= 0) break
                        readTotal += r
                    }
                    return parseVorbisComment(blockData)
                } else {
                    var skipped = 0L
                    while (skipped < blockSize) {
                        val s = stream.skip(blockSize - skipped)
                        if (s <= 0) break
                        skipped += s
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun parseVorbisComment(data: ByteArray): String? {
        try {
            if (data.size < 8) return null
            var offset = 0
            val vendorLen = readInt32LE(data, offset)
            offset += 4 + vendorLen
            if (offset + 4 > data.size) return null

            val userCommentCount = readInt32LE(data, offset)
            offset += 4

            for (i in 0 until userCommentCount) {
                if (offset + 4 > data.size) break
                val commentLen = readInt32LE(data, offset)
                offset += 4
                if (commentLen < 0 || offset + commentLen > data.size) break

                val comment = String(data, offset, commentLen, StandardCharsets.UTF_8)
                offset += commentLen

                val eqIdx = comment.indexOf('=')
                if (eqIdx > 0) {
                    val key = comment.substring(0, eqIdx).uppercase()
                    if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "DESCRIPTION") {
                        val value = comment.substring(eqIdx + 1).trim()
                        if (value.isNotBlank()) return value
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun extractFromMp4OrGeneric(stream: InputStream): String? {
        try {
            // Read up to 256KB to search for ©lyr atom
            val buffer = ByteArray(262144)
            var totalRead = 0
            while (totalRead < buffer.size) {
                val r = stream.read(buffer, totalRead, buffer.size - totalRead)
                if (r <= 0) break
                totalRead += r
            }

            // Search for "©lyr" (0xA9, 'l', 'y', 'r')
            val lyrMarker = byteArrayOf(0xA9.toByte(), 'l'.code.toByte(), 'y'.code.toByte(), 'r'.code.toByte())
            for (i in 0 until totalRead - 16) {
                if (buffer[i] == lyrMarker[0] &&
                    buffer[i + 1] == lyrMarker[1] &&
                    buffer[i + 2] == lyrMarker[2] &&
                    buffer[i + 3] == lyrMarker[3]
                ) {
                    // Following atom is usually "data" (offset i + 8 or i + 12)
                    var dataOffset = i + 4
                    while (dataOffset < totalRead - 8) {
                        if (buffer[dataOffset + 4] == 'd'.code.toByte() &&
                            buffer[dataOffset + 5] == 'a'.code.toByte() &&
                            buffer[dataOffset + 6] == 't'.code.toByte() &&
                            buffer[dataOffset + 7] == 'a'.code.toByte()
                        ) {
                            val dataSize = ((buffer[dataOffset].toInt() and 0xFF) shl 24) or
                                           ((buffer[dataOffset + 1].toInt() and 0xFF) shl 16) or
                                           ((buffer[dataOffset + 2].toInt() and 0xFF) shl 8) or
                                           (buffer[dataOffset + 3].toInt() and 0xFF)
                            val textStart = dataOffset + 16 // skip 8-byte data atom header + 8 bytes type/locale
                            val textLen = (dataSize - 16).coerceAtMost(totalRead - textStart)
                            if (textLen > 0) {
                                val text = String(buffer, textStart, textLen, StandardCharsets.UTF_8).trim()
                                if (text.isNotBlank()) return text
                            }
                            break
                        }
                        dataOffset++
                    }
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun synchsafeToInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
               ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
               ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
               (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun readInt32LE(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
               ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
               ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
               ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }
}
