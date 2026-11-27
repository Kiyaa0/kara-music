package com.kana.audio.dsp

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.util.Log
import com.kana.audio.OutputState
import com.kana.audio.OutputStateHolder
import com.kana.settings.EqDspSettings
import com.kana.settings.EqEngineMode
import com.kana.settings.EqOutputRoute
import com.kana.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class EqUiState(
    val selectedDevice: EqOutputRoute = EqOutputRoute.WIRED_IEM,
    val detectedRoute: EqOutputRoute = EqOutputRoute.SPEAKER,
    val profiles: Map<EqOutputRoute, EqDeviceProfileState> = EqOutputRoute.entries.associateWith { EqDeviceProfileState() },
    val customPresets: LinkedHashMap<String, List<Float>> = linkedMapOf(),
    val customAutoEqModels: List<AutoEqModel> = emptyList(),
    val abBypassed: Boolean = false,
    val bitPerfectBypassActive: Boolean = false
) {
    val activeProfile: EqDeviceProfileState
        get() = profiles[selectedDevice] ?: EqDeviceProfileState()

    val allPresets: LinkedHashMap<String, List<Float>>
        get() = LinkedHashMap<String, List<Float>>(BUILTIN_PRESETS.size + customPresets.size).apply {
            putAll(BUILTIN_PRESETS)
            putAll(customPresets)
        }

    val allAutoEqModels: List<AutoEqModel>
        get() = customAutoEqModels + BUILTIN_AUTO_EQ_MODELS
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class EqController(
    context: Context,
    private val settingsRepository: SettingsRepository,
    private val outputStateHolder: OutputStateHolder,
    private val eqRepository: EqRepository = EqRepository(context)
) {
    val audioProcessor = KanaDspAudioProcessor()
    val telemetry: StateFlow<DspLiveTelemetry> = audioProcessor.telemetry

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val snapshotVersion = AtomicLong(1L)

    private val initialStore = eqRepository.load()
    private val initialRoute = detectCurrentOutputRoute()

    private val _uiState = MutableStateFlow(
        EqUiState(
            selectedDevice = if (settingsRepository.eqDspSettings.value.perDeviceProfile) initialRoute else EqOutputRoute.WIRED_IEM,
            detectedRoute = initialRoute,
            profiles = initialStore.profiles,
            customPresets = initialStore.customPresets,
            customAutoEqModels = initialStore.customAutoEqModels,
            abBypassed = initialStore.abBypassed,
            bitPerfectBypassActive = isBitPerfectBypass(
                outputStateHolder.outputState.value,
                settingsRepository.eqDspSettings.value
            )
        )
    )
    val uiState: StateFlow<EqUiState> = _uiState.asStateFlow()

    val bitPerfectBypassFlow = _uiState
        .map { it.bitPerfectBypassActive }
        .distinctUntilChanged()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshDetectedOutputRoute()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshDetectedOutputRoute()
        }
    }

    init {
        try {
            audioManager.registerAudioDeviceCallback(deviceCallback, null)
        } catch (e: Exception) {
            Log.w("Kana", "EqController: failed to register AudioDeviceCallback: ${e.message}")
        }

        // Keep DSP snapshot synchronized with settings + outputState + profile edits
        scope.launch {
            combine(
                settingsRepository.eqDspSettings,
                outputStateHolder.outputState
            ) { eqSettings, outState ->
                eqSettings to outState
            }.collect { (eqSettings, outState) ->
                val bpBypass = isBitPerfectBypass(outState, eqSettings)
                val targetCount = eqSettings.parametricBandsCount.coerceIn(5, 10)
                _uiState.update { current ->
                    val targetDevice = if (eqSettings.perDeviceProfile) {
                        current.detectedRoute
                    } else {
                        current.selectedDevice
                    }
                    val updatedProfiles = current.profiles.toMutableMap()
                    var changed = false
                    updatedProfiles.forEach { (route, prof) ->
                        if (!prof.peqCustomEdited && prof.bandGains.any { kotlin.math.abs(it) > 0.05f }) {
                            val synced = fitPeqFromGraphic(prof.bandGains, targetCount)
                            if (prof.peqBands != synced) {
                                updatedProfiles[route] = prof.copy(peqBands = synced)
                                changed = true
                            }
                        }
                    }
                    current.copy(
                        selectedDevice = targetDevice,
                        profiles = if (changed) updatedProfiles else current.profiles,
                        bitPerfectBypassActive = bpBypass
                    )
                }
                pushSnapshotToProcessor(eqSettings)
            }
        }

        pushSnapshotToProcessor(settingsRepository.eqDspSettings.value)
    }

    fun refreshDetectedOutputRoute() {
        val detected = detectCurrentOutputRoute()
        val perDevice = settingsRepository.eqDspSettings.value.perDeviceProfile
        _uiState.update { current ->
            current.copy(
                detectedRoute = detected,
                selectedDevice = if (perDevice) detected else current.selectedDevice
            )
        }
        pushSnapshotToProcessor(settingsRepository.eqDspSettings.value)
    }

    fun selectOutputRoute(route: EqOutputRoute) {
        _uiState.update { it.copy(selectedDevice = route) }
        pushSnapshotToProcessor(settingsRepository.eqDspSettings.value)
    }

    fun setMasterEnabled(enabled: Boolean) {
        updateActiveProfile { it.copy(isEnabled = enabled) }
    }

    fun toggleAbBypass() {
        _uiState.update { it.copy(abBypassed = !it.abBypassed) }
        persistAndPush()
    }

    fun setActiveEqMode(mode: EqEngineMode) {
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        updateActiveProfile { profile ->
            if (mode == EqEngineMode.PARAMETRIC_8 && !profile.peqCustomEdited) {
                profile.copy(
                    activeEqMode = mode,
                    peqBands = fitPeqFromGraphic(profile.bandGains, targetCount)
                )
            } else {
                profile.copy(activeEqMode = mode)
            }
        }
    }

    fun selectPreset(presetName: String) {
        val gains = _uiState.value.allPresets[presetName] ?: return
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        val gainList = gains.toList()
        updateActiveProfile {
            it.copy(
                selectedPreset = presetName,
                bandGains = gainList,
                peqBands = fitPeqFromGraphic(gainList, targetCount),
                peqCustomEdited = false,
                activeEqMode = EqEngineMode.GRAPHIC_10
            )
        }
    }

    fun updateGraphicBand(index: Int, gainDb: Float) {
        if (index !in 0 until 10) return
        val snapped = ((gainDb.coerceIn(-12f, 12f)) * 10f).toInt() / 10f
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        updateActiveProfile { profile ->
            val updated = profile.bandGains.toMutableList()
            while (updated.size < 10) updated.add(0f)
            updated[index] = snapped
            profile.copy(
                bandGains = updated,
                peqBands = fitPeqFromGraphic(updated, targetCount),
                peqCustomEdited = false,
                selectedPreset = "Custom",
                activeEqMode = EqEngineMode.GRAPHIC_10
            )
        }
    }

    fun resetFlat() {
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        val flatGains = List(10) { 0f }
        updateActiveProfile {
            it.copy(
                selectedPreset = "Flat",
                bandGains = flatGains,
                peqBands = fitPeqFromGraphic(flatGains, targetCount),
                peqCustomEdited = false
            )
        }
    }

    fun syncParametricFromGraphic() {
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        updateActiveProfile { profile ->
            profile.copy(
                peqBands = fitPeqFromGraphic(profile.bandGains, targetCount),
                peqCustomEdited = false
            )
        }
    }

    fun saveCustomPreset(rawName: String): Boolean {
        val clean = rawName.trim()
        if (clean.isEmpty()) return false
        val gains = _uiState.value.activeProfile.bandGains.toList()
        _uiState.update { current ->
            val updatedPresets = LinkedHashMap(current.customPresets)
            updatedPresets[clean] = gains
            val updatedProfiles = current.profiles.toMutableMap()
            val active = current.activeProfile.copy(selectedPreset = clean)
            updatedProfiles[current.selectedDevice] = active
            current.copy(
                customPresets = updatedPresets,
                profiles = updatedProfiles
            )
        }
        persistAndPush()
        return true
    }

    fun deleteCustomPreset(presetName: String) {
        if (BUILTIN_PRESETS.containsKey(presetName)) return
        _uiState.update { current ->
            val updatedPresets = LinkedHashMap(current.customPresets)
            updatedPresets.remove(presetName)
            val updatedProfiles = current.profiles.toMutableMap()
            val active = current.activeProfile
            if (active.selectedPreset == presetName) {
                updatedProfiles[current.selectedDevice] = active.copy(selectedPreset = "Custom")
            }
            current.copy(
                customPresets = updatedPresets,
                profiles = updatedProfiles
            )
        }
        persistAndPush()
    }

    fun updatePeqBand(bandIndex: Int, transform: (PeqBand) -> PeqBand) {
        updateActiveProfile { profile ->
            if (bandIndex !in profile.peqBands.indices) return@updateActiveProfile profile
            val updated = profile.peqBands.toMutableList()
            updated[bandIndex] = transform(updated[bandIndex])
            profile.copy(
                peqBands = updated,
                peqCustomEdited = true,
                activeEqMode = EqEngineMode.PARAMETRIC_8
            )
        }
    }

    fun selectAutoEqModel(modelId: String) {
        updateActiveProfile { it.copy(autoEqModelId = modelId) }
    }

    fun importAutoEqText(fileName: String, content: String): Result<AutoEqModel> {
        val parsed = AutoEqParser.parseAutoEqText(fileName, content)
        parsed.onSuccess { model ->
            _uiState.update { current ->
                val updatedCustom = listOf(model) + current.customAutoEqModels.filterNot { it.name == model.name }
                val updatedProfiles = current.profiles.toMutableMap()
                updatedProfiles[current.selectedDevice] = current.activeProfile.copy(
                    autoEqEnabled = true,
                    autoEqModelId = model.id
                )
                current.copy(
                    customAutoEqModels = updatedCustom,
                    profiles = updatedProfiles
                )
            }
            persistAndPush()
        }
        return parsed
    }

    fun deleteCustomAutoEqModel(modelId: String) {
        _uiState.update { current ->
            val updatedCustom = current.customAutoEqModels.filterNot { it.id == modelId }
            val updatedProfiles = current.profiles.toMutableMap()
            val active = current.activeProfile
            if (active.autoEqModelId == modelId) {
                updatedProfiles[current.selectedDevice] = active.copy(
                    autoEqModelId = BUILTIN_AUTO_EQ_MODELS.first().id,
                    autoEqEnabled = false
                )
            }
            current.copy(
                customAutoEqModels = updatedCustom,
                profiles = updatedProfiles
            )
        }
        persistAndPush()
    }

    fun updateActiveProfile(transform: (EqDeviceProfileState) -> EqDeviceProfileState) {
        _uiState.update { current ->
            val route = current.selectedDevice
            val updatedProfiles = current.profiles.toMutableMap()
            val currentProfile = updatedProfiles[route] ?: EqDeviceProfileState()
            updatedProfiles[route] = transform(currentProfile)
            current.copy(profiles = updatedProfiles)
        }
        persistAndPush()
    }

    fun exportBackupJson(): String {
        val state = _uiState.value
        return eqRepository.exportJson(
            EqPersistentStoreData(
                profiles = state.profiles,
                customPresets = state.customPresets,
                customAutoEqModels = state.customAutoEqModels,
                abBypassed = state.abBypassed
            )
        )
    }

    fun importBackupJson(jsonText: String): Result<Unit> {
        return eqRepository.parseBackupJson(jsonText).map { restored ->
            _uiState.update { current ->
                current.copy(
                    profiles = restored.profiles,
                    customPresets = restored.customPresets,
                    customAutoEqModels = restored.customAutoEqModels,
                    abBypassed = restored.abBypassed
                )
            }
            persistAndPush()
        }
    }

    fun resetAllProfiles() {
        val defaults = EqPersistentStoreData()
        _uiState.update { current ->
            current.copy(
                profiles = defaults.profiles,
                customPresets = defaults.customPresets,
                customAutoEqModels = defaults.customAutoEqModels,
                abBypassed = false
            )
        }
        persistAndPush()
    }

    private fun persistAndPush() {
        val state = _uiState.value
        eqRepository.save(
            EqPersistentStoreData(
                profiles = state.profiles,
                customPresets = state.customPresets,
                customAutoEqModels = state.customAutoEqModels,
                abBypassed = state.abBypassed
            )
        )
        pushSnapshotToProcessor(settingsRepository.eqDspSettings.value)
    }

    private fun pushSnapshotToProcessor(eqSettings: EqDspSettings) {
        val state = _uiState.value
        val profile = state.activeProfile
        val autoModel = state.allAutoEqModels.firstOrNull { it.id == profile.autoEqModelId }
            ?: BUILTIN_AUTO_EQ_MODELS.first()
        val peqSlice = profile.peqBands.take(eqSettings.parametricBandsCount.coerceIn(5, 10))
        val systemVolFrac = try {
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            (cur.toFloat() / max.toFloat()).coerceIn(0.05f, 1f)
        } catch (_: Exception) {
            1f
        }

        val snapshot = DspSnapshot(
            version = snapshotVersion.getAndIncrement(),
            bitPerfectBypass = state.bitPerfectBypassActive,
            masterEnabled = profile.isEnabled,
            abBypassed = state.abBypassed,
            activeEqMode = profile.activeEqMode,
            precision = eqSettings.precision,
            smoothTransition = eqSettings.smoothPresetTransition,
            graphicGains = profile.bandGains.take(10),
            peqBands = peqSlice,
            autoEqEnabled = profile.autoEqEnabled,
            autoEqStrength = profile.autoEqStrength,
            autoEqGraphicCurve = autoModel.curve10Band.take(10),
            autoEqPeqBands = autoModel.parametricBands,
            autoEqPreampDb = autoModel.preampDb,
            preAmpDb = profile.preAmpDb,
            autoHeadroomEnabled = eqSettings.autoHeadroomLimiter,
            dvcEnabled = eqSettings.dvcEnabled,
            systemVolumeFraction = systemVolFrac,
            limiterEnabled = profile.limiterEnabled,
            limiterThresholdDb = profile.limiterThresholdDb,
            limiterAttackMs = profile.limiterAttackMs,
            limiterReleaseMs = profile.limiterReleaseMs,
            limiterPostGainDb = profile.limiterPostGainDb,
            bassTunerEnabled = profile.bassTunerEnabled,
            bassTunerMode = profile.bassTunerMode,
            bassGainDb = profile.bassGainDb,
            bassCutoffHz = profile.bassCutoffHz,
            trebleToneDb = profile.trebleToneDb,
            virtualizerPct = profile.virtualizerPct,
            crossfeedPct = profile.crossfeedPct,
            reverbEnabled = profile.reverbEnabled,
            reverbPreset = profile.reverbPreset,
            reverbMixPct = profile.reverbMixPct,
            channelBalance = profile.channelBalance
        )
        audioProcessor.updateSnapshot(snapshot)
    }

    private fun isBitPerfectBypass(outputState: OutputState, eqSettings: EqDspSettings): Boolean {
        return outputState is OutputState.BitPerfectActive && eqSettings.autoBypassBitPerfect
    }

    private fun detectCurrentOutputRoute(): EqOutputRoute {
        return try {
            val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            when {
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
                } -> EqOutputRoute.USB_DAC
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                        it.type == AudioDeviceInfo.TYPE_HEARING_AID
                } -> EqOutputRoute.BLUETOOTH
                devices.any {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_LINE_ANALOG
                } -> EqOutputRoute.WIRED_IEM
                else -> EqOutputRoute.SPEAKER
            }
        } catch (_: Exception) {
            EqOutputRoute.SPEAKER
        }
    }
}
