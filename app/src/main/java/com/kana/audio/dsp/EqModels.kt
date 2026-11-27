package com.kana.audio.dsp

import com.kana.settings.EqEngineMode

enum class EqTabSection(val label: String) {
    GRAPHIC("Graphic"),
    PARAMETRIC("Parametric"),
    FX_STAGE("FX & Stage")
}

enum class PeqFilterType(val label: String) {
    LOW_SHELF("Low Shelf"),
    PEAKING("Peaking"),
    HIGH_SHELF("High Shelf")
}

enum class BassTunerMode(val label: String) {
    NATURAL("Natural"),
    SUSTAINED("Sustained")
}

enum class ReverbRoomPreset(val label: String) {
    SMALL_ROOM("Small Room"),
    MEDIUM_HALL("Medium Hall"),
    STUDIO("Studio"),
    CATHEDRAL("Cathedral")
}

data class AutoEqModel(
    val id: String,
    val name: String,
    val category: String,
    val target: String,
    val curve10Band: List<Float>,
    val parametricBands: List<PeqBand> = emptyList(),
    val preampDb: Float = 0f,
    val isCustomImported: Boolean = false
)

data class PeqBand(
    val id: Int,
    val type: PeqFilterType,
    val freqHz: Float,
    val gainDb: Float,
    val qFactor: Float
)

data class EqDeviceProfileState(
    val isEnabled: Boolean = true,
    val activeEqMode: EqEngineMode = EqEngineMode.GRAPHIC_10,
    val selectedPreset: String = "Flat",
    val bandGains: List<Float> = List(10) { 0f },
    val autoEqEnabled: Boolean = false,
    val autoEqModelId: String = "harman_ie_2019",
    val autoEqStrength: Float = 85f,
    val peqBands: List<PeqBand> = defaultPeqBands(),
    val preAmpDb: Float = 0f,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -0.8f,
    val limiterAttackMs: Float = 8f,
    val limiterReleaseMs: Float = 90f,
    val limiterPostGainDb: Float = 0f,
    val bassTunerEnabled: Boolean = false,
    val bassTunerMode: BassTunerMode = BassTunerMode.NATURAL,
    val bassGainDb: Float = 3.0f,
    val bassCutoffHz: Float = 85f,
    val trebleToneDb: Float = 0f,
    val virtualizerPct: Float = 0f,
    val crossfeedPct: Float = 15f,
    val reverbEnabled: Boolean = false,
    val reverbPreset: ReverbRoomPreset = ReverbRoomPreset.STUDIO,
    val reverbMixPct: Float = 20f,
    val channelBalance: Float = 0f
)

data class DspLiveTelemetry(
    val spectrumBins: List<Float> = List(SPECTRUM_BIN_COUNT) { 0f },
    val limiterGainReductionDb: Float = 0f,
    val outputPeakDb: Float = -96f,
    val autoHeadroomAttenuationDb: Float = 0f,
    val sampleRateHz: Int = 0,
    val isDspProcessing: Boolean = false
)

const val SPECTRUM_BIN_COUNT = 20

val GRAPHIC_EQ_FREQUENCIES_HZ = floatArrayOf(
    31.25f, 62.5f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f
)

val COMPACT_FREQ_LABELS = listOf(
    "31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k"
)

val BUILTIN_PRESETS: LinkedHashMap<String, List<Float>> = linkedMapOf(
    "Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    "Harman Bass" to listOf(4.5f, 4.0f, 2.5f, 0.5f, -0.5f, 0f, 1.0f, 2.0f, 1.5f, 0.5f),
    "Vocal Clear" to listOf(-1.5f, -0.5f, 0.5f, 2.0f, 3.5f, 3.5f, 2.0f, 1.0f, 0f, -0.5f),
    "V-Shape" to listOf(5.0f, 3.5f, 1.0f, -1.5f, -2.5f, -1.0f, 1.5f, 3.5f, 4.5f, 4.0f),
    "Rock" to listOf(4.0f, 3.0f, 1.5f, 0f, -1.0f, -0.5f, 1.5f, 3.0f, 4.0f, 4.5f),
    "Pop" to listOf(1.5f, 2.5f, 3.0f, 2.5f, 1.0f, 0f, 1.5f, 2.5f, 2.5f, 1.5f),
    "Electronic" to listOf(5.5f, 4.5f, 2.0f, 0f, -1.5f, 0.5f, 2.0f, 3.5f, 4.5f, 5.0f),
    "Acoustic" to listOf(2.5f, 2.0f, 1.5f, 0.5f, 1.0f, 1.5f, 2.5f, 3.0f, 2.5f, 1.5f)
)

