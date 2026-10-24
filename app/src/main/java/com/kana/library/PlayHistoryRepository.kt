package com.kana.library

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class PlayHistoryRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("kana_history", Context.MODE_PRIVATE)

    private val _recentlyPlayedUris = MutableStateFlow<List<String>>(emptyList())
    val recentlyPlayedUris: StateFlow<List<String>> = _recentlyPlayedUris.asStateFlow()

    private val _playCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val playCounts: StateFlow<Map<String, Int>> = _playCounts.asStateFlow()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        val recentRaw = prefs.getString("recently_played", "[]") ?: "[]"
        val countsRaw = prefs.getString("play_counts", "{}") ?: "{}"
        try {
            val rArr = JSONArray(recentRaw)
            val rList = mutableListOf<String>()
            for (i in 0 until rArr.length()) {
                rList.add(rArr.getString(i))
            }
            _recentlyPlayedUris.value = rList

            val cObj = JSONObject(countsRaw)
            val cMap = mutableMapOf<String, Int>()
            val keys = cObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                cMap[key] = cObj.getInt(key)
            }
            _playCounts.value = cMap
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun recordPlay(songUri: String) {
        val currentRecents = _recentlyPlayedUris.value.toMutableList()
        currentRecents.remove(songUri)
        currentRecents.add(0, songUri)
        val trimmedRecents = currentRecents.take(50)
        _recentlyPlayedUris.value = trimmedRecents

        val currentCounts = _playCounts.value.toMutableMap()
        currentCounts[songUri] = (currentCounts[songUri] ?: 0) + 1
        _playCounts.value = currentCounts

        // Persist
        val rArr = JSONArray()
        trimmedRecents.forEach { rArr.put(it) }

        val cObj = JSONObject()
        currentCounts.forEach { (k, v) -> cObj.put(k, v) }

        prefs.edit()
            .putString("recently_played", rArr.toString())
            .putString("play_counts", cObj.toString())
            .apply()
    }
}
