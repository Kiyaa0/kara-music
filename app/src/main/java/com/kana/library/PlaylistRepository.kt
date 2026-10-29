package com.kana.library

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CustomPlaylist(
    val id: String,
    val name: String,
    val songUris: List<String> = emptyList()
)

class PlaylistRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("kana_playlists", Context.MODE_PRIVATE)
    private val _playlists = MutableStateFlow<List<CustomPlaylist>>(emptyList())
    val playlists: StateFlow<List<CustomPlaylist>> = _playlists.asStateFlow()

    private val _lastPlayedPlaylistId = MutableStateFlow<String?>(prefs.getString("last_played_playlist_id", null))
    val lastPlayedPlaylistId: StateFlow<String?> = _lastPlayedPlaylistId.asStateFlow()

    init {
        loadPlaylists()
    }

    private fun loadPlaylists() {
        val raw = prefs.getString("custom_playlists", "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            val list = mutableListOf<CustomPlaylist>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val name = obj.getString("name")
                val songUrisArr = obj.optJSONArray("songUris") ?: JSONArray()
                val songUris = mutableListOf<String>()
                for (j in 0 until songUrisArr.length()) {
                    songUris.add(songUrisArr.getString(j))
                }
                list.add(CustomPlaylist(id, name, songUris))
            }
            _playlists.value = list
        } catch (e: Exception) {
            e.printStackTrace()
            _playlists.value = emptyList()
        }
    }

    private fun savePlaylists(list: List<CustomPlaylist>) {
        val arr = JSONArray()
        for (pl in list) {
            val obj = JSONObject()
            obj.put("id", pl.id)
            obj.put("name", pl.name)
            val songsArr = JSONArray()
            for (uri in pl.songUris) {
                songsArr.put(uri)
            }
            obj.put("songUris", songsArr)
            arr.put(obj)
        }
        prefs.edit().putString("custom_playlists", arr.toString()).apply()
        _playlists.value = list
    }

    fun createPlaylist(name: String): CustomPlaylist {
        val newPl = CustomPlaylist(
            id = UUID.randomUUID().toString(),
            name = name.ifBlank { "My Playlist" },
            songUris = emptyList()
        )
        val updated = _playlists.value + newPl
        savePlaylists(updated)
        return newPl
    }

    fun deletePlaylist(id: String) {
        val updated = _playlists.value.filterNot { it.id == id }
        savePlaylists(updated)
        if (_lastPlayedPlaylistId.value == id) {
            setLastPlayedPlaylistId(null)
        }
    }

    fun setLastPlayedPlaylistId(id: String?) {
        prefs.edit().putString("last_played_playlist_id", id).apply()
        _lastPlayedPlaylistId.value = id
    }

    fun addSongToPlaylist(playlistId: String, songUri: String) {
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId && !pl.songUris.contains(songUri)) {
                pl.copy(songUris = pl.songUris + songUri)
            } else pl
        }
        savePlaylists(updated)
    }

    fun removeSongFromPlaylist(playlistId: String, songUri: String) {
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                pl.copy(songUris = pl.songUris.filterNot { it == songUri })
            } else pl
        }
        savePlaylists(updated)
    }

    fun addSongsToPlaylist(playlistId: String, songUris: List<String>) {
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                val newUris = pl.songUris.toMutableList()
                for (u in songUris) {
                    if (!newUris.contains(u)) {
                        newUris.add(u)
                    }
                }
                pl.copy(songUris = newUris)
            } else pl
        }
        savePlaylists(updated)
    }

    fun removeSongsFromPlaylist(playlistId: String, songUris: List<String>) {
        val uriSet = songUris.toSet()
        val updated = _playlists.value.map { pl ->
            if (pl.id == playlistId) {
                pl.copy(songUris = pl.songUris.filterNot { uriSet.contains(it) })
            } else pl
        }
        savePlaylists(updated)
    }
}
