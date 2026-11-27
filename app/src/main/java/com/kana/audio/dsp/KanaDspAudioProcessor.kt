package com.kana.audio.dsp

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import com.kana.settings.EqEngineMode
import com.kana.settings.EqProcessingPrecision
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

data class DspSnapshot(
    val version: Long = 0L,
    val bitPerfectBypass: Boolean = false,
    val masterEnabled: Boolean = true,
    val abBypassed: Boolean = false,
    val activeEqMode: EqEngineMode = EqEngineMode.GRAPHIC_10,
    val precision: EqProcessingPrecision = EqProcessingPrecision.FLOAT_32,
    val smoothTransition: Boolean = true,
    val graphicGains: List<Float> = List(10) { 0f },
    val peqBands: List<PeqBand> = defaultPeqBands().take(8),
    val autoEqEnabled: Boolean = false,
    val autoEqStrength: Float = 85f,
    val autoEqGraphicCurve: List<Float> = List(10) { 0f },
    val autoEqPeqBands: List<PeqBand> = emptyList(),
    val autoEqPreampDb: Float = 0f,
    val preAmpDb: Float = 0f,
    val autoHeadroomEnabled: Boolean = true,
    val dvcEnabled: Boolean = false,
    val systemVolumeFraction: Float = 1f,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -0.8f,
    val limiterAttackMs: Float = 8f,
    val limiterReleaseMs: Float = 90f,
    val limiterPostGainDb: Float = 0f,
    val bassTunerEnabled: Boolean = false,
    val bassTunerMode: BassTunerMode = BassTunerMode.NATURAL,
    val bassGainDb: Float = 0f,
    val bassCutoffHz: Float = 85f,
    val trebleToneDb: Float = 0f,
    val virtualizerPct: Float = 0f,
    val crossfeedPct: Float = 0f,
    val reverbEnabled: Boolean = false,
    val reverbPreset: ReverbRoomPreset = ReverbRoomPreset.STUDIO,
    val reverbMixPct: Float = 0f,
    val channelBalance: Float = 0f
)

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class KanaDspAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var latestSnapshot = DspSnapshot()
    private var appliedSnapshotVersion = -1L
    private var appliedSampleRate = -1

    private val _telemetry = MutableStateFlow(DspLiveTelemetry())
    val telemetry: StateFlow<DspLiveTelemetry> = _telemetry.asStateFlow()

    // Filter banks
    private val graphicBiquads = Array(10) { StereoBiquad() }
    private val peqBiquads = Array(10) { StereoBiquad() }
    private val autoEqGraphicBiquads = Array(10) { StereoBiquad() }
    private val autoEqPeqBiquads = Array(MAX_AUTO_EQ_PEQ) { StereoBiquad() }

    private val bassShelfBiquad = StereoBiquad()
    private val bassSubLpfBiquad = StereoBiquad()
    private val trebleShelfBiquad = StereoBiquad()
    private val virtualizerBassSplitLpf = StereoBiquad()
    private val dvcLowShelfBiquad = StereoBiquad()
    private val dvcHighShelfBiquad = StereoBiquad()

    // Wet/dry bypass ramp (smoothly toggles EQ / A-B with zero clicks)
    private var wetMix = 1.0
    private var targetWetMix = 1.0
    private var wetStep = 0.0

    // Computed gain stages
    private var inputLinearGain = 1.0
    private var targetInputLinearGain = 1.0
    private var inputGainStep = 0.0
    private var computedAutoHeadroomDb = 0.0
    private var postLimiterLinearGain = 1.0
    private var leftBalanceGain = 1.0
    private var rightBalanceGain = 1.0

    // Crossfeed ring buffer + 1-pole LPF
    private var crossfeedRingL = DoubleArray(64)
    private var crossfeedRingR = DoubleArray(64)
    private var crossfeedWriteIdx = 0
    private var crossfeedDelaySamples = 12
    private var crossfeedLpfL = 0.0
    private var crossfeedLpfR = 0.0
    private var crossfeedAlpha = 0.1

    // Bass sustained envelope follower
    private var bassEnv = 0.0

    // Schroeder Reverb (4 parallel combs + 2 series all-pass per channel)
    private val combDelaysL = Array(4) { DoubleArray(1) }
    private val combDelaysR = Array(4) { DoubleArray(1) }
    private val combIdxL = IntArray(4)
    private val combIdxR = IntArray(4)
    private val combLpL = DoubleArray(4)
    private val combLpR = DoubleArray(4)
    private var combFeedback = 0.80
    private var combDamp = 0.35

    private val apDelaysL = Array(2) { DoubleArray(1) }
    private val apDelaysR = Array(2) { DoubleArray(1) }
    private val apIdxL = IntArray(2)
    private val apIdxR = IntArray(2)

    // Look-ahead peak limiter
    private var limRingL = DoubleArray(256)
    private var limRingR = DoubleArray(256)
    private var limIdx = 0
    private var limDelaySamples = 192
    private var limEnv = 0.0
    private var limGain = 1.0
    private var limAttackCoeff = 0.0
    private var limReleaseCoeff = 0.0
    private var limThresholdLinear = 0.912

    // 512-point FFT Spectrum Analyzer (zero allocation during queueInput)
    private val fftRing = DoubleArray(FFT_SIZE)
    private var fftWriteIdx = 0
    private val fftReal = DoubleArray(FFT_SIZE)
    private val fftImag = DoubleArray(FFT_SIZE)
    private val hannWindow = DoubleArray(FFT_SIZE) { i ->
        0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))
    }
    private val smoothedBins = FloatArray(SPECTRUM_BIN_COUNT)
    private val binLowIdx = IntArray(SPECTRUM_BIN_COUNT)
    private val binHighIdx = IntArray(SPECTRUM_BIN_COUNT)
    private var telemetrySampleCounter = 0
    private var telemetryEmitIntervalSamples = 1920
    private var maxPeakInWindow = 0.0
    private var maxGrLinearInWindow = 1.0

    // Fast xorshift32 PRNG for TPDF 16-bit dithering
    private var rngState = 0x13579BDF

    fun updateSnapshot(newSnapshot: DspSnapshot) {
        latestSnapshot = newSnapshot
        if (newSnapshot.bitPerfectBypass) {
            _telemetry.value = DspLiveTelemetry(
                sampleRateHz = inputAudioFormat.sampleRate.coerceAtLeast(0),
                isDspProcessing = false
            )
        }
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (latestSnapshot.bitPerfectBypass) {
            return AudioFormat.NOT_SET
        }
        val ch = inputAudioFormat.channelCount
        val enc = inputAudioFormat.encoding
        val supportedEnc = enc == C.ENCODING_PCM_16BIT ||
            enc == C.ENCODING_PCM_24BIT ||
            enc == C.ENCODING_PCM_32BIT ||
            enc == C.ENCODING_PCM_FLOAT
        if (ch !in 1..2 || !supportedEnc || inputAudioFormat.sampleRate <= 0) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun onFlush(streamMetadata: StreamMetadata) {
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(44100)
        allocateDelayLinesForSampleRate(sr)
        resetFilterStates()
        appliedSnapshotVersion = -1L
        appliedSampleRate = sr
        recomputeParametersIfNeeded(forceImmediate = true)
    }

    override fun onReset() {
        resetFilterStates()
        appliedSnapshotVersion = -1L
        appliedSampleRate = -1
        _telemetry.value = DspLiveTelemetry()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val format = inputAudioFormat
        val sr = format.sampleRate
        val ch = format.channelCount
        val enc = format.encoding
        if (sr <= 0 || ch <= 0) return

        recomputeParametersIfNeeded(forceImmediate = false)

        val snap = latestSnapshot
        val useDouble = snap.precision == EqProcessingPrecision.FLOAT_64
        val bytesPerSample = when (enc) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return
        }
        val frameSize = bytesPerSample * ch
        val frameCount = remaining / frameSize
        if (frameCount <= 0) return

        val outBuffer = replaceOutputBuffer(frameCount * frameSize)

        val isStereo = ch == 2
        val activeGraphic = snap.activeEqMode == EqEngineMode.GRAPHIC_10
        val autoEqOn = snap.autoEqEnabled && snap.autoEqStrength > 0.5f
        val autoEqIsPeq = autoEqOn && snap.autoEqPeqBands.isNotEmpty()
        val peqCount = if (activeGraphic) 0 else snap.peqBands.size.coerceAtMost(peqBiquads.size)
        val autoEqPeqCount = if (autoEqIsPeq) snap.autoEqPeqBands.size.coerceAtMost(autoEqPeqBiquads.size) else 0
        val bassOn = snap.bassTunerEnabled && abs(snap.bassGainDb) > 0.05f
        val bassSustained = bassOn && snap.bassGainDb > 0.05f && snap.bassTunerMode == BassTunerMode.SUSTAINED
        val trebleOn = abs(snap.trebleToneDb) > 0.05f
        val dvcOn = snap.dvcEnabled
        val crossfeedAmt = (snap.crossfeedPct / 100f).coerceIn(0f, 1f).toDouble()
        val widthAmt = (snap.virtualizerPct / 100f).coerceIn(0f, 1f).toDouble()
        val reverbOn = snap.reverbEnabled && snap.reverbMixPct > 0.5f
        val reverbWet = (snap.reverbMixPct / 100f).coerceIn(0f, 1f).toDouble() * 0.42
        val limOn = snap.limiterEnabled

        repeat(frameCount) {
            // Smooth parameter ramps
            if (abs(targetWetMix - wetMix) > 1e-6) {
                wetMix += wetStep
                if ((wetStep > 0 && wetMix >= targetWetMix) || (wetStep < 0 && wetMix <= targetWetMix)) {
                    wetMix = targetWetMix
                }
            }
            if (abs(targetInputLinearGain - inputLinearGain) > 1e-6) {
                inputLinearGain += inputGainStep
                if ((inputGainStep > 0 && inputLinearGain >= targetInputLinearGain) ||
                    (inputGainStep < 0 && inputLinearGain <= targetInputLinearGain)
                ) {
                    inputLinearGain = targetInputLinearGain
                }
            }

            // Read PCM frame normalized to [-1.0, 1.0]
            val dryL = readSampleNormalized(inputBuffer, enc)
            val dryR = if (isStereo) readSampleNormalized(inputBuffer, enc) else dryL

            // Fast bypass when fully dry and not ramping
            var outL: Double
            var outR: Double

            if (wetMix <= 1e-5) {
                outL = dryL
                outR = dryR
            } else {
                if (useDouble) {
                    var l = dryL * inputLinearGain
                    var r = dryR * inputLinearGain

                    // 1. DVC equal-loudness contour (subtle Fletcher-Munson compensation below 70% vol)
                    if (dvcOn) {
                        l = dvcLowShelfBiquad.processLeftDouble(l)
                        r = dvcLowShelfBiquad.processRightDouble(r)
                        l = dvcHighShelfBiquad.processLeftDouble(l)
                        r = dvcHighShelfBiquad.processRightDouble(r)
                    }

                    // 2. AutoEq Stage
                    if (autoEqOn) {
                        if (autoEqIsPeq) {
                            for (i in 0 until autoEqPeqCount) {
                                val b = autoEqPeqBiquads[i]
                                if (b.isCurrentlyActive()) {
                                    l = b.processLeftDouble(l)
                                    r = b.processRightDouble(r)
                                }
                            }
                        } else {
                            for (i in 0 until 10) {
                                val b = autoEqGraphicBiquads[i]
                                if (b.isCurrentlyActive()) {
                                    l = b.processLeftDouble(l)
                                    r = b.processRightDouble(r)
                                }
                            }
                        }
                    }

                    // 3. Graphic OR Parametric EQ Stage
                    if (activeGraphic) {
                        for (i in 0 until 10) {
                            val b = graphicBiquads[i]
                            if (b.isCurrentlyActive()) {
                                l = b.processLeftDouble(l)
                                r = b.processRightDouble(r)
                            }
                        }
                    } else {
                        for (i in 0 until peqCount) {
                            val b = peqBiquads[i]
                            if (b.isCurrentlyActive()) {
                                l = b.processLeftDouble(l)
                                r = b.processRightDouble(r)
                            }
                        }
                    }

                    // 4. Bass Tuner + Treble Tone
                    if (bassOn) {
                        l = bassShelfBiquad.processLeftDouble(l)
                        r = bassShelfBiquad.processRightDouble(r)
                        if (bassSustained) {
                            val subL = bassSubLpfBiquad.processLeftDouble(l)
                            val subR = bassSubLpfBiquad.processRightDouble(r)
                            val subPeak = max(abs(subL), abs(subR))
                            bassEnv = if (subPeak > bassEnv) {
                                bassEnv * 0.92 + subPeak * 0.08
                            } else {
                                bassEnv * 0.9992 + subPeak * 0.0008
                            }
                            val drive = 1.0 + (snap.bassGainDb / 12.0).coerceIn(0.0, 1.0) * 1.15
                            val satAmt = 0.22 * (snap.bassGainDb / 12.0).coerceIn(0.0, 1.0)
                            l += (tanh(subL * drive) - subL) * satAmt
                            r += (tanh(subR * drive) - subR) * satAmt
                        }
                    }
                    if (trebleOn) {
                        l = trebleShelfBiquad.processLeftDouble(l)
                        r = trebleShelfBiquad.processRightDouble(r)
                    }

                    // 5. Spatial Stage: Virtualizer (Bass-Mono M/S) + Crossfeed + Reverb
                    if (isStereo && widthAmt > 0.005) {
                        val lowL = virtualizerBassSplitLpf.processLeftDouble(l)
                        val lowR = virtualizerBassSplitLpf.processRightDouble(r)
                        val highL = l - lowL
                        val highR = r - lowR
                        val midLow = 0.5 * (lowL + lowR)
                        val midHigh = 0.5 * (highL + highR)
                        val sideHigh = 0.5 * (highL - highR) * (1.0 + widthAmt * 0.85)
                        l = midLow + midHigh + sideHigh
                        r = midLow + midHigh - sideHigh
                    }

                    if (isStereo && crossfeedAmt > 0.005) {
                        val readIdx = (crossfeedWriteIdx - crossfeedDelaySamples + crossfeedRingL.size) % crossfeedRingL.size
                        val delayedR = crossfeedRingR[readIdx]
                        val delayedL = crossfeedRingL[readIdx]
                        crossfeedRingL[crossfeedWriteIdx] = l
                        crossfeedRingR[crossfeedWriteIdx] = r
                        crossfeedWriteIdx = (crossfeedWriteIdx + 1) % crossfeedRingL.size

                        crossfeedLpfR += crossfeedAlpha * (delayedR - crossfeedLpfR)
                        crossfeedLpfL += crossfeedAlpha * (delayedL - crossfeedLpfL)
                        val feed = crossfeedAmt * 0.34
                        l = l * (1.0 - feed * 0.45) + crossfeedLpfR * feed
                        r = r * (1.0 - feed * 0.45) + crossfeedLpfL * feed
                    }

                    if (reverbOn) {
                        val revPair = processSchroederReverb(l, r)
                        val revL = revPair.first
                        val revR = revPair.second
                        l = l * (1.0 - reverbWet * 0.25) + revL * reverbWet
                        r = r * (1.0 - reverbWet * 0.25) + revR * reverbWet
                    }

                    // 6. Channel Balance
                    l *= leftBalanceGain
                    r *= rightBalanceGain

                    // 7. Look-Ahead Peak Limiter
                    if (limOn) {
                        val limOut = processLimiter(l, r)
                        l = limOut.first * postLimiterLinearGain
                        r = limOut.second * postLimiterLinearGain
                    } else {
                        l *= postLimiterLinearGain
                        r *= postLimiterLinearGain
                    }

                    // Dry/Wet crossfade for smooth bypass
                    if (wetMix < 0.9999) {
                        val dryWeight = 1.0 - wetMix
                        outL = dryL * dryWeight + l * wetMix
                        outR = dryR * dryWeight + r * wetMix
                    } else {
                        outL = l
                        outR = r
                    }
                } else {
                    // 32-bit Float processing path
                    var lf = (dryL * inputLinearGain).toFloat()
                    var rf = (dryR * inputLinearGain).toFloat()

                    if (dvcOn) {
                        lf = dvcLowShelfBiquad.processLeftFloat32(lf)
                        rf = dvcLowShelfBiquad.processRightFloat32(rf)
                        lf = dvcHighShelfBiquad.processLeftFloat32(lf)
                        rf = dvcHighShelfBiquad.processRightFloat32(rf)
                    }

                    if (autoEqOn) {
                        if (autoEqIsPeq) {
                            for (i in 0 until autoEqPeqCount) {
                                val b = autoEqPeqBiquads[i]
                                if (b.isCurrentlyActive()) {
                                    lf = b.processLeftFloat32(lf)
                                    rf = b.processRightFloat32(rf)
                                }
                            }
                        } else {
                            for (i in 0 until 10) {
                                val b = autoEqGraphicBiquads[i]
                                if (b.isCurrentlyActive()) {
                                    lf = b.processLeftFloat32(lf)
                                    rf = b.processRightFloat32(rf)
                                }
                            }
                        }
                    }

                    if (activeGraphic) {
                        for (i in 0 until 10) {
                            val b = graphicBiquads[i]
                            if (b.isCurrentlyActive()) {
                                lf = b.processLeftFloat32(lf)
                                rf = b.processRightFloat32(rf)
                            }
                        }
                    } else {
                        for (i in 0 until peqCount) {
                            val b = peqBiquads[i]
                            if (b.isCurrentlyActive()) {
                                lf = b.processLeftFloat32(lf)
                                rf = b.processRightFloat32(rf)
                            }
                        }
                    }

                    var l = lf.toDouble()
                    var r = rf.toDouble()

                    if (bassOn) {
                        l = bassShelfBiquad.processLeftFloat32(lf).toDouble()
                        r = bassShelfBiquad.processRightFloat32(rf).toDouble()
                        if (bassSustained) {
                            val subL = bassSubLpfBiquad.processLeftFloat32(l.toFloat()).toDouble()
                            val subR = bassSubLpfBiquad.processRightFloat32(r.toFloat()).toDouble()
                            val drive = 1.0 + (snap.bassGainDb / 12.0).coerceIn(0.0, 1.0) * 1.15
                            val satAmt = 0.22 * (snap.bassGainDb / 12.0).coerceIn(0.0, 1.0)
                            l += (tanh(subL * drive) - subL) * satAmt
                            r += (tanh(subR * drive) - subR) * satAmt
                        }
                    }
                    if (trebleOn) {
                        l = trebleShelfBiquad.processLeftFloat32(l.toFloat()).toDouble()
                        r = trebleShelfBiquad.processRightFloat32(r.toFloat()).toDouble()
                    }

                    if (isStereo && widthAmt > 0.005) {
                        val lowL = virtualizerBassSplitLpf.processLeftFloat32(l.toFloat()).toDouble()
                        val lowR = virtualizerBassSplitLpf.processRightFloat32(r.toFloat()).toDouble()
                        val highL = l - lowL
                        val highR = r - lowR
                        val midLow = 0.5 * (lowL + lowR)
                        val midHigh = 0.5 * (highL + highR)
                        val sideHigh = 0.5 * (highL - highR) * (1.0 + widthAmt * 0.85)
                        l = midLow + midHigh + sideHigh
                        r = midLow + midHigh - sideHigh
                    }

                    if (isStereo && crossfeedAmt > 0.005) {
                        val readIdx = (crossfeedWriteIdx - crossfeedDelaySamples + crossfeedRingL.size) % crossfeedRingL.size
                        val delayedR = crossfeedRingR[readIdx]
                        val delayedL = crossfeedRingL[readIdx]
                        crossfeedRingL[crossfeedWriteIdx] = l
                        crossfeedRingR[crossfeedWriteIdx] = r
                        crossfeedWriteIdx = (crossfeedWriteIdx + 1) % crossfeedRingL.size

                        crossfeedLpfR += crossfeedAlpha * (delayedR - crossfeedLpfR)
                        crossfeedLpfL += crossfeedAlpha * (delayedL - crossfeedLpfL)
                        val feed = crossfeedAmt * 0.34
                        l = l * (1.0 - feed * 0.45) + crossfeedLpfR * feed
                        r = r * (1.0 - feed * 0.45) + crossfeedLpfL * feed
                    }

                    if (reverbOn) {
                        val revPair = processSchroederReverb(l, r)
                        l = l * (1.0 - reverbWet * 0.25) + revPair.first * reverbWet
                        r = r * (1.0 - reverbWet * 0.25) + revPair.second * reverbWet
                    }

                    l *= leftBalanceGain
                    r *= rightBalanceGain

                    if (limOn) {
                        val limOut = processLimiter(l, r)
                        l = limOut.first * postLimiterLinearGain
                        r = limOut.second * postLimiterLinearGain
                    } else {
                        l *= postLimiterLinearGain
                        r *= postLimiterLinearGain
                    }

                    if (wetMix < 0.9999) {
                        val dryWeight = 1.0 - wetMix
                        outL = dryL * dryWeight + l * wetMix
                        outR = dryR * dryWeight + r * wetMix
                    } else {
                        outL = l
                        outR = r
                    }
                }
            }

            // Advance smooth biquad coefficient ramps once per stereo frame
            advanceAllBiquadRamps()

            // Feed spectrum FFT ring buffer + track output peak
            val mono = 0.5 * (outL + outR)
            fftRing[fftWriteIdx] = mono
            fftWriteIdx = (fftWriteIdx + 1) and (FFT_SIZE - 1)
            val absPeak = max(abs(outL), abs(outR))
            if (absPeak > maxPeakInWindow) maxPeakInWindow = absPeak

            telemetrySampleCounter++
            if (telemetrySampleCounter >= telemetryEmitIntervalSamples) {
                telemetrySampleCounter = 0
                emitTelemetry(sr)
            }

            // Write output PCM sample
            writeSampleNormalized(outBuffer, enc, outL, applyDither = wetMix > 0.001)
            if (isStereo) {
                writeSampleNormalized(outBuffer, enc, outR, applyDither = wetMix > 0.001)
            }
        }

        outBuffer.flip()
    }

    private fun advanceAllBiquadRamps() {
        for (i in 0 until 10) {
            graphicBiquads[i].advanceRamp()
            peqBiquads[i].advanceRamp()
            autoEqGraphicBiquads[i].advanceRamp()
        }
        for (i in 0 until MAX_AUTO_EQ_PEQ) {
            autoEqPeqBiquads[i].advanceRamp()
        }
        bassShelfBiquad.advanceRamp()
        bassSubLpfBiquad.advanceRamp()
        trebleShelfBiquad.advanceRamp()
        virtualizerBassSplitLpf.advanceRamp()
        dvcLowShelfBiquad.advanceRamp()
        dvcHighShelfBiquad.advanceRamp()
    }

    private fun allocateDelayLinesForSampleRate(sr: Int) {
        val ratio = sr / 44100.0
        crossfeedDelaySamples = (0.00026 * sr).toInt().coerceIn(4, 60)
        val cfBufSize = crossfeedDelaySamples + 8
        if (crossfeedRingL.size != cfBufSize) {
            crossfeedRingL = DoubleArray(cfBufSize)
            crossfeedRingR = DoubleArray(cfBufSize)
        } else {
            crossfeedRingL.fill(0.0)
            crossfeedRingR.fill(0.0)
        }
        crossfeedWriteIdx = 0
        crossfeedLpfL = 0.0
        crossfeedLpfR = 0.0
        crossfeedAlpha = (1.0 - exp(-2.0 * PI * 700.0 / sr)).coerceIn(0.01, 0.9)

        // Freeverb prime comb lengths scaled by sample rate
        val combBase = intArrayOf(1116, 1188, 1277, 1356)
        val stereoSpread = (23 * ratio).toInt().coerceAtLeast(8)
        for (i in 0 until 4) {
            val lenL = (combBase[i] * ratio).toInt().coerceAtLeast(64)
            val lenR = lenL + stereoSpread
            if (combDelaysL[i].size != lenL) combDelaysL[i] = DoubleArray(lenL) else combDelaysL[i].fill(0.0)
            if (combDelaysR[i].size != lenR) combDelaysR[i] = DoubleArray(lenR) else combDelaysR[i].fill(0.0)
            combIdxL[i] = 0
            combIdxR[i] = 0
            combLpL[i] = 0.0
            combLpR[i] = 0.0
        }

        val apBase = intArrayOf(556, 441)
        for (i in 0 until 2) {
            val lenL = (apBase[i] * ratio).toInt().coerceAtLeast(32)
            val lenR = lenL + stereoSpread
            if (apDelaysL[i].size != lenL) apDelaysL[i] = DoubleArray(lenL) else apDelaysL[i].fill(0.0)
            if (apDelaysR[i].size != lenR) apDelaysR[i] = DoubleArray(lenR) else apDelaysR[i].fill(0.0)
            apIdxL[i] = 0
            apIdxR[i] = 0
        }

        // Limiter 3.5 ms look-ahead buffer
        limDelaySamples = (0.0035 * sr).toInt().coerceIn(32, 1024)
        val limCap = limDelaySamples + 4
        if (limRingL.size != limCap) {
            limRingL = DoubleArray(limCap)
            limRingR = DoubleArray(limCap)
        } else {
            limRingL.fill(0.0)
            limRingR.fill(0.0)
        }
        limIdx = 0
        limEnv = 0.0
        limGain = 1.0

        // FFT bin mapping (20 log-spaced bands from 30 Hz .. 16 kHz)
        val minF = 30.0
        val maxF = min(16000.0, sr * 0.45)
        val binHz = sr.toDouble() / FFT_SIZE
        for (b in 0 until SPECTRUM_BIN_COUNT) {
            val f0 = minF * (maxF / minF).pow(b.toDouble() / SPECTRUM_BIN_COUNT)
            val f1 = minF * (maxF / minF).pow((b + 1).toDouble() / SPECTRUM_BIN_COUNT)
            val idx0 = (f0 / binHz).toInt().coerceIn(1, FFT_SIZE / 2 - 1)
            val idx1 = (f1 / binHz).toInt().coerceIn(idx0, FFT_SIZE / 2 - 1)
            binLowIdx[b] = idx0
            binHighIdx[b] = idx1
        }
        telemetryEmitIntervalSamples = (sr * 0.040).toInt().coerceIn(512, 8192)
    }

    private fun resetFilterStates() {
        for (b in graphicBiquads) b.resetState()
        for (b in peqBiquads) b.resetState()
        for (b in autoEqGraphicBiquads) b.resetState()
        for (b in autoEqPeqBiquads) b.resetState()
        bassShelfBiquad.resetState()
        bassSubLpfBiquad.resetState()
        trebleShelfBiquad.resetState()
        virtualizerBassSplitLpf.resetState()
        dvcLowShelfBiquad.resetState()
        dvcHighShelfBiquad.resetState()
        fftRing.fill(0.0)
        smoothedBins.fill(0f)
        bassEnv = 0.0
        maxPeakInWindow = 0.0
        maxGrLinearInWindow = 1.0
    }

    private fun recomputeParametersIfNeeded(forceImmediate: Boolean) {
        val snap = latestSnapshot
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(44100)
        if (snap.version == appliedSnapshotVersion && sr == appliedSampleRate) {
            return
        }

        val srD = sr.toDouble()
        val rampSamples = if (forceImmediate || !snap.smoothTransition) 1 else (sr * 0.018).toInt().coerceAtLeast(16)

        // Smooth dry/wet target
        val wantActive = snap.masterEnabled && !snap.abBypassed
        targetWetMix = if (wantActive) 1.0 else 0.0
        if (forceImmediate || !snap.smoothTransition) {
            wetMix = targetWetMix
            wetStep = 0.0
        } else {
            wetStep = (targetWetMix - wetMix) / rampSamples.toDouble()
        }

        val activeBiquadCoeffs = ArrayList<BiquadCoefficients>(24)

        // Graphic 10-band biquads (constant Q = 1.414)
        for (i in 0 until 10) {
            val gain = if (snap.activeEqMode == EqEngineMode.GRAPHIC_10) {
                snap.graphicGains.getOrElse(i) { 0f }.toDouble()
            } else 0.0
            val c = BiquadMath.design(
                kind = BiquadKind.PEAKING,
                freqHz = GRAPHIC_EQ_FREQUENCIES_HZ[i].toDouble(),
                gainDb = gain,
                qFactor = 1.414,
                sampleRateHz = srD
            )
            graphicBiquads[i].setCoefficients(c, rampSamples)
            if (!c.isIdentity) activeBiquadCoeffs += c
        }

        // Parametric biquads
        for (i in peqBiquads.indices) {
            val band = if (snap.activeEqMode == EqEngineMode.PARAMETRIC_8) snap.peqBands.getOrNull(i) else null
            val c = if (band != null) BiquadMath.designForPeq(band, srD) else BiquadCoefficients()
            peqBiquads[i].setCoefficients(c, rampSamples)
            if (!c.isIdentity) activeBiquadCoeffs += c
        }

        // AutoEq biquads
        val autoScale = if (snap.autoEqEnabled) (snap.autoEqStrength / 100f).coerceIn(0f, 1f).toDouble() else 0.0
        val useAutoPeq = autoScale > 0.005 && snap.autoEqPeqBands.isNotEmpty()
        for (i in 0 until 10) {
            val gain = if (autoScale > 0.005 && !useAutoPeq) {
                snap.autoEqGraphicCurve.getOrElse(i) { 0f }.toDouble() * autoScale
            } else 0.0
            val c = BiquadMath.design(
                kind = BiquadKind.PEAKING,
                freqHz = GRAPHIC_EQ_FREQUENCIES_HZ[i].toDouble(),
                gainDb = gain,
                qFactor = 1.414,
                sampleRateHz = srD
            )
            autoEqGraphicBiquads[i].setCoefficients(c, rampSamples)
            if (!c.isIdentity) activeBiquadCoeffs += c
        }
        for (i in autoEqPeqBiquads.indices) {
            val band = if (useAutoPeq) snap.autoEqPeqBands.getOrNull(i) else null
            val c = if (band != null) {
                BiquadMath.designForPeq(band.copy(gainDb = (band.gainDb * autoScale).toFloat()), srD)
            } else BiquadCoefficients()
            autoEqPeqBiquads[i].setCoefficients(c, rampSamples)
            if (!c.isIdentity) activeBiquadCoeffs += c
        }

        // Bass Tuner & Treble Tone
        val bassGain = if (snap.bassTunerEnabled) snap.bassGainDb.toDouble() else 0.0
        val bassC = BiquadMath.design(
            kind = BiquadKind.LOW_SHELF,
            freqHz = snap.bassCutoffHz.toDouble(),
            gainDb = bassGain,
            qFactor = 0.72,
            sampleRateHz = srD
        )
        bassShelfBiquad.setCoefficients(bassC, rampSamples)
        if (!bassC.isIdentity) activeBiquadCoeffs += bassC

        val bassLpfC = BiquadMath.design(
            kind = BiquadKind.LOW_PASS,
            freqHz = (snap.bassCutoffHz * 1.15).coerceIn(45.0, 220.0),
            gainDb = 0.0,
            qFactor = 0.707,
            sampleRateHz = srD
        )
        bassSubLpfBiquad.setCoefficients(bassLpfC, rampSamples)

        val trebleC = BiquadMath.design(
            kind = BiquadKind.HIGH_SHELF,
            freqHz = 6500.0,
            gainDb = snap.trebleToneDb.toDouble(),
            qFactor = 0.707,
            sampleRateHz = srD
        )
        trebleShelfBiquad.setCoefficients(trebleC, rampSamples)
        if (!trebleC.isIdentity) activeBiquadCoeffs += trebleC

        virtualizerBassSplitLpf.setCoefficients(
            BiquadMath.design(BiquadKind.LOW_PASS, 120.0, 0.0, 0.707, srD),
            rampSamples
        )

        // DVC: dynamic loudness boost at lower playback volumes + preserves headroom
        val volRatio = snap.systemVolumeFraction.coerceIn(0.05f, 1f)
        val loudnessFactor = if (snap.dvcEnabled) ((0.75f - volRatio) / 0.70f).coerceIn(0f, 1f).toDouble() else 0.0
        val dvcLowC = BiquadMath.design(BiquadKind.LOW_SHELF, 95.0, loudnessFactor * 3.8, 0.65, srD)
        val dvcHighC = BiquadMath.design(BiquadKind.HIGH_SHELF, 8500.0, loudnessFactor * 2.4, 0.70, srD)
        dvcLowShelfBiquad.setCoefficients(dvcLowC, rampSamples)
        dvcHighShelfBiquad.setCoefficients(dvcHighC, rampSamples)
        if (!dvcLowC.isIdentity) activeBiquadCoeffs += dvcLowC
        if (!dvcHighC.isIdentity) activeBiquadCoeffs += dvcHighC

        // Exact frequency-domain peak boost inspection for Auto-Headroom
        var maxBoostDb = 0.0
        if (snap.autoHeadroomEnabled && activeBiquadCoeffs.isNotEmpty()) {
            val probeCount = 28
            for (k in 0 until probeCount) {
                val f = 24.0 * (18000.0 / 24.0).pow(k.toDouble() / (probeCount - 1))
                var totalDb = 0.0
                for (c in activeBiquadCoeffs) {
                    totalDb += BiquadMath.magnitudeDb(c, f, srD)
                }
                if (totalDb > maxBoostDb) maxBoostDb = totalDb
            }
        }
        computedAutoHeadroomDb = if (snap.autoHeadroomEnabled) -(maxBoostDb * 0.85).coerceIn(0.0, 14.0) else 0.0

        val autoEqPreamp = if (autoScale > 0.005) snap.autoEqPreampDb * autoScale else 0.0
        val totalPreAmpDb = snap.preAmpDb + autoEqPreamp + computedAutoHeadroomDb
        targetInputLinearGain = dbToLinear(totalPreAmpDb)
        if (forceImmediate || !snap.smoothTransition) {
            inputLinearGain = targetInputLinearGain
            inputGainStep = 0.0
        } else {
            inputGainStep = (targetInputLinearGain - inputLinearGain) / rampSamples.toDouble()
        }

        // Balance (constant-law smooth L/R pan)
        val bal = snap.channelBalance.coerceIn(-1f, 1f).toDouble()
        leftBalanceGain = if (bal > 0.0) (1.0 - bal).coerceIn(0.0, 1.0) else 1.0
        rightBalanceGain = if (bal < 0.0) (1.0 + bal).coerceIn(0.0, 1.0) else 1.0

        // Reverb preset parameters
        when (snap.reverbPreset) {
            ReverbRoomPreset.SMALL_ROOM -> {
                combFeedback = 0.72
                combDamp = 0.45
            }
            ReverbRoomPreset.STUDIO -> {
                combFeedback = 0.78
                combDamp = 0.35
            }
            ReverbRoomPreset.MEDIUM_HALL -> {
                combFeedback = 0.85
                combDamp = 0.25
            }
            ReverbRoomPreset.CATHEDRAL -> {
                combFeedback = 0.90
                combDamp = 0.18
            }
        }

        // Limiter coefficients
        limThresholdLinear = dbToLinear(snap.limiterThresholdDb.toDouble()).coerceIn(0.25, 1.0)
        postLimiterLinearGain = dbToLinear(snap.limiterPostGainDb.toDouble())
        val attSec = (snap.limiterAttackMs / 1000.0).coerceIn(0.0005, 0.08)
        val relSec = (snap.limiterReleaseMs / 1000.0).coerceIn(0.015, 0.8)
        limAttackCoeff = exp(-1.0 / (attSec * srD))
        limReleaseCoeff = exp(-1.0 / (relSec * srD))

        appliedSnapshotVersion = snap.version
        appliedSampleRate = sr
    }

    private var reverbOutL = 0.0
    private var reverbOutR = 0.0
    private fun processSchroederReverb(inL: Double, inR: Double): Pair<Double, Double> {
        val monoIn = (inL + inR) * 0.25
        var sumL = 0.0
        var sumR = 0.0

        for (i in 0 until 4) {
            val bufL = combDelaysL[i]
            val idxL = combIdxL[i]
            val outL = bufL[idxL]
            combLpL[i] = outL * (1.0 - combDamp) + combLpL[i] * combDamp
            bufL[idxL] = monoIn + combLpL[i] * combFeedback
            combIdxL[i] = (idxL + 1) % bufL.size
            sumL += outL

            val bufR = combDelaysR[i]
            val idxR = combIdxR[i]
            val outR = bufR[idxR]
            combLpR[i] = outR * (1.0 - combDamp) + combLpR[i] * combDamp
            bufR[idxR] = monoIn + combLpR[i] * combFeedback
            combIdxR[i] = (idxR + 1) % bufR.size
            sumR += outR
        }

        // 2 series allpass diffusers
        var apL = sumL * 0.25
        var apR = sumR * 0.25
        for (i in 0 until 2) {
            val bufL = apDelaysL[i]
            val idxL = apIdxL[i]
            val bufOutL = bufL[idxL]
            val newValL = apL + bufOutL * 0.5
            bufL[idxL] = newValL
            apIdxL[i] = (idxL + 1) % bufL.size
            apL = bufOutL - apL

            val bufR = apDelaysR[i]
            val idxR = apIdxR[i]
            val bufOutR = bufR[idxR]
            val newValR = apR + bufOutR * 0.5
            bufR[idxR] = newValR
            apIdxR[i] = (idxR + 1) % bufR.size
            apR = bufOutR - apR
        }
        reverbOutL = apL
        reverbOutR = apR
        return reverbOutL to reverbOutR
    }

    private fun processLimiter(inL: Double, inR: Double): Pair<Double, Double> {
        val bufSize = limRingL.size
        val readIdx = (limIdx - limDelaySamples + bufSize) % bufSize
        val delayedL = limRingL[readIdx]
        val delayedR = limRingR[readIdx]
        limRingL[limIdx] = inL
        limRingR[limIdx] = inR
        limIdx = (limIdx + 1) % bufSize

        val peak = max(abs(inL), abs(inR))
        limEnv = max(peak, limReleaseCoeff * limEnv)

        val targetGain = if (limEnv > limThresholdLinear && limEnv > 1e-9) {
            limThresholdLinear / limEnv
        } else {
            1.0
        }
        limGain = if (targetGain < limGain) {
            limAttackCoeff * limGain + (1.0 - limAttackCoeff) * targetGain
        } else {
            limReleaseCoeff * limGain + (1.0 - limReleaseCoeff) * targetGain
        }

        // Guarantee brickwall ceiling at limiterThresholdDb (continuous gain release via limGain)
        val delayedPeak = max(abs(delayedL), abs(delayedR))
        if (delayedPeak * limGain > limThresholdLinear && delayedPeak > 1e-9) {
            limGain = limThresholdLinear / delayedPeak
        }
        if (limGain < maxGrLinearInWindow) maxGrLinearInWindow = limGain

        val outL = (delayedL * limGain).coerceIn(-0.999, 0.999)
        val outR = (delayedR * limGain).coerceIn(-0.999, 0.999)
        return outL to outR
    }

    private fun emitTelemetry(sampleRateHz: Int) {
        // Copy circular ring into fftReal with Hann window
        for (i in 0 until FFT_SIZE) {
            val sample = fftRing[(fftWriteIdx + i) and (FFT_SIZE - 1)]
            fftReal[i] = sample * hannWindow[i]
            fftImag[i] = 0.0
        }

        // In-place Cooley-Tukey Radix-2 FFT
        fftInPlace(fftReal, fftImag)

        // Map magnitude into 20 log-spaced perceptual bins
        val normFactor = 2.0 / FFT_SIZE
        for (b in 0 until SPECTRUM_BIN_COUNT) {
            var peakMag = 0.0
            val lo = binLowIdx[b]
            val hi = binHighIdx[b]
            for (k in lo..hi) {
                val mag = hypot(fftReal[k], fftImag[k]) * normFactor
                if (mag > peakMag) peakMag = mag
            }
            val db = 20.0 * log10(peakMag.coerceAtLeast(1e-5))
            val norm = ((db + 64.0) / 60.0).toFloat().coerceIn(0f, 1f)
            val prev = smoothedBins[b]
            smoothedBins[b] = if (norm > prev) {
                prev * 0.35f + norm * 0.65f
            } else {
                prev * 0.78f + norm * 0.22f
            }
        }

        val peakDb = (20.0 * log10(maxPeakInWindow.coerceAtLeast(1e-5))).toFloat().coerceIn(-96f, 0f)
        val grDb = (20.0 * log10(maxGrLinearInWindow.coerceIn(0.05, 1.0))).toFloat()
        maxPeakInWindow = 0.0
        maxGrLinearInWindow = 1.0

        _telemetry.value = DspLiveTelemetry(
            spectrumBins = smoothedBins.toList(),
            limiterGainReductionDb = grDb,
            outputPeakDb = peakDb,
            autoHeadroomAttenuationDb = computedAutoHeadroomDb.toFloat(),
            sampleRateHz = sampleRateHz,
            isDspProcessing = wetMix > 0.01
        )
    }

    private fun fftInPlace(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val half = len shr 1
            val ang = -2.0 * PI / len
            val wLenRe = cos(ang)
            val wLenIm = sin(ang)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                for (k in 0 until half) {
                    val uRe = real[i + k]
                    val uIm = imag[i + k]
                    val vRe = real[i + k + half] * wRe - imag[i + k + half] * wIm
                    val vIm = real[i + k + half] * wIm + imag[i + k + half] * wRe
                    real[i + k] = uRe + vRe
                    imag[i + k] = uIm + vIm
                    real[i + k + half] = uRe - vRe
                    imag[i + k + half] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun readSampleNormalized(buf: ByteBuffer, encoding: Int): Double {
        return when (encoding) {
            C.ENCODING_PCM_16BIT -> buf.short.toDouble() / 32768.0
            C.ENCODING_PCM_24BIT -> {
                val b0 = buf.get().toInt() and 0xFF
                val b1 = buf.get().toInt() and 0xFF
                val b2 = buf.get().toInt()
                val raw = (b2 shl 16) or (b1 shl 8) or b0
                raw.toDouble() / 8388608.0
            }
            C.ENCODING_PCM_32BIT -> buf.int.toDouble() / 2147483648.0
            C.ENCODING_PCM_FLOAT -> buf.float.toDouble()
            else -> 0.0
        }
    }

    private fun writeSampleNormalized(buf: ByteBuffer, encoding: Int, sample: Double, applyDither: Boolean) {
        val clamped = sample.coerceIn(-1.0, 1.0)
        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                val dither = if (applyDither) nextTpdfDither() else 0.0
                val scaled = (clamped * 32767.0 + dither).coerceIn(-32768.0, 32767.0)
                buf.putShort(scaled.toInt().toShort())
            }
            C.ENCODING_PCM_24BIT -> {
                val scaled = (clamped * 8388607.0).coerceIn(-8388608.0, 8388607.0).toInt()
                buf.put((scaled and 0xFF).toByte())
                buf.put(((scaled shr 8) and 0xFF).toByte())
                buf.put(((scaled shr 16) and 0xFF).toByte())
            }
            C.ENCODING_PCM_32BIT -> {
                val scaled = (clamped * 2147483647.0).coerceIn(-2147483648.0, 2147483647.0).toInt()
                buf.putInt(scaled)
            }
            C.ENCODING_PCM_FLOAT -> {
                buf.putFloat(clamped.toFloat())
            }
        }
    }

    private fun nextTpdfDither(): Double {
        val r1 = nextRandUnit()
        val r2 = nextRandUnit()
        return r1 - r2
    }

    private fun nextRandUnit(): Double {
        var x = rngState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngState = x
        return (x and 0x7FFFFFFF).toDouble() / 2147483647.0
    }

    private fun dbToLinear(db: Double): Double = 10.0.pow(db / 20.0)

    companion object {
        private const val FFT_SIZE = 512
        private const val MAX_AUTO_EQ_PEQ = 16
    }
}
