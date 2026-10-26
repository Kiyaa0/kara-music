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

    private val _appLanguage = MutableStateFlow(readInitialLanguage())
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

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

    private fun readInitialLanguage(): AppLanguage {
        val saved = prefs.getString(KEY_APP_LANGUAGE, null)
        return if (saved != null) {
            AppLanguage.fromCode(saved)
        } else {
            // Default initial language is English as required
            AppLanguage.ENGLISH
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_APP_LANGUAGE, language.code).apply()
        _appLanguage.value = language
    }

    private val _safeVolumeEnabled = MutableStateFlow(readInitialSafeVolume())
    val safeVolumeEnabled: StateFlow<Boolean> = _safeVolumeEnabled.asStateFlow()

    private fun readInitialSafeVolume(): Boolean {
        return prefs.getBoolean(KEY_SAFE_VOLUME, true)
    }

    fun setSafeVolumeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SAFE_VOLUME, enabled).apply()
        _safeVolumeEnabled.value = enabled
    }

    private val _directOutputEnabled = MutableStateFlow(readInitialDirectOutput())
    val directOutputEnabled: StateFlow<Boolean> = _directOutputEnabled.asStateFlow()

    private fun readInitialDirectOutput(): Boolean {
        return prefs.getBoolean(KEY_DIRECT_OUTPUT, true)
    }

    fun setDirectOutputEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DIRECT_OUTPUT, enabled).apply()
        _directOutputEnabled.value = enabled
    }

    companion object {
        private const val PREFS_NAME = "kana_settings"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_SAFE_VOLUME = "safe_volume_enabled"
        private const val KEY_DIRECT_OUTPUT = "direct_output_enabled"
    }
}
