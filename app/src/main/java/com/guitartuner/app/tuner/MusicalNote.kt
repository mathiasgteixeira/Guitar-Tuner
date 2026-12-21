package com.guitartuner.app.tuner

/**
 * Represents a musical note in 12-tone equal temperament (A4 = 440 Hz).
 */
data class MusicalNote(
    val name: String,
    val solfege: String,
    val octave: Int,
    val midiNumber: Int,
    val referenceFrequencyHz: Double
) {
    val fullName: String
        get() = "$name$octave"
}
