package com.guitartuner.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.guitartuner.app.audio.AudioProcessor
import com.guitartuner.app.audio.AudioRecorder
import com.guitartuner.app.audio.MicrophoneUnavailableException
import com.guitartuner.app.audio.ProcessedAudioResult
import com.guitartuner.app.data.SignalState
import com.guitartuner.app.data.TunerState
import com.guitartuner.app.tuner.TuningEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel coordinating microphone capture, pitch detection, and UI state.
 */
class TunerViewModel : ViewModel() {

    private val audioProcessor = AudioProcessor()
    private val audioRecorder = AudioRecorder(audioProcessor)

    private val _uiState = MutableStateFlow(TunerState())
    val uiState: StateFlow<TunerState> = _uiState.asStateFlow()

    private var captureJob: Job? = null
    private var lastDetectedTimeMs: Long = 0L

    companion object {
        private const val HOLD_DISPLAY_MS = 450L
    }

    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean = false) {
        _uiState.update { state ->
            state.copy(
                hasRecordPermission = granted,
                permissionPermanentlyDenied = !granted && permanentlyDenied,
                signalState = when {
                    granted && state.signalState == SignalState.PERMISSION_DENIED -> SignalState.IDLE
                    !granted -> SignalState.PERMISSION_DENIED
                    else -> state.signalState
                }
            )
        }
        if (granted && !_uiState.value.isListening) {
            startListening()
        }
    }

    fun toggleListening() {
        if (_uiState.value.isListening) {
            stopListening()
        } else {
            startListening()
        }
    }

    fun startListening() {
        if (!_uiState.value.hasRecordPermission) {
            _uiState.update { it.copy(signalState = SignalState.PERMISSION_DENIED, isListening = false) }
            return
        }
        if (captureJob?.isActive == true) return

        audioProcessor.resetSmoothing()
        lastDetectedTimeMs = 0L

        _uiState.update {
            it.copy(
                isListening = true,
                signalState = SignalState.LISTENING_NO_SOUND
            )
        }

        captureJob = viewModelScope.launch {
            try {
                audioRecorder.captureFrames().collect { frame ->
                    val processed = withContext(Dispatchers.Default) {
                        audioProcessor.process(frame.samples, frame.sampleRateHz)
                    }
                    handleProcessedAudio(processed, frame.sampleRateHz)
                }
            } catch (_: SecurityException) {
                _uiState.update {
                    it.copy(
                        isListening = false,
                        hasRecordPermission = false,
                        signalState = SignalState.PERMISSION_DENIED
                    )
                }
            } catch (_: MicrophoneUnavailableException) {
                _uiState.update {
                    it.copy(
                        isListening = false,
                        signalState = SignalState.MICROPHONE_UNAVAILABLE
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isListening = false,
                        signalState = SignalState.MICROPHONE_UNAVAILABLE
                    )
                }
            }
        }
    }

    fun stopListening() {
        captureJob?.cancel()
        captureJob = null
        audioProcessor.resetSmoothing()
        _uiState.update {
            it.copy(
                isListening = false,
                signalState = if (it.hasRecordPermission) SignalState.IDLE else SignalState.PERMISSION_DENIED,
                detectedFrequencyHz = null,
                detectedNote = null,
                centsOffset = 0.0,
                tuningStatus = null,
                matchedString = null,
                confidence = 0f
            )
        }
    }

    private fun handleProcessedAudio(result: ProcessedAudioResult, sampleRateHz: Int) {
        val now = System.currentTimeMillis()
        when (result) {
            is ProcessedAudioResult.StablePitch -> {
                lastDetectedTimeMs = now
                val analysis = TuningEngine.analyze(result.frequencyHz)
                _uiState.update {
                    it.copy(
                        signalState = SignalState.DETECTED,
                        detectedFrequencyHz = analysis.detectedFrequencyHz,
                        detectedNote = analysis.note,
                        centsOffset = analysis.cents,
                        tuningStatus = analysis.status,
                        matchedString = analysis.matchedString,
                        confidence = result.confidence,
                        sampleRateHz = sampleRateHz
                    )
                }
            }
            is ProcessedAudioResult.Unidentified -> {
                if (now - lastDetectedTimeMs > HOLD_DISPLAY_MS) {
                    _uiState.update {
                        it.copy(
                            signalState = SignalState.UNIDENTIFIED_FREQUENCY,
                            detectedFrequencyHz = null,
                            detectedNote = null,
                            centsOffset = 0.0,
                            tuningStatus = null,
                            matchedString = null,
                            confidence = 0f,
                            sampleRateHz = sampleRateHz
                        )
                    }
                }
            }
            is ProcessedAudioResult.Silence -> {
                if (now - lastDetectedTimeMs > HOLD_DISPLAY_MS) {
                    _uiState.update {
                        it.copy(
                            signalState = SignalState.LISTENING_NO_SOUND,
                            detectedFrequencyHz = null,
                            detectedNote = null,
                            centsOffset = 0.0,
                            tuningStatus = null,
                            matchedString = null,
                            confidence = 0f,
                            sampleRateHz = sampleRateHz
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        captureJob?.cancel()
    }
}
