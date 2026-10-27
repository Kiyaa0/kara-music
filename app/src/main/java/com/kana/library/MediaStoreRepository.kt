package com.kana.library

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import com.kana.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class MediaStoreRepository(private val context: Context) {

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _albums = MutableStateFlow<List<Album>>(emptyList())
    val albums: StateFlow<List<Album>> = _albums.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var currentMinDurationSec = 0
    private var currentBlacklistedFolders = SettingsRepository.DEFAULT_BLACKLISTED_FOLDERS
    private var isFolderBlacklistActive = true

    init {
        loadCachedLibrary()
    }

    fun updateFilters(minDurationSec: Int, blacklistedFolders: Set<String>, isBlacklistActive: Boolean) {
        currentMinDurationSec = minDurationSec
        currentBlacklistedFolders = blacklistedFolders
        isFolderBlacklistActive = isBlacklistActive
        val filtered = applyFilters(_allSongs.value)
        _songs.value = filtered
        _albums.value = buildAlbums(filtered)
    }

    private fun applyFilters(rawList: List<Song>): List<Song> {
        return rawList.filter { song ->
            // 1. Min duration check
            if (currentMinDurationSec > 0 && song.durationMs < currentMinDurationSec * 1000L) {
                return@filter false
            }
            // 2. Blacklist folder check
            if (isFolderBlacklistActive && currentBlacklistedFolders.isNotEmpty()) {
                val fLower = song.folder.lowercase()
                val fpLower = song.folderPath.lowercase()
                for (blacklisted in currentBlacklistedFolders) {
                    val bLower = blacklisted.trim().lowercase()
                    if (bLower.isNotBlank() && (fLower == bLower || fpLower.contains(bLower))) {
                        return@filter false
                    }
                }
            }
            true
        }
    }

    fun updateSongMetadata(
        songId: Long,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        newYear: String,
        newGenre: String,
        newArtworkUri: Uri?
    ) {
        val updatedAll = _allSongs.value.map { s ->
            if (s.id == songId) {
                s.copy(
                    title = newTitle,
                    artist = newArtist,
                    album = newAlbum,
                    year = newYear,
                    genre = newGenre,
                    artworkUri = newArtworkUri ?: s.artworkUri
                )
            } else s
        }
        _allSongs.value = updatedAll
        val filtered = applyFilters(updatedAll)
        _songs.value = filtered
        _albums.value = buildAlbums(filtered)
        saveLibraryToCache(updatedAll)

        try {
            val target = updatedAll.find { it.id == songId }
            if (target != null && target.mediaUri.scheme == "content") {
                val values = android.content.ContentValues().apply {
                    put(MediaStore.Audio.Media.TITLE, newTitle)
                    put(MediaStore.Audio.Media.ARTIST, newArtist)
                    put(MediaStore.Audio.Media.ALBUM, newAlbum)
                    val y = newYear.toIntOrNull()
                    if (y != null && y > 0) {
                        put(MediaStore.Audio.Media.YEAR, y)
                    }
                }
                context.contentResolver.update(target.mediaUri, values, null, null)
            }
        } catch (_: Exception) {}
    }

    private fun loadCachedLibrary() {
        try {
            val file = File(context.filesDir, "library_cache.json")
            if (!file.exists()) return
            val text = file.readText()
            if (text.isBlank()) return
            val arr = JSONArray(text)
            val cachedSongs = ArrayList<Song>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getLong("id")
                val title = obj.getString("title")
                val artist = obj.getString("artist")
                val album = obj.getString("album")
                val albumId = obj.getLong("albumId")
                val durationMs = obj.getLong("durationMs")
                val mediaUriStr = obj.getString("mediaUri")
                val artworkUriStr = if (obj.has("artworkUri") && !obj.isNull("artworkUri")) obj.getString("artworkUri") else null
                val genre = obj.optString("genre", "All Genres")
                val folder = obj.optString("folder", "Music")
                val folderPath = obj.optString("folderPath", folder)
                val filePath = obj.optString("filePath", "")
                val year = obj.optString("year", "")

                val mediaUri = Uri.parse(mediaUriStr)
                val artworkUri = if (!artworkUriStr.isNullOrEmpty()) Uri.parse(artworkUriStr) else mediaUri

                cachedSongs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        durationMs = durationMs,
                        mediaUri = mediaUri,
                        artworkUri = artworkUri,
                        genre = genre,
                        folder = folder,
                        folderPath = folderPath,
                        filePath = filePath,
                        year = year
                    )
                )
            }
            if (cachedSongs.isNotEmpty()) {
                _allSongs.value = cachedSongs
                val filtered = applyFilters(cachedSongs)
                _songs.value = filtered
                _albums.value = buildAlbums(filtered)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveLibraryToCache(songs: List<Song>) {
        try {
            val file = File(context.filesDir, "library_cache.json")
            val arr = JSONArray()
            for (song in songs) {
                val obj = JSONObject()
                obj.put("id", song.id)
                obj.put("title", song.title)
                obj.put("artist", song.artist)
                obj.put("album", song.album)
                obj.put("albumId", song.albumId)
                obj.put("durationMs", song.durationMs)
                obj.put("mediaUri", song.mediaUri.toString())
                song.artworkUri?.let { obj.put("artworkUri", it.toString()) }
                obj.put("genre", song.genre)
                obj.put("folder", song.folder)
                obj.put("folderPath", song.folderPath)
                obj.put("filePath", song.filePath)
                obj.put("year", song.year)
                arr.put(obj)
            }
            file.writeText(arr.toString())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun buildAlbums(songs: List<Song>): List<Album> {
        return songs.groupBy { it.albumId }
            .map { (_, songList) ->
                val sortedSongs = songList.sortedBy { it.title }
                val topSong = sortedSongs.first()
                Album(
                    id = topSong.albumId,
                    title = topSong.album,
                    artist = topSong.artist,
                    songs = sortedSongs,
                    artworkUri = topSong.mediaUri
                )
            }
            .sortedBy { it.title }
    }

    suspend fun loadLibrary(forceScan: Boolean = false) = withContext(Dispatchers.IO) {
        if (!forceScan && _songs.value.isNotEmpty()) {
            return@withContext
        }
        _isLoading.value = true
        try {
            // Peta lagu yang sudah ada di library untuk pencarian O(1) super cepat
            val existingById = _songs.value.associateBy { it.id }
            val existingByUri = _songs.value.associateBy { it.mediaUri.toString() }

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val projectionList = mutableListOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATA,
                MediaStore.Audio.Media.YEAR
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                projectionList.add(MediaStore.Audio.Media.GENRE)
            }
            val projection = projectionList.toTypedArray()

            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
            val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

            val loadedSongs = mutableListOf<Song>()
            var hasNewSongs = false

            context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val yearIdx = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
                val pathIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val genreIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

                    // 1. Jika lagu sudah pernah ditambahkan: abaikan scanning ulang dan langsung pakai (O(1))
                    val existing = existingById[id] ?: existingByUri[contentUri.toString()]
                    if (existing != null) {
                        loadedSongs.add(existing)
                        continue
                    }

                    // 2. Jika ada lagu baru: langsung ekstraksi ringan dan tambahkan
                    hasNewSongs = true
                    val title = cursor.getString(titleColumn) ?: "Unknown"
                    val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                    val album = cursor.getString(albumColumn) ?: "Unknown Album"
                    val albumId = cursor.getLong(albumIdColumn)
                    val duration = cursor.getLong(durationColumn)
                    val filePath = if (dataIdx >= 0) cursor.getString(dataIdx) ?: "" else ""
                    val year = if (yearIdx >= 0) {
                        val y = cursor.getInt(yearIdx)
                        if (y > 0) y.toString() else ""
                    } else ""

                    val folderPath = when {
                        pathIdx >= 0 && !cursor.getString(pathIdx).isNullOrBlank() -> {
                            cursor.getString(pathIdx).trim('/')
                        }
                        filePath.isNotBlank() -> {
                            val parent = File(filePath).parentFile?.absolutePath ?: ""
                            if (parent.contains("/0/")) parent.substringAfter("/0/")
                            else parent.substringAfterLast("emulated/")
                        }
                        else -> "Music"
                    }
                    val folder = folderPath.substringAfterLast('/')

                    val mediaStoreGenre = if (genreIdx >= 0) cursor.getString(genreIdx)?.ifBlank { null } else null
                    var resolvedGenre = GenreHelper.normalizeGenre(mediaStoreGenre)

                    if (resolvedGenre == "Unknown Genre") {
                        val folderLower = folder.lowercase()
                        val knownGenres = listOf(
                            "anime", "j-pop", "jpop", "k-pop", "kpop", "rock", "pop", "jazz",
                            "metal", "lo-fi", "lofi", "soundtrack", "ost", "electronic", "edm",
                            "classical", "acoustic"
                        )
                        if (knownGenres.any { folderLower.contains(it) }) {
                            resolvedGenre = GenreHelper.normalizeGenre(folder)
                        }
                    }

                    loadedSongs.add(
                        Song(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = duration,
                            mediaUri = contentUri,
                            artworkUri = contentUri,
                            genre = resolvedGenre,
                            folder = folder,
                            folderPath = folderPath,
                            filePath = filePath,
                            year = year
                        )
                    )
                }
            }

            val hasChanges = hasNewSongs ||
                    loadedSongs.size != _allSongs.value.size ||
                    (loadedSongs.isNotEmpty() && _allSongs.value.isNotEmpty() && loadedSongs.first().id != _allSongs.value.first().id)

            _allSongs.value = loadedSongs
            val filtered = applyFilters(loadedSongs)
            if (hasChanges || _songs.value.isEmpty()) {
                _songs.value = filtered
                _albums.value = buildAlbums(filtered)
                saveLibraryToCache(loadedSongs)
            } else {
                _songs.value = filtered
                _albums.value = buildAlbums(filtered)
            }

            // Beri jeda singkat yang smooth agar gestur pull-to-refresh terasa responsif dan natural
            if (forceScan) {
                kotlinx.coroutines.delay(250)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            _isLoading.value = false
        }
    }
}
