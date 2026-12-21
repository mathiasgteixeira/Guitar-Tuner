package com.guitartuner.app

import com.guitartuner.app.audio.FrequencyDetector
import com.guitartuner.app.audio.PitchDetectionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class FrequencyDetectorTest {

    private val detector = FrequencyDetector()

    @Test
    fun `detects all six standard guitar sine frequencies at 44100 Hz`() {
        val sampleRate = 44100
        val bufferSize = 4096
        val targetFrequencies = listOf(82.41, 110.00, 146.83, 196.00, 246.94, 329.63)

        for (targetFreq in targetFrequencies) {
            val signal = generateSineWave(targetFreq, sampleRate, bufferSize, amplitude = 0.5f)
            val result = detector.detect(signal, sampleRate)
            assertTrue("Expected Detected for $targetFreq Hz, got $result", result is PitchDetectionResult.Detected)
            val detected = (result as PitchDetectionResult.Detected).frequencyHz
            val errorHz = abs(detected - targetFreq)
            assertTrue(
                "Detected $detected Hz for $targetFreq Hz (error $errorHz Hz)",
                errorHz < 0.8
            )
        }
    }

    @Test
    fun `detects standard frequencies at 22050 Hz fallback sample rate`() {
        val sampleRate = 22050
        val bufferSize = 2048
        val targetFrequencies = listOf(82.41, 110.00, 146.83, 196.00, 246.94, 329.63)

        for (targetFreq in targetFrequencies) {
            val signal = generateSineWave(targetFreq, sampleRate, bufferSize, amplitude = 0.5f)
            val result = detector.detect(signal, sampleRate)
            assertTrue("Expected Detected at 22050Hz for $targetFreq Hz", result is PitchDetectionResult.Detected)
            val detected = (result as PitchDetectionResult.Detected).frequencyHz
            val errorHz = abs(detected - targetFreq)
            assertTrue(
                "Detected $detected Hz for $targetFreq Hz at 22050 Hz (error $errorHz Hz)",
                errorHz < 1.0
            )
        }
    }

    @Test
    fun `detects fundamental E2 even with strong second and third harmonics`() {
        val sampleRate = 44100
        val bufferSize = 4096
        val fundamental = 82.41
        val signal = FloatArray(bufferSize) { i ->
            val t = i.toDouble() / sampleRate
            val f1 = 0.35 * sin(2.0 * PI * fundamental * t)
            val f2 = 0.50 * sin(2.0 * PI * (fundamental * 2.0) * t) // stronger 2nd harmonic
            val f3 = 0.25 * sin(2.0 * PI * (fundamental * 3.0) * t)
            (f1 + f2 + f3).toFloat()
        }

        val result = detector.detect(signal, sampleRate)
        assertTrue(result is PitchDetectionResult.Detected)
        val detected = (result as PitchDetectionResult.Detected).frequencyHz
        assertEquals(fundamental, detected, 1.0)
    }

    @Test
    fun `returns Silence for zero or very low amplitude signal`() {
        val zeros = FloatArray(4096)
        assertEquals(PitchDetectionResult.Silence, detector.detect(zeros, 44100))

        val tiny = generateSineWave(110.0, 44100, 4096, amplitude = 0.001f)
        assertEquals(PitchDetectionResult.Silence, detector.detect(tiny, 44100))
    }

    @Test
    fun `returns Unidentified for pure white noise`() {
        val rng = Random(42)
        val noise = FloatArray(4096) { (rng.nextFloat() * 2f - 1f) * 0.3f }
        val result = detector.detect(noise, 44100)
        assertEquals(PitchDetectionResult.Unidentified, result)
    }

    @Test
    fun `detects frequency accurately in presence of moderate noise`() {
        val sampleRate = 44100
        val bufferSize = 4096
        val targetFreq = 196.00 // G3
        val rng = Random(123)
        val signal = FloatArray(bufferSize) { i ->
            val t = i.toDouble() / sampleRate
            val clean = 0.6 * sin(2.0 * PI * targetFreq * t)
            val noise = (rng.nextFloat() * 2.0 - 1.0) * 0.08
            (clean + noise).toFloat()
        }

        val result = detector.detect(signal, sampleRate)
        assertTrue(result is PitchDetectionResult.Detected)
        val detected = (result as PitchDetectionResult.Detected).frequencyHz
        assertEquals(targetFreq, detected, 1.2)
    }

    private fun generateSineWave(
        frequencyHz: Double,
        sampleRateHz: Int,
        length: Int,
        amplitude: Float
    ): FloatArray {
        return FloatArray(length) { i ->
            val t = i.toDouble() / sampleRateHz
            (amplitude * sin(2.0 * PI * frequencyHz * t)).toFloat()
        }
    }
}
