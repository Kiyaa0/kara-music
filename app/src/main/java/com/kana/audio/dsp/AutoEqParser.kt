package com.kana.audio.dsp

import com.kana.settings.EqOutputRoute
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ln

object AutoEqParser {

    private val GRAPHIC_EQ_PREFIX = Regex("^GraphicEQ:\\s*(.+)$", RegexOption.IGNORE_CASE)
    private val PREAMP_REGEX = Regex("^Preamp:\\s*([+-]?\\d+(?:\\.\\d+)?)\\s*(?:dB)?", RegexOption.IGNORE_CASE)
    private val APO_FILTER_REGEX = Regex(
        "^Filter\\s*\\d*:\\s*(ON|OFF)\\s+([A-Z]+)\\s+Fc\\s+([\\d.]+)\\s*(?:Hz)?\\s+Gain\\s+([+-]?\\d+(?:\\.\\d+)?)\\s*(?:dB)?(?:\\s+Q\\s+([\\d.]+))?",
        RegexOption.IGNORE_CASE
    )

    /**
     * Parses Wavelet `GraphicEQ:` or EqualizerAPO `Filter N: ON PK/LS/HS ...` `.txt` profiles.
     */
    fun parseAutoEqText(rawName: String, content: String): Result<AutoEqModel> {
        val cleanName = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.')
            .trim()
            .ifEmpty { "Imported AutoEq" }
            .take(42)

        val lines = content.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()

        if (lines.isEmpty()) {
            return Result.failure(IllegalArgumentException("Empty AutoEq file"))
        }

        // 1. Check Wavelet GraphicEQ line
        for (line in lines) {
            val match = GRAPHIC_EQ_PREFIX.find(line) ?: continue
            val pairs = match.groupValues[1]
                .split(';')
                .mapNotNull { token ->
                    val parts = token.trim().split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        val freq = parts[0].toFloatOrNull()
                        val gain = parts[1].toFloatOrNull()
                        if (freq != null && gain != null && freq > 0f) freq to gain.coerceIn(-15f, 15f) else null
                    } else null
                }
                .sortedBy { it.first }

            if (pairs.size >= 3) {
                val bands10 = GRAPHIC_EQ_FREQUENCIES_HZ.map { targetFreq ->
                    interpolateLogFrequency(pairs, targetFreq).coerceIn(-12f, 12f)
                }
                val id = "custom_${cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_${System.currentTimeMillis()}"
                return Result.success(
                    AutoEqModel(
                        id = id,
                        name = cleanName,
                        category = "Imported",
                        target = "Wavelet GraphicEQ",
                        curve10Band = bands10,
                        parametricBands = emptyList(),
                        preampDb = 0f,
                        isCustomImported = true
                    )
                )
            }
        }

        // 2. Check EqualizerAPO Parametric format
        var preampDb = 0f
        val parsedPeq = mutableListOf<PeqBand>()
        var nextId = 1

        for (line in lines) {
            PREAMP_REGEX.find(line)?.let { m ->
                preampDb = (m.groupValues[1].toFloatOrNull() ?: 0f).coerceIn(-12f, 12f)
                return@let
            }
            val filterMatch = APO_FILTER_REGEX.find(line) ?: continue
            val enabled = filterMatch.groupValues[1].equals("ON", ignoreCase = true)
            if (!enabled) continue

            val typeStr = filterMatch.groupValues[2].uppercase()
            val fc = (filterMatch.groupValues[3].toFloatOrNull() ?: continue).coerceIn(20f, 20000f)
            val gain = (filterMatch.groupValues[4].toFloatOrNull() ?: continue).coerceIn(-15f, 15f)
            val q = (filterMatch.groupValues[5].toFloatOrNull() ?: 0.71f).coerceIn(0.25f, 12f)

            val peqType = when {
                typeStr.startsWith("LS") -> PeqFilterType.LOW_SHELF
                typeStr.startsWith("HS") -> PeqFilterType.HIGH_SHELF
                typeStr == "PK" || typeStr == "PEQ" -> PeqFilterType.PEAKING
                else -> PeqFilterType.PEAKING
            }

            if (parsedPeq.size < 16) {
                parsedPeq += PeqBand(
                    id = nextId++,
                    type = peqType,
                    freqHz = fc,
                    gainDb = gain,
                    qFactor = q
                )
            }
        }

