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
     * Mengambil lirik tertanam dari media audio (URI atau File).
     */
    fun extractLyrics(context: Context, uri: Uri?, filePath: String? = null): String? {
        // 1. Prioritaskan direct file path jika file lokal valid dan dapat dibaca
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

        // 2. Akses via ContentResolver URI
        if (uri == null) return null
        return try {
            val stream = try {
                context.contentResolver.openInputStream(uri)
            } catch (_: Exception) {
                null
            } ?: if (uri.scheme == "file") {
                try {
                    uri.path?.let { File(it) }?.takeIf { it.exists() && it.isFile && it.canRead() }?.let {
                        FileInputStream(it)
                    }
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
     * Membaca lirik langsung dari file path audio.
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

    /**
     * Ekstraksi lirik dari InputStream audio.
     */
    fun extractLyrics(stream: InputStream): String? {
        return try {
            val buffered = stream.buffered(65536)
            buffered.mark(16)
            val header = ByteArray(4)
            val read = buffered.read(header)
            buffered.reset()
            if (read < 4) return null

            when {
                // ID3v2 ("ID3")
                header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte() -> {
                    extractFromId3(buffered)
                }
                // FLAC ("fLaC")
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

    // =========================================================================
    // ID3 Parser (MP3, WAV with ID3 chunk, etc.)
    // =========================================================================

    private fun extractFromId3(stream: InputStream): String? {
        try {
            val header = ByteArray(10)
            if (!readFully(stream, header)) return null
            val versionMajor = header[3].toInt() and 0xFF // 2, 3, or 4
            val flags = header[5].toInt() and 0xFF
            val tagSize = synchsafeToInt(header, 6)
            var bytesRemaining = tagSize
            val isV2 = versionMajor == 2

            // Skip extended header if present (flag bit 6 = 0x40)
            val hasExtendedHeader = (flags and 0x40) != 0
            if (hasExtendedHeader) {
                if (versionMajor == 3) {
                    val extHeaderSizeBuf = ByteArray(4)
                    if (!readFully(stream, extHeaderSizeBuf)) return null
                    val extHeaderSize = readInt32BE(extHeaderSizeBuf, 0)
                    if (!skipFully(stream, extHeaderSize.toLong())) return null
                    bytesRemaining -= (4 + extHeaderSize)
                } else if (versionMajor == 4) {
                    val extHeaderSizeBuf = ByteArray(4)
                    if (!readFully(stream, extHeaderSizeBuf)) return null
                    val extHeaderSize = synchsafeToInt(extHeaderSizeBuf, 0)
                    val remainingExt = (extHeaderSize - 4).coerceAtLeast(0)
                    if (!skipFully(stream, remainingExt.toLong())) return null
                    bytesRemaining -= extHeaderSize
                }
            }

            var fallbackLyrics: String? = null

            while (bytesRemaining > 10) {
                val frameIdLen = if (isV2) 3 else 4
                val frameHeader = ByteArray(if (isV2) 6 else 10)
                if (!readFully(stream, frameHeader)) break
                bytesRemaining -= frameHeader.size

                val frameId = String(frameHeader, 0, frameIdLen, StandardCharsets.ISO_8859_1)
                // Stop at padding (null bytes)
                if (frameId.all { it == '\u0000' } || !frameId.all { it in 'A'..'Z' || it in '0'..'9' }) {
                    break
                }

                val frameSize = if (isV2) {
                    ((frameHeader[3].toInt() and 0xFF) shl 16) or
                    ((frameHeader[4].toInt() and 0xFF) shl 8) or
                    (frameHeader[5].toInt() and 0xFF)
                } else if (versionMajor == 4) {
                    synchsafeToInt(frameHeader, 4)
                } else {
                    readInt32BE(frameHeader, 4)
                }

                if (frameSize <= 0 || frameSize > bytesRemaining) {
                    break
                }

                when (frameId) {
                    "USLT", "ULT" -> {
                        val frameData = ByteArray(frameSize)
                        if (readFully(stream, frameData)) {
                            bytesRemaining -= frameSize
                            val parsed = parseUsltPayload(frameData)
                            if (!parsed.isNullOrBlank()) {
                                return parsed
                            }
                        } else {
                            break
                        }
                    }
                    "SYLT", "SLT" -> {
                        val frameData = ByteArray(frameSize)
                        if (readFully(stream, frameData)) {
                            bytesRemaining -= frameSize
                            val parsed = parseSyltPayload(frameData)
                            if (!parsed.isNullOrBlank()) {
                                return parsed
                            }
                        } else {
                            break
                        }
                    }
                    "TXXX", "TXX" -> {
                        val frameData = ByteArray(frameSize)
                        if (readFully(stream, frameData)) {
                            bytesRemaining -= frameSize
                            val parsed = parseTxxxPayload(frameData)
                            if (!parsed.isNullOrBlank()) {
                                if (fallbackLyrics == null) fallbackLyrics = parsed
                            }
                        } else {
                            break
                        }
                    }
                    else -> {
                        if (!skipFully(stream, frameSize.toLong())) break
                        bytesRemaining -= frameSize
                    }
                }
            }

            if (!fallbackLyrics.isNullOrBlank()) return fallbackLyrics
        } catch (_: Exception) {}
        return null
    }

    private fun parseUsltPayload(data: ByteArray): String? {
        if (data.size < 5) return null
        val encodingByte = data[0].toInt() and 0xFF
        val isUtf16 = encodingByte == 1 || encodingByte == 2

        var offset = 4 // skip encoding (1) + language (3)

        // Skip content descriptor (terminated by null)
        if (isUtf16) {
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
        return decodeText(data, offset, data.size - offset, encodingByte)
    }

    private fun parseTxxxPayload(data: ByteArray): String? {
        if (data.size < 3) return null
        val encodingByte = data[0].toInt() and 0xFF
        val isUtf16 = encodingByte == 1 || encodingByte == 2

        var offset = 1
        val descStart = offset
        if (isUtf16) {
            while (offset + 1 < data.size) {
                if (data[offset] == 0.toByte() && data[offset + 1] == 0.toByte()) {
                    break
                }
                offset += 2
            }
        } else {
            while (offset < data.size) {
                if (data[offset] == 0.toByte()) {
                    break
                }
                offset += 1
            }
        }

        val descLen = offset - descStart
        val desc = decodeText(data, descStart, descLen, encodingByte)?.uppercase() ?: ""
        offset += if (isUtf16) 2 else 1

        if (desc == "LYRICS" || desc == "UNSYNCEDLYRICS" || desc == "SYNCEDLYRICS" || desc == "LRC") {
            if (offset < data.size) {
                return decodeText(data, offset, data.size - offset, encodingByte)
            }
        }
        return null
    }

    private fun parseSyltPayload(data: ByteArray): String? {
        if (data.size < 7) return null
        val encodingByte = data[0].toInt() and 0xFF
        val isUtf16 = encodingByte == 1 || encodingByte == 2
        val timeFormat = data[4].toInt() and 0xFF // 1 = MPEG frames, 2 = milliseconds
        var offset = 6 // skip encoding (1) + lang (3) + time_format (1) + content_type (1)

        // Skip content descriptor
        if (isUtf16) {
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

        val lines = mutableListOf<String>()

        while (offset < data.size) {
            val textStart = offset
            var textEnd = -1

            if (isUtf16) {
                while (offset + 1 < data.size) {
                    if (data[offset] == 0.toByte() && data[offset + 1] == 0.toByte()) {
                        textEnd = offset
                        offset += 2
                        break
                    }
                    offset += 2
                }
            } else {
                while (offset < data.size) {
                    if (data[offset] == 0.toByte()) {
                        textEnd = offset
                        offset += 1
                        break
                    }
                    offset += 1
                }
            }

            if (textEnd < 0 || offset + 4 > data.size) break

            val text = decodeText(data, textStart, textEnd - textStart, encodingByte)?.trim() ?: ""
            val timestamp = readInt32BE(data, offset).toLong() and 0xFFFFFFFFL
            offset += 4

            val timeMs = if (timeFormat == 2) timestamp else (timestamp * 26) // approx 26ms per MPEG frame

            if (text.isNotBlank() && text != "\n" && text != "\r\n") {
                lines.add(formatLrcLine(timeMs, text))
            }
        }

        return if (lines.isNotEmpty()) lines.joinToString("\n") else null
    }

    private fun formatLrcLine(timeMs: Long, text: String): String {
        val min = timeMs / 60000
        val sec = (timeMs % 60000) / 1000
        val cs = (timeMs % 1000) / 10
        return String.format(java.util.Locale.US, "[%02d:%02d.%02d]%s", min, sec, cs, text)
    }

    // =========================================================================
    // FLAC Parser
    // =========================================================================

    private fun extractFromFlac(stream: InputStream): String? {
        try {
            // Skip 4-byte "fLaC"
            if (!skipFully(stream, 4)) return null

            var isLast = false
            while (!isLast) {
                val blockHeader = ByteArray(4)
                if (!readFully(stream, blockHeader)) break
                isLast = (blockHeader[0].toInt() and 0x80) != 0
                val blockType = blockHeader[0].toInt() and 0x7F
                val blockSize = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                                (blockHeader[3].toInt() and 0xFF)

                if (blockType == 4) { // VORBIS_COMMENT
                    val blockData = ByteArray(blockSize)
                    if (readFully(stream, blockData)) {
                        return parseVorbisComment(blockData)
                    }
                    break
                } else {
                    if (!skipFully(stream, blockSize.toLong())) break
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

            for (commentIndex in 0 until userCommentCount) {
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

    // =========================================================================
    // MP4 / Generic Parser
    // =========================================================================

    private fun extractFromMp4OrGeneric(stream: InputStream): String? {
        try {
            val buffer = ByteArray(262144)
            var totalRead = 0
            while (totalRead < buffer.size) {
                val r = stream.read(buffer, totalRead, buffer.size - totalRead)
                if (r <= 0) break
                totalRead += r
            }

            val lyrMarker = byteArrayOf(0xA9.toByte(), 'l'.code.toByte(), 'y'.code.toByte(), 'r'.code.toByte())
            for (i in 0 until totalRead - 16) {
                if (buffer[i] == lyrMarker[0] &&
                    buffer[i + 1] == lyrMarker[1] &&
                    buffer[i + 2] == lyrMarker[2] &&
                    buffer[i + 3] == lyrMarker[3]
                ) {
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
                            val textStart = dataOffset + 16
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

    // =========================================================================
    // Binary & Character Decoding Utilities
    // =========================================================================

    private fun decodeText(bytes: ByteArray, offset: Int, length: Int, encodingByte: Int): String? {
        if (length <= 0 || offset + length > bytes.size) return null

        val rawCharset = when (encodingByte) {
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> StandardCharsets.UTF_8
            else -> StandardCharsets.ISO_8859_1
        }

        // Anti-Mojibake: Jika encoding byte 0 (Latin1) tetapi terdeteksi valid UTF-8 multibyte, decode as UTF-8!
        val charset: Charset = if (encodingByte == 0 && isValidUtf8Multibyte(bytes, offset, length)) {
            StandardCharsets.UTF_8
        } else {
            rawCharset
        }

        return try {
            val text = String(bytes, offset, length, charset).trim()
            text.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun isValidUtf8Multibyte(bytes: ByteArray, offset: Int, length: Int): Boolean {
        var i = offset
        val end = offset + length
        var hasMultibyte = false

        while (i < end) {
            val b = bytes[i].toInt() and 0xFF
            when {
                b in 0x00..0x7F -> i++
                b in 0xC2..0xDF -> {
                    if (i + 1 >= end) return false
                    val b2 = bytes[i + 1].toInt() and 0xFF
                    if (b2 !in 0x80..0xBF) return false
                    hasMultibyte = true
                    i += 2
                }
                b in 0xE0..0xEF -> {
                    if (i + 2 >= end) return false
                    val b2 = bytes[i + 1].toInt() and 0xFF
                    val b3 = bytes[i + 2].toInt() and 0xFF
                    if (b == 0xE0 && b2 !in 0xA0..0xBF) return false
                    if (b == 0xED && b2 !in 0x80..0x9F) return false
                    if (b2 !in 0x80..0xBF || b3 !in 0x80..0xBF) return false
                    hasMultibyte = true
                    i += 3
                }
                b in 0xF0..0xF4 -> {
                    if (i + 3 >= end) return false
                    val b2 = bytes[i + 1].toInt() and 0xFF
                    val b3 = bytes[i + 2].toInt() and 0xFF
                    val b4 = bytes[i + 3].toInt() and 0xFF
                    if (b == 0xF0 && b2 !in 0x90..0xBF) return false
                    if (b == 0xF4 && b2 !in 0x80..0x8F) return false
                    if (b2 !in 0x80..0xBF || b3 !in 0x80..0xBF || b4 !in 0x80..0xBF) return false
                    hasMultibyte = true
                    i += 4
                }
                else -> return false
            }
        }
        return hasMultibyte
    }

    private fun readFully(stream: InputStream, buffer: ByteArray, offset: Int = 0, length: Int = buffer.size - offset): Boolean {
        var totalRead = 0
        while (totalRead < length) {
            val r = stream.read(buffer, offset + totalRead, length - totalRead)
            if (r < 0) return false
            totalRead += r
        }
        return true
    }

    private fun skipFully(stream: InputStream, bytesToSkip: Long): Boolean {
        var remaining = bytesToSkip
        val scratch = ByteArray(4096.coerceAtMost(remaining.coerceAtLeast(1L).toInt()))
        while (remaining > 0) {
            val skipped = stream.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                val toRead = remaining.coerceAtMost(scratch.size.toLong()).toInt()
                val r = stream.read(scratch, 0, toRead)
                if (r < 0) return false
                remaining -= r
            }
        }
        return true
    }

    private fun synchsafeToInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0x7F) shl 21) or
               ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
               ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
               (bytes[offset + 3].toInt() and 0x7F)
    }

    private fun readInt32BE(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
               ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
               ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
               (bytes[offset + 3].toInt() and 0xFF)
    }

    private fun readInt32LE(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
               ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
               ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
               ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }
}
