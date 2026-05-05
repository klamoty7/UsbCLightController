package com.example.usbclightcontroller.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.usbclightcontroller.ConnectionStatus
import com.example.usbclightcontroller.model.LightControlUiState
import com.example.usbclightcontroller.model.LightMode
import com.example.usbclightcontroller.ui.theme.UsbCLightControllerTheme

/**
 * Main screen composable for the USB-C Light Controller application.
 *
 * Displays connection status, power control, brightness slider, strobe controls,
 * and music synchronization toggle in a scrollable card-based layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: LightControlUiState,
    onBrightnessChange: (Float) -> Unit,
    onStrobeFrequencyChange: (Float) -> Unit,
    onStrobeToggle: () -> Unit,
    onMusicSyncToggle: () -> Unit,
    onPowerToggle: () -> Unit,
    onScanDevices: () -> Unit,
    onModeChange: (LightMode) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "USB-C Light Controller",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Connection Status Card
            ConnectionStatusCard(
                connectionStatus = uiState.connectionStatus,
                deviceName = uiState.deviceName,
                onScanDevices = onScanDevices
            )

            // Power Control Card
            PowerControlCard(
                isPowerOn = uiState.isPowerOn,
                onPowerToggle = onPowerToggle,
                isEnabled = uiState.connectionStatus == ConnectionStatus.CONNECTED
            )

            // Brightness Card
            AnimatedVisibility(
                visible = uiState.isPowerOn && !uiState.isStrobeActive && !uiState.isMusicSyncActive,
                enter = fadeIn(tween(300)),
                exit = fadeOut(tween(300))
            ) {
                BrightnessCard(
                    brightness = uiState.brightness,
                    onBrightnessChange = onBrightnessChange
                )
            }

            // Strobe Control Card
            StrobeCard(
                isStrobeActive = uiState.isStrobeActive,
                strobeFrequency = uiState.strobeFrequency,
                onStrobeToggle = onStrobeToggle,
                onFrequencyChange = onStrobeFrequencyChange,
                isEnabled = uiState.isPowerOn
            )

            // Music Sync Card
            MusicSyncCard(
                isMusicSyncActive = uiState.isMusicSyncActive,
                audioLevel = uiState.audioLevel,
                audioPermissionGranted = uiState.audioPermissionGranted,
                onMusicSyncToggle = onMusicSyncToggle,
                isEnabled = uiState.isPowerOn
            )

            // Current Mode Indicator
            ModeIndicatorCard(currentMode = uiState.currentMode)

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ConnectionStatusCard(
    connectionStatus: ConnectionStatus,
    deviceName: String,
    onScanDevices: () -> Unit
) {
    val statusColor = when (connectionStatus) {
        ConnectionStatus.CONNECTED -> Color(0xFF4CAF50)
        ConnectionStatus.CONNECTING -> Color(0xFFFF9800)
        ConnectionStatus.DISCONNECTED -> Color(0xFF9E9E9E)
        ConnectionStatus.ERROR -> Color(0xFFF44336)
        ConnectionStatus.PERMISSION_DENIED -> Color(0xFFFF5722)
        ConnectionStatus.NO_DEVICE -> Color(0xFF607D8B)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Status połączenia USB-C",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Text(
                    text = connectionStatus.displayName,
                    color = statusColor,
                    fontWeight = FontWeight.Medium
                )
            }
            if (deviceName.isNotEmpty()) {
                Text(
                    text = "Urządzenie: $deviceName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onScanDevices,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Skanuj urządzenia USB")
            }
        }
    }
}

@Composable
fun PowerControlCard(
    isPowerOn: Boolean,
    onPowerToggle: () -> Unit,
    isEnabled: Boolean
) {
    val buttonColor = if (isPowerOn) {
        ButtonDefaults.buttonColors(containerColor = Color(0xFFF44336))
    } else {
        ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Zasilanie",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (isPowerOn) "Włączone" else "Wyłączone",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPowerOn) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onPowerToggle,
                enabled = isEnabled,
                colors = buttonColor,
                modifier = Modifier.size(80.dp, 48.dp)
            ) {
                Text(if (isPowerOn) "WYŁ" else "WŁ")
            }
        }
    }
}

@Composable
fun BrightnessCard(
    brightness: Float,
    onBrightnessChange: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Jasność",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(brightness * 100).toInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = brightness,
                onValueChange = onBrightnessChange,
                valueRange = 0f..1f,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0%", style = MaterialTheme.typography.labelSmall)
                Text("50%", style = MaterialTheme.typography.labelSmall)
                Text("100%", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun StrobeCard(
    isStrobeActive: Boolean,
    strobeFrequency: Float,
    onStrobeToggle: () -> Unit,
    onFrequencyChange: (Float) -> Unit,
    isEnabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isStrobeActive)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Stroboskop",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${strobeFrequency.toInt()} Hz",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Switch(
                    checked = isStrobeActive,
                    onCheckedChange = { onStrobeToggle() },
                    enabled = isEnabled
                )
            }

            AnimatedVisibility(visible = isStrobeActive) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Częstotliwość",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${strobeFrequency.toInt()} Hz",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = strobeFrequency,
                        onValueChange = onFrequencyChange,
                        valueRange = 1f..50f,
                        steps = 48,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1 Hz", style = MaterialTheme.typography.labelSmall)
                        Text("25 Hz", style = MaterialTheme.typography.labelSmall)
                        Text("50 Hz", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun MusicSyncCard(
    isMusicSyncActive: Boolean,
    audioLevel: Float,
    audioPermissionGranted: Boolean,
    onMusicSyncToggle: () -> Unit,
    isEnabled: Boolean
) {
    val animatedLevel by animateFloatAsState(
        targetValue = audioLevel,
        animationSpec = tween(50),
        label = "audioLevel"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isMusicSyncActive)
                MaterialTheme.colorScheme.secondaryContainer
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Synchronizacja z muzyką",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (!audioPermissionGranted) "Brak uprawnień mikrofonu"
                        else if (isMusicSyncActive) "Aktywna"
                        else "Nieaktywna",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isMusicSyncActive) Color(0xFF4CAF50)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isMusicSyncActive,
                    onCheckedChange = { onMusicSyncToggle() },
                    enabled = isEnabled && audioPermissionGranted
                )
            }

            AnimatedVisibility(visible = isMusicSyncActive) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Poziom dźwięku",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    // Audio level bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedLevel)
                                .height(24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        animatedLevel > 0.8f -> Color(0xFFF44336)
                                        animatedLevel > 0.5f -> Color(0xFFFF9800)
                                        else -> Color(0xFF4CAF50)
                                    }
                                )
                        )
                        Text(
                            text = "${(animatedLevel * 100).toInt()}%",
                            modifier = Modifier
                                .align(Alignment.Center),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ModeIndicatorCard(currentMode: LightMode) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Aktywny tryb:",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = currentMode.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    UsbCLightControllerTheme {
        MainScreen(
            uiState = LightControlUiState(
                connectionStatus = ConnectionStatus.CONNECTED,
                isPowerOn = true,
                brightness = 0.7f,
                strobeFrequency = 10f,
                isStrobeActive = false,
                isMusicSyncActive = false,
                audioLevel = 0.4f,
                audioPermissionGranted = true,
                deviceName = "USB Light Device"
            ),
            onBrightnessChange = {},
            onStrobeFrequencyChange = {},
            onStrobeToggle = {},
            onMusicSyncToggle = {},
            onPowerToggle = {},
            onScanDevices = {},
            onModeChange = {}
        )
    }
}
