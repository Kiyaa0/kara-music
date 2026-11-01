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

data class TranslationWithRomaji(
    val translatedText: String,
    val romaji: String?
)

/**
 * Lightweight, high-performance Google Translate client for lyrics.
 * Automatically translates song lyrics line-by-line into Indonesian (or user target language)
 * and extracts accurate Google Romanization (Romaji / Pinyin) including full Kanji readings.
 */
object GoogleLyricsTranslator {

    private const val BASE_URL = "https://translate.googleapis.com/translate_a/single"
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36"

    // In-memory line translation cache: "$targetLang:$text" -> translated text
    private val lineCache = ConcurrentHashMap<String, String>()

    // In-memory romaji transliteration cache: text -> romaji
    private val romajiCache = ConcurrentHashMap<String, String>()

    // Limit simultaneous network requests to 6 to respect endpoints and avoid socket stalls
    private val requestSemaphore = Semaphore(6)

    /**
     * Translates a single line of text and simultaneously extracts its Romanization (Romaji).
     */
    suspend fun translateTextWithRomaji(
        text: String,
        targetLang: String = "id"
    ): TranslationWithRomaji = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return@withContext TranslationWithRomaji("", null)

        val cacheKey = "$targetLang:$trimmed"
        val cachedTranslation = lineCache[cacheKey]
        val cachedRomaji = romajiCache[trimmed]

        if (cachedTranslation != null && cachedRomaji != null) {
            return@withContext TranslationWithRomaji(cachedTranslation, cachedRomaji)
        }

        requestSemaphore.withPermit {
            try {
                val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
                // dt=t (translation) & dt=rm (source/target romanization)
                val urlString = "$BASE_URL?client=gtx&sl=auto&tl=$targetLang&dt=t&dt=rm&q=$encodedQuery"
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
                    if (parsed.translatedText.isNotBlank()) {
                        lineCache[cacheKey] = parsed.translatedText
                    }
                    if (!parsed.romaji.isNullOrBlank()) {
                        romajiCache[trimmed] = parsed.romaji
                    }
                    return@withContext parsed
                }
            } catch (_: Exception) {
                // Network unavailable or failed
            }
            return@withContext TranslationWithRomaji(
                translatedText = cachedTranslation ?: "",
                romaji = cachedRomaji ?: RomajiConverter.toRomaji(trimmed).takeIf { it != trimmed }
            )
        }
    }

    /**
     * Translates a single line of text into the target language.
     */
    suspend fun translateText(
        text: String,
        targetLang: String = "id"
    ): String {
        return translateTextWithRomaji(text, targetLang).translatedText
    }

    /**
     * Gets Romanization (Romaji) from Google Translate for the given text.
     */
    suspend fun getRomaji(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return null
        romajiCache[trimmed]?.let { return it }
        val result = translateTextWithRomaji(trimmed, "en")
        return result.romaji ?: RomajiConverter.toRomaji(trimmed).takeIf { it != trimmed }
    }

    /**
     * Translates a full list of synced LyricLines into the target language concurrently,
     * populating both Indonesian translation and accurate Google Romaji.
     * Automatically falls back to offline Hepburn Romaji when disconnected.
     */
    suspend fun translateLines(
        lines: List<LyricLine>,
        targetLang: String = "id"
    ): List<LyricLine> = coroutineScope {
        lines.map { line ->
            async {
                val trimmed = line.text.trim()
                if (trimmed.isNotBlank()) {
                    val result = translateTextWithRomaji(trimmed, targetLang)
                    val offlineRomaji = RomajiConverter.toRomaji(trimmed).takeIf { it != trimmed }
                    line.copy(
                        translation = result.translatedText.takeIf { it.isNotBlank() },
                        romaji = result.romaji?.takeIf { it.isNotBlank() } ?: line.romaji ?: offlineRomaji
                    )
                } else {
                    line
                }
            }
        }.awaitAll()
    }

    private fun parseTranslationResponse(rawJson: String): TranslationWithRomaji {
        return try {
            val jsonArray = JSONArray(rawJson)
            val segments = jsonArray.optJSONArray(0) ?: return TranslationWithRomaji("", null)
            val translatedSb = StringBuilder()
            var romaji: String? = null

            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i) ?: continue
                if (!seg.isNull(0)) {
                    translatedSb.append(seg.optString(0, ""))
                } else if (seg.length() > 3 && !seg.isNull(3)) {
                    val r = seg.optString(3, "").trim()
                    if (r.isNotBlank()) romaji = r
                } else if (seg.length() > 2 && !seg.isNull(2)) {
                    val r = seg.optString(2, "").trim()
                    if (r.isNotBlank() && romaji == null) romaji = r
                }
            }
            TranslationWithRomaji(
                translatedText = translatedSb.toString().trim(),
                romaji = romaji
            )
        } catch (_: Exception) {
            TranslationWithRomaji("", null)
        }
    }
}
