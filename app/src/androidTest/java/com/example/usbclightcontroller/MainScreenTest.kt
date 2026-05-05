package com.example.usbclightcontroller

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.usbclightcontroller.model.LightControlUiState
import com.example.usbclightcontroller.model.LightMode
import com.example.usbclightcontroller.ui.MainScreen
import com.example.usbclightcontroller.ui.theme.UsbCLightControllerTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented Compose UI tests for MainScreen.
 *
 * Tests UI state rendering and user interaction callbacks.
 */
@RunWith(AndroidJUnit4::class)
class MainScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setMainScreen(
        uiState: LightControlUiState = LightControlUiState(),
        onPowerToggle: () -> Unit = {},
        onBrightnessChange: (Float) -> Unit = {},
        onStrobeFrequencyChange: (Float) -> Unit = {},
        onStrobeToggle: () -> Unit = {},
        onMusicSyncToggle: () -> Unit = {},
        onScanDevices: () -> Unit = {},
        onModeChange: (LightMode) -> Unit = {}
    ) {
        composeTestRule.setContent {
            UsbCLightControllerTheme {
                MainScreen(
                    uiState = uiState,
                    onBrightnessChange = onBrightnessChange,
                    onStrobeFrequencyChange = onStrobeFrequencyChange,
                    onStrobeToggle = onStrobeToggle,
                    onMusicSyncToggle = onMusicSyncToggle,
                    onPowerToggle = onPowerToggle,
                    onScanDevices = onScanDevices,
                    onModeChange = onModeChange
                )
            }
        }
    }

    @Test
    fun disconnectedState_showsDisconnectedStatus() {
        setMainScreen(
            uiState = LightControlUiState(connectionStatus = ConnectionStatus.DISCONNECTED)
        )
        composeTestRule.onNodeWithText("Rozłączono").assertIsDisplayed()
    }

    @Test
    fun connectedState_showsConnectedStatus() {
        setMainScreen(
            uiState = LightControlUiState(connectionStatus = ConnectionStatus.CONNECTED)
        )
        composeTestRule.onNodeWithText("Połączono").assertIsDisplayed()
    }

    @Test
    fun powerOff_showsWLButton() {
        setMainScreen(
            uiState = LightControlUiState(
                connectionStatus = ConnectionStatus.CONNECTED,
                isPowerOn = false
            )
        )
        composeTestRule.onNodeWithText("WŁ").assertIsDisplayed()
    }

    @Test
    fun powerOn_showsWYLButton() {
        setMainScreen(
            uiState = LightControlUiState(
                connectionStatus = ConnectionStatus.CONNECTED,
                isPowerOn = true
            )
        )
        composeTestRule.onNodeWithText("WYŁ").assertIsDisplayed()
    }

    @Test
    fun scanButton_triggersCallback() {
        var clicked = false
        setMainScreen(onScanDevices = { clicked = true })
        composeTestRule.onNodeWithText("Skanuj urządzenia USB").performClick()
        assertTrue(clicked)
    }

    @Test
    fun modeIndicator_showsCurrentMode() {
        setMainScreen(
            uiState = LightControlUiState(currentMode = LightMode.STROBE)
        )
        composeTestRule.onNodeWithText("Stroboskop").assertIsDisplayed()
    }

    @Test
    fun deviceName_displayedWhenConnected() {
        setMainScreen(
            uiState = LightControlUiState(
                connectionStatus = ConnectionStatus.CONNECTED,
                deviceName = "Test Light Device"
            )
        )
        composeTestRule.onNodeWithText("Urządzenie: Test Light Device").assertIsDisplayed()
    }

    @Test
    fun musicSyncNoPermission_showsPermissionMessage() {
        setMainScreen(
            uiState = LightControlUiState(
                isPowerOn = true,
                audioPermissionGranted = false
            )
        )
        composeTestRule.onNodeWithText("Brak uprawnień mikrofonu").assertIsDisplayed()
    }
}
