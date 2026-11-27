package com.kana.audio.dsp

import android.content.Context
import android.content.SharedPreferences

class EqRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): EqPersistentStoreData {
        val raw = prefs.getString(KEY_STORE_JSON, null) ?: return EqPersistentStoreData()
        return EqBackupSerializer.fromJson(raw).getOrElse { EqPersistentStoreData() }
    }

    fun save(data: EqPersistentStoreData) {
        prefs.edit()
            .putString(KEY_STORE_JSON, EqBackupSerializer.toJson(data))
            .apply()
    }

    fun exportJson(data: EqPersistentStoreData): String = EqBackupSerializer.toJson(data)

    fun parseBackupJson(jsonText: String): Result<EqPersistentStoreData> = EqBackupSerializer.fromJson(jsonText)

    companion object {
        private const val PREFS_NAME = "kana_eq_profiles"
        private const val KEY_STORE_JSON = "eq_store_json_v1"
    }
}
