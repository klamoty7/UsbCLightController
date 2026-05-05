package com.example.usbclightcontroller

import com.example.usbclightcontroller.usb.LightCommand
import com.example.usbclightcontroller.usb.UsbController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/**
 * Unit tests for LightCommand serialization.
 *
 * Verifies that each command type produces the correct byte sequence
 * and that checksums are computed correctly.
 */
class LightCommandTest {

    @Test
    fun `SetBrightness produces correct packet`() {
        val cmd = LightCommand.SetBrightness(128)
        val bytes = cmd.toBytes()
        assertEquals(4, bytes.size)
        assertEquals(UsbController.CMD_SET_BRIGHTNESS, bytes[0])
        assertEquals(128.toByte(), bytes[1])
    }

    @Test
    fun `SetBrightness clamps to 0-255`() {
        val cmdLow = LightCommand.SetBrightness(-10)
        val cmdHigh = LightCommand.SetBrightness(300)
        assertEquals(0.toByte(), cmdLow.toBytes()[1])
        assertEquals(255.toByte(), cmdHigh.toBytes()[1])
    }

    @Test
    fun `SetStrobe enabled produces correct packet`() {
        val cmd = LightCommand.SetStrobe(enabled = true, frequencyHz = 10f)
        val bytes = cmd.toBytes()
        assertEquals(4, bytes.size)
        assertEquals(UsbController.CMD_SET_STROBE, bytes[0])
        assertEquals(0x01.toByte(), bytes[1])
        assertEquals(10.toByte(), bytes[2])
    }

    @Test
    fun `SetStrobe disabled produces correct packet`() {
        val cmd = LightCommand.SetStrobe(enabled = false, frequencyHz = 5f)
        val bytes = cmd.toBytes()
        assertEquals(0x00.toByte(), bytes[1])
    }

    @Test
    fun `SetStrobe frequency clamped to 1-50`() {
        val cmdLow = LightCommand.SetStrobe(enabled = true, frequencyHz = 0f)
        val cmdHigh = LightCommand.SetStrobe(enabled = true, frequencyHz = 100f)
        assertEquals(1.toByte(), cmdLow.toBytes()[2])
        assertEquals(50.toByte(), cmdHigh.toBytes()[2])
    }

    @Test
    fun `SetPower on produces correct packet`() {
        val cmd = LightCommand.SetPower(on = true)
        val bytes = cmd.toBytes()
        assertEquals(UsbController.CMD_SET_POWER, bytes[0])
        assertEquals(0x01.toByte(), bytes[1])
    }

    @Test
    fun `SetPower off produces correct packet`() {
        val cmd = LightCommand.SetPower(on = false)
        val bytes = cmd.toBytes()
        assertEquals(0x00.toByte(), bytes[1])
    }

    @Test
    fun `SetMode produces correct packet`() {
        for (mode in 0..3) {
            val cmd = LightCommand.SetMode(mode)
            val bytes = cmd.toBytes()
            assertEquals(UsbController.CMD_SET_MODE, bytes[0])
            assertEquals(mode.toByte(), bytes[1])
        }
    }

    @Test
    fun `SetMode clamped to 0-3`() {
        val cmdNeg = LightCommand.SetMode(-1)
        val cmdHigh = LightCommand.SetMode(10)
        assertEquals(0.toByte(), cmdNeg.toBytes()[1])
        assertEquals(3.toByte(), cmdHigh.toBytes()[1])
    }

    @Test
    fun `Heartbeat produces correct packet`() {
        val bytes = LightCommand.Heartbeat.toBytes()
        assertEquals(4, bytes.size)
        assertEquals(UsbController.CMD_HEARTBEAT, bytes[0])
        assertEquals(0x00.toByte(), bytes[1])
    }

    @Test
    fun `checksum is XOR of cmd value and param`() {
        val cmd = LightCommand.SetBrightness(0x40)
        val bytes = cmd.toBytes()
        val expectedChecksum = (bytes[0].toInt() xor bytes[1].toInt() xor bytes[2].toInt()) and 0xFF
        assertEquals(expectedChecksum.toByte(), bytes[3])
    }

    @Test
    fun `all commands produce 4-byte packets`() {
        val commands = listOf(
            LightCommand.SetBrightness(100),
            LightCommand.SetStrobe(true, 10f),
            LightCommand.SetPower(true),
            LightCommand.SetMode(1),
            LightCommand.Heartbeat
        )
        commands.forEach { cmd ->
            assertNotNull(cmd.toBytes())
            assertEquals("${cmd::class.simpleName} should produce 4 bytes", 4, cmd.toBytes().size)
        }
    }
}
