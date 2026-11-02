package com.kana.lyrics

import java.util.regex.Pattern

object LrcParser {

    private val TIME_TAG_PATTERN = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?\\]")
    private val OFFSET_TAG_PATTERN = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\]", Pattern.CASE_INSENSITIVE)

    /**
     * Parses LRC string content into structured [LyricsData].
     */
    fun parse(lrcContent: String, source: LyricsSource = LyricsSource.NONE): LyricsData {
        if (lrcContent.isBlank()) {
            return LyricsData(isSynced = false, lines = emptyList(), plainLyrics = null, source = source)
        }

        val lines = lrcContent.lines()
        val parsedLines = mutableListOf<LyricLine>()
        var globalOffsetMs = 0L

        // Check for [offset: +/-ms] tag
        for (line in lines) {
            val offsetMatcher = OFFSET_TAG_PATTERN.matcher(line)
            if (offsetMatcher.find()) {
                globalOffsetMs = offsetMatcher.group(1)?.toLongOrNull() ?: 0L
                break
            }
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            // Skip header metadata tags like [ti:], [ar:], [al:], [by:], [offset:]
            if (trimmed.startsWith("[ti:") || trimmed.startsWith("[ar:") ||
                trimmed.startsWith("[al:") || trimmed.startsWith("[by:") ||
                trimmed.startsWith("[offset:") || trimmed.startsWith("[re:") ||
                trimmed.startsWith("[ve:")
            ) {
                continue
            }

            val matcher = TIME_TAG_PATTERN.matcher(trimmed)
            val timestamps = mutableListOf<Long>()

            var lastEnd = 0
            while (matcher.find()) {
                val minutes = matcher.group(1)?.toIntOrNull() ?: 0
                val seconds = matcher.group(2)?.toIntOrNull() ?: 0
                val subSecondsStr = matcher.group(3)

                val millis = when {
                    subSecondsStr == null -> 0L
                    subSecondsStr.length == 1 -> subSecondsStr.toLong() * 100L
                    subSecondsStr.length == 2 -> subSecondsStr.toLong() * 10L
                    else -> subSecondsStr.take(3).toLong()
                }

                val totalMs = (minutes * 60L * 1000L) + (seconds * 1000L) + millis + globalOffsetMs
                timestamps.add(totalMs.coerceAtLeast(0L))
                lastEnd = matcher.end()
            }

            if (timestamps.isNotEmpty()) {
                val text = trimmed.substring(lastEnd).trim()
                for (ts in timestamps) {
                    parsedLines.add(LyricLine(timestampMs = ts, text = text))
                }
            }
        }

        if (parsedLines.isEmpty()) {
            // It's plain/unsynced lyrics
            val cleanPlain = lines
                .filterNot { it.trim().startsWith('[') && it.trim().endsWith(']') }
                .joinToString("\n")
                .trim()

            return LyricsData(
                isSynced = false,
                lines = emptyList(),
                plainLyrics = if (cleanPlain.isNotBlank()) cleanPlain else lrcContent.trim(),
                source = if (source == LyricsSource.LRCLIB_SYNCED) LyricsSource.LRCLIB_PLAIN else source
            )
        }

        // Sort chronologically by timestamp
        val sortedLines = parsedLines.sortedBy { it.timestampMs }

        // Drop any leading blank lines before the first line with actual text
        val firstNonBlankIdx = sortedLines.indexOfFirst { it.text.isNotBlank() }
        val cleanLines = if (firstNonBlankIdx > 0) {
            sortedLines.drop(firstNonBlankIdx)
        } else sortedLines

        return LyricsData(
            isSynced = true,
            lines = cleanLines,
            plainLyrics = cleanLines.joinToString("\n") { it.text },
            source = source
        )
    }
}