val BUILTIN_AUTO_EQ_MODELS: List<AutoEqModel> = listOf(
    AutoEqModel(
        id = "harman_ie_2019",
        name = "Harman In-Ear 2019",
        category = "Target",
        target = "Harman Target",
        curve10Band = listOf(3.2f, 2.6f, 1.0f, -0.8f, -0.4f, 0.4f, 2.2f, 2.8f, 1.4f, 0.2f)
    ),
    AutoEqModel(
        id = "moondrop_chu_2",
        name = "Moondrop Chu II",
        category = "IEM",
        target = "Harman IE 2019",
        curve10Band = listOf(1.8f, 1.2f, -0.6f, -1.2f, 0.4f, 1.1f, -0.8f, -1.6f, 0.9f, -1.2f)
    ),
    AutoEqModel(
        id = "truthear_hexa",
        name = "Truthear Hexa",
        category = "IEM",
        target = "IEF Neutral",
        curve10Band = listOf(2.4f, 1.6f, 0.2f, -0.5f, 0.3f, 0.8f, -0.4f, -1.1f, 0.6f, -0.5f)
    ),
    AutoEqModel(
        id = "7hz_zero",
        name = "7Hz Salnotes Zero",
        category = "IEM",
        target = "Harman IE 2019",
        curve10Band = listOf(2.8f, 2.0f, 0.4f, -0.8f, 0.2f, 0.9f, -1.2f, -1.8f, 0.4f, -1.5f)
    ),
    AutoEqModel(
        id = "moondrop_blessing_3",
        name = "Moondrop Blessing 3",
        category = "IEM",
        target = "Harman IE 2019",
        curve10Band = listOf(2.2f, 1.5f, 0.1f, -0.6f, 0.5f, 0.6f, -0.3f, -0.9f, 0.4f, -0.4f)
    ),
    AutoEqModel(
        id = "sony_xm5",
        name = "Sony WH-1000XM5",
        category = "Over-Ear",
        target = "Harman OE 2018",
        curve10Band = listOf(-2.4f, -3.2f, -2.5f, -1.2f, 1.4f, 2.2f, 2.8f, 1.9f, 1.2f, 2.5f)
    ),
    AutoEqModel(
        id = "airpods_pro_2",
        name = "Apple AirPods Pro 2",
        category = "TWS",
        target = "Harman IE 2019",
        curve10Band = listOf(0.8f, 0.4f, -0.9f, -1.1f, 0.6f, 1.4f, 0.8f, -0.6f, 1.8f, 2.2f)
    ),
    AutoEqModel(
        id = "sennheiser_hd600",
        name = "Sennheiser HD 600",
        category = "Over-Ear",
        target = "Harman OE 2018",
        curve10Band = listOf(5.2f, 3.6f, 1.2f, -0.5f, -0.4f, -0.2f, -1.0f, 0.8f, 1.2f, 1.5f)
    ),
    AutoEqModel(
        id = "ath_m50x",
        name = "Audio-Technica ATH-M50x",
        category = "Over-Ear",
        target = "Harman OE 2018",
        curve10Band = listOf(-1.2f, -2.1f, -1.5f, 0.6f, 1.8f, 1.4f, -0.6f, -2.4f, 1.2f, -1.0f)
    ),
    AutoEqModel(
        id = "galaxy_buds2_pro",
        name = "Samsung Galaxy Buds2 Pro",
        category = "TWS",
        target = "Harman IE 2019",
        curve10Band = listOf(0.6f, 0.2f, -0.8f, -0.6f, 0.3f, 0.5f, -0.9f, -2.2f, -0.8f, 1.2f)
    )
)

fun defaultPeqBands(): List<PeqBand> = listOf(
    PeqBand(1, PeqFilterType.LOW_SHELF, 55f, 2.5f, 0.71f),
    PeqBand(2, PeqFilterType.PEAKING, 120f, -1.2f, 1.40f),
    PeqBand(3, PeqFilterType.PEAKING, 350f, 0.0f, 1.20f),
    PeqBand(4, PeqFilterType.PEAKING, 900f, 1.0f, 1.00f),
    PeqBand(5, PeqFilterType.PEAKING, 2400f, 2.0f, 1.60f),
    PeqBand(6, PeqFilterType.PEAKING, 4800f, -1.5f, 2.10f),
    PeqBand(7, PeqFilterType.PEAKING, 8500f, 1.2f, 1.80f),
    PeqBand(8, PeqFilterType.HIGH_SHELF, 12000f, 1.8f, 0.71f),
    PeqBand(9, PeqFilterType.PEAKING, 16000f, 0.0f, 1.10f),
    PeqBand(10, PeqFilterType.PEAKING, 18500f, 0.0f, 1.00f)
)
