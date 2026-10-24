package com.kana.library

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class MediaStoreRepository(private val context: Context) {

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _albums = MutableStateFlow<List<Album>>(emptyList())
    val albums: StateFlow<List<Album>> = _albums.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    suspend fun loadLibrary() = withContext(Dispatchers.IO) {
        _isLoading.value = true
        try {
            val loadedSongs = mutableListOf<Song>()
            val contentResolver: ContentResolver = context.contentResolver

            // 1. Map audioId -> genreName using MediaStore Audio.Genres table
            val genreMap = mutableMapOf<Long, String>()
            try {
                val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
                val genresProj = arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME)
                contentResolver.query(genresUri, genresProj, null, null, null)?.use { gCursor ->
                    val gIdCol = gCursor.getColumnIndex(MediaStore.Audio.Genres._ID)
                    val gNameCol = gCursor.getColumnIndex(MediaStore.Audio.Genres.NAME)
                    if (gIdCol >= 0 && gNameCol >= 0) {
                        while (gCursor.moveToNext()) {
                            val genreId = gCursor.getLong(gIdCol)
                            val genreName = gCursor.getString(gNameCol)
                            if (!genreName.isNullOrBlank()) {
                                val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                                val mProj = arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID)
                                contentResolver.query(membersUri, mProj, null, null, null)?.use { mCursor ->
                                    val aIdCol = mCursor.getColumnIndex(MediaStore.Audio.Genres.Members.AUDIO_ID)
                                    if (aIdCol >= 0) {
                                        while (mCursor.moveToNext()) {
                                            val audioId = mCursor.getLong(aIdCol)
                                            if (!genreMap.containsKey(audioId)) {
                                                genreMap[audioId] = genreName
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // Ignore genre provider exceptions on certain devices
            }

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
                MediaStore.Audio.Media.DATA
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

            contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                val genreIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Unknown"
                    val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                    val album = cursor.getString(albumColumn) ?: "Unknown Album"
                    val albumId = cursor.getLong(albumIdColumn)
                    val duration = cursor.getLong(durationColumn)

                    val pathIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else -1
                    val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                    val folder = when {
                        pathIdx >= 0 && !cursor.getString(pathIdx).isNullOrBlank() -> {
                            cursor.getString(pathIdx).trim('/').substringAfterLast('/')
                        }
                        dataIdx >= 0 && !cursor.getString(dataIdx).isNullOrBlank() -> {
                            val file = java.io.File(cursor.getString(dataIdx))
                            file.parentFile?.name ?: "Music"
                        }
                        else -> "Music"
                    }

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

                    // Resolve genre accurately
                    val mediaStoreGenre = if (genreIdx >= 0) cursor.getString(genreIdx)?.ifBlank { null } else null
                    val rawGenre = genreMap[id] ?: mediaStoreGenre
                    var resolvedGenre = GenreHelper.normalizeGenre(rawGenre)

                    if (resolvedGenre == "Unknown Genre") {
                        try {
                            val retriever = MediaMetadataRetriever()
                            retriever.setDataSource(context, contentUri)
                            val mmrGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                            retriever.release()
                            if (!mmrGenre.isNullOrBlank()) {
                                resolvedGenre = GenreHelper.normalizeGenre(mmrGenre)
                            }
                        } catch (e: Exception) {
                            // ignore metadata retriever error
                        }
                    }

                    if (resolvedGenre == "Unknown Genre") {
                        val folderLower = folder.lowercase()
                        val knownGenres = listOf("anime", "j-pop", "jpop", "k-pop", "kpop", "rock", "pop", "jazz", "metal", "lo-fi", "lofi", "soundtrack", "ost", "electronic", "edm", "classical", "acoustic")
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
                            folder = folder
                        )
                    )
                }
            }

            _songs.value = loadedSongs

            val loadedAlbums = loadedSongs.groupBy { it.albumId }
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

            _albums.value = loadedAlbums
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            _isLoading.value = false
        }
    }
}