        if (parsedPeq.isNotEmpty()) {
            // Compute 10-band curve representation from the exact biquad response at 48 kHz
            val coeffs = parsedPeq.map { BiquadMath.designForPeq(it, 48_000.0) }
            val curve10 = GRAPHIC_EQ_FREQUENCIES_HZ.map { f ->
                var db = 0.0
                for (c in coeffs) {
                    db += BiquadMath.magnitudeDb(c, f.toDouble(), 48_000.0)
                }
                db.toFloat().coerceIn(-12f, 12f)
            }
            val id = "custom_${cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_${System.currentTimeMillis()}"
            return Result.success(
                AutoEqModel(
                    id = id,
                    name = cleanName,
                    category = "Imported",
                    target = "Parametric APO (${parsedPeq.size} bands)",
                    curve10Band = curve10,
                    parametricBands = parsedPeq,
                    preampDb = preampDb,
                    isCustomImported = true
                )
            )
        }

        return Result.failure(IllegalArgumentException("Unsupported AutoEq format. Expected GraphicEQ or EqualizerAPO filters."))
    }

    private fun interpolateLogFrequency(sortedPairs: List<Pair<Float, Float>>, targetFreq: Float): Float {
        if (targetFreq <= sortedPairs.first().first) return sortedPairs.first().second
        if (targetFreq >= sortedPairs.last().first) return sortedPairs.last().second

        val targetLog = ln(targetFreq.toDouble())
        for (i in 0 until sortedPairs.lastIndex) {
            val (f1, g1) = sortedPairs[i]
            val (f2, g2) = sortedPairs[i + 1]
            if (targetFreq in f1..f2) {
                val log1 = ln(f1.toDouble())
                val log2 = ln(f2.toDouble())
                val span = (log2 - log1).coerceAtLeast(1e-6)
                val t = ((targetLog - log1) / span).toFloat().coerceIn(0f, 1f)
                return g1 + (g2 - g1) * t
            }
        }
        return 0f
    }
}

data class EqPersistentStoreData(
    val profiles: Map<EqOutputRoute, EqDeviceProfileState> = EqOutputRoute.entries.associateWith { EqDeviceProfileState() },
    val customPresets: LinkedHashMap<String, List<Float>> = linkedMapOf(),
    val customAutoEqModels: List<AutoEqModel> = emptyList()
)

object EqBackupSerializer {
    private const val VERSION = 1

    fun toJson(data: EqPersistentStoreData): String {
        val root = JSONObject()
        root.put("version", VERSION)

        val profilesObj = JSONObject()
        data.profiles.forEach { (route, profile) ->
            profilesObj.put(route.name, serializeProfile(profile))
        }
        root.put("profiles", profilesObj)

        val presetsObj = JSONObject()
        data.customPresets.forEach { (name, gains) ->
            val arr = JSONArray()
            gains.forEach { arr.put(it.toDouble()) }
            presetsObj.put(name, arr)
        }
        root.put("customPresets", presetsObj)

        val autoEqArr = JSONArray()
        data.customAutoEqModels.forEach { model ->
            autoEqArr.put(serializeAutoEqModel(model))
        }
        root.put("customAutoEqModels", autoEqArr)

        return root.toString(2)
    }

    fun fromJson(jsonText: String): Result<EqPersistentStoreData> {
        return try {
            val root = JSONObject(jsonText)

            val profiles = EqOutputRoute.entries.associateWith { EqDeviceProfileState() }.toMutableMap()
            val profilesObj = root.optJSONObject("profiles")
            if (profilesObj != null) {
                for (route in EqOutputRoute.entries) {
                    val pObj = profilesObj.optJSONObject(route.name)
                    if (pObj != null) {
                        profiles[route] = deserializeProfile(pObj)
                    }
                }
            }

            val customPresets = linkedMapOf<String, List<Float>>()
            val presetsObj = root.optJSONObject("customPresets")
            if (presetsObj != null) {
                val keys = presetsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = presetsObj.optJSONArray(key) ?: continue
                    if (arr.length() == 10) {
                        customPresets[key] = List(10) { idx ->
                            arr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f)
                        }
                    }
                }
            }

            val customAutoEq = mutableListOf<AutoEqModel>()
            val autoEqArr = root.optJSONArray("customAutoEqModels")
            if (autoEqArr != null) {
                for (i in 0 until autoEqArr.length()) {
                    val mObj = autoEqArr.optJSONObject(i) ?: continue
                    deserializeAutoEqModel(mObj)?.let { customAutoEq += it }
                }
            }

