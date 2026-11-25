package com.kana.lyrics

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.kana.library.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.Locale

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data object NoSong : LyricsUiState
    data class Success(val lyrics: LyricsData) : LyricsUiState
    data class Error(val message: String) : LyricsUiState
}

class LyricsRepository(private val context: Context) {

    private val _lyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Idle)
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val cacheDir = File(context.cacheDir, "lyrics").apply { mkdirs() }
    private var currentSongKey: String? = null

    /**
     * Loads lyrics for the currently playing song from cache, local file, or LRCLIB.
     */
    suspend fun loadLyricsForSong(
        song: Song?,
        title: String?,
        artist: String?,
        durationMs: Long = 0L,
        forceRefresh: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val effectiveTitle = title ?: song?.title
        val effectiveArtist = artist ?: song?.artist ?: ""

        if (effectiveTitle.isNullOrBlank() || (song == null && title.isNullOrBlank())) {
            _lyricsState.value = LyricsUiState.NoSong
            return@withContext
        }

        // Antisipasi bila file audio lokal sudah dihapus atau tidak ditemukan di disk
        if (song != null && !song.filePath.isNullOrBlank()) {
            val audioFile = File(song.filePath)
            if (!audioFile.exists() && (song.mediaUri.scheme == "file" || song.filePath.startsWith("/"))) {
                _lyricsState.value = LyricsUiState.Error("File lagu tidak ditemukan di penyimpanan perangkat")
                return@withContext
            }
        }

        val songKey = buildCacheKey(effectiveTitle, effectiveArtist)
        if (!forceRefresh && songKey == currentSongKey && _lyricsState.value is LyricsUiState.Success) {
            return@withContext
        }

        currentSongKey = songKey
        _lyricsState.value = LyricsUiState.Loading

        // 1. Check disk cache
        if (!forceRefresh) {
            val cached = loadFromDiskCache(songKey)
            if (cached != null) {
                _lyricsState.value = LyricsUiState.Success(enrichWithCachedTranslation(cached, songKey))
                return@withContext
            }
        }

        // 2. Check local .lrc file next to audio file
        val localLrc = findLocalLrc(song)
        if (localLrc != null) {
            val parsed = LrcParser.parse(localLrc, LyricsSource.LOCAL_LRC).copy(
                trackName = effectiveTitle,
                artistName = effectiveArtist
            )
            saveToDiskCache(songKey, localLrc, isSynced = parsed.isSynced)
            _lyricsState.value = LyricsUiState.Success(enrichWithCachedTranslation(parsed, songKey))
            return@withContext
        }

        // 3. Check embedded lyrics via EmbeddedLyricsExtractor
        val embedded = extractEmbeddedLyrics(song)
        if (!embedded.isNullOrBlank()) {
            val parsed = LrcParser.parse(embedded, LyricsSource.EMBEDDED).copy(
                trackName = effectiveTitle,
                artistName = effectiveArtist
            )
            saveToDiskCache(songKey, embedded, isSynced = parsed.isSynced)
            _lyricsState.value = LyricsUiState.Success(enrichWithCachedTranslation(parsed, songKey))
            return@withContext
        }

        // 4. Fetch online from LRCLIB
        try {
            val onlineLyrics = fetchFromLrclib(
                title = effectiveTitle,
                artist = effectiveArtist,
                album = song?.album,
                durationSeconds = (durationMs / 1000).toInt()
            )

            if (onlineLyrics != null) {
                val rawContent = if (onlineLyrics.isSynced) {
                    onlineLyrics.lines.joinToString("\n") { line ->
                        val min = line.timestampMs / 60000
                        val sec = (line.timestampMs % 60000) / 1000
                        val ms = (line.timestampMs % 1000) / 10
                        String.format(Locale.US, "[%02d:%02d.%02d]%s", min, sec, ms, line.text)
                    }
                } else {
                    onlineLyrics.plainLyrics ?: ""
                }
                saveToDiskCache(songKey, rawContent, isSynced = onlineLyrics.isSynced)
                _lyricsState.value = LyricsUiState.Success(enrichWithCachedTranslation(onlineLyrics, songKey))
            } else {
                _lyricsState.value = LyricsUiState.Error("Lyrics not found on LRCLIB or locally")
            }
        } catch (e: Exception) {
            _lyricsState.value = LyricsUiState.Error("Network error: ${e.localizedMessage ?: "Failed to connect"}")
        }
    }

    /**
     * Search LRCLIB manually with custom keywords.
     */
    suspend fun searchOnline(query: String): List<LyricsSearchResult> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        try {
            val encodedQuery = URLEncoder.encode(query.trim(), "UTF-8")
            val url = URL("https://lrclib.net/api/search?q=$encodedQuery")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "KanaMusic/1.0 (https://github.com/Kiyaa0/kara-music)")
            }

            if (connection.responseCode in 200..299) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(responseText)
                val results = mutableListOf<LyricsSearchResult>()
                for (i in 0 until jsonArray.length().coerceAtMost(25)) {
                    val item = jsonArray.getJSONObject(i)
                    val synced = item.optString("syncedLyrics").takeIf { it.isNotBlank() }
                    val plain = item.optString("plainLyrics").takeIf { it.isNotBlank() }
                    if (synced != null || plain != null) {
                        results.add(
                            LyricsSearchResult(
                                id = item.optLong("id"),
                                trackName = item.optString("trackName"),
                                artistName = item.optString("artistName"),
                                albumName = item.optString("albumName").takeIf { it.isNotBlank() },
                                durationSeconds = item.optInt("duration"),
                                isSynced = synced != null,
                                syncedLyrics = synced,
                                plainLyrics = plain
                            )
                        )
                    }
                }
                return@withContext results
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        emptyList()
    }

    /**
     * Applies a chosen search result as active lyrics and caches it.
     */
    suspend fun applySearchResult(result: LyricsSearchResult) = withContext(Dispatchers.IO) {
        val raw = result.syncedLyrics ?: result.plainLyrics ?: return@withContext
        val parsed = LrcParser.parse(
            raw,
            if (result.isSynced) LyricsSource.LRCLIB_SYNCED else LyricsSource.LRCLIB_PLAIN
        ).copy(
            trackName = result.trackName,
            artistName = result.artistName
        )
        currentSongKey?.let { key ->
            saveToDiskCache(key, raw, isSynced = parsed.isSynced)
            clearTranslationCacheForKey(key)
        }
        _lyricsState.value = LyricsUiState.Success(parsed)
    }

    /**
     * Shifts the current lyrics time offset in milliseconds.
     */
    fun adjustOffset(deltaMs: Long) {
        val current = _lyricsState.value
        if (current is LyricsUiState.Success) {
            val newOffset = current.lyrics.timeOffsetMs + deltaMs
            _lyricsState.value = LyricsUiState.Success(current.lyrics.copy(timeOffsetMs = newOffset))
        }
    }

    /**
     * Imports an external .LRC file picked by the user, parses it, and caches it for current track.
     */
    suspend fun importExternalLrcFromUri(uri: Uri, song: Song?): Boolean = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().readText()
            }
            if (!content.isNullOrBlank()) {
                val parsed = LrcParser.parse(content, LyricsSource.LOCAL_LRC).copy(
                    trackName = song?.title ?: "Track",
                    artistName = song?.artist ?: ""
                )
                currentSongKey?.let { key ->
                    saveToDiskCache(key, content, isSynced = parsed.isSynced)
                    clearTranslationCacheForKey(key)
                }
                _lyricsState.value = LyricsUiState.Success(parsed)
                return@withContext true
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        false
    }

    private fun findLocalLrc(song: Song?): String? {
        if (song == null) return null
        val uri = song.mediaUri

        // Query file system path via MediaStore or song model
        var filePath: String? = song.filePath.takeIf { it.isNotBlank() }
        if (filePath == null) {
            if (uri.scheme == "content") {
                try {
                    val proj = arrayOf(MediaStore.Audio.Media.DATA)
                    context.contentResolver.query(uri, proj, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                            if (idx != -1) {
                                filePath = cursor.getString(idx)
                            }
                        }
                    }
                } catch (_: Exception) {}
            } else if (uri.scheme == "file") {
                filePath = uri.path
            }
        }

        if (filePath != null) {
            val audioFile = File(filePath)
            // 1. Same name with .lrc extension: e.g. Song.mp3 -> Song.lrc
            val directLrc = File(filePath.substringBeforeLast('.') + ".lrc")
            if (directLrc.exists() && directLrc.canRead()) {
                return try { directLrc.readText() } catch (_: Exception) { null }
            }

            // 2. In same folder, file ending in .lrc with matching title
            val parentDir = audioFile.parentFile
            if (parentDir != null && parentDir.isDirectory) {
                val cleanTitle = sanitizeForSearch(song.title)
                val matches = parentDir.listFiles { f ->
                    f.isFile && f.name.endsWith(".lrc", ignoreCase = true) &&
                        sanitizeForSearch(f.nameWithoutExtension).contains(cleanTitle, ignoreCase = true)
                }
                if (!matches.isNullOrEmpty()) {
                    return try { matches[0].readText() } catch (_: Exception) { null }
                }
            }
        }
        return null
    }

    private fun extractEmbeddedLyrics(song: Song?): String? {
        if (song == null) return null
        return EmbeddedLyricsExtractor.extractLyrics(context, song.mediaUri, song.filePath)
    }

    private fun fetchFromLrclib(
        title: String,
        artist: String,
        album: String?,
        durationSeconds: Int
    ): LyricsData? {
        val cleanTitle = sanitizeForSearch(title)
        val cleanArtist = sanitizeForSearch(artist)

        // Attempt 1: Exact GET endpoint
        try {
            val queryParams = StringBuilder("track_name=${URLEncoder.encode(cleanTitle, "UTF-8")}&artist_name=${URLEncoder.encode(cleanArtist, "UTF-8")}")
            if (!album.isNullOrBlank()) {
                queryParams.append("&album_name=${URLEncoder.encode(album.trim(), "UTF-8")}")
            }
            if (durationSeconds > 0) {
                queryParams.append("&duration=$durationSeconds")
            }

            val url = URL("https://lrclib.net/api/get?$queryParams")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "KanaMusic/1.0 (https://github.com/Kiyaa0/kara-music)")
            }

            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseText)
                val syncedLyrics = json.optString("syncedLyrics").takeIf { it.isNotBlank() }
                val plainLyrics = json.optString("plainLyrics").takeIf { it.isNotBlank() }

                if (syncedLyrics != null) {
                    return LrcParser.parse(syncedLyrics, LyricsSource.LRCLIB_SYNCED).copy(
                        trackName = title,
                        artistName = artist
                    )
                } else if (plainLyrics != null) {
                    return LyricsData(
                        isSynced = false,
                        lines = emptyList(),
                        plainLyrics = plainLyrics,
                        source = LyricsSource.LRCLIB_PLAIN,
                        trackName = title,
                        artistName = artist
                    )
                }
            }
        } catch (_: Exception) {}

        // Attempt 2: Search endpoint fallback
        try {
            val searchParam = URLEncoder.encode("$cleanArtist $cleanTitle", "UTF-8")
            val url = URL("https://lrclib.net/api/search?q=$searchParam")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("User-Agent", "KanaMusic/1.0 (https://github.com/Kiyaa0/kara-music)")
            }

            if (conn.responseCode in 200..299) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                val array = JSONArray(responseText)

                var bestPlain: String? = null
                for (i in 0 until array.length().coerceAtMost(10)) {
                    val item = array.getJSONObject(i)
                    val synced = item.optString("syncedLyrics").takeIf { it.isNotBlank() }
                    val plain = item.optString("plainLyrics").takeIf { it.isNotBlank() }

                    if (synced != null) {
                        return LrcParser.parse(synced, LyricsSource.LRCLIB_SYNCED).copy(
                            trackName = title,
                            artistName = artist
                        )
                    }
                    if (bestPlain == null && plain != null) {
                        bestPlain = plain
                    }
                }

                if (bestPlain != null) {
                    return LyricsData(
                        isSynced = false,
                        lines = emptyList(),
                        plainLyrics = bestPlain,
                        source = LyricsSource.LRCLIB_PLAIN,
                        trackName = title,
                        artistName = artist
                    )
                }
            }
        } catch (_: Exception) {}

        return null
    }

    private fun loadFromDiskCache(key: String): LyricsData? {
        val file = File(cacheDir, "$key.lrc")
        if (file.exists() && file.canRead()) {
            return try {
                val content = file.readText()
                LrcParser.parse(content, LyricsSource.LRCLIB_SYNCED)
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    private fun saveToDiskCache(key: String, rawContent: String, isSynced: Boolean) {
        try {
            val file = File(cacheDir, "$key.lrc")
            file.writeText(rawContent)
        } catch (_: Exception) {}
    }

    fun clearDiskCache() {
        try {
            cacheDir.listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {}
    }

    private fun buildCacheKey(title: String, artist: String): String {
        val clean = "${sanitizeForSearch(artist)}_${sanitizeForSearch(title)}"
        val md = MessageDigest.getInstance("MD5")
        val bytes = md.digest(clean.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sanitizeForSearch(text: String): String {
        return text
            .replace(Regex("\\(.*?(remaster|official|video|bonus|explicit|feat\\.|ft\\.).*?\\)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\[.*?(remaster|official|video|bonus|explicit|feat\\.|ft\\.).*?\\]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[_\\-]+"), " ")
            .trim()
    }

    /**
     * Translates currently loaded lyrics to Indonesian (or target language) using Google Translate.
     * Caches result to disk so subsequent requests for the same track are instant and offline-ready.
     */
    suspend fun translateCurrentLyrics(targetLang: String = "id"): Boolean = withContext(Dispatchers.IO) {
        val current = _lyricsState.value
        if (current !is LyricsUiState.Success) return@withContext false
        val data = current.lyrics
        val songKey = currentSongKey ?: return@withContext false

        // 1. Check if translation exists in disk cache
        val cached = loadTranslationFromDisk(songKey, targetLang, data)
        if (cached != null) {
            _lyricsState.value = LyricsUiState.Success(cached)
            return@withContext true
        }

        // 2. Perform translation via Google Translate
        val translatedLines = if (data.isSynced && data.lines.isNotEmpty()) {
            GoogleLyricsTranslator.translateLines(data.lines, targetLang)
        } else {
            emptyList()
        }

        val translatedPlain = if (!data.isSynced && !data.plainLyrics.isNullOrBlank()) {
            GoogleLyricsTranslator.translateText(data.plainLyrics, targetLang).takeIf { it.isNotBlank() }
        } else null

        val updatedData = data.copy(
            lines = translatedLines,
            translatedPlainLyrics = translatedPlain
        )

        val hasAnyTranslation = translatedLines.any { !it.translation.isNullOrBlank() } || !translatedPlain.isNullOrBlank()
        if (hasAnyTranslation) {
            // 3. Save to disk cache only when actual translation succeeded
            saveTranslationToDisk(songKey, targetLang, updatedData)
            _lyricsState.value = LyricsUiState.Success(updatedData)
            true
        } else {
            // If offline, still provide offline Romaji fallback without corrupting translation cache
            if (translatedLines.any { !it.romaji.isNullOrBlank() }) {
                _lyricsState.value = LyricsUiState.Success(updatedData)
            }
            false
        }
    }

    private fun clearTranslationCacheForKey(songKey: String) {
        try {
            cacheDir.listFiles { f -> f.name.startsWith("tr_") && f.name.endsWith("_${songKey}.json") }
                ?.forEach { it.delete() }
        } catch (_: Exception) {}
    }

    private fun enrichWithCachedTranslation(data: LyricsData, songKey: String, targetLang: String = "id"): LyricsData {
        val cached = loadTranslationFromDisk(songKey, targetLang, data)
        return cached ?: data
    }

    private fun saveTranslationToDisk(songKey: String, targetLang: String, data: LyricsData) {
        try {
            val file = File(cacheDir, "tr_${targetLang}_${songKey}.json")
            val json = JSONObject().apply {
                put("songKey", songKey)
                put("targetLang", targetLang)
                if (!data.translatedPlainLyrics.isNullOrBlank()) {
                    put("translatedPlainLyrics", data.translatedPlainLyrics)
                }
                val arr = JSONArray()
                data.lines.forEach { line ->
                    val obj = JSONObject().apply {
                        put("timestampMs", line.timestampMs)
                        put("text", line.text)
                        put("translation", line.translation ?: "")
                        put("romaji", line.romaji ?: "")
                    }
                    arr.put(obj)
                }
                put("lines", arr)
            }
            file.writeText(json.toString())
        } catch (_: Exception) {}
    }

    private fun loadTranslationFromDisk(songKey: String, targetLang: String, original: LyricsData): LyricsData? {
        try {
            val file = File(cacheDir, "tr_${targetLang}_${songKey}.json")
            if (!file.exists() || !file.canRead()) return null
            val json = JSONObject(file.readText())
            val arr = json.optJSONArray("lines") ?: return null
            val translatedLines = mutableListOf<LyricLine>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                translatedLines.add(
                    LyricLine(
                        timestampMs = obj.getLong("timestampMs"),
                        text = obj.getString("text"),
                        translation = obj.optString("translation").takeIf { it.isNotBlank() },
                        romaji = obj.optString("romaji").takeIf { it.isNotBlank() }
                    )
                )
            }
            val translatedPlain = json.optString("translatedPlainLyrics").takeIf { it.isNotBlank() }
                ?: json.optString("plainLyrics").takeIf { it.isNotBlank() && it != original.plainLyrics }
            return original.copy(lines = translatedLines, translatedPlainLyrics = translatedPlain)
        } catch (_: Exception) {
            return null
        }
    }
}
