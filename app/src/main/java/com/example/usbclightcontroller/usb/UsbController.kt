package com.example.usbclightcontroller.usb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.util.Log

/**
 * Controls USB-C OTG communication with connected lighting devices.
 *
 * This controller handles USB device connection, data transfer, and power
 * management for USB-C connected lighting peripherals. It supports bulk
 * transfer endpoints commonly used in USB lighting controllers.
 */
class UsbController(private val usbManager: UsbManager) {

    companion object {
        private const val TAG = "UsbController"
        private const val TIMEOUT_MS = 1000

        // USB HID command bytes for light control
        const val CMD_SET_BRIGHTNESS: Byte = 0x01
        const val CMD_SET_STROBE: Byte = 0x02
        const val CMD_SET_POWER: Byte = 0x03
        const val CMD_SET_MODE: Byte = 0x04
        const val CMD_HEARTBEAT: Byte = 0x05
    }

    private var usbDevice: UsbDevice? = null
    private var usbConnection: UsbDeviceConnection? = null
    private var usbInterface: UsbInterface? = null
    private var outEndpoint: UsbEndpoint? = null
    private var inEndpoint: UsbEndpoint? = null

    val isConnected: Boolean
        get() = usbConnection != null && usbDevice != null

    val connectedDeviceName: String
        get() = usbDevice?.productName ?: usbDevice?.deviceName ?: ""

    /**
     * Connects to the specified USB device and claims its interface.
     */
    fun connectDevice(device: UsbDevice): Boolean {
        return try {
            usbDevice = device
            usbConnection = usbManager.openDevice(device)

            if (usbConnection == null) {
                Log.e(TAG, "Failed to open USB device")
                return false
            }

            // Find the appropriate interface (prefer HID or vendor-specific)
            for (i in 0 until device.interfaceCount) {
                val iface = device.getInterface(i)
                if (iface.interfaceClass == UsbConstants.USB_CLASS_HID ||
                    iface.interfaceClass == UsbConstants.USB_CLASS_VENDOR_SPEC ||
                    iface.interfaceClass == UsbConstants.USB_CLASS_CDC_DATA
                ) {
                    usbInterface = iface
                    break
                }
            }

            // Fall back to first interface if no preferred class found
            if (usbInterface == null && device.interfaceCount > 0) {
                usbInterface = device.getInterface(0)
            }

            usbInterface?.let { iface ->
                usbConnection?.claimInterface(iface, true)

                // Find bulk or interrupt endpoints
                for (j in 0 until iface.endpointCount) {
                    val endpoint = iface.getEndpoint(j)
                    when {
                        endpoint.direction == UsbConstants.USB_DIR_OUT &&
                                (endpoint.type == UsbConstants.USB_ENDPOINT_XFER_BULK ||
                                        endpoint.type == UsbConstants.USB_ENDPOINT_XFER_INT) -> {
                            outEndpoint = endpoint
                        }
                        endpoint.direction == UsbConstants.USB_DIR_IN &&
                                (endpoint.type == UsbConstants.USB_ENDPOINT_XFER_BULK ||
                                        endpoint.type == UsbConstants.USB_ENDPOINT_XFER_INT) -> {
                            inEndpoint = endpoint
                        }
                    }
                }
                Log.i(TAG, "Connected to device: ${device.productName}, OUT endpoint: $outEndpoint, IN endpoint: $inEndpoint")
                true
            } ?: run {
                Log.w(TAG, "No suitable interface found, using control transfer fallback")
                true // Still connected, will use control transfers
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to USB device", e)
            false
        }
    }

    /**
     * Disconnects from the current USB device and releases resources.
     */
    fun disconnectDevice() {
        try {
            usbInterface?.let { usbConnection?.releaseInterface(it) }
            usbConnection?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error disconnecting USB device", e)
        } finally {
            usbDevice = null
            usbConnection = null
            usbInterface = null
            outEndpoint = null
            inEndpoint = null
        }
    }

    /**
     * Sends a brightness command (0-255) to the connected device.
     */
    fun sendBrightness(brightness: Int): Boolean {
        val value = brightness.coerceIn(0, 255)
        return sendCommand(CMD_SET_BRIGHTNESS, value.toByte(), 0)
    }

    /**
     * Sends a strobe enable/disable command with frequency.
     * @param enabled Whether strobe is active
     * @param frequencyHz Strobe frequency in Hz (1-50)
     */
    fun sendStrobeCommand(enabled: Boolean, frequencyHz: Float): Boolean {
        val freqByte = frequencyHz.toInt().coerceIn(1, 50).toByte()
        val enableByte: Byte = if (enabled) 0x01 else 0x00
        return sendCommand(CMD_SET_STROBE, enableByte, freqByte.toInt())
    }

    /**
     * Sends a power on/off command.
     */
    fun sendPowerCommand(powerOn: Boolean): Boolean {
        val powerByte: Byte = if (powerOn) 0x01 else 0x00
        return sendCommand(CMD_SET_POWER, powerByte, 0)
    }

    /**
     * Sends a mode change command.
     * @param mode 0=steady, 1=strobe, 2=pulse, 3=music
     */
    fun sendModeCommand(mode: Int): Boolean {
        return sendCommand(CMD_SET_MODE, mode.toByte(), 0)
    }

    /**
     * Sends an audio level command for music-sync mode (0-255).
     */
    fun sendAudioLevel(level: Int): Boolean {
        val value = level.coerceIn(0, 255)
        // In music sync mode, brightness is driven by audio level
        return sendCommand(CMD_SET_BRIGHTNESS, value.toByte(), 0)
    }

    /**
     * Sends a raw command packet over USB.
     * Packet format: [CMD_BYTE, VALUE, PARAM, CHECKSUM]
     */
    private fun sendCommand(cmd: Byte, value: Byte, param: Int): Boolean {
        if (!isConnected) {
            Log.w(TAG, "Cannot send command: device not connected")
            return false
        }

        val checksum = (cmd.toInt() xor value.toInt() xor param) and 0xFF
        val packet = byteArrayOf(cmd, value, param.toByte(), checksum.toByte())

        return try {
            val connection = usbConnection ?: return false

            // Try bulk/interrupt transfer first
            outEndpoint?.let { endpoint ->
                val result = connection.bulkTransfer(endpoint, packet, packet.size, TIMEOUT_MS)
                if (result >= 0) {
                    Log.d(TAG, "Sent command 0x${cmd.toString(16)}: $result bytes")
                    return true
                }
            }

            // Fall back to control transfer (vendor request)
            val result = connection.controlTransfer(
                0x40, // vendor request, host-to-device
                cmd.toInt() and 0xFF,
                value.toInt() and 0xFF,
                param,
                packet,
                packet.size,
                TIMEOUT_MS
            )
            Log.d(TAG, "Control transfer command 0x${cmd.toString(16)}: $result bytes")
            result >= 0
        } catch (e: Exception) {
            Log.e(TAG, "Error sending USB command", e)
            false
        }
    }
}
