package com.example.usbclightcontroller

import com.example.usbclightcontroller.model.UsbDeviceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for UsbDeviceInfo data class.
 */
class UsbDeviceInfoTest {

    @Test
    fun `displayName returns productName when available`() {
        val info = UsbDeviceInfo(
            deviceName = "/dev/bus/usb/001/002",
            productName = "LED Controller",
            manufacturerName = "Acme",
            vendorId = 0x1234,
            productId = 0x5678,
            deviceClass = 0xFF
        )
        assertEquals("LED Controller", info.displayName)
    }

    @Test
    fun `displayName falls back to manufacturerName`() {
        val info = UsbDeviceInfo(
            deviceName = "/dev/bus/usb/001/002",
            productName = null,
            manufacturerName = "Acme Corp",
            vendorId = 0x1234,
            productId = 0x5678,
            deviceClass = 0xFF
        )
        assertEquals("Acme Corp", info.displayName)
    }

    @Test
    fun `displayName falls back to deviceName`() {
        val info = UsbDeviceInfo(
            deviceName = "/dev/bus/usb/001/002",
            productName = null,
            manufacturerName = null,
            vendorId = 0x1234,
            productId = 0x5678,
            deviceClass = 0xFF
        )
        assertEquals("/dev/bus/usb/001/002", info.displayName)
    }

    @Test
    fun `vendorProductString formats correctly`() {
        val info = UsbDeviceInfo(
            deviceName = "test",
            productName = null,
            manufacturerName = null,
            vendorId = 0x1234,
            productId = 0xABCD,
            deviceClass = 0
        )
        assertEquals("VID:1234 PID:ABCD", info.vendorProductString)
    }

    @Test
    fun `isLikelyLightController true for vendor specific class`() {
        val info = UsbDeviceInfo(
            deviceName = "test",
            productName = "Some Device",
            manufacturerName = null,
            vendorId = 0x1234,
            productId = 0x5678,
            deviceClass = 0xFF
        )
        assertTrue(info.isLikelyLightController)
    }

    @Test
    fun `isLikelyLightController true for LED in product name`() {
        val info = UsbDeviceInfo(
            deviceName = "test",
            productName = "USB LED Strip",
            manufacturerName = null,
            vendorId = 0x1234,
            productId = 0x5678,
            deviceClass = 0x01
        )
        assertTrue(info.isLikelyLightController)
    }

    @Test
    fun `isLikelyLightController false for unrelated device`() {
        val info = UsbDeviceInfo(
            deviceName = "test",
            productName = "USB Keyboard",
            manufacturerName = "Logitech",
            vendorId = 0x046D,
            productId = 0xC31C,
            deviceClass = 0x03
        )
        assertFalse(info.isLikelyLightController)
    }

    @Test
    fun `isLikelyLightController true for light in product name`() {
        val info = UsbDeviceInfo(
            deviceName = "test",
            productName = "USB Light Bar",
            manufacturerName = null,
            vendorId = 0x1234,
            productId = 0x5678,
            deviceClass = 0x01
        )
        assertTrue(info.isLikelyLightController)
    }
}
