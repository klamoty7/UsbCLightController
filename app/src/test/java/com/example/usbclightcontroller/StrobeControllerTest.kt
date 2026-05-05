package com.example.usbclightcontroller

import com.example.usbclightcontroller.strobe.StrobeController
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for StrobeController.
 *
 * Tests strobe timing, state management, and frequency calculations
 * without requiring Android hardware.
 */
class StrobeControllerTest {

    private lateinit var strobeController: StrobeController

    @Before
    fun setUp() {
        strobeController = StrobeController()
    }

    @After
    fun tearDown() {
        strobeController.stop()
    }

    @Test
    fun `initial state is inactive`() {
        assertFalse(strobeController.isActive)
    }

    @Test
    fun `start sets isActive to true`() = runBlocking {
        strobeController.start(
            frequencyHz = 5f,
            onState = {},
            offState = {}
        )
        assertTrue(strobeController.isActive)
    }

    @Test
    fun `stop sets isActive to false`() = runBlocking {
        strobeController.start(
            frequencyHz = 5f,
            onState = {},
            offState = {}
        )
        strobeController.stop()
        assertFalse(strobeController.isActive)
    }

    @Test
    fun `strobe calls onState and offState`() = runBlocking {
        var onCount = 0
        var offCount = 0

        strobeController.start(
            frequencyHz = 10f,
            onState = { onCount++ },
            offState = { offCount++ }
        )
        delay(350) // Wait for ~3 cycles at 10Hz
        strobeController.stop()

        assertTrue("onState should be called at least once", onCount >= 1)
        assertTrue("offState should be called at least once", offCount >= 1)
    }

    @Test
    fun `periodMs calculates correctly for 10Hz`() {
        val period = strobeController.periodMs(10f)
        assertEquals(100L, period)
    }

    @Test
    fun `periodMs calculates correctly for 1Hz`() {
        val period = strobeController.periodMs(1f)
        assertEquals(1000L, period)
    }

    @Test
    fun `periodMs calculates correctly for 50Hz`() {
        val period = strobeController.periodMs(50f)
        assertEquals(20L, period)
    }

    @Test
    fun `frequency is clamped to minimum 1Hz`() {
        val period = strobeController.periodMs(0.1f)
        assertEquals(1000L, period) // Clamped to 1Hz
    }

    @Test
    fun `frequency is clamped to maximum 50Hz`() {
        val period = strobeController.periodMs(100f)
        assertEquals(20L, period) // Clamped to 50Hz
    }

    @Test
    fun `start replaces existing strobe`() = runBlocking {
        var firstCount = 0
        strobeController.start(frequencyHz = 5f, onState = { firstCount++ }, offState = {})
        delay(100)

        var secondCount = 0
        strobeController.start(frequencyHz = 10f, onState = { secondCount++ }, offState = {})
        delay(200)
        strobeController.stop()

        assertTrue("Second strobe should have fired", secondCount >= 1)
        assertTrue(strobeController.isActive == false)
    }

    @Test
    fun `MIN_FREQUENCY_HZ is 1`() {
        assertEquals(1f, StrobeController.MIN_FREQUENCY_HZ)
    }

    @Test
    fun `MAX_FREQUENCY_HZ is 50`() {
        assertEquals(50f, StrobeController.MAX_FREQUENCY_HZ)
    }
}
