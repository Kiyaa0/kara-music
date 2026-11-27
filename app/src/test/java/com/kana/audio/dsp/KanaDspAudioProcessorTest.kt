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
}
