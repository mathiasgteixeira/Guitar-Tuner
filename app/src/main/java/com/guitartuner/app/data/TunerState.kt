package com.guitartuner.app.data

import com.guitartuner.app.tuner.GuitarString
import com.guitartuner.app.tuner.GuitarStrings
import com.guitartuner.app.tuner.MusicalNote
import com.guitartuner.app.tuner.TuningStatus

/**
 * High-level status of audio capture and pitch detection.
 */
enum class SignalState {
    IDLE,
    LISTENING_NO_SOUND,
    UNIDENTIFIED_FREQUENCY,
    DETECTED,
    MICROPHONE_UNAVAILABLE,
    PERMISSION_DENIED
}

/**
 * Immutable UI state exposed by [com.guitartuner.app.viewmodel.TunerViewModel].
 */
data class TunerState(
    val isListening: Boolean = false,
    val hasRecordPermission: Boolean = false,
    val permissionPermanentlyDenied: Boolean = false,
    val signalState: SignalState = SignalState.IDLE,
    val detectedFrequencyHz: Double? = null,
    val detectedNote: MusicalNote? = null,
    val centsOffset: Double = 0.0,
    val tuningStatus: TuningStatus? = null,
    val matchedString: GuitarString? = null,
    val standardStrings: List<GuitarString> = GuitarStrings.E_STANDARD,
    val confidence: Float = 0f,
    val sampleRateHz: Int = 44100
)
