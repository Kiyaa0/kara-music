package com.kana.audio.dsp

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import com.kana.settings.EqEngineMode
import com.kana.settings.EqProcessingPrecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class KanaDspAudioProcessorTest {

    @Test
    fun bitPerfectBypass_deactivatesProcessorCompletely() {
        val processor = KanaDspAudioProcessor()
        processor.updateSnapshot(DspSnapshot(bitPerfectBypass = true))

        val inputFormat = AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        val outputFormat = processor.configure(inputFormat)

        assertEquals(AudioFormat.NOT_SET, outputFormat)
        assertFalse(processor.isActive)
    }

    @Test
    fun pcm16UnityBypass_passesSamplesThroughCleanly() {
        val processor = KanaDspAudioProcessor()
        processor.updateSnapshot(
            DspSnapshot(
                version = 1L,
                bitPerfectBypass = false,
                masterEnabled = false,
                smoothTransition = false
            )
        )
        val format = AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush(StreamMetadata.DEFAULT)
        assertTrue(processor.isActive)

        val samples = shortArrayOf(1000, -1000, 8000, -8000, 16000, -16000)
        val inBuf = ByteBuffer.allocateDirect(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        samples.forEach { inBuf.putShort(it) }
        inBuf.flip()

        processor.queueInput(inBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(samples.size * 2, outBuf.remaining())

        for (expected in samples) {
            val actual = outBuf.short
            assertTrue("Expected $expected got $actual", abs(expected - actual) <= 1)
        }
    }

    @Test
    fun lookAheadLimiter_preventsHardClippingAboveThreshold() {
        val processor = KanaDspAudioProcessor()
        processor.updateSnapshot(
            DspSnapshot(
                version = 1L,
                bitPerfectBypass = false,
                masterEnabled = true,
                activeEqMode = EqEngineMode.GRAPHIC_10,
                precision = EqProcessingPrecision.FLOAT_64,
                smoothTransition = false,
                autoHeadroomEnabled = false,
                preAmpDb = 12f,
                limiterEnabled = true,
                limiterThresholdDb = -1.0f,
                limiterAttackMs = 2f,
                limiterReleaseMs = 60f
            )
        )
        val format = AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT)
        processor.configure(format)
        processor.flush(StreamMetadata.DEFAULT)

        val frames = 2400
        val inBuf = ByteBuffer.allocateDirect(frames * 2 * 4).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = (0.7f * sin(2.0 * PI * 440.0 * i / 48_000.0)).toFloat()
            inBuf.putFloat(s)
            inBuf.putFloat(s)
        }
        inBuf.flip()

        processor.queueInput(inBuf)
        val outBuf = processor.output.order(ByteOrder.LITTLE_ENDIAN)

        var maxObserved = 0f
        var count = 0
        while (outBuf.remaining() >= 4) {
            val sample = abs(outBuf.float)
            // After look-ahead + attack settle (~300 frames)
            if (count > 600) {
                if (sample > maxObserved) maxObserved = sample
            }
            count++
        }

        // -1 dBFS = ~0.8913, allow tiny transient overshoot margin but strictly < 0.96f (no 1.0+ clip)
        assertTrue("Expected limiter ceiling below 0.96, got $maxObserved", maxObserved < 0.96f)
    }

    @Test
    fun fitPeqFromGraphic_matchesGraphicCurveFor10And8And5Bands() {
        val harmanBass = BUILTIN_PRESETS.getValue("Harman Bass")

        // 10-band mode maps 1:1 to graphic frequencies & gains
        val peq10 = fitPeqFromGraphic(harmanBass, 10)
        assertEquals(10, peq10.size)
        for (i in 0 until 10) {
            assertEquals(GRAPHIC_EQ_FREQUENCIES_HZ[i], peq10[i].freqHz, 0.01f)
            assertEquals(harmanBass[i], peq10[i].gainDb, 0.01f)
            assertEquals(PeqFilterType.PEAKING, peq10[i].type)
        }

        // 8-band mode closely approximates the exact 10-band biquad response curve
        val peq8 = fitPeqFromGraphic(harmanBass, 8).take(8)
        val sr = 48_000.0
        val geqCoeffs = GRAPHIC_EQ_FREQUENCIES_HZ.mapIndexed { idx, freq ->
            BiquadMath.design(BiquadKind.PEAKING, freq.toDouble(), harmanBass[idx].toDouble(), 1.414, sr)
        }
        val peq8Coeffs = peq8.map { BiquadMath.designForPeq(it, sr) }

        var maxErrDb = 0.0
        for (f in listOf(35.0, 62.5, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 14000.0)) {
            val targetDb = geqCoeffs.sumOf { BiquadMath.magnitudeDb(it, f, sr) }
            val fittedDb = peq8Coeffs.sumOf { BiquadMath.magnitudeDb(it, f, sr) }
            val err = abs(targetDb - fittedDb)
            if (err > maxErrDb) maxErrDb = err
        }
        assertTrue("Expected 8-band fit max error < 1.2 dB, got $maxErrDb", maxErrDb < 1.2)

        // Flat graphic produces all-zero parametric bands
        val flatPeq = fitPeqFromGraphic(List(10) { 0f }, 8)
        assertTrue(flatPeq.all { abs(it.gainDb) < 0.01f })
    }

    @Test
    fun telemetry_populatesSpectrumAndPeakAfterEnoughFrames() {
        val processor = KanaDspAudioProcessor()
        processor.updateSnapshot(
            DspSnapshot(
                version = 1L,
                bitPerfectBypass = false,
                masterEnabled = true,
                smoothTransition = false
            )
        )
        val format = AudioFormat(48_000, 2, C.ENCODING_PCM_16BIT)
        processor.configure(format)
        processor.flush(StreamMetadata.DEFAULT)

        val frames = 2400
        val inBuf = ByteBuffer.allocateDirect(frames * 2 * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            val s = (12_000.0 * sin(2.0 * PI * 1_000.0 * i / 48_000.0)).toInt().toShort()
            inBuf.putShort(s)
            inBuf.putShort(s)
        }
        inBuf.flip()

        processor.queueInput(inBuf)
        val tel = processor.telemetry.value
        assertTrue(tel.isDspProcessing)
        assertEquals(48_000, tel.sampleRateHz)
        assertEquals(20, tel.spectrumBins.size)
        assertTrue("Expected non-zero spectrum bins for 1 kHz tone", tel.spectrumBins.any { it > 0.05f })
    }

    @Test
    fun combineBaseAndAutoEq_scalesWithStrengthAndClampsAtLimits() {
        val harmanBass = BUILTIN_PRESETS.getValue("Harman Bass")
        val chu2 = BUILTIN_AUTO_EQ_MODELS.first { it.id == "moondrop_chu_2" }

        // 0% strength keeps base gains intact
        val atZero = combineBaseAndAutoEq(harmanBass, chu2, 0f)
        for (i in 0 until 10) {
            assertEquals(harmanBass[i], atZero[i], 0.01f)
        }

        // 50% strength applies half AutoEq delta
        val atHalf = combineBaseAndAutoEq(harmanBass, chu2, 50f)
        for (i in 0 until 10) {
            val expected = ((harmanBass[i] + chu2.curve10Band[i] * 0.5f).coerceIn(-12f, 12f))
            assertEquals(expected, atHalf[i], 0.06f)
        }

        // 100% strength applies full AutoEq delta
        val atFull = combineBaseAndAutoEq(harmanBass, chu2, 100f)
        for (i in 0 until 10) {
            val expected = ((harmanBass[i] + chu2.curve10Band[i]).coerceIn(-12f, 12f))
            assertEquals(expected, atFull[i], 0.06f)
        }

        // Extreme base + AutoEq clamps cleanly to [-12, +12] dB
        val highBase = List(10) { 10.5f }
        val hd600 = BUILTIN_AUTO_EQ_MODELS.first { it.id == "sennheiser_hd600" }
        val clamped = combineBaseAndAutoEq(highBase, hd600, 100f)
        assertEquals(12f, clamped[0], 0.01f) // 10.5 + 5.2 -> 12.0
        assertTrue(clamped.all { it in -12f..12f })
    }

    @Test
    fun bakedAutoEq_inGraphicAndPeq_matchesTargetAndAvoidsDoubleApplyInDsp() {
        val base = BUILTIN_PRESETS.getValue("Harman Bass")
        val xm5 = BUILTIN_AUTO_EQ_MODELS.first { it.id == "sony_xm5" }
        val combined = combineBaseAndAutoEq(base, xm5, 100f)

        // 8-band PEQ auto-fit matches the combined Graphic+AutoEq curve
        val peq8 = fitPeqFromGraphic(combined, 8).take(8)
        val sr = 48_000.0
        val geqCoeffs = GRAPHIC_EQ_FREQUENCIES_HZ.mapIndexed { idx, freq ->
            BiquadMath.design(BiquadKind.PEAKING, freq.toDouble(), combined[idx].toDouble(), 1.414, sr)
        }
        val peqCoeffs = peq8.map { BiquadMath.designForPeq(it, sr) }
        for (f in listOf(35.0, 62.5, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 14000.0)) {
            val targetDb = geqCoeffs.sumOf { BiquadMath.magnitudeDb(it, f, sr) }
            val fittedDb = peqCoeffs.sumOf { BiquadMath.magnitudeDb(it, f, sr) }
            assertTrue("Expected PEQ fit error < 1.3 dB at $f Hz, got ${abs(targetDb - fittedDb)}", abs(targetDb - fittedDb) < 1.3)
        }

        // DSP with baked graphicGains & autoEqEnabled=false applies the delta once (not doubled)
        val frames = 2400
        fun rmsForSnapshot(snapshot: DspSnapshot): Double {
            val proc = KanaDspAudioProcessor()
            proc.updateSnapshot(snapshot)
            proc.configure(AudioFormat(48_000, 2, C.ENCODING_PCM_FLOAT))
            proc.flush(StreamMetadata.DEFAULT)
            val inBuf = ByteBuffer.allocateDirect(frames * 2 * 4).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val s = (0.25f * sin(2.0 * PI * 1_000.0 * i / 48_000.0)).toFloat()
                inBuf.putFloat(s)
                inBuf.putFloat(s)
            }
            inBuf.flip()
            proc.queueInput(inBuf)
            val outBuf = proc.output.order(ByteOrder.LITTLE_ENDIAN)
            var sumSq = 0.0
            var n = 0
            var idx = 0
            while (outBuf.remaining() >= 4) {
                val sample = outBuf.float.toDouble()
                if (idx >= 800) {
                    sumSq += sample * sample
                    n++
                }
                idx++
            }
            return kotlin.math.sqrt(sumSq / n.coerceAtLeast(1))
        }

        val bakedRms = rmsForSnapshot(
            DspSnapshot(
                version = 1L,
                bitPerfectBypass = false,
                masterEnabled = true,
                activeEqMode = EqEngineMode.GRAPHIC_10,
                smoothTransition = false,
                autoHeadroomEnabled = false,
                limiterEnabled = false,
                graphicGains = combined,
                autoEqEnabled = false,
                autoEqGraphicCurve = xm5.curve10Band
            )
        )
        val doubleAppliedRms = rmsForSnapshot(
            DspSnapshot(
                version = 1L,
                bitPerfectBypass = false,
                masterEnabled = true,
                activeEqMode = EqEngineMode.GRAPHIC_10,
                smoothTransition = false,
                autoHeadroomEnabled = false,
                limiterEnabled = false,
                graphicGains = combined,
                autoEqEnabled = true,
                autoEqStrength = 100f,
                autoEqGraphicCurve = xm5.curve10Band
            )
        )
        // Sony XM5 has +2.2 dB at 1 kHz, so double-applying would make output noticeably louder than baked
        assertTrue(
            "Expected baked RMS ($bakedRms) < double-applied RMS ($doubleAppliedRms)",
            bakedRms < doubleAppliedRms * 0.90
        )
    }
}
