package com.example.usbclightcontroller.strobe

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Controls smooth pulsing light effects using sinusoidal brightness curves.
 *
 * Generates smooth brightness transitions that create a breathing/pulsing effect,
 * suitable for ambient lighting or gentle visual feedback.
 */
class PulseController {

    companion object {
        private const val TAG = "PulseController"
        private const val UPDATE_INTERVAL_MS = 30L
        const val MIN_PULSE_SPEED = 0.5f  // cycles per second
        const val MAX_PULSE_SPEED = 5.0f  // cycles per second
    }

    private val scope = CoroutineScope(Dispatchers.Default)
    private var pulseJob: Job? = null

    var isActive: Boolean = false
        private set

    /**
     * Starts the pulse effect.
     * @param speedHz Pulse speed in cycles per second (0.5-5.0)
     * @param minBrightness Minimum brightness level (0-255)
     * @param maxBrightness Maximum brightness level (0-255)
     * @param onBrightnessUpdate Callback with current brightness value (0-255)
     */
    fun start(
        speedHz: Float = 1.0f,
        minBrightness: Int = 0,
        maxBrightness: Int = 255,
        onBrightnessUpdate: (Int) -> Unit
    ) {
        stop()
        val clampedSpeed = speedHz.coerceIn(MIN_PULSE_SPEED, MAX_PULSE_SPEED)
        val range = maxBrightness - minBrightness
        isActive = true

        pulseJob = scope.launch {
            var phase = 0.0
            val phaseIncrement = 2.0 * PI * clampedSpeed * UPDATE_INTERVAL_MS / 1000.0

            Log.d(TAG, "Pulse started: ${clampedSpeed}Hz, range=$minBrightness-$maxBrightness")
            while (isActive) {
                val sinValue = (sin(phase) + 1.0) / 2.0 // normalize to 0..1
                val brightness = (minBrightness + sinValue * range).toInt().coerceIn(0, 255)
                onBrightnessUpdate(brightness)
                phase += phaseIncrement
                if (phase > 2.0 * PI) phase -= 2.0 * PI
                delay(UPDATE_INTERVAL_MS)
            }
        }
    }

    /**
     * Stops the pulse effect.
     */
    fun stop() {
        pulseJob?.cancel()
        pulseJob = null
        isActive = false
    }
}
