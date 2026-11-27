package com.kana.audio.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class BiquadKind {
    PEAKING,
    LOW_SHELF,
    HIGH_SHELF,
    LOW_PASS,
    HIGH_PASS
}

data class BiquadCoefficients(
    val b0: Double = 1.0,
    val b1: Double = 0.0,
    val b2: Double = 0.0,
    val a1: Double = 0.0,
    val a2: Double = 0.0
) {
    val isIdentity: Boolean
        get() = b0 == 1.0 && b1 == 0.0 && b2 == 0.0 && a1 == 0.0 && a2 == 0.0
}

/**
 * RBJ Audio EQ Cookbook stereo biquad filter with optional smooth coefficient interpolation
 * to avoid audible zipper noise / clicks during preset switches or live dragging.
 */
class StereoBiquad {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    private var targetB0 = 1.0
    private var targetB1 = 0.0
    private var targetB2 = 0.0
    private var targetA1 = 0.0
    private var targetA2 = 0.0

    private var rampStepsRemaining = 0
    private var stepB0 = 0.0
    private var stepB1 = 0.0
    private var stepB2 = 0.0
    private var stepA1 = 0.0
    private var stepA2 = 0.0

    // Direct Form II Transposed delay states (Double precision prevents low-freq limit cycles)
    private var z1L = 0.0
    private var z2L = 0.0
    private var z1R = 0.0
    private var z2R = 0.0

    private var active = false

    fun resetState() {
        z1L = 0.0
        z2L = 0.0
        z1R = 0.0
        z2R = 0.0
    }

    fun setCoefficients(coeffs: BiquadCoefficients, rampSamples: Int) {
        if (coeffs.b0 == targetB0 &&
            coeffs.b1 == targetB1 &&
            coeffs.b2 == targetB2 &&
            coeffs.a1 == targetA1 &&
            coeffs.a2 == targetA2
        ) {
            return
        }

        targetB0 = coeffs.b0
        targetB1 = coeffs.b1
        targetB2 = coeffs.b2
        targetA1 = coeffs.a1
        targetA2 = coeffs.a2

        if (rampSamples <= 1) {
            b0 = targetB0
            b1 = targetB1
            b2 = targetB2
            a1 = targetA1
            a2 = targetA2
            rampStepsRemaining = 0
            active = !coeffs.isIdentity
        } else {
            val inv = 1.0 / rampSamples
            stepB0 = (targetB0 - b0) * inv
            stepB1 = (targetB1 - b1) * inv
            stepB2 = (targetB2 - b2) * inv
            stepA1 = (targetA1 - a1) * inv
            stepA2 = (targetA2 - a2) * inv
            rampStepsRemaining = rampSamples
            active = !coeffs.isIdentity ||
                b0 != 1.0 || b1 != 0.0 || b2 != 0.0 || a1 != 0.0 || a2 != 0.0
        }
    }

    fun isCurrentlyActive(): Boolean = active || rampStepsRemaining > 0

    fun processLeftDouble(x: Double): Double {
        if (!active && rampStepsRemaining == 0) return x
        val y = b0 * x + z1L
        z1L = b1 * x - a1 * y + z2L
        z2L = b2 * x - a2 * y
        return y
    }

    fun processRightDouble(x: Double): Double {
        if (!active && rampStepsRemaining == 0) return x
        val y = b0 * x + z1R
        z1R = b1 * x - a1 * y + z2R
        z2R = b2 * x - a2 * y
        return y
    }

    fun advanceRamp() {
        if (rampStepsRemaining > 0) {
            rampStepsRemaining--
            if (rampStepsRemaining == 0) {
                b0 = targetB0
                b1 = targetB1
                b2 = targetB2
                a1 = targetA1
                a2 = targetA2
                active = !(b0 == 1.0 && b1 == 0.0 && b2 == 0.0 && a1 == 0.0 && a2 == 0.0)
            } else {
                b0 += stepB0
                b1 += stepB1
                b2 += stepB2
                a1 += stepA1
                a2 += stepA2
            }
        }
    }

    fun processLeftFloat32(x: Float): Float {
        if (!active && rampStepsRemaining == 0) return x
        val b0f = b0.toFloat()
        val b1f = b1.toFloat()
        val b2f = b2.toFloat()
        val a1f = a1.toFloat()
        val a2f = a2.toFloat()
        val y = b0f * x + z1L.toFloat()
        val nextZ1 = b1f * x - a1f * y + z2L.toFloat()
        val nextZ2 = b2f * x - a2f * y
        z1L = nextZ1.toDouble()
        z2L = nextZ2.toDouble()
        return y
    }

    fun processRightFloat32(x: Float): Float {
        if (!active && rampStepsRemaining == 0) return x
        val b0f = b0.toFloat()
        val b1f = b1.toFloat()
        val b2f = b2.toFloat()
        val a1f = a1.toFloat()
        val a2f = a2.toFloat()
        val y = b0f * x + z1R.toFloat()
        val nextZ1 = b1f * x - a1f * y + z2R.toFloat()
        val nextZ2 = b2f * x - a2f * y
        z1R = nextZ1.toDouble()
        z2R = nextZ2.toDouble()
        return y
    }
}