            Result.success(
                EqPersistentStoreData(
                    profiles = profiles,
                    customPresets = customPresets,
                    customAutoEqModels = customAutoEq
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun serializeProfile(p: EqDeviceProfileState): JSONObject {
        return JSONObject().apply {
            put("isEnabled", p.isEnabled)
            put("activeEqMode", p.activeEqMode.name)
            put("selectedPreset", p.selectedPreset)
            put("bandGains", JSONArray().apply { p.bandGains.forEach { put(it.toDouble()) } })
            if (p.baseBandGains != null) {
                put("baseBandGains", JSONArray().apply { p.baseBandGains.forEach { put(it.toDouble()) } })
            }
            put("autoEqEnabled", p.autoEqEnabled)
            put("autoEqModelId", p.autoEqModelId)
            put("autoEqStrength", p.autoEqStrength.toDouble())
            put("peqBands", JSONArray().apply {
                p.peqBands.forEach { band ->
                    put(JSONObject().apply {
                        put("id", band.id)
                        put("type", band.type.name)
                        put("freqHz", band.freqHz.toDouble())
                        put("gainDb", band.gainDb.toDouble())
                        put("qFactor", band.qFactor.toDouble())
                    })
                }
            })
            put("peqCustomEdited", p.peqCustomEdited)
            put("preAmpDb", p.preAmpDb.toDouble())
            put("limiterEnabled", p.limiterEnabled)
            put("limiterThresholdDb", p.limiterThresholdDb.toDouble())
            put("limiterAttackMs", p.limiterAttackMs.toDouble())
            put("limiterReleaseMs", p.limiterReleaseMs.toDouble())
            put("limiterPostGainDb", p.limiterPostGainDb.toDouble())
            put("bassTunerEnabled", p.bassTunerEnabled)
            put("bassTunerMode", p.bassTunerMode.name)
            put("bassGainDb", p.bassGainDb.toDouble())
            put("bassCutoffHz", p.bassCutoffHz.toDouble())
            put("trebleToneDb", p.trebleToneDb.toDouble())
            put("virtualizerPct", p.virtualizerPct.toDouble())
            put("crossfeedPct", p.crossfeedPct.toDouble())
            put("reverbEnabled", p.reverbEnabled)
            put("reverbPreset", p.reverbPreset.name)
            put("reverbMixPct", p.reverbMixPct.toDouble())
            put("channelBalance", p.channelBalance.toDouble())
        }
    }

    fun deserializeProfile(obj: JSONObject): EqDeviceProfileState {
        val defaults = EqDeviceProfileState()
        val bandGainsArr = obj.optJSONArray("bandGains")
        val bandGains = if (bandGainsArr != null && bandGainsArr.length() == 10) {
            List(10) { idx -> bandGainsArr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f) }
        } else defaults.bandGains

        val baseBandGainsArr = obj.optJSONArray("baseBandGains")
        val baseBandGains = if (baseBandGainsArr != null && baseBandGainsArr.length() == 10) {
            List(10) { idx -> baseBandGainsArr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f) }
        } else null

        val peqArr = obj.optJSONArray("peqBands")
        val peqBands = if (peqArr != null && peqArr.length() > 0) {
            val defaultList = defaultPeqBands()
            val parsed = (0 until peqArr.length()).mapNotNull { idx ->
                val b = peqArr.optJSONObject(idx) ?: return@mapNotNull null
                val type = enumOrDefault(b.optString("type"), PeqFilterType.PEAKING)
                PeqBand(
                    id = b.optInt("id", idx + 1),
                    type = type,
                    freqHz = b.optDouble("freqHz", 1000.0).toFloat().coerceIn(20f, 20000f),
                    gainDb = b.optDouble("gainDb", 0.0).toFloat().coerceIn(-15f, 15f),
                    qFactor = b.optDouble("qFactor", 1.0).toFloat().coerceIn(0.2f, 10f)
                )
            }
            if (parsed.size < defaultList.size) {
                parsed + defaultList.drop(parsed.size)
            } else {
                parsed.take(10)
            }
        } else defaults.peqBands

        return EqDeviceProfileState(
            isEnabled = obj.optBoolean("isEnabled", defaults.isEnabled),
            activeEqMode = enumOrDefault(obj.optString("activeEqMode"), defaults.activeEqMode),
            selectedPreset = obj.optString("selectedPreset", defaults.selectedPreset),
            bandGains = bandGains,
            baseBandGains = baseBandGains,
            autoEqEnabled = obj.optBoolean("autoEqEnabled", defaults.autoEqEnabled),
            autoEqModelId = obj.optString("autoEqModelId", defaults.autoEqModelId),
            autoEqStrength = obj.optDouble("autoEqStrength", defaults.autoEqStrength.toDouble()).toFloat().coerceIn(0f, 100f),
            peqBands = peqBands,
            peqCustomEdited = obj.optBoolean("peqCustomEdited", defaults.peqCustomEdited),
            preAmpDb = obj.optDouble("preAmpDb", defaults.preAmpDb.toDouble()).toFloat().coerceIn(-12f, 12f),
            limiterEnabled = obj.optBoolean("limiterEnabled", defaults.limiterEnabled),
            limiterThresholdDb = obj.optDouble("limiterThresholdDb", defaults.limiterThresholdDb.toDouble()).toFloat().coerceIn(-12f, 0f),
            limiterAttackMs = obj.optDouble("limiterAttackMs", defaults.limiterAttackMs.toDouble()).toFloat().coerceIn(1f, 50f),
            limiterReleaseMs = obj.optDouble("limiterReleaseMs", defaults.limiterReleaseMs.toDouble()).toFloat().coerceIn(20f, 500f),
            limiterPostGainDb = obj.optDouble("limiterPostGainDb", defaults.limiterPostGainDb.toDouble()).toFloat().coerceIn(-6f, 6f),
            bassTunerEnabled = obj.optBoolean("bassTunerEnabled", defaults.bassTunerEnabled),
            bassTunerMode = enumOrDefault(obj.optString("bassTunerMode"), defaults.bassTunerMode),
            bassGainDb = obj.optDouble("bassGainDb", defaults.bassGainDb.toDouble()).toFloat().coerceIn(-6f, 12f),
            bassCutoffHz = obj.optDouble("bassCutoffHz", defaults.bassCutoffHz.toDouble()).toFloat().coerceIn(40f, 180f),
            trebleToneDb = obj.optDouble("trebleToneDb", defaults.trebleToneDb.toDouble()).toFloat().coerceIn(-6f, 12f),
            virtualizerPct = obj.optDouble("virtualizerPct", defaults.virtualizerPct.toDouble()).toFloat().coerceIn(0f, 100f),
            crossfeedPct = obj.optDouble("crossfeedPct", defaults.crossfeedPct.toDouble()).toFloat().coerceIn(0f, 100f),
            reverbEnabled = obj.optBoolean("reverbEnabled", defaults.reverbEnabled),
            reverbPreset = enumOrDefault(obj.optString("reverbPreset"), defaults.reverbPreset),
            reverbMixPct = obj.optDouble("reverbMixPct", defaults.reverbMixPct.toDouble()).toFloat().coerceIn(0f, 100f),
            channelBalance = obj.optDouble("channelBalance", defaults.channelBalance.toDouble()).toFloat().coerceIn(-1f, 1f)
        )
    }

