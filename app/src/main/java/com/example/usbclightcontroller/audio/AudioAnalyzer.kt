package com.example.usbclightcontroller.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Analyzes microphone audio input in real-time to extract amplitude and beat information
 * for music-synchronized light control.
 *
 * Uses AudioRecord to capture PCM audio, computes RMS amplitude, and applies
 * a simple beat detection algorithm based on energy thresholding.
 */
class AudioAnalyzer {

    companion object {
        private const val TAG = "AudioAnalyzer"
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val ANALYSIS_INTERVAL_MS = 50L
        private const val BEAT_HISTORY_SIZE = 43 // ~2 seconds at 50ms intervals
        private const val BEAT_SENSITIVITY = 1.4f
    }

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel

    private val _isBeat = MutableStateFlow(false)
    val isBeat: StateFlow<Boolean> = _isBeat

    private var audioRecord: AudioRecord? = null
    private var analysisJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private val energyHistory = ArrayDeque<Float>(BEAT_HISTORY_SIZE)

    private val bufferSize = AudioRecord.getMinBufferSize(
        SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT
    ).coerceAtLeast(4096)

    /**
     * Starts audio capture and analysis.
     * Requires RECORD_AUDIO permission to be granted before calling.
     */
    fun start() {
        if (analysisJob?.isActive == true) return

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            )

            if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                Log.e(TAG, "AudioRecord failed to initialize")
                return
            }

            audioRecord?.startRecording()

            analysisJob = scope.launch {
                val buffer = ShortArray(bufferSize / 2)
                while (isActive) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (read > 0) {
                        val rms = calculateRms(buffer, read)
                        val normalizedLevel = (rms / 32768f).coerceIn(0f, 1f)
                        _audioLevel.value = normalizedLevel

                        val energy = rms * rms
                        val beatDetected = detectBeat(energy)
                        _isBeat.value = beatDetected
                    }
                    delay(ANALYSIS_INTERVAL_MS)
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Audio permission not granted", e)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting audio analyzer", e)
        }
    }

    /**
     * Stops audio capture and releases resources.
     */
    fun stop() {
        analysisJob?.cancel()
        analysisJob = null
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping audio analyzer", e)
        }
        audioRecord = null
        _audioLevel.value = 0f
        _isBeat.value = false
        energyHistory.clear()
    }

    /**
     * Calculates the Root Mean Square amplitude of the audio buffer.
     */
    private fun calculateRms(buffer: ShortArray, length: Int): Float {
        var sum = 0.0
        for (i in 0 until length) {
            sum += buffer[i].toDouble() * buffer[i].toDouble()
        }
        return sqrt(sum / length).toFloat()
    }

    /**
     * Simple beat detection using local energy vs. average energy history.
     * Returns true when current energy significantly exceeds recent average.
     */
    private fun detectBeat(energy: Float): Boolean {
        if (energyHistory.size >= BEAT_HISTORY_SIZE) {
            energyHistory.removeFirst()
        }
        energyHistory.addLast(energy)

        if (energyHistory.size < 5) return false

        val averageEnergy = energyHistory.average().toFloat()
        return energy > averageEnergy * BEAT_SENSITIVITY
    }

    /**
     * Converts RMS amplitude to decibels (dBFS).
     */
    fun rmsToDb(rms: Float): Float {
        return if (rms > 0) 20f * log10(rms / 32768f) else -96f
    }
}
