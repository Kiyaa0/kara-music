package com.kana.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight, high-performance Google Translate client for lyrics.
 * Automatically translates song lyrics line-by-line into Indonesian (or user target language)
 * with thread-safe in-memory caching and request concurrency throttling.
 */
object GoogleLyricsTranslator {

    private const val BASE_URL = "https://translate.googleapis.com/translate_a/single"
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"

    // In-memory line translation cache: "$targetLang:$text" -> translated text
    private val lineCache = ConcurrentHashMap<String, String>()

    // Limit simultaneous network requests to 6 to respect endpoints and avoid socket stalls
    private val requestSemaphore = Semaphore(6)

    /**
     * Translates a single line of text into the target language.
     * Returns cached translation if previously translated, or original text on failure.
     */
    suspend fun translateText(
        text: String,
        targetLang: String = "id"
    ): String = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return@withContext ""

        val cacheKey = "$targetLang:$trimmed"
        lineCache[cacheKey]?.let { return@withContext it }

        requestSemaphore.withPermit {
            try {
                val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
                val urlString = "$BASE_URL?client=gtx&sl=auto&tl=$targetLang&dt=t&q=$encodedQuery"
                val url = URL(urlString)

                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept", "*/*")
                }

                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val parsed = parseTranslationResponse(response)
                    if (parsed.isNotBlank()) {
                        lineCache[cacheKey] = parsed
                        return@withContext parsed
                    }
                }
            } catch (_: Exception) {
                // Return original text as fallback if network fails
            }
            return@withContext trimmed
        }
    }

    /**
     * Translates a full list of synced LyricLines into the target language concurrently.
     */
    suspend fun translateLines(
        lines: List<LyricLine>,
        targetLang: String = "id"
    ): List<LyricLine> = coroutineScope {
        lines.map { line ->
            async {
                val translated = if (line.text.isNotBlank()) {
                    translateText(line.text, targetLang)
                } else null
                line.copy(translation = translated)
            }
        }.awaitAll()
    }

    private fun parseTranslationResponse(rawJson: String): String {
        return try {
            val jsonArray = JSONArray(rawJson)
            val segments = jsonArray.optJSONArray(0) ?: return ""
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i)
                if (seg != null && seg.length() > 0) {
                    sb.append(seg.optString(0, ""))
                }
            }
            sb.toString().trim()
        } catch (_: Exception) {
            ""
        }
    }
}
