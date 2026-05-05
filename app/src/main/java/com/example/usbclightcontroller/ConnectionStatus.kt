package com.example.usbclightcontroller

/**
 * Represents the USB device connection status.
 */
enum class ConnectionStatus(val displayName: String) {
    DISCONNECTED("Rozłączono"),
    CONNECTING("Łączenie..."),
    CONNECTED("Połączono"),
    PERMISSION_DENIED("Brak uprawnień USB"),
    NO_DEVICE("Brak urządzenia"),
    ERROR("Błąd połączenia")
}
