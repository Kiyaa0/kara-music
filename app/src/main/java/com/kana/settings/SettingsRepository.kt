package com.kana.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _appearanceMode = MutableStateFlow(readInitialMode())
    val appearanceMode: StateFlow<AppearanceMode> = _appearanceMode.asStateFlow()

    private fun readInitialMode(): AppearanceMode {
        val saved = prefs.getString(KEY_APPEARANCE_MODE, null)
        return try {
            if (saved != null && saved != "ADAPTIVE") {
                AppearanceMode.valueOf(saved)
            } else {
                AppearanceMode.DARK
            }
        } catch (_: IllegalArgumentException) {
            AppearanceMode.DARK
        }
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        prefs.edit().putString(KEY_APPEARANCE_MODE, mode.name).apply()
        _appearanceMode.value = mode
    }

    companion object {
        private const val PREFS_NAME = "kana_settings"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
    }
}
