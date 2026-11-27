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
                var profilesMigrated = false
                _uiState.update { current ->
                    val targetDevice = if (eqSettings.perDeviceProfile) {
                        current.detectedRoute
                    } else {
                        current.selectedDevice
                    }
                    val updatedProfiles = current.profiles.toMutableMap()
                    var changed = false
                    updatedProfiles.forEach { (route, prof) ->
                        var nextProf = prof
                        if (nextProf.autoEqEnabled && nextProf.baseBandGains == null) {
                            val autoModel = current.allAutoEqModels.firstOrNull { it.id == nextProf.autoEqModelId }
                                ?: BUILTIN_AUTO_EQ_MODELS.first()
                            val base = nextProf.bandGains.toList()
                            val combined = combineBaseAndAutoEq(base, autoModel, nextProf.autoEqStrength)
                            nextProf = nextProf.copy(
                                baseBandGains = base,
                                bandGains = combined,
                                peqBands = if (!nextProf.peqCustomEdited) fitPeqFromGraphic(combined, targetCount) else nextProf.peqBands
                            )
                            changed = true
                        }
                        if (!nextProf.peqCustomEdited && nextProf.bandGains.any { kotlin.math.abs(it) > 0.05f }) {
                            val synced = fitPeqFromGraphic(nextProf.bandGains, targetCount)
                            if (nextProf.peqBands != synced) {
                                nextProf = nextProf.copy(peqBands = synced)
                                changed = true
                            }
                        }
                        if (nextProf !== prof) {
                            updatedProfiles[route] = nextProf
                        }
                    }
                    profilesMigrated = changed
                    current.copy(
                        selectedDevice = targetDevice,
                        profiles = if (changed) updatedProfiles else current.profiles,
                        bitPerfectBypassActive = bpBypass
                    )
                }
                if (profilesMigrated) {
                    persistAndPush()
                } else {
                    pushSnapshotToProcessor(eqSettings)
                }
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
        val baseList = gains.toList()
        val models = _uiState.value.allAutoEqModels
        updateActiveProfile { profile ->
            val effectiveGains = if (profile.autoEqEnabled) {
                val autoModel = models.firstOrNull { it.id == profile.autoEqModelId }
                    ?: BUILTIN_AUTO_EQ_MODELS.first()
                combineBaseAndAutoEq(baseList, autoModel, profile.autoEqStrength)
            } else {
                baseList
            }
            profile.copy(
                selectedPreset = presetName,
                baseBandGains = if (profile.autoEqEnabled) baseList else null,
                bandGains = effectiveGains,
                peqBands = fitPeqFromGraphic(effectiveGains, targetCount),
                peqCustomEdited = false,
                activeEqMode = EqEngineMode.GRAPHIC_10
            )
        }
    }

    fun updateGraphicBand(index: Int, gainDb: Float) {
        if (index !in 0 until 10) return
        val snapped = kotlin.math.round(gainDb.coerceIn(-12f, 12f) * 10f) / 10f
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        val models = _uiState.value.allAutoEqModels
        updateActiveProfile { profile ->
            val updated = profile.bandGains.toMutableList()
            while (updated.size < 10) updated.add(0f)
            updated[index] = snapped
            val nextBase = if (profile.autoEqEnabled) {
                val autoModel = models.firstOrNull { it.id == profile.autoEqModelId }
                    ?: BUILTIN_AUTO_EQ_MODELS.first()
                val delta = autoModel.curve10Band.getOrElse(index) { 0f } * (profile.autoEqStrength / 100f)
                val baseList = (profile.baseBandGains ?: List(10) { 0f }).toMutableList()
                while (baseList.size < 10) baseList.add(0f)
                baseList[index] = kotlin.math.round((snapped - delta).coerceIn(-12f, 12f) * 10f) / 10f
                baseList
            } else null
            profile.copy(
                baseBandGains = nextBase,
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
                autoEqEnabled = false,
                baseBandGains = null,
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

    fun setAutoEqEnabled(enabled: Boolean) {
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        val models = _uiState.value.allAutoEqModels
        updateActiveProfile { profile ->
            if (enabled) {
                val base = profile.baseBandGains ?: profile.bandGains
                val autoModel = models.firstOrNull { it.id == profile.autoEqModelId }
                    ?: BUILTIN_AUTO_EQ_MODELS.first()
                val combined = combineBaseAndAutoEq(base, autoModel, profile.autoEqStrength)
                profile.copy(
                    autoEqEnabled = true,
                    baseBandGains = base,
                    bandGains = combined,
                    peqBands = if (!profile.peqCustomEdited) fitPeqFromGraphic(combined, targetCount) else profile.peqBands
                )
            } else {
                val restored = profile.baseBandGains ?: profile.bandGains
                profile.copy(
                    autoEqEnabled = false,
                    baseBandGains = null,
                    bandGains = restored,
                    peqBands = if (!profile.peqCustomEdited) fitPeqFromGraphic(restored, targetCount) else profile.peqBands
                )
            }
        }
    }

    fun setAutoEqStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 100f)
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        val models = _uiState.value.allAutoEqModels
        updateActiveProfile { profile ->
            if (profile.autoEqEnabled) {
                val base = profile.baseBandGains ?: profile.bandGains
                val autoModel = models.firstOrNull { it.id == profile.autoEqModelId }
                    ?: BUILTIN_AUTO_EQ_MODELS.first()
                val combined = combineBaseAndAutoEq(base, autoModel, clamped)
                profile.copy(
                    autoEqStrength = clamped,
                    baseBandGains = base,
                    bandGains = combined,
                    peqBands = if (!profile.peqCustomEdited) fitPeqFromGraphic(combined, targetCount) else profile.peqBands
                )
            } else {
                profile.copy(autoEqStrength = clamped)
            }
        }
    }

    fun selectAutoEqModel(modelId: String, autoEnable: Boolean = false) {
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        val models = _uiState.value.allAutoEqModels
        updateActiveProfile { profile ->
            val enableNow = profile.autoEqEnabled || autoEnable
            if (enableNow) {
                val base = profile.baseBandGains ?: profile.bandGains
                val autoModel = models.firstOrNull { it.id == modelId }
                    ?: BUILTIN_AUTO_EQ_MODELS.first()
                val combined = combineBaseAndAutoEq(base, autoModel, profile.autoEqStrength)
                profile.copy(
                    autoEqEnabled = true,
                    autoEqModelId = modelId,
                    baseBandGains = base,
                    bandGains = combined,
                    peqBands = if (!profile.peqCustomEdited) fitPeqFromGraphic(combined, targetCount) else profile.peqBands
                )
            } else {
                profile.copy(autoEqModelId = modelId)
            }
        }
    }

    fun importAutoEqText(fileName: String, content: String): Result<AutoEqModel> {
        val parsed = AutoEqParser.parseAutoEqText(fileName, content)
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        parsed.onSuccess { model ->
            _uiState.update { current ->
                val updatedCustom = listOf(model) + current.customAutoEqModels.filterNot { it.name == model.name }
                val updatedProfiles = current.profiles.toMutableMap()
                val active = current.activeProfile
                val base = active.baseBandGains ?: active.bandGains
                val combined = combineBaseAndAutoEq(base, model, active.autoEqStrength)
                updatedProfiles[current.selectedDevice] = active.copy(
                    autoEqEnabled = true,
                    autoEqModelId = model.id,
                    baseBandGains = base,
                    bandGains = combined,
                    peqBands = if (!active.peqCustomEdited) fitPeqFromGraphic(combined, targetCount) else active.peqBands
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
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        _uiState.update { current ->
            val updatedCustom = current.customAutoEqModels.filterNot { it.id == modelId }
            val updatedProfiles = current.profiles.toMutableMap()
            val active = current.activeProfile
            if (active.autoEqModelId == modelId) {
                val restored = active.baseBandGains ?: active.bandGains
                updatedProfiles[current.selectedDevice] = active.copy(
                    autoEqModelId = BUILTIN_AUTO_EQ_MODELS.first().id,
                    autoEqEnabled = false,
                    baseBandGains = null,
                    bandGains = restored,
                    peqBands = if (!active.peqCustomEdited) fitPeqFromGraphic(restored, targetCount) else active.peqBands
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
                customAutoEqModels = state.customAutoEqModels
            )
        )
    }

    fun importBackupJson(jsonText: String): Result<Unit> {
        val targetCount = settingsRepository.eqDspSettings.value.parametricBandsCount.coerceIn(5, 10)
        return eqRepository.parseBackupJson(jsonText).map { restored ->
            val allModels = restored.customAutoEqModels + BUILTIN_AUTO_EQ_MODELS
            val migratedProfiles = restored.profiles.mapValues { (_, prof) ->
                if (prof.autoEqEnabled && prof.baseBandGains == null) {
                    val autoModel = allModels.firstOrNull { it.id == prof.autoEqModelId }
                        ?: BUILTIN_AUTO_EQ_MODELS.first()
                    val base = prof.bandGains.toList()
                    val combined = combineBaseAndAutoEq(base, autoModel, prof.autoEqStrength)
                    prof.copy(
                        baseBandGains = base,
                        bandGains = combined,
                        peqBands = if (!prof.peqCustomEdited) fitPeqFromGraphic(combined, targetCount) else prof.peqBands
                    )
                } else prof
            }
            _uiState.update { current ->
                current.copy(
                    profiles = migratedProfiles,
                    customPresets = restored.customPresets,
                    customAutoEqModels = restored.customAutoEqModels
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
                customAutoEqModels = defaults.customAutoEqModels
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
                customAutoEqModels = state.customAutoEqModels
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
            activeEqMode = profile.activeEqMode,
            precision = eqSettings.precision,
            smoothTransition = eqSettings.smoothPresetTransition,
            graphicGains = profile.bandGains.take(10),
            peqBands = peqSlice,
            // AutoEq curve is baked directly into profile.bandGains & profile.peqBands so DSP does not double-apply it.
            autoEqEnabled = false,
            autoEqStrength = profile.autoEqStrength,
            autoEqGraphicCurve = autoModel.curve10Band.take(10),
            autoEqPeqBands = autoModel.parametricBands,
            autoEqPreampDb = if (profile.autoEqEnabled) autoModel.preampDb else 0f,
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
