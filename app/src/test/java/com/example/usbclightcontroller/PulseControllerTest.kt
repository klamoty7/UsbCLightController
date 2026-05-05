package com.example.usbclightcontroller

import com.example.usbclightcontroller.strobe.PulseController
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for PulseController.
 */
class PulseControllerTest {

    private lateinit var pulseController: PulseController

    @Before
    fun setUp() {
        pulseController = PulseController()
    }

    @After
    fun tearDown() {
        pulseController.stop()
    }

    @Test
    fun `initial state is inactive`() {
        assertFalse(pulseController.isActive)
    }

    @Test
    fun `start sets isActive to true`() = runBlocking {
        pulseController.start(speedHz = 2f, onBrightnessUpdate = {})
        assertTrue(pulseController.isActive)
    }

    @Test
    fun `stop sets isActive to false`() = runBlocking {
        pulseController.start(speedHz = 2f, onBrightnessUpdate = {})
        pulseController.stop()
        assertFalse(pulseController.isActive)
    }

    @Test
    fun `pulse calls brightness callback`() = runBlocking {
        var callCount = 0
        pulseController.start(speedHz = 5f, onBrightnessUpdate = { callCount++ })
        delay(200)
        pulseController.stop()
        assertTrue("Brightness callback should be called", callCount > 0)
    }

    @Test
    fun `brightness values stay within range`() = runBlocking {
        var minSeen = Int.MAX_VALUE
        var maxSeen = Int.MIN_VALUE

        pulseController.start(
            speedHz = 5f,
            minBrightness = 20,
            maxBrightness = 200,
            onBrightnessUpdate = { brightness ->
                if (brightness < minSeen) minSeen = brightness
                if (brightness > maxSeen) maxSeen = brightness
            }
        )
        delay(500)
        pulseController.stop()

        assertTrue("Min brightness should be >= 20", minSeen >= 20)
        assertTrue("Max brightness should be <= 200", maxSeen <= 200)
    }

    @Test
    fun `stop does not throw when not started`() {
        pulseController.stop() // Should not throw
    }
}
