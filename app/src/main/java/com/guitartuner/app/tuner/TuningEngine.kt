package com.guitartuner.app.tuner

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Tuning accuracy classification relative to the nearest musical note.
 */
enum class TuningStatus {
    VERY_FLAT,
    SLIGHTLY_FLAT,
    IN_TUNE,
    SLIGHTLY_SHARP,
    VERY_SHARP
}

/**
 * Complete result of analyzing a detected frequency.
 */
data class TuningResult(
    val detectedFrequencyHz: Double,
    val note: MusicalNote,
    val cents: Double,
    val status: TuningStatus,
    val matchedString: GuitarString?
)

/**
 * Chromatic tuning engine using A4 = 440 Hz equal temperament.
 */
object TuningEngine {
    const val A4_FREQUENCY_HZ = 440.0
    const val A4_MIDI_NUMBER = 69
    const val IN_TUNE_TOLERANCE_CENTS = 5.0
    const val SLIGHT_DEVIATION_CENTS = 25.0

    private val NOTE_NAMES = listOf(
        "C", "C#", "D", "D#", "E", "F",
        "F#", "G", "G#", "A", "A#", "B"
    )

    private val SOLFEGE_NAMES = listOf(
        "Dó", "Dó#", "Ré", "Ré#", "Mi", "Fá",
        "Fá#", "Sol", "Sol#", "Lá", "Lá#", "Si"
    )

    /**
     * Converts a frequency in Hz to the nearest chromatic [MusicalNote].
     */
    fun frequencyToNearestNote(frequencyHz: Double): MusicalNote {
        require(frequencyHz > 0.0) { "Frequency must be positive, got $frequencyHz" }

        val midiFloat = A4_MIDI_NUMBER + 12.0 * log2(frequencyHz / A4_FREQUENCY_HZ)
        val midiNumber = midiFloat.roundToInt()
        val noteIndex = ((midiNumber % 12) + 12) % 12
        val octave = (midiNumber / 12) - 1
        val referenceFreq = midiToFrequency(midiNumber)

        return MusicalNote(
            name = NOTE_NAMES[noteIndex],
            solfege = SOLFEGE_NAMES[noteIndex],
            octave = octave,
            midiNumber = midiNumber,
            referenceFrequencyHz = referenceFreq
        )
    }

    /**
     * Computes the exact frequency for a given MIDI note number (A4 = 69 = 440 Hz).
     */
    fun midiToFrequency(midiNumber: Int): Double {
        return A4_FREQUENCY_HZ * 2.0.pow((midiNumber - A4_MIDI_NUMBER) / 12.0)
    }

    /**
     * Calculates the pitch deviation in cents:
     * cents = 1200 * log2(detectedFrequency / referenceFrequency)
     */
    fun calculateCents(detectedFrequencyHz: Double, referenceFrequencyHz: Double): Double {
        require(detectedFrequencyHz > 0.0 && referenceFrequencyHz > 0.0) {
            "Frequencies must be positive"
        }
        return 1200.0 * log2(detectedFrequencyHz / referenceFrequencyHz)
    }

    /**
     * Classifies the tuning status based on deviation in cents (±5 cents = IN_TUNE).
     */
    fun classifyCents(cents: Double): TuningStatus {
        return when {
            cents < -SLIGHT_DEVIATION_CENTS -> TuningStatus.VERY_FLAT
            cents < -IN_TUNE_TOLERANCE_CENTS -> TuningStatus.SLIGHTLY_FLAT
            cents <= IN_TUNE_TOLERANCE_CENTS -> TuningStatus.IN_TUNE
            cents <= SLIGHT_DEVIATION_CENTS -> TuningStatus.SLIGHTLY_SHARP
            else -> TuningStatus.VERY_SHARP
        }
    }

    /**
     * Analyzes a detected frequency, returning the nearest chromatic note, cents offset,
     * tuning status, and whether it matches one of the 6 standard guitar strings.
     */
    fun analyze(frequencyHz: Double): TuningResult {
        val note = frequencyToNearestNote(frequencyHz)
        val cents = calculateCents(frequencyHz, note.referenceFrequencyHz)
        val status = classifyCents(cents)
        val matchedString = GuitarStrings.findMatchingString(note)

        return TuningResult(
            detectedFrequencyHz = frequencyHz,
            note = note,
            cents = cents,
            status = status,
            matchedString = matchedString
        )
    }

    private fun log2(x: Double): Double = ln(x) / ln(2.0)
}
