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

    private val _fullCoverArtEnabled = MutableStateFlow(readInitialFullCoverArt())
    val fullCoverArtEnabled: StateFlow<Boolean> = _fullCoverArtEnabled.asStateFlow()

    private fun readInitialFullCoverArt(): Boolean {
        return prefs.getBoolean(KEY_FULL_COVER_ART, false)
    }

    fun setFullCoverArtEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FULL_COVER_ART, enabled).apply()
        _fullCoverArtEnabled.value = enabled
    }

    private val _glassEnabled = MutableStateFlow(readInitialGlassEnabled())
    val glassEnabled: StateFlow<Boolean> = _glassEnabled.asStateFlow()

    private fun readInitialGlassEnabled(): Boolean {
        return prefs.getBoolean(KEY_GLASS_ENABLED, false)
    }

    fun setGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GLASS_ENABLED, enabled).apply()
        _glassEnabled.value = enabled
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

    private val _minDurationSeconds = MutableStateFlow(readInitialMinDuration())
    val minDurationSeconds: StateFlow<Int> = _minDurationSeconds.asStateFlow()

    private fun readInitialMinDuration(): Int {
        return prefs.getInt(KEY_MIN_DURATION_SECONDS, 0)
    }

    fun setMinDurationSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_MIN_DURATION_SECONDS, seconds).apply()
        _minDurationSeconds.value = seconds
    }

    private val _isFolderBlacklistEnabled = MutableStateFlow(readInitialFolderBlacklistEnabled())
    val isFolderBlacklistEnabled: StateFlow<Boolean> = _isFolderBlacklistEnabled.asStateFlow()

    private fun readInitialFolderBlacklistEnabled(): Boolean {
        return prefs.getBoolean(KEY_FOLDER_BLACKLIST_ENABLED, true)
    }

    fun setFolderBlacklistEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOLDER_BLACKLIST_ENABLED, enabled).apply()
        _isFolderBlacklistEnabled.value = enabled
    }

    private val _blacklistedFolders = MutableStateFlow(readInitialBlacklistedFolders())
    val blacklistedFolders: StateFlow<Set<String>> = _blacklistedFolders.asStateFlow()

    private fun readInitialBlacklistedFolders(): Set<String> {
        return prefs.getStringSet(KEY_BLACKLISTED_FOLDERS, null) ?: DEFAULT_BLACKLISTED_FOLDERS
    }

    fun setBlacklistedFolders(folders: Set<String>) {
        prefs.edit().putStringSet(KEY_BLACKLISTED_FOLDERS, folders).apply()
        _blacklistedFolders.value = folders
    }

    fun toggleFolderBlacklist(folderName: String) {
        val current = _blacklistedFolders.value.toMutableSet()
        if (current.contains(folderName)) {
            current.remove(folderName)
        } else {
            current.add(folderName)
        }
        setBlacklistedFolders(current)
    }

    companion object {
        private const val PREFS_NAME = "kana_settings"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_FULL_COVER_ART = "full_cover_art_enabled"
        private const val KEY_GLASS_ENABLED = "glass_enabled"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_SAFE_VOLUME = "safe_volume_enabled"
        private const val KEY_DIRECT_OUTPUT = "direct_output_enabled"
        private const val KEY_MIN_DURATION_SECONDS = "min_duration_seconds"
        private const val KEY_FOLDER_BLACKLIST_ENABLED = "folder_blacklist_enabled"
        private const val KEY_BLACKLISTED_FOLDERS = "blacklisted_folders"

        val DEFAULT_BLACKLISTED_FOLDERS = setOf(
            "WhatsApp Audio",
            "WhatsApp Voice Notes",
            "Recordings",
            "Voice Recorder",
            "Ringtones",
            "Notifications",
            "Alarms"
        )
    }
}