    private fun serializeAutoEqModel(m: AutoEqModel): JSONObject {
        return JSONObject().apply {
            put("id", m.id)
            put("name", m.name)
            put("category", m.category)
            put("target", m.target)
            put("preampDb", m.preampDb.toDouble())
            put("isCustomImported", m.isCustomImported)
            put("curve10Band", JSONArray().apply { m.curve10Band.forEach { put(it.toDouble()) } })
            put("parametricBands", JSONArray().apply {
                m.parametricBands.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("type", b.type.name)
                        put("freqHz", b.freqHz.toDouble())
                        put("gainDb", b.gainDb.toDouble())
                        put("qFactor", b.qFactor.toDouble())
                    })
                }
            })
        }
    }

    private fun deserializeAutoEqModel(obj: JSONObject): AutoEqModel? {
        val id = obj.optString("id")
        val name = obj.optString("name")
        if (id.isBlank() || name.isBlank()) return null

        val curveArr = obj.optJSONArray("curve10Band")
        val curve = if (curveArr != null && curveArr.length() == 10) {
            List(10) { idx -> curveArr.optDouble(idx, 0.0).toFloat().coerceIn(-12f, 12f) }
        } else List(10) { 0f }

        val peqArr = obj.optJSONArray("parametricBands")
        val peq = if (peqArr != null) {
            (0 until peqArr.length()).mapNotNull { idx ->
                val b = peqArr.optJSONObject(idx) ?: return@mapNotNull null
                PeqBand(
                    id = b.optInt("id", idx + 1),
                    type = enumOrDefault(b.optString("type"), PeqFilterType.PEAKING),
                    freqHz = b.optDouble("freqHz", 1000.0).toFloat().coerceIn(20f, 20000f),
                    gainDb = b.optDouble("gainDb", 0.0).toFloat().coerceIn(-15f, 15f),
                    qFactor = b.optDouble("qFactor", 1.0).toFloat().coerceIn(0.25f, 12f)
                )
            }
        } else emptyList()

        return AutoEqModel(
            id = id,
            name = name,
            category = obj.optString("category", "Imported"),
            target = obj.optString("target", "Custom"),
            curve10Band = curve,
            parametricBands = peq,
            preampDb = obj.optDouble("preampDb", 0.0).toFloat().coerceIn(-12f, 12f),
            isCustomImported = obj.optBoolean("isCustomImported", true)
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return try {
            enumValueOf<T>(name)
        } catch (_: IllegalArgumentException) {
            default
        }
    }
}
