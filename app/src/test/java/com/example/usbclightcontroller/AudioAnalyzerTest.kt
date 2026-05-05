package com.example.usbclightcontroller

import com.example.usbclightcontroller.audio.AudioAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for AudioAnalyzer utility methods.
 *
 * Tests dBFS conversion and boundary conditions without requiring
 * actual audio hardware.
 */
class AudioAnalyzerTest {

    private lateinit var audioAnalyzer: AudioAnalyzer

    @Before
    fun setUp() {
        audioAnalyzer = AudioAnalyzer()
    }

    @Test
    fun `rmsToDb returns -96 for zero input`() {
        val db = audioAnalyzer.rmsToDb(0f)
        assertEquals(-96f, db, 0.01f)
    }

    @Test
    fun `rmsToDb returns 0 for full scale`() {
        val db = audioAnalyzer.rmsToDb(32768f)
        assertEquals(0f, db, 0.01f)
    }

    @Test
    fun `rmsToDb returns negative value for half scale`() {
        val db = audioAnalyzer.rmsToDb(16384f)
        assertTrue("Half scale should be about -6dB", db < -5f && db > -7f)
    }

    @Test
    fun `rmsToDb returns lower value for quieter signal`() {
        val dbLoud = audioAnalyzer.rmsToDb(10000f)
        val dbQuiet = audioAnalyzer.rmsToDb(1000f)
        assertTrue("Louder signal should have higher dB", dbLoud > dbQuiet)
    }

    @Test
    fun `initial audioLevel is 0`() {
        assertEquals(0f, audioAnalyzer.audioLevel.value, 0.001f)
    }

    @Test
    fun `initial isBeat is false`() {
        assertEquals(false, audioAnalyzer.isBeat.value)
    }

    @Test
    fun `stop does not throw when not started`() {
        // Should not throw
        audioAnalyzer.stop()
    }

    @Test
    fun `audioLevel after stop is 0`() {
        audioAnalyzer.stop()
        assertEquals(0f, audioAnalyzer.audioLevel.value, 0.001f)
    }
}
