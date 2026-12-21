package com.guitartuner.app.audio

import kotlin.math.abs

/**
 * Processed pitch output after temporal smoothing and outlier rejection.
 */
sealed interface ProcessedAudioResult {
    data object Silence : ProcessedAudioResult
    data object Unidentified : ProcessedAudioResult
    data class StablePitch(
        val frequencyHz: Double,
        val confidence: Float
    ) : ProcessedAudioResult
}

/**
 * Conditions raw PCM audio frames, runs [FrequencyDetector], and applies
 * median + exponential smoothing to prevent needle jitter while preserving
 * fast response when switching strings.
 */
class AudioProcessor(
    private val detector: FrequencyDetector = FrequencyDetector(),
    private val medianWindowSize: Int = 3,
    private val emaAlpha: Double = 0.35,
    private val noteJumpRatioThreshold: Double = 0.06 // ~1 semitone
) {
    private val recentFrequencies = ArrayDeque<Double>()
    private var smoothedFrequencyHz: Double? = null

    /**
     * Processes a normalized PCM [FloatArray] frame at [sampleRateHz].
     */
    fun process(samples: FloatArray, sampleRateHz: Int): ProcessedAudioResult {
        return when (val result = detector.detect(samples, sampleRateHz)) {
            is PitchDetectionResult.Silence -> {
                resetSmoothing()
                ProcessedAudioResult.Silence
            }
            is PitchDetectionResult.Unidentified -> {
                ProcessedAudioResult.Unidentified
            }
            is PitchDetectionResult.Detected -> {
                val stableFreq = smooth(result.frequencyHz)
                ProcessedAudioResult.StablePitch(
                    frequencyHz = stableFreq,
                    confidence = result.confidence
                )
            }
        }
    }

    /**
     * Converts 16-bit PCM [ShortArray] samples to normalized [-1.0, 1.0] [FloatArray].
     */
    fun pcm16ToFloat(pcm: ShortArray, length: Int = pcm.size): FloatArray {
        val out = FloatArray(length)
        for (i in 0 until length) {
            out[i] = pcm[i] / 32768.0f
        }
        return out
    }

    fun resetSmoothing() {
        recentFrequencies.clear()
        smoothedFrequencyHz = null
    }

    private fun smooth(rawFrequencyHz: Double): Double {
        val previous = smoothedFrequencyHz
        // Reset filter immediately when jumping to a different note/string
        if (previous != null && abs(rawFrequencyHz - previous) / previous > noteJumpRatioThreshold) {
            recentFrequencies.clear()
            smoothedFrequencyHz = rawFrequencyHz
            recentFrequencies.addLast(rawFrequencyHz)
            return rawFrequencyHz
        }

        if (recentFrequencies.size >= medianWindowSize) {
            recentFrequencies.removeFirst()
        }
        recentFrequencies.addLast(rawFrequencyHz)

        val sorted = recentFrequencies.sorted()
        val median = sorted[sorted.size / 2]

        val smoothed = if (previous == null) {
            median
        } else {
            emaAlpha * median + (1.0 - emaAlpha) * previous
        }
        smoothedFrequencyHz = smoothed
        return smoothed
    }
}
