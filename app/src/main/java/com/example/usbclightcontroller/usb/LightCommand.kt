package com.example.usbclightcontroller.usb

/**
 * Sealed class hierarchy representing all possible USB light control commands.
 *
 * Each command encapsulates its parameters and can serialize itself to a
 * byte array for transmission over USB.
 */
sealed class LightCommand {

    /**
     * Serializes the command to a 4-byte packet: [CMD, VALUE, PARAM, CHECKSUM]
     */
    abstract fun toBytes(): ByteArray

    protected fun buildPacket(cmd: Byte, value: Byte, param: Byte = 0): ByteArray {
        val checksum = (cmd.toInt() xor value.toInt() xor param.toInt()) and 0xFF
        return byteArrayOf(cmd, value, param, checksum.toByte())
    }

    /**
     * Sets the overall brightness of the connected light.
     * @param level Brightness level 0-255
     */
    data class SetBrightness(val level: Int) : LightCommand() {
        override fun toBytes(): ByteArray =
            buildPacket(
                UsbController.CMD_SET_BRIGHTNESS,
                level.coerceIn(0, 255).toByte()
            )
    }

    /**
     * Controls the strobe effect.
     * @param enabled Whether strobe is active
     * @param frequencyHz Strobe frequency 1-50 Hz
     */
    data class SetStrobe(val enabled: Boolean, val frequencyHz: Float) : LightCommand() {
        override fun toBytes(): ByteArray =
            buildPacket(
                UsbController.CMD_SET_STROBE,
                if (enabled) 0x01 else 0x00,
                frequencyHz.toInt().coerceIn(1, 50).toByte()
            )
    }

    /**
     * Controls power state of the connected device.
     */
    data class SetPower(val on: Boolean) : LightCommand() {
        override fun toBytes(): ByteArray =
            buildPacket(
                UsbController.CMD_SET_POWER,
                if (on) 0x01 else 0x00
            )
    }

    /**
     * Sets the operating mode of the light controller.
     * @param mode 0=steady, 1=strobe, 2=pulse, 3=music
     */
    data class SetMode(val mode: Int) : LightCommand() {
        override fun toBytes(): ByteArray =
            buildPacket(
                UsbController.CMD_SET_MODE,
                mode.coerceIn(0, 3).toByte()
            )
    }

    /**
     * Sends a heartbeat to keep the connection alive.
     */
    object Heartbeat : LightCommand() {
        override fun toBytes(): ByteArray =
            buildPacket(UsbController.CMD_HEARTBEAT, 0x00)
    }
}
