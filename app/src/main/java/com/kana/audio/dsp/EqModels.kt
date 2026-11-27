package com.kana.audio.dsp

import com.kana.settings.EqEngineMode
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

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
    val baseBandGains: List<Float>? = null,
    val autoEqEnabled: Boolean = false,
    val autoEqModelId: String = "harman_ie_2019",
    val autoEqStrength: Float = 85f,
    val peqBands: List<PeqBand> = defaultPeqBands(),
    val peqCustomEdited: Boolean = false,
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

/**
 * Combines user/preset [baseGains] with an [autoEqModel] curve scaled by [strengthPct] (0..100),
 * snapping each 10-band gain to 0.1 dB within [-12, +12] dB so Graphic EQ sliders reflect AutoEq directly.
 */
fun combineBaseAndAutoEq(
    baseGains: List<Float>,
    autoEqModel: AutoEqModel,
    strengthPct: Float
): List<Float> {
    val scale = (strengthPct / 100f).coerceIn(0f, 1f)
    return List(10) { idx ->
        val base = baseGains.getOrElse(idx) { 0f }
        val delta = autoEqModel.curve10Band.getOrElse(idx) { 0f } * scale
        val combined = (base + delta).coerceIn(-12f, 12f)
        (combined * 10f).roundToInt() / 10f
    }
}

/**
 * Generates [PeqBand]s (10 total, with the first [targetBandCount] active) whose summed
 * biquad frequency response matches the 10-band Graphic EQ [bandGains].
 */
fun fitPeqFromGraphic(
    bandGains: List<Float>,
    targetBandCount: Int,
    sampleRateHz: Double = 48_000.0
): List<PeqBand> {
    val count = targetBandCount.coerceIn(5, 10)
    val safeGains = List(10) { idx -> bandGains.getOrElse(idx) { 0f }.coerceIn(-12f, 12f) }
    val allFlat = safeGains.all { abs(it) < 0.05f }

    if (count == 10) {
        return List(10) { idx ->
            PeqBand(
                id = idx + 1,
                type = PeqFilterType.PEAKING,
                freqHz = GRAPHIC_EQ_FREQUENCIES_HZ[idx],
                gainDb = if (allFlat) 0f else safeGains[idx],
                qFactor = 1.414f
            )
        }
    }

    val minLog = ln(GRAPHIC_EQ_FREQUENCIES_HZ.first().toDouble())
    val maxLog = ln(GRAPHIC_EQ_FREQUENCIES_HZ.last().toDouble())
    val centers = List(count) { i ->
        val f = exp(minLog + i.toDouble() * (maxLog - minLog) / (count - 1).toDouble())
        if (f >= 100.0) f.roundToInt().toFloat() else ((f * 10.0).roundToInt() / 10f)
    }
    val q = (((1.25 * (count / 10.0).pow(0.8)) * 100.0).roundToInt() / 100f).coerceIn(0.65f, 1.414f)

    val fittedGains = FloatArray(count) { 0f }
    if (!allFlat) {
        val sr = sampleRateHz.coerceAtLeast(44_100.0)
        val probeCount = 40
        val probes = DoubleArray(probeCount) { k ->
            20.0 * (20_000.0 / 20.0).pow(k.toDouble() / (probeCount - 1))
        }
        val graphicCoeffs = GRAPHIC_EQ_FREQUENCIES_HZ.mapIndexed { idx, freq ->
            BiquadMath.design(
                kind = BiquadKind.PEAKING,
                freqHz = freq.toDouble(),
                gainDb = safeGains[idx].toDouble(),
                qFactor = 1.414,
                sampleRateHz = sr
            )
        }
        val target = DoubleArray(probeCount) { k ->
            val f = probes[k]
            var sum = 0.0
            for (c in graphicCoeffs) {
                sum += BiquadMath.magnitudeDb(c, f, sr)
            }
            sum
        }
        val basis = Array(count) { i ->
            val unitC = BiquadMath.design(
                kind = BiquadKind.PEAKING,
                freqHz = centers[i].toDouble(),
                gainDb = 1.0,
                qFactor = q.toDouble(),
                sampleRateHz = sr
            )
            DoubleArray(probeCount) { k -> BiquadMath.magnitudeDb(unitC, probes[k], sr) }
        }
        val basisDenom = DoubleArray(count) { i ->
            var d = 0.0
            for (k in 0 until probeCount) d += basis[i][k] * basis[i][k]
            d.coerceAtLeast(1e-6)
        }
        val bandResponses = Array(count) { DoubleArray(probeCount) }

        repeat(10) {
            for (i in 0 until count) {
                var num = 0.0
                for (k in 0 until probeCount) {
                    var others = 0.0
                    for (m in 0 until count) {
                        if (m != i) others += bandResponses[m][k]
                    }
                    num += (target[k] - others) * basis[i][k]
                }
                val newGain = ((num / basisDenom[i]).toFloat().coerceIn(-15f, 15f) * 10f).roundToInt() / 10f
                if (abs(newGain - fittedGains[i]) > 0.01f) {
                    fittedGains[i] = newGain
                    val c = BiquadMath.design(
                        kind = BiquadKind.PEAKING,
                        freqHz = centers[i].toDouble(),
                        gainDb = newGain.toDouble(),
                        qFactor = q.toDouble(),
                        sampleRateHz = sr
                    )
                    for (k in 0 until probeCount) {
                        bandResponses[i][k] = BiquadMath.magnitudeDb(c, probes[k], sr)
                    }
                }
            }
        }
    }

    return List(10) { idx ->
        if (idx < count) {
            PeqBand(
                id = idx + 1,
                type = PeqFilterType.PEAKING,
                freqHz = centers[idx],
                gainDb = fittedGains[idx],
                qFactor = q
            )
        } else {
            PeqBand(
                id = idx + 1,
                type = PeqFilterType.PEAKING,
                freqHz = (17_000f + (idx - count) * 1_000f).coerceAtMost(20_000f),
                gainDb = 0f,
                qFactor = 1.0f
            )
        }
    }
}