object BiquadMath {
    private val IDENTITY = BiquadCoefficients()

    fun design(
        kind: BiquadKind,
        freqHz: Double,
        gainDb: Double,
        qFactor: Double,
        sampleRateHz: Double
    ): BiquadCoefficients {
        if (sampleRateHz <= 0.0) return IDENTITY
        val nyquistLimit = (sampleRateHz * 0.465).coerceAtLeast(100.0)
        val fc = freqHz.coerceIn(10.0, nyquistLimit)
        val q = qFactor.coerceIn(0.1, 18.0)

        if ((kind == BiquadKind.PEAKING || kind == BiquadKind.LOW_SHELF || kind == BiquadKind.HIGH_SHELF) &&
            abs(gainDb) < 0.01
        ) {
            return IDENTITY
        }

        val w0 = 2.0 * PI * fc / sampleRateHz
        val cosW0 = cos(w0)
        val sinW0 = sin(w0)
        val alpha = sinW0 / (2.0 * q)

        var b0: Double
        var b1: Double
        var b2: Double
        var a0: Double
        var a1: Double
        var a2: Double

        when (kind) {
            BiquadKind.PEAKING -> {
                val a = 10.0.pow(gainDb / 40.0)
                b0 = 1.0 + alpha * a
                b1 = -2.0 * cosW0
                b2 = 1.0 - alpha * a
                a0 = 1.0 + alpha / a
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha / a
            }
            BiquadKind.LOW_SHELF -> {
                val a = 10.0.pow(gainDb / 40.0)
                val shelfAlpha = sinW0 / 2.0 * sqrt(max(0.01, (a + 1.0 / a) * (1.0 / q.coerceIn(0.25, 2.5) - 1.0) + 2.0))
                val twoSqrtAAlpha = 2.0 * sqrt(a) * shelfAlpha
                b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            BiquadKind.HIGH_SHELF -> {
                val a = 10.0.pow(gainDb / 40.0)
                val shelfAlpha = sinW0 / 2.0 * sqrt(max(0.01, (a + 1.0 / a) * (1.0 / q.coerceIn(0.25, 2.5) - 1.0) + 2.0))
                val twoSqrtAAlpha = 2.0 * sqrt(a) * shelfAlpha
                b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
            }
            BiquadKind.LOW_PASS -> {
                b0 = (1.0 - cosW0) / 2.0
                b1 = 1.0 - cosW0
                b2 = (1.0 - cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
            BiquadKind.HIGH_PASS -> {
                b0 = (1.0 + cosW0) / 2.0
                b1 = -(1.0 + cosW0)
                b2 = (1.0 + cosW0) / 2.0
                a0 = 1.0 + alpha
                a1 = -2.0 * cosW0
                a2 = 1.0 - alpha
            }
        }

        if (abs(a0) < 1e-12) return IDENTITY
        val invA0 = 1.0 / a0
        return BiquadCoefficients(
            b0 = b0 * invA0,
            b1 = b1 * invA0,
            b2 = b2 * invA0,
            a1 = a1 * invA0,
            a2 = a2 * invA0
        )
    }

    /**
     * Evaluates the exact dB magnitude response 20*log10(|H(e^(j*w))|) of a biquad at [evalFreqHz].
     */
    fun magnitudeDb(coeffs: BiquadCoefficients, evalFreqHz: Double, sampleRateHz: Double): Double {
        if (coeffs.isIdentity || sampleRateHz <= 0.0) return 0.0
        val w = 2.0 * PI * evalFreqHz.coerceIn(1.0, sampleRateHz * 0.49) / sampleRateHz
        val cosW = cos(w)
        val sinW = sin(w)
        val cos2W = cos(2.0 * w)
        val sin2W = sin(2.0 * w)

        val numRe = coeffs.b0 + coeffs.b1 * cosW + coeffs.b2 * cos2W
        val numIm = -(coeffs.b1 * sinW + coeffs.b2 * sin2W)
        val denRe = 1.0 + coeffs.a1 * cosW + coeffs.a2 * cos2W
        val denIm = -(coeffs.a1 * sinW + coeffs.a2 * sin2W)

        val numMag = hypot(numRe, numIm)
        val denMag = hypot(denRe, denIm).coerceAtLeast(1e-12)
        return 20.0 * log10((numMag / denMag).coerceAtLeast(1e-9))
    }

    fun designForPeq(band: PeqBand, sampleRateHz: Double): BiquadCoefficients {
        val kind = when (band.type) {
            PeqFilterType.LOW_SHELF -> BiquadKind.LOW_SHELF
            PeqFilterType.PEAKING -> BiquadKind.PEAKING
            PeqFilterType.HIGH_SHELF -> BiquadKind.HIGH_SHELF
        }
        return design(
            kind = kind,
            freqHz = band.freqHz.toDouble(),
            gainDb = band.gainDb.toDouble(),
            qFactor = band.qFactor.toDouble(),
            sampleRateHz = sampleRateHz
        )
    }
}
