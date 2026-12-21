package com.guitartuner.app.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

/**
 * Audio frame emitted by [AudioRecorder].
 */
data class AudioFrame(
    val samples: FloatArray,
    val sampleRateHz: Int
)

/**
 * Exception thrown when the device microphone cannot be initialized.
 */
class MicrophoneUnavailableException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

/**
 * Captures live microphone audio using Android [AudioRecord] on [Dispatchers.IO].
 * Supports 44,100 Hz with automatic fallback to 22,050 Hz and uses a sliding
 * analysis window for low-latency pitch detection.
 */
class AudioRecorder(
    private val processor: AudioProcessor = AudioProcessor()
) {
    companion object {
        private val CANDIDATE_SAMPLE_RATES = intArrayOf(44100, 22050)
        private const val ANALYSIS_WINDOW_AT_44K = 4096
        private const val ANALYSIS_WINDOW_AT_22K = 2048
    }

    /**
     * Starts recording and emits overlapping [AudioFrame]s until cancelled.
     * Throws [SecurityException] if RECORD_AUDIO permission is missing, or
     * [MicrophoneUnavailableException] if no supported audio configuration is available.
     */
    @SuppressLint("MissingPermission")
    fun captureFrames(): Flow<AudioFrame> = flow {
        val config = createAudioRecord()
        val audioRecord = config.audioRecord
        val sampleRate = config.sampleRateHz
        val analysisSize = if (sampleRate >= 44100) ANALYSIS_WINDOW_AT_44K else ANALYSIS_WINDOW_AT_22K
        val hopSize = analysisSize / 2

        val analysisBuffer = FloatArray(analysisSize)
        val readBuffer = ShortArray(hopSize)
        var filledSamples = 0

        try {
            audioRecord.startRecording()
            if (audioRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                throw MicrophoneUnavailableException("AudioRecord failed to start recording")
            }

            while (currentCoroutineContext().isActive) {
                val readCount = audioRecord.read(readBuffer, 0, hopSize)
                if (readCount < 0) {
                    throw MicrophoneUnavailableException("AudioRecord read error: $readCount")
                }
                if (readCount == 0) continue

                val normalized = processor.pcm16ToFloat(readBuffer, readCount)

                if (readCount >= analysisSize) {
                    normalized.copyInto(analysisBuffer, 0, readCount - analysisSize, readCount)
                    filledSamples = analysisSize
                } else {
                    // Shift existing samples left to maintain a sliding window
                    val shift = minOf(filledSamples, analysisSize - readCount)
                    if (shift > 0) {
                        val srcStart = filledSamples - shift
                        analysisBuffer.copyInto(
                            destination = analysisBuffer,
                            destinationOffset = 0,
                            startIndex = srcStart,
                            endIndex = filledSamples
                        )
                    }
                    normalized.copyInto(analysisBuffer, shift, 0, readCount)
                    filledSamples = shift + readCount
                }

                if (filledSamples >= analysisSize) {
                    emit(AudioFrame(samples = analysisBuffer.copyOf(), sampleRateHz = sampleRate))
                }
            }
        } finally {
            try {
                if (audioRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    audioRecord.stop()
                }
            } catch (_: IllegalStateException) {
                // Ignore if already stopped
            }
            audioRecord.release()
        }
    }.flowOn(Dispatchers.IO)

    private data class RecorderConfig(
        val audioRecord: AudioRecord,
        val sampleRateHz: Int
    )

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(): RecorderConfig {
        for (rate in CANDIDATE_SAMPLE_RATES) {
            val minBufferBytes = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufferBytes == AudioRecord.ERROR || minBufferBytes == AudioRecord.ERROR_BAD_VALUE) {
                continue
            }

            val desiredBytes = rate * 2 / 4 // ~250ms ring buffer
            val bufferSize = maxOf(minBufferBytes * 2, desiredBytes)

            val sources = intArrayOf(
                MediaRecorder.AudioSource.UNPROCESSED,
                MediaRecorder.AudioSource.MIC
            )
            for (source in sources) {
                try {
                    val record = AudioRecord(
                        source,
                        rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufferSize
                    )
                    if (record.state == AudioRecord.STATE_INITIALIZED) {
                        return RecorderConfig(record, rate)
                    }
                    record.release()
                } catch (_: IllegalArgumentException) {
                    // Try next source/rate
                }
            }
        }
        throw MicrophoneUnavailableException("No compatible microphone configuration found")
    }
}
