package com.kana.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

class EmbeddedLyricsExtractorTest {

    private fun createId3v23Tag(frames: List<Pair<String, ByteArray>>): ByteArray {
        val frameBytes = mutableListOf<Byte>()
        for ((frameId, data) in frames) {
            // Frame ID (4 bytes)
            frameBytes.addAll(frameId.toByteArray(StandardCharsets.ISO_8859_1).toList())
            // Frame size (4 bytes big-endian int)
            val size = data.size
            frameBytes.add(((size ushr 24) and 0xFF).toByte())
            frameBytes.add(((size ushr 16) and 0xFF).toByte())
            frameBytes.add(((size ushr 8) and 0xFF).toByte())
            frameBytes.add((size and 0xFF).toByte())
            // Frame flags (2 bytes)
            frameBytes.add(0)
            frameBytes.add(0)
            // Frame data
            frameBytes.addAll(data.toList())
        }

        val totalSize = frameBytes.size
        // Synchsafe 4 bytes for totalSize
        val s0 = ((totalSize ushr 21) and 0x7F).toByte()
        val s1 = ((totalSize ushr 14) and 0x7F).toByte()
        val s2 = ((totalSize ushr 7) and 0x7F).toByte()
        val s3 = (totalSize and 0x7F).toByte()

        val tag = mutableListOf<Byte>()
        // Magic "ID3"
        tag.add('I'.code.toByte())
        tag.add('D'.code.toByte())
        tag.add('3'.code.toByte())
        // Version 2.3.0
        tag.add(3)
        tag.add(0)
        // Flags
        tag.add(0)
        // Synchsafe size
        tag.add(s0); tag.add(s1); tag.add(s2); tag.add(s3)
        // Frames
        tag.addAll(frameBytes)

        return tag.toByteArray()
    }

    private fun createUsltPayload(
        encoding: Byte,
        language: String,
        descriptor: String,
        lyrics: String
    ): ByteArray {
        val charset = when (encoding.toInt()) {
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            3 -> StandardCharsets.UTF_8
            else -> StandardCharsets.ISO_8859_1
        }
        val out = mutableListOf<Byte>()
        out.add(encoding)
        val langBytes = language.padEnd(3, 'x').take(3).toByteArray(StandardCharsets.ISO_8859_1)
        out.addAll(langBytes.toList())

        // Descriptor
        if (descriptor.isNotEmpty()) {
            out.addAll(descriptor.toByteArray(charset).toList())
        }
        // Null terminator for descriptor
        if (charset == StandardCharsets.UTF_16 || charset == StandardCharsets.UTF_16BE) {
            out.add(0); out.add(0)
        } else {
            out.add(0)
        }

        // Lyrics
        out.addAll(lyrics.toByteArray(charset).toList())
        return out.toByteArray()
    }

