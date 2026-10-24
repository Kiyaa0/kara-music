package com.kana.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun formatMs_zeroMs_returnsZeroTime() {
        assertEquals("0:00", TimeFormat.formatMs(0L))
    }

    @Test
    fun formatMs_negativeMs_returnsZeroTime() {
        assertEquals("0:00", TimeFormat.formatMs(-5000L))
        assertEquals("0:00", TimeFormat.formatMs(-1L))
    }

    @Test
    fun formatMs_singleDigitSeconds_padsLeadingZero() {
        assertEquals("0:05", TimeFormat.formatMs(5_000L))
        assertEquals("0:09", TimeFormat.formatMs(9_999L))
    }

    @Test
    fun formatMs_multiDigitSeconds_formatsCorrectly() {
        assertEquals("0:45", TimeFormat.formatMs(45_000L))
        assertEquals("0:59", TimeFormat.formatMs(59_000L))
    }

    @Test
    fun formatMs_minutesAndSeconds_formatsCorrectly() {
        assertEquals("1:00", TimeFormat.formatMs(60_000L))
        assertEquals("1:05", TimeFormat.formatMs(65_000L))
        assertEquals("3:42", TimeFormat.formatMs(222_000L))
        assertEquals("10:30", TimeFormat.formatMs(630_000L))
    }

    @Test
    fun formatMs_longDuration_formatsHoursAsMinutes() {
        assertEquals("61:01", TimeFormat.formatMs(3_661_000L))
    }

    @Test
    fun formatMsRemaining_formatsWithMinusPrefix() {
        assertEquals("-0:00", TimeFormat.formatMsRemaining(0L))
        assertEquals("-1:15", TimeFormat.formatMsRemaining(75_000L))
        assertEquals("-4:02", TimeFormat.formatMsRemaining(242_000L))
    }
}
