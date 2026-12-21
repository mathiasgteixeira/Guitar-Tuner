package com.guitartuner.app.tuner

/**
 * Represents one of the 6 strings in E Standard guitar tuning (A4 = 440 Hz).
 */
data class GuitarString(
    val stringNumber: Int,
    val noteName: String,
    val solfege: String,
    val octave: Int,
    val frequencyHz: Double
) {
    val label: String
        get() = "$noteName$octave"
}

/**
 * Standard 6-string guitar tuning (E2, A2, D3, G3, B3, E4).
 */
object GuitarStrings {
    val E_STANDARD: List<GuitarString> = listOf(
        GuitarString(stringNumber = 6, noteName = "E", solfege = "Mi", octave = 2, frequencyHz = 82.41),
        GuitarString(stringNumber = 5, noteName = "A", solfege = "Lá", octave = 2, frequencyHz = 110.00),
        GuitarString(stringNumber = 4, noteName = "D", solfege = "Ré", octave = 3, frequencyHz = 146.83),
        GuitarString(stringNumber = 3, noteName = "G", solfege = "Sol", octave = 3, frequencyHz = 196.00),
        GuitarString(stringNumber = 2, noteName = "B", solfege = "Si", octave = 3, frequencyHz = 246.94),
        GuitarString(stringNumber = 1, noteName = "E", solfege = "Mi", octave = 4, frequencyHz = 329.63)
    )

    /**
     * Finds the matching standard guitar string if the detected note corresponds to one
     * of the 6 standard strings (same note name and octave).
     */
    fun findMatchingString(note: MusicalNote): GuitarString? {
        return E_STANDARD.firstOrNull {
            it.noteName == note.name && it.octave == note.octave
        }
    }
}
