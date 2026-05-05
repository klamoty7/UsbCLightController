package com.example.usbclightcontroller.model

/**
 * Represents information about a connected USB device.
 *
 * @param deviceName System device name (e.g., "/dev/bus/usb/001/002")
 * @param productName Human-readable product name
 * @param manufacturerName Manufacturer name
 * @param vendorId USB vendor ID
 * @param productId USB product ID
 * @param deviceClass USB device class
 */
data class UsbDeviceInfo(
    val deviceName: String,
    val productName: String?,
    val manufacturerName: String?,
    val vendorId: Int,
    val productId: Int,
    val deviceClass: Int
) {
    val displayName: String
        get() = productName ?: manufacturerName ?: deviceName

    val vendorProductString: String
        get() = "VID:${vendorId.toString(16).uppercase()} PID:${productId.toString(16).uppercase()}"

    val isLikelyLightController: Boolean
        get() = deviceClass == 0xFF || // Vendor specific
                deviceClass == 0x00 || // Device class defined at interface level
                productName?.contains("light", ignoreCase = true) == true ||
                productName?.contains("led", ignoreCase = true) == true ||
                productName?.contains("lamp", ignoreCase = true) == true
}