    @Test
    fun extractLyrics_id3v23_uslt_simpleUtf8() {
        val usltData = createUsltPayload(3, "eng", "", "Hello world lyrics\nLine 2")
        val id3 = createId3v23Tag(listOf("USLT" to usltData))

        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(id3))
        assertEquals("Hello world lyrics\nLine 2", result)
    }

    @Test
    fun extractLyrics_id3v23_uslt_utf16WithDescriptor() {
        val usltData = createUsltPayload(1, "jpn", "Lead", "日本語の歌詞\n２行目")
        val id3 = createId3v23Tag(listOf("USLT" to usltData))

        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(id3))
        assertEquals("日本語の歌詞\n２行目", result)
    }

    @Test
    fun extractLyrics_id3v23_multipleUslt_firstEmpty() {
        val emptyUslt = createUsltPayload(3, "eng", "", "")
        val validUslt = createUsltPayload(3, "jpn", "", "Actual Japanese lyrics")
        val id3 = createId3v23Tag(listOf("USLT" to emptyUslt, "USLT" to validUslt))

        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(id3))
        assertEquals("Actual Japanese lyrics", result)
    }

    @Test
    fun extractLyrics_id3v23_txxxLyrics() {
        val desc = "LYRICS".toByteArray(StandardCharsets.ISO_8859_1)
        val valBytes = "Lyrics from TXXX tag".toByteArray(StandardCharsets.UTF_8)
        val txxxData = ByteArray(1 + desc.size + 1 + valBytes.size)
        txxxData[0] = 3 // UTF-8
        System.arraycopy(desc, 0, txxxData, 1, desc.size)
        txxxData[1 + desc.size] = 0 // null terminator
        System.arraycopy(valBytes, 0, txxxData, 1 + desc.size + 1, valBytes.size)

        val id3 = createId3v23Tag(listOf("TXXX" to txxxData))
        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(id3))
        assertEquals("Lyrics from TXXX tag", result)
    }

    @Test
    fun extractLyrics_id3v23_latin1EncodingWithUtf8Content_mojibakeFix() {
        val utf8Bytes = "夜に駆ける (Racing into the night)".toByteArray(StandardCharsets.UTF_8)
        val out = mutableListOf<Byte>()
        out.add(0) // Latin-1
        out.addAll("xxx".toByteArray(StandardCharsets.ISO_8859_1).toList())
        out.add(0) // empty descriptor
        out.addAll(utf8Bytes.toList())

        val id3 = createId3v23Tag(listOf("USLT" to out.toByteArray()))
        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(id3))
        assertEquals("夜に駆ける (Racing into the night)", result)
    }

    @Test
    fun extractLyrics_id3v23_sylt_convertedToLrc() {
        val out = mutableListOf<Byte>()
        out.add(3) // UTF-8
        out.addAll("eng".toByteArray(StandardCharsets.ISO_8859_1).toList())
        out.add(2) // Time format: 2 = milliseconds
        out.add(1) // Content type: 1 = lyrics
        out.add(0) // Empty descriptor null terminator

        fun addEntry(text: String, timeMs: Int) {
            out.addAll(text.toByteArray(StandardCharsets.UTF_8).toList())
            out.add(0) // null terminator for text
            out.add(((timeMs ushr 24) and 0xFF).toByte())
            out.add(((timeMs ushr 16) and 0xFF).toByte())
            out.add(((timeMs ushr 8) and 0xFF).toByte())
            out.add((timeMs and 0xFF).toByte())
        }

        addEntry("Line 1", 12340) // 00:12.34
        addEntry("Line 2", 15670) // 00:15.67

        val id3 = createId3v23Tag(listOf("SYLT" to out.toByteArray()))
        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(id3))

        assertNotNull("SYLT result should not be null", result)
        assertTrue(result!!.contains("[00:12.34]Line 1"))
        assertTrue(result.contains("[00:15.67]Line 2"))
    }

    @Test
    fun extractLyrics_id3v23_whenBothUsltAndSyltPresent_prefersSyltSyncedLyrics() {
        val usltData = createUsltPayload(3, "eng", "", "Unsynced plain lyrics")

        val syltPayload = mutableListOf<Byte>()
        syltPayload.add(3) // UTF-8
        syltPayload.addAll("eng".toByteArray(StandardCharsets.ISO_8859_1).toList())
        syltPayload.add(2) // Time format: 2 = milliseconds
        syltPayload.add(1) // Content type: 1 = lyrics
        syltPayload.add(0) // Empty descriptor null terminator
        // Entry: "Synced Line 1" at 5000ms ([00:05.00]Synced Line 1)
        syltPayload.addAll("Synced Line 1".toByteArray(StandardCharsets.UTF_8).toList())
        syltPayload.add(0)
        syltPayload.add(0); syltPayload.add(0); syltPayload.add(0x13.toByte()); syltPayload.add(0x88.toByte())

        // Tag contains USLT first, then SYLT
        val id3 = createId3v23Tag(listOf("USLT" to usltData, "SYLT" to syltPayload.toByteArray()))
        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(id3))

        assertTrue("Expected SYLT synced lyrics with timestamp, but got: $result", result?.contains("[00:05.00]Synced Line 1") == true)
    }

    @Test
    fun extractLyrics_flac_vorbisComment_syncedLyrics() {
        val flacData = createFlacWithVorbisComment(listOf("SYNCEDLYRICS" to "[00:01.00]Flac synced lyric"))
        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(flacData))
        assertEquals("[00:01.00]Flac synced lyric", result)
    }

    @Test
    fun extractLyrics_oggVorbis_comment() {
        val oggData = createOggVorbisWithComment(listOf("LYRICS" to "Ogg Vorbis embedded lyrics"))
        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(oggData))
        assertEquals("Ogg Vorbis embedded lyrics", result)
    }

    @Test
    fun extractLyrics_mp4_moovAfterMdat() {
        val mp4Data = createMp4WithLyrics("MP4 embedded lyrics in moov")
        val result = EmbeddedLyricsExtractor.extractLyrics(ByteArrayInputStream(mp4Data))
        assertEquals("MP4 embedded lyrics in moov", result)
    }

    private fun createVorbisCommentBlock(comments: List<Pair<String, String>>): ByteArray {
        val vendor = "Kana Music".toByteArray(StandardCharsets.UTF_8)
        var totalLen = 4 + vendor.size + 4
        val commentBytesList = comments.map { (k, v) ->
            "$k=$v".toByteArray(StandardCharsets.UTF_8)
        }
        for (c in commentBytesList) {
            totalLen += 4 + c.size
        }

        val bb = ByteBuffer.allocate(totalLen).order(ByteOrder.LITTLE_ENDIAN)
        bb.putInt(vendor.size)
        bb.put(vendor)
        bb.putInt(commentBytesList.size)
        for (c in commentBytesList) {
            bb.putInt(c.size)
            bb.put(c)
        }
        return bb.array()
    }

    private fun createFlacWithVorbisComment(comments: List<Pair<String, String>>): ByteArray {
        val vorbisBlock = createVorbisCommentBlock(comments)
        val out = mutableListOf<Byte>()
        // Magic "fLaC"
        out.addAll("fLaC".toByteArray(StandardCharsets.ISO_8859_1).toList())

        // Block header: type 4, isLast = 1 (0x84), 3-byte size
        out.add(0x84.toByte())
        val size = vorbisBlock.size
        out.add(((size ushr 16) and 0xFF).toByte())
        out.add(((size ushr 8) and 0xFF).toByte())
        out.add((size and 0xFF).toByte())
        out.addAll(vorbisBlock.toList())
        return out.toByteArray()
    }

    private fun createOggVorbisWithComment(comments: List<Pair<String, String>>): ByteArray {
        val vorbisBlock = createVorbisCommentBlock(comments)

        // Page 1: BOS Identification Header
        val identHeader = ByteArray(30)
        identHeader[0] = 1 // \u0001
        System.arraycopy("vorbis".toByteArray(StandardCharsets.ISO_8859_1), 0, identHeader, 1, 6)

        val out = mutableListOf<Byte>()
        // Helper to write an Ogg Page
        fun writeOggPage(headerType: Byte, seqNo: Int, payload: ByteArray) {
            out.addAll("OggS".toByteArray(StandardCharsets.ISO_8859_1).toList())
            out.add(0) // version
            out.add(headerType)
            // granule pos (8 bytes)
            repeat(8) { out.add(0) }
            // serial no
            out.add(1); out.add(2); out.add(3); out.add(4)
            // seq no
            out.add((seqNo and 0xFF).toByte())
            out.add(((seqNo ushr 8) and 0xFF).toByte())
            out.add(((seqNo ushr 16) and 0xFF).toByte())
            out.add(((seqNo ushr 24) and 0xFF).toByte())
            // checksum (4 bytes)
            repeat(4) { out.add(0) }

            // Segment table
            val segments = mutableListOf<Int>()
            var rem = payload.size
            while (rem >= 255) {
                segments.add(255)
                rem -= 255
            }
            segments.add(rem)

            out.add(segments.size.toByte())
            for (s in segments) {
                out.add(s.toByte())
            }
            out.addAll(payload.toList())
        }

        // Page 0: BOS
        writeOggPage(0x02, 0, identHeader)

        // Page 1: Comment Header (starts with \u0003vorbis)
        val commentPayload = ByteArray(7 + vorbisBlock.size)
        commentPayload[0] = 3
        System.arraycopy("vorbis".toByteArray(StandardCharsets.ISO_8859_1), 0, commentPayload, 1, 6)
        System.arraycopy(vorbisBlock, 0, commentPayload, 7, vorbisBlock.size)
        writeOggPage(0x00, 1, commentPayload)

        return out.toByteArray()
    }

    private fun createMp4WithLyrics(lyrics: String): ByteArray {
        val out = mutableListOf<Byte>()
        fun atom(type: String, data: ByteArray): ByteArray {
            val size = 8 + data.size
            val bb = ByteBuffer.allocate(size).order(ByteOrder.BIG_ENDIAN)
            bb.putInt(size)
            bb.put(type.toByteArray(StandardCharsets.ISO_8859_1))
            bb.put(data)
            return bb.array()
        }

        // 1. ftyp atom
        val ftyp = atom("ftyp", "M4A ".toByteArray(StandardCharsets.ISO_8859_1))
        out.addAll(ftyp.toList())

        // 2. Dummy mdat atom (simulating audio frames placed BEFORE moov)
        val mdatDummy = ByteArray(1024)
        val mdat = atom("mdat", mdatDummy)
        out.addAll(mdat.toList())

        // 3. moov atom containing udta -> meta -> ilst -> ©lyr -> data
        val textBytes = lyrics.toByteArray(StandardCharsets.UTF_8)
        val dataAtomPayload = ByteBuffer.allocate(8 + textBytes.size).order(ByteOrder.BIG_ENDIAN)
        dataAtomPayload.putInt(1) // type UTF-8
        dataAtomPayload.putInt(0) // locale
        dataAtomPayload.put(textBytes)
        val dataAtom = atom("data", dataAtomPayload.array())

        val lyrAtom = atom("©lyr", dataAtom)
        val ilstAtom = atom("ilst", lyrAtom)

        // meta atom has 4 bytes version/flags (0) followed by child atoms
        val metaPayload = ByteBuffer.allocate(4 + ilstAtom.size).order(ByteOrder.BIG_ENDIAN)
        metaPayload.putInt(0)
        metaPayload.put(ilstAtom)
        val metaAtom = atom("meta", metaPayload.array())

        val udtaAtom = atom("udta", metaAtom)
        val moovAtom = atom("moov", udtaAtom)
        out.addAll(moovAtom.toList())

        return out.toByteArray()
    }
}
