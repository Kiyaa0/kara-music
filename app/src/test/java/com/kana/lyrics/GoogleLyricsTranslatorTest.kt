package com.kana.lyrics

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GoogleLyricsTranslatorTest {

    @Test
    fun testLyricLineTranslationProperty() {
        val line = LyricLine(
            timestampMs = 15000L,
            text = "ひみつの小学生",
            translation = "Murid SD Rahasia"
        )

        assertEquals(15000L, line.timestampMs)
        assertEquals("ひみつの小学生", line.text)
        assertEquals("Murid SD Rahasia", line.translation)
    }

    @Test
    fun testBlankLineTranslationHandling() = runBlocking {
        val blankLine = LyricLine(timestampMs = 0L, text = "   ")
        val result = GoogleLyricsTranslator.translateLines(listOf(blankLine))

        assertEquals(1, result.size)
        assertEquals(null, result[0].translation)
    }
}
