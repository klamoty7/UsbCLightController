package com.example.usbclightcontroller.strobe

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Controls strobe light timing and patterns.
 *
 * Manages a coroutine-based strobe loop that alternates between on/off states
 * at a configurable frequency. Supports duty cycle adjustment for different
 * strobe pulse widths.
 */
class StrobeController {

    companion object {
        private const val TAG = "StrobeController"
        const val MIN_FREQUENCY_HZ = 1f
        const val MAX_FREQUENCY_HZ = 50f
        const val DEFAULT_DUTY_CYCLE = 0.5f
    }

    private val scope = CoroutineScope(Dispatchers.Default)
    private var strobeJob: Job? = null

    var isActive: Boolean = false
        private set

    /**
     * Starts the strobe loop at the specified frequency.
     * @param frequencyHz Strobe frequency in Hz (1-50)
     * @param dutyCycle Fraction of period that light is ON (0.0-1.0)
     * @param onState Callback invoked when light should be ON
     * @param offState Callback invoked when light should be OFF
     */
    fun start(
        frequencyHz: Float,
        dutyCycle: Float = DEFAULT_DUTY_CYCLE,
        onState: () -> Unit,
        offState: () -> Unit
    ) {
        stop()
        val clampedFreq = frequencyHz.coerceIn(MIN_FREQUENCY_HZ, MAX_FREQUENCY_HZ)
        val periodMs = (1000f / clampedFreq).toLong()
        val onTimeMs = (periodMs * dutyCycle.coerceIn(0.1f, 0.9f)).toLong()
        val offTimeMs = periodMs - onTimeMs

        isActive = true
        strobeJob = scope.launch {
            Log.d(TAG, "Strobe started: ${clampedFreq}Hz, period=${periodMs}ms, on=${onTimeMs}ms, off=${offTimeMs}ms")
            while (isActive) {
                onState()
                delay(onTimeMs)
                offState()
                delay(offTimeMs)
            }
        }
    }

    /**
     * Updates the strobe frequency without restarting the loop.
     * Stops and restarts with new parameters.
     */
    fun updateFrequency(
        frequencyHz: Float,
        dutyCycle: Float = DEFAULT_DUTY_CYCLE,
        onState: () -> Unit,
        offState: () -> Unit
    ) {
        if (isActive) {
            start(frequencyHz, dutyCycle, onState, offState)
        }
    }

    /**
     * Stops the strobe loop.
     */
    fun stop() {
        strobeJob?.cancel()
        strobeJob = null
        isActive = false
    }

    /**
     * Calculates the period in milliseconds for a given frequency.
     */
    fun periodMs(frequencyHz: Float): Long {
        return (1000f / frequencyHz.coerceIn(MIN_FREQUENCY_HZ, MAX_FREQUENCY_HZ)).toLong()
    }
}
