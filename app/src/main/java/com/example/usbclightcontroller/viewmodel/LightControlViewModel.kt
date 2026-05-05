package com.example.usbclightcontroller.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.usbclightcontroller.ConnectionStatus
import com.example.usbclightcontroller.audio.AudioAnalyzer
import com.example.usbclightcontroller.model.LightControlUiState
import com.example.usbclightcontroller.model.LightMode
import com.example.usbclightcontroller.strobe.StrobeController
import com.example.usbclightcontroller.usb.UsbController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel managing the light controller UI state and business logic.
 *
 * Coordinates USB communication, strobe timing, and audio analysis to provide
 * a unified reactive state for the Compose UI layer.
 */
class LightControlViewModel(
    private val usbController: UsbController
) : ViewModel() {

    companion object {
        private const val TAG = "LightControlViewModel"
    }

    private val _uiState = MutableStateFlow(LightControlUiState())
    val uiState: StateFlow<LightControlUiState> = _uiState.asStateFlow()

    private val audioAnalyzer = AudioAnalyzer()
    private val strobeController = StrobeController()

    init {
        observeAudioLevel()
    }

    private fun observeAudioLevel() {
        viewModelScope.launch {
            audioAnalyzer.audioLevel.collect { level ->
                _uiState.update { it.copy(audioLevel = level) }
                if (_uiState.value.isMusicSyncActive && _uiState.value.isPowerOn) {
                    val brightnessValue = (level * 255).toInt()
                    usbController.sendAudioLevel(brightnessValue)
                }
            }
        }
        viewModelScope.launch {
            audioAnalyzer.isBeat.collect { beat ->
                if (beat && _uiState.value.isMusicSyncActive && _uiState.value.isPowerOn) {
                    // On beat: full brightness flash
                    usbController.sendBrightness(255)
                }
            }
        }
    }

    fun setConnectionStatus(status: ConnectionStatus) {
        _uiState.update { it.copy(connectionStatus = status) }
        if (status == ConnectionStatus.CONNECTED) {
            _uiState.update { it.copy(deviceName = usbController.connectedDeviceName) }
        }
    }

    fun setAudioPermissionGranted(granted: Boolean) {
        _uiState.update { it.copy(audioPermissionGranted = granted) }
    }

    fun togglePower() {
        val newPowerState = !_uiState.value.isPowerOn
        _uiState.update { it.copy(isPowerOn = newPowerState) }

        if (usbController.isConnected) {
            usbController.sendPowerCommand(newPowerState)
        }

        if (!newPowerState) {
            // Turn off all active effects when powering down
            if (strobeController.isActive) {
                strobeController.stop()
            }
            if (_uiState.value.isMusicSyncActive) {
                audioAnalyzer.stop()
                _uiState.update { it.copy(isMusicSyncActive = false) }
            }
        }
        Log.d(TAG, "Power toggled: $newPowerState")
    }

    fun setBrightness(brightness: Float) {
        val clamped = brightness.coerceIn(0f, 1f)
        _uiState.update { it.copy(brightness = clamped) }

        if (usbController.isConnected && _uiState.value.isPowerOn &&
            !_uiState.value.isStrobeActive && !_uiState.value.isMusicSyncActive
        ) {
            usbController.sendBrightness((clamped * 255).toInt())
        }
    }

    fun setStrobeFrequency(frequencyHz: Float) {
        val clamped = frequencyHz.coerceIn(
            StrobeController.MIN_FREQUENCY_HZ,
            StrobeController.MAX_FREQUENCY_HZ
        )
        _uiState.update { it.copy(strobeFrequency = clamped) }

        if (strobeController.isActive) {
            strobeController.updateFrequency(
                frequencyHz = clamped,
                onState = { usbController.sendBrightness(255) },
                offState = { usbController.sendBrightness(0) }
            )
            if (usbController.isConnected) {
                usbController.sendStrobeCommand(true, clamped)
            }
        }
    }

    fun toggleStrobe() {
        val newStrobeState = !_uiState.value.isStrobeActive
        _uiState.update { it.copy(isStrobeActive = newStrobeState) }

        if (newStrobeState) {
            // Disable music sync when enabling strobe
            if (_uiState.value.isMusicSyncActive) {
                audioAnalyzer.stop()
                _uiState.update { it.copy(isMusicSyncActive = false) }
            }
            setMode(LightMode.STROBE)
            strobeController.start(
                frequencyHz = _uiState.value.strobeFrequency,
                onState = { usbController.sendBrightness(255) },
                offState = { usbController.sendBrightness(0) }
            )
            if (usbController.isConnected) {
                usbController.sendStrobeCommand(true, _uiState.value.strobeFrequency)
            }
        } else {
            strobeController.stop()
            if (usbController.isConnected) {
                usbController.sendStrobeCommand(false, 0f)
                usbController.sendBrightness((_uiState.value.brightness * 255).toInt())
            }
            setMode(LightMode.STEADY)
        }
        Log.d(TAG, "Strobe toggled: $newStrobeState at ${_uiState.value.strobeFrequency}Hz")
    }

    fun toggleMusicSync() {
        val newMusicState = !_uiState.value.isMusicSyncActive

        if (!_uiState.value.audioPermissionGranted && newMusicState) {
            _uiState.update { it.copy(errorMessage = "Wymagane uprawnienie do mikrofonu") }
            return
        }

        _uiState.update { it.copy(isMusicSyncActive = newMusicState, errorMessage = null) }

        if (newMusicState) {
            // Disable strobe when enabling music sync
            if (strobeController.isActive) {
                strobeController.stop()
                _uiState.update { it.copy(isStrobeActive = false) }
            }
            setMode(LightMode.MUSIC_SYNC)
            audioAnalyzer.start()
            if (usbController.isConnected) {
                usbController.sendModeCommand(3) // mode 3 = music
            }
        } else {
            audioAnalyzer.stop()
            setMode(LightMode.STEADY)
            if (usbController.isConnected) {
                usbController.sendModeCommand(0)
                usbController.sendBrightness((_uiState.value.brightness * 255).toInt())
            }
        }
        Log.d(TAG, "Music sync toggled: $newMusicState")
    }

    fun setMode(mode: LightMode) {
        _uiState.update { it.copy(currentMode = mode) }
        if (usbController.isConnected) {
            usbController.sendModeCommand(mode.ordinal)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun cleanup() {
        strobeController.stop()
        audioAnalyzer.stop()
        if (usbController.isConnected) {
            usbController.sendPowerCommand(false)
            usbController.disconnectDevice()
        }
    }

    override fun onCleared() {
        super.onCleared()
        cleanup()
    }
}

/**
 * Factory for creating LightControlViewModel with dependencies.
 */
class LightControlViewModelFactory(
    private val usbController: UsbController
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LightControlViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LightControlViewModel(usbController) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
