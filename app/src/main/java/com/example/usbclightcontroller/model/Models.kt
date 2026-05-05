package com.example.usbclightcontroller.model

import com.example.usbclightcontroller.ConnectionStatus

/**
 * Represents the current UI state of the light controller application.
 */
data class LightControlUiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val isPowerOn: Boolean = false,
    val brightness: Float = 0.5f,
    val strobeFrequency: Float = 5f,
    val isStrobeActive: Boolean = false,
    val isMusicSyncActive: Boolean = false,
    val currentMode: LightMode = LightMode.STEADY,
    val audioLevel: Float = 0f,
    val audioPermissionGranted: Boolean = false,
    val deviceName: String = "",
    val errorMessage: String? = null
)

/**
 * Available light control modes.
 */
enum class LightMode(val displayName: String) {
    STEADY("Stałe"),
    STROBE("Stroboskop"),
    PULSE("Pulsowanie"),
    MUSIC_SYNC("Muzyka")
}
