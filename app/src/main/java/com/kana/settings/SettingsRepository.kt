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

    private val _accentPreset = MutableStateFlow(readInitialAccentPreset())
    val accentPreset: StateFlow<AccentPreset> = _accentPreset.asStateFlow()

    private fun readInitialAccentPreset(): AccentPreset {
        val saved = prefs.getString(KEY_ACCENT_PRESET, null)
        return try {
            if (saved != null) AccentPreset.valueOf(saved) else AccentPreset.DYNAMIC
        } catch (_: IllegalArgumentException) {
            AccentPreset.DYNAMIC
        }
    }

    fun setAccentPreset(preset: AccentPreset) {
        prefs.edit().putString(KEY_ACCENT_PRESET, preset.name).apply()
        _accentPreset.value = preset
    }

    private val _miniPlayerStyle = MutableStateFlow(readInitialMiniPlayerStyle())
    val miniPlayerStyle: StateFlow<MiniPlayerStyle> = _miniPlayerStyle.asStateFlow()

    private fun readInitialMiniPlayerStyle(): MiniPlayerStyle {
        val saved = prefs.getString(KEY_MINI_PLAYER_STYLE, null)
        return try {
            if (saved != null) MiniPlayerStyle.valueOf(saved) else MiniPlayerStyle.BANNER
        } catch (_: IllegalArgumentException) {
            MiniPlayerStyle.BANNER
        }
    }

    fun setMiniPlayerStyle(style: MiniPlayerStyle) {
        prefs.edit().putString(KEY_MINI_PLAYER_STYLE, style.name).apply()
        _miniPlayerStyle.value = style
    }

    private val _nowPlayingCoverStyle = MutableStateFlow(readInitialNowPlayingCoverStyle())
    val nowPlayingCoverStyle: StateFlow<NowPlayingCoverStyle> = _nowPlayingCoverStyle.asStateFlow()

    private fun readInitialNowPlayingCoverStyle(): NowPlayingCoverStyle {
        val saved = prefs.getString(KEY_NOW_PLAYING_COVER_STYLE, null)
        if (saved != null) {
            try {
                return NowPlayingCoverStyle.valueOf(saved)
            } catch (_: IllegalArgumentException) {}
        }
        return if (readInitialFullCoverArt()) NowPlayingCoverStyle.FULL_BLEED else NowPlayingCoverStyle.CARD
    }

    fun setNowPlayingCoverStyle(style: NowPlayingCoverStyle) {
        prefs.edit().putString(KEY_NOW_PLAYING_COVER_STYLE, style.name).apply()
        _nowPlayingCoverStyle.value = style
        setFullCoverArtEnabled(style == NowPlayingCoverStyle.FULL_BLEED)
    }

    private val _cornerStyle = MutableStateFlow(readInitialCornerStyle())
    val cornerStyle: StateFlow<CornerStyle> = _cornerStyle.asStateFlow()

    private fun readInitialCornerStyle(): CornerStyle {
        val saved = prefs.getString(KEY_CORNER_STYLE, null)
        return try {
            if (saved != null) CornerStyle.valueOf(saved) else CornerStyle.ROUNDED_PILL
        } catch (_: IllegalArgumentException) {
            CornerStyle.ROUNDED_PILL
        }
    }

    fun setCornerStyle(style: CornerStyle) {
        prefs.edit().putString(KEY_CORNER_STYLE, style.name).apply()
        _cornerStyle.value = style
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

    private val _crossfadeEnabled = MutableStateFlow(readInitialCrossfadeEnabled())
    val crossfadeEnabled: StateFlow<Boolean> = _crossfadeEnabled.asStateFlow()

    private fun readInitialCrossfadeEnabled(): Boolean {
        return prefs.getBoolean(KEY_CROSSFADE_ENABLED, false)
    }

    fun setCrossfadeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CROSSFADE_ENABLED, enabled).apply()
        _crossfadeEnabled.value = enabled
    }

    private val _crossfadeDurationSeconds = MutableStateFlow(readInitialCrossfadeDurationSeconds())
    val crossfadeDurationSeconds: StateFlow<Int> = _crossfadeDurationSeconds.asStateFlow()

    private fun readInitialCrossfadeDurationSeconds(): Int {
        return prefs.getInt(KEY_CROSSFADE_DURATION_SECONDS, 4).coerceIn(1, 12)
    }

    fun setCrossfadeDurationSeconds(seconds: Int) {
        val coerced = seconds.coerceIn(1, 12)
        prefs.edit().putInt(KEY_CROSSFADE_DURATION_SECONDS, coerced).apply()
        _crossfadeDurationSeconds.value = coerced
    }

    private val _gaplessEnabled = MutableStateFlow(readInitialGaplessEnabled())
    val gaplessEnabled: StateFlow<Boolean> = _gaplessEnabled.asStateFlow()

    private fun readInitialGaplessEnabled(): Boolean {
        return prefs.getBoolean(KEY_GAPLESS_ENABLED, true)
    }

    fun setGaplessEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GAPLESS_ENABLED, enabled).apply()
        _gaplessEnabled.value = enabled
    }

    private val _replayGainEnabled = MutableStateFlow(readInitialReplayGainEnabled())
    val replayGainEnabled: StateFlow<Boolean> = _replayGainEnabled.asStateFlow()

    private fun readInitialReplayGainEnabled(): Boolean {
        return prefs.getBoolean(KEY_REPLAY_GAIN_ENABLED, false)
    }

    fun setReplayGainEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REPLAY_GAIN_ENABLED, enabled).apply()
        _replayGainEnabled.value = enabled
    }

    private val _replayGainMode = MutableStateFlow(readInitialReplayGainMode())
    val replayGainMode: StateFlow<ReplayGainMode> = _replayGainMode.asStateFlow()

    private fun readInitialReplayGainMode(): ReplayGainMode {
        val saved = prefs.getString(KEY_REPLAY_GAIN_MODE, null)
        return try {
            if (saved != null) ReplayGainMode.valueOf(saved) else ReplayGainMode.TRACK
        } catch (_: IllegalArgumentException) {
            ReplayGainMode.TRACK
        }
    }

    fun setReplayGainMode(mode: ReplayGainMode) {
        prefs.edit().putString(KEY_REPLAY_GAIN_MODE, mode.name).apply()
        _replayGainMode.value = mode
    }

    private val _replayGainPreAmpDb = MutableStateFlow(readInitialReplayGainPreAmpDb())
    val replayGainPreAmpDb: StateFlow<Float> = _replayGainPreAmpDb.asStateFlow()

    private fun readInitialReplayGainPreAmpDb(): Float {
        return prefs.getFloat(KEY_REPLAY_GAIN_PRE_AMP_DB, 0.0f).coerceIn(-6.0f, 6.0f)
    }

    fun setReplayGainPreAmpDb(db: Float) {
        val coerced = db.coerceIn(-6.0f, 6.0f)
        prefs.edit().putFloat(KEY_REPLAY_GAIN_PRE_AMP_DB, coerced).apply()
        _replayGainPreAmpDb.value = coerced
    }

    private val _replayGainPreventClipping = MutableStateFlow(readInitialReplayGainPreventClipping())
    val replayGainPreventClipping: StateFlow<Boolean> = _replayGainPreventClipping.asStateFlow()

    private fun readInitialReplayGainPreventClipping(): Boolean {
        return prefs.getBoolean(KEY_REPLAY_GAIN_PREVENT_CLIPPING, true)
    }

    fun setReplayGainPreventClipping(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REPLAY_GAIN_PREVENT_CLIPPING, enabled).apply()
        _replayGainPreventClipping.value = enabled
    }

    private val _audioVisualizerEnabled = MutableStateFlow(readInitialAudioVisualizerEnabled())
    val audioVisualizerEnabled: StateFlow<Boolean> = _audioVisualizerEnabled.asStateFlow()

    private fun readInitialAudioVisualizerEnabled(): Boolean {
        return prefs.getBoolean(KEY_AUDIO_VISUALIZER_ENABLED, true)
    }

    fun setAudioVisualizerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUDIO_VISUALIZER_ENABLED, enabled).apply()
        _audioVisualizerEnabled.value = enabled
    }

    private val _eqDspSettings = MutableStateFlow(readInitialEqDspSettings())
    val eqDspSettings: StateFlow<EqDspSettings> = _eqDspSettings.asStateFlow()

    private fun readInitialEqDspSettings(): EqDspSettings {
        val mode = try {
            val saved = prefs.getString(KEY_EQ_DEFAULT_MODE, null)
            if (saved != null) EqEngineMode.valueOf(saved) else EqEngineMode.GRAPHIC_10
        } catch (_: IllegalArgumentException) {
            EqEngineMode.GRAPHIC_10
        }
        val precision = try {
            val saved = prefs.getString(KEY_EQ_PRECISION, null)
            if (saved != null) EqProcessingPrecision.valueOf(saved) else EqProcessingPrecision.FLOAT_32
        } catch (_: IllegalArgumentException) {
            EqProcessingPrecision.FLOAT_32
        }
        return EqDspSettings(
            defaultMode = mode,
            precision = precision,
            autoBypassBitPerfect = prefs.getBoolean(KEY_EQ_AUTO_BYPASS_BP, true),
            perDeviceProfile = prefs.getBoolean(KEY_EQ_PER_DEVICE_PROFILE, true),
            autoHeadroomLimiter = prefs.getBoolean(KEY_EQ_AUTO_HEADROOM, true),
            dvcEnabled = prefs.getBoolean(KEY_EQ_DVC_ENABLED, false),
            smoothPresetTransition = prefs.getBoolean(KEY_EQ_SMOOTH_TRANSITION, true),
            parametricBandsCount = prefs.getInt(KEY_EQ_PARAMETRIC_BANDS, 8).coerceIn(5, 10),
            showTargetOverlay = prefs.getBoolean(KEY_EQ_TARGET_OVERLAY, true)
        )
    }

    fun updateEqDspSettings(transform: (EqDspSettings) -> EqDspSettings) {
        val updated = transform(_eqDspSettings.value)
        prefs.edit()
            .putString(KEY_EQ_DEFAULT_MODE, updated.defaultMode.name)
            .putString(KEY_EQ_PRECISION, updated.precision.name)
            .putBoolean(KEY_EQ_AUTO_BYPASS_BP, updated.autoBypassBitPerfect)
            .putBoolean(KEY_EQ_PER_DEVICE_PROFILE, updated.perDeviceProfile)
            .putBoolean(KEY_EQ_AUTO_HEADROOM, updated.autoHeadroomLimiter)
            .putBoolean(KEY_EQ_DVC_ENABLED, updated.dvcEnabled)
            .putBoolean(KEY_EQ_SMOOTH_TRANSITION, updated.smoothPresetTransition)
            .putInt(KEY_EQ_PARAMETRIC_BANDS, updated.parametricBandsCount)
            .putBoolean(KEY_EQ_TARGET_OVERLAY, updated.showTargetOverlay)
            .apply()
        _eqDspSettings.value = updated
    }

    fun resetEqDspSettings() {
        val defaults = EqDspSettings()
        updateEqDspSettings { defaults }
    }

    companion object {
        private const val PREFS_NAME = "kana_settings"
        private const val KEY_APPEARANCE_MODE = "appearance_mode"
        private const val KEY_AUDIO_VISUALIZER_ENABLED = "audio_visualizer_enabled"
        private const val KEY_FULL_COVER_ART = "full_cover_art_enabled"
        private const val KEY_GLASS_ENABLED = "glass_enabled"
        private const val KEY_ACCENT_PRESET = "accent_preset"
        private const val KEY_MINI_PLAYER_STYLE = "mini_player_style"
        private const val KEY_NOW_PLAYING_COVER_STYLE = "now_playing_cover_style"
        private const val KEY_CORNER_STYLE = "corner_style"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_SAFE_VOLUME = "safe_volume_enabled"
        private const val KEY_DIRECT_OUTPUT = "direct_output_enabled"
        private const val KEY_MIN_DURATION_SECONDS = "min_duration_seconds"
        private const val KEY_FOLDER_BLACKLIST_ENABLED = "folder_blacklist_enabled"
        private const val KEY_BLACKLISTED_FOLDERS = "blacklisted_folders"
        private const val KEY_CROSSFADE_ENABLED = "crossfade_enabled"
        private const val KEY_CROSSFADE_DURATION_SECONDS = "crossfade_duration_seconds"
        private const val KEY_GAPLESS_ENABLED = "gapless_enabled"
        private const val KEY_REPLAY_GAIN_ENABLED = "replay_gain_enabled"
        private const val KEY_REPLAY_GAIN_MODE = "replay_gain_mode"
        private const val KEY_REPLAY_GAIN_PRE_AMP_DB = "replay_gain_pre_amp_db"
        private const val KEY_REPLAY_GAIN_PREVENT_CLIPPING = "replay_gain_prevent_clipping"
        private const val KEY_EQ_DEFAULT_MODE = "eq_default_mode"
        private const val KEY_EQ_PRECISION = "eq_precision"
        private const val KEY_EQ_AUTO_BYPASS_BP = "eq_auto_bypass_bp"
        private const val KEY_EQ_PER_DEVICE_PROFILE = "eq_per_device_profile"
        private const val KEY_EQ_AUTO_HEADROOM = "eq_auto_headroom"
        private const val KEY_EQ_DVC_ENABLED = "eq_dvc_enabled"
        private const val KEY_EQ_SMOOTH_TRANSITION = "eq_smooth_transition"
        private const val KEY_EQ_PARAMETRIC_BANDS = "eq_parametric_bands"
        private const val KEY_EQ_TARGET_OVERLAY = "eq_target_overlay"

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
