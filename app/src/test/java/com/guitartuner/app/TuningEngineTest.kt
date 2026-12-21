package com.guitartuner.app

import com.guitartuner.app.tuner.TuningEngine
import com.guitartuner.app.tuner.TuningStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TuningEngineTest {

    @Test
    fun `A4 440Hz maps to A4 with zero cents`() {
        val result = TuningEngine.analyze(440.0)
        assertEquals("A", result.note.name)
        assertEquals(4, result.note.octave)
        assertEquals(440.0, result.note.referenceFrequencyHz, 0.001)
        assertEquals(0.0, result.cents, 0.001)
        assertEquals(TuningStatus.IN_TUNE, result.status)
    }

    @Test
    fun `all six standard guitar frequencies match their respective strings`() {
        val expected = listOf(
            82.41 to Triple(6, "E", 2),
            110.00 to Triple(5, "A", 2),
            146.83 to Triple(4, "D", 3),
            196.00 to Triple(3, "G", 3),
            246.94 to Triple(2, "B", 3),
            329.63 to Triple(1, "E", 4)
        )

        for ((freq, info) in expected) {
            val (stringNum, noteName, octave) = info
            val result = TuningEngine.analyze(freq)
            assertEquals("Note name mismatch for $freq Hz", noteName, result.note.name)
            assertEquals("Octave mismatch for $freq Hz", octave, result.note.octave)
            assertEquals("Status should be IN_TUNE for $freq Hz", TuningStatus.IN_TUNE, result.status)
            assertNotNull("Expected matched string for $freq Hz", result.matchedString)
            assertEquals(stringNum, result.matchedString?.stringNumber)
        }
    }

    @Test
    fun `chromatic notes outside standard tuning do not force a guitar string match`() {
        // F#2 ~ 92.50 Hz, C#3 ~ 138.59 Hz, F4 ~ 349.23 Hz
        val fSharp2 = TuningEngine.analyze(92.50)
        assertEquals("F#", fSharp2.note.name)
        assertEquals(2, fSharp2.note.octave)
        assertNull(fSharp2.matchedString)

        val cSharp3 = TuningEngine.analyze(138.59)
        assertEquals("C#", cSharp3.note.name)
        assertEquals(3, cSharp3.note.octave)
        assertNull(cSharp3.matchedString)

        val f4 = TuningEngine.analyze(349.23)
        assertEquals("F", f4.note.name)
        assertEquals(4, f4.note.octave)
        assertNull(f4.matchedString)
    }

    @Test
    fun `cents calculation follows 1200 log2 formula`() {
        // One semitone above A4 (440 * 2^(1/12) = 466.16376 Hz) -> +100 cents
        val cents = TuningEngine.calculateCents(466.1637615, 440.0)
        assertEquals(100.0, cents, 0.01)

        // One octave below A4 (220 Hz) -> -1200 cents
        val octaveDownCents = TuningEngine.calculateCents(220.0, 440.0)
        assertEquals(-1200.0, octaveDownCents, 0.001)
    }

    @Test
    fun `tuning status classification respects 5 cent tolerance`() {
        assertEquals(TuningStatus.VERY_FLAT, TuningEngine.classifyCents(-30.0))
        assertEquals(TuningStatus.SLIGHTLY_FLAT, TuningEngine.classifyCents(-12.0))
        assertEquals(TuningStatus.IN_TUNE, TuningEngine.classifyCents(-5.0))
        assertEquals(TuningStatus.IN_TUNE, TuningEngine.classifyCents(0.0))
        assertEquals(TuningStatus.IN_TUNE, TuningEngine.classifyCents(5.0))
        assertEquals(TuningStatus.SLIGHTLY_SHARP, TuningEngine.classifyCents(12.0))
        assertEquals(TuningStatus.VERY_SHARP, TuningEngine.classifyCents(35.0))
    }

    @Test
    fun `detuned A2 string reports flat or sharp direction`() {
        val flatA2 = TuningEngine.analyze(107.5)
        assertEquals("A", flatA2.note.name)
        assertTrue(flatA2.cents < -5.0)
        assertEquals(TuningStatus.VERY_FLAT, flatA2.status)

        val sharpA2 = TuningEngine.analyze(111.0)
        assertEquals("A", sharpA2.note.name)
        assertTrue(sharpA2.cents > 5.0)
        assertEquals(TuningStatus.SLIGHTLY_SHARP, sharpA2.status)
    }
}
