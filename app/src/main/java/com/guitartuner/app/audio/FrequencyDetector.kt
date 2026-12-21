package com.guitartuner.app.audio

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * Result of running fundamental frequency detection on an audio frame.
 */
sealed interface PitchDetectionResult {
    data object Silence : PitchDetectionResult
    data object Unidentified : PitchDetectionResult
    data class Detected(
        val frequencyHz: Double,
        val confidence: Float
    ) : PitchDetectionResult
}

/**
 * Fundamental frequency detector implementing the YIN algorithm
 * (de Cheveigné & Kawahara, 2002) with DC removal, RMS gating,
 * cumulative mean normalized difference, and parabolic interpolation.
 */
class FrequencyDetector(
    private val minFrequencyHz: Float = 65.0f,
    private val maxFrequencyHz: Float = 1200.0f,
    private val yinThreshold: Float = 0.15f,
    private val maxAperiodicity: Float = 0.22f,
    private val silenceRmsThreshold: Float = 0.008f
) {
    /**
     * Detects the fundamental frequency of [samples] captured at [sampleRateHz].
     * [samples] should contain normalized PCM values in [-1.0, 1.0].
     */
    fun detect(samples: FloatArray, sampleRateHz: Int): PitchDetectionResult {
        if (samples.size < 64 || sampleRateHz <= 0) {
            return PitchDetectionResult.Unidentified
        }

        // Remove DC offset and compute RMS energy
        var mean = 0.0
        for (s in samples) {
            mean += s
        }
        mean /= samples.size

        val centered = FloatArray(samples.size)
        var sumSquares = 0.0
        for (i in samples.indices) {
            val v = (samples[i] - mean).toFloat()
            centered[i] = v
            sumSquares += v * v
        }

        val rms = sqrt(sumSquares / samples.size).toFloat()
        if (rms < silenceRmsThreshold) {
            return PitchDetectionResult.Silence
        }

        val halfSize = centered.size / 2
        val minTau = maxOf(2, floor(sampleRateHz / maxFrequencyHz).toInt())
        val maxTau = minOf(halfSize - 1, ceil(sampleRateHz / minFrequencyHz).toInt())
        if (minTau >= maxTau) {
            return PitchDetectionResult.Unidentified
        }

        // Step 1 & 2: Difference function d(tau) and Cumulative Mean Normalized Difference d'(tau)
        val cmnd = FloatArray(maxTau + 1)
        cmnd[0] = 1.0f
        var runningSum = 0.0f

        for (tau in 1..maxTau) {
            var diffSum = 0.0f
            for (j in 0 until halfSize) {
                val delta = centered[j] - centered[j + tau]
                diffSum += delta * delta
            }
            runningSum += diffSum
            cmnd[tau] = if (runningSum > 0f) {
                diffSum * tau / runningSum
            } else {
                1.0f
            }
        }

        // Step 3: Absolute threshold (first local minimum below yinThreshold)
        var tauEstimate = -1
        var tau = minTau
        while (tau <= maxTau) {
            if (cmnd[tau] < yinThreshold) {
                while (tau + 1 <= maxTau && cmnd[tau + 1] < cmnd[tau]) {
                    tau++
                }
                tauEstimate = tau
                break
            }
            tau++
        }

        // Fallback to global minimum if periodic enough
        if (tauEstimate == -1) {
            var bestTau = minTau
            var bestVal = cmnd[minTau]
            for (t in (minTau + 1)..maxTau) {
                if (cmnd[t] < bestVal) {
                    bestVal = cmnd[t]
                    bestTau = t
                }
            }
            if (bestVal > maxAperiodicity) {
                return PitchDetectionResult.Unidentified
            }
            tauEstimate = bestTau
        }

        // Step 4: Parabolic interpolation for sub-sample precision
        val betterTau = parabolicInterpolation(cmnd, tauEstimate, minTau, maxTau)
        if (betterTau <= 0.0) {
            return PitchDetectionResult.Unidentified
        }

        val frequencyHz = sampleRateHz.toDouble() / betterTau
        if (frequencyHz < minFrequencyHz || frequencyHz > maxFrequencyHz) {
            return PitchDetectionResult.Unidentified
        }

        val confidence = (1.0f - cmnd[tauEstimate]).coerceIn(0.0f, 1.0f)
        return PitchDetectionResult.Detected(
            frequencyHz = frequencyHz,
            confidence = confidence
        )
    }

    private fun parabolicInterpolation(
        cmnd: FloatArray,
        tau: Int,
        minTau: Int,
        maxTau: Int
    ): Double {
        if (tau <= minTau || tau >= maxTau) {
            return tau.toDouble()
        }
        val s0 = cmnd[tau - 1].toDouble()
        val s1 = cmnd[tau].toDouble()
        val s2 = cmnd[tau + 1].toDouble()
        val denominator = 2.0 * (s0 - 2.0 * s1 + s2)
        if (kotlin.math.abs(denominator) < 1e-9) {
            return tau.toDouble()
        }
        val shift = (s0 - s2) / denominator
        return tau + shift.coerceIn(-1.0, 1.0)
    }
}
