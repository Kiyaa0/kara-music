package com.kana.audio.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class BiquadFilterTest {

    @Test
    fun peakingFilter_magnitudeMatchesTargetGainAtCenterFrequency() {
        val sampleRate = 48_000.0
        val centerFreq = 1_000.0
        val targetGainDb = 6.0
        val coeffs = BiquadMath.design(
            kind = BiquadKind.PEAKING,
            freqHz = centerFreq,
            gainDb = targetGainDb,
            qFactor = 1.41,
            sampleRateHz = sampleRate
        )

        val magAtCenter = BiquadMath.magnitudeDb(coeffs, centerFreq, sampleRate)
        val magFarLow = BiquadMath.magnitudeDb(coeffs, 30.0, sampleRate)
        val magFarHigh = BiquadMath.magnitudeDb(coeffs, 16_000.0, sampleRate)

        assertEquals(targetGainDb, magAtCenter, 0.05)
        assertEquals(0.0, magFarLow, 0.15)
        assertEquals(0.0, magFarHigh, 0.15)
    }

    @Test
    fun lowShelfAndHighShelf_boostExpectedRegions() {
        val sampleRate = 48_000.0
        val lowShelf = BiquadMath.design(BiquadKind.LOW_SHELF, 90.0, 5.5, 0.71, sampleRate)
        val highShelf = BiquadMath.design(BiquadKind.HIGH_SHELF, 8_000.0, -4.5, 0.71, sampleRate)

        assertEquals(5.5, BiquadMath.magnitudeDb(lowShelf, 10.0, sampleRate), 0.15)
        assertEquals(0.0, BiquadMath.magnitudeDb(lowShelf, 10_000.0, sampleRate), 0.1)

        assertEquals(-4.5, BiquadMath.magnitudeDb(highShelf, 20_000.0, sampleRate), 0.25)
        assertEquals(0.0, BiquadMath.magnitudeDb(highShelf, 100.0, sampleRate), 0.1)
    }

    @Test
    fun stereoBiquad_zeroGainProducesIdentityAndPassesSignalUnchanged() {
        val coeffs = BiquadMath.design(BiquadKind.PEAKING, 1_000.0, 0.0, 1.4, 48_000.0)
        assertTrue(coeffs.isIdentity)

        val filter = StereoBiquad()
        filter.setCoefficients(coeffs, rampSamples = 0)
        assertFalse(filter.isCurrentlyActive())

        val input = 0.42
        assertEquals(input, filter.processLeftDouble(input), 1e-12)
        assertEquals(-input, filter.processRightDouble(-input), 1e-12)
    }

    @Test
    fun stereoBiquad_timeDomainRmsBoostMatchesMagnitudeDb() {
        val sampleRate = 48_000.0
        val freq = 1_000.0
        val gainDb = -6.0
        val coeffs = BiquadMath.design(BiquadKind.PEAKING, freq, gainDb, 1.41, sampleRate)

        val filterDouble = StereoBiquad().apply { setCoefficients(coeffs, rampSamples = 0) }
        val filterFloat = StereoBiquad().apply { setCoefficients(coeffs, rampSamples = 0) }

        var sumSqIn = 0.0
        var sumSqOutDouble = 0.0
        var sumSqOutFloat = 0.0
        val totalSamples = 4800
        val measureStart = 1200

        for (n in 0 until totalSamples) {
            val sample = 0.5 * sin(2.0 * PI * freq * n / sampleRate)
            val yD = filterDouble.processLeftDouble(sample)
            val yF = filterFloat.processRightFloat32(sample.toFloat()).toDouble()
            if (n >= measureStart) {
                sumSqIn += sample * sample
                sumSqOutDouble += yD * yD
                sumSqOutFloat += yF * yF
            }
        }

        val rmsIn = sqrt(sumSqIn / (totalSamples - measureStart))
        val rmsOutD = sqrt(sumSqOutDouble / (totalSamples - measureStart))
        val rmsOutF = sqrt(sumSqOutFloat / (totalSamples - measureStart))

        val measuredGainDoubleDb = 20.0 * kotlin.math.log10(rmsOutD / rmsIn)
        val measuredGainFloatDb = 20.0 * kotlin.math.log10(rmsOutF / rmsIn)

        assertEquals(gainDb, measuredGainDoubleDb, 0.15)
        assertEquals(gainDb, measuredGainFloatDb, 0.15)
        assertTrue(abs(measuredGainDoubleDb - measuredGainFloatDb) < 0.01)
    }

    @Test
    fun stereoBiquad_smoothRampReachesTargetAfterSpecifiedSteps() {
        val sampleRate = 48_000.0
        val target = BiquadMath.design(BiquadKind.PEAKING, 1_000.0, 6.0, 1.41, sampleRate)
        val filter = StereoBiquad()
        filter.setCoefficients(target, rampSamples = 64)
        assertTrue(filter.isCurrentlyActive())

        repeat(64) {
            filter.processLeftDouble(0.1)
            filter.advanceRamp()
        }

        // Feed steady 1 kHz tone after ramp completion and confirm full boost is active
        var sumSqIn = 0.0
        var sumSqOut = 0.0
        for (n in 0 until 2400) {
            val x = 0.25 * sin(2.0 * PI * 1000.0 * n / sampleRate)
            val y = filter.processLeftDouble(x)
            if (n >= 800) {
                sumSqIn += x * x
                sumSqOut += y * y
            }
        }
        val measuredDb = 20.0 * kotlin.math.log10(sqrt(sumSqOut) / sqrt(sumSqIn))
        assertEquals(6.0, measuredDb, 0.15)
    }
}
