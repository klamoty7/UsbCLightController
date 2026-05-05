package com.example.usbclightcontroller

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.usbclightcontroller.ui.MainScreen
import com.example.usbclightcontroller.ui.theme.UsbCLightControllerTheme
import com.example.usbclightcontroller.usb.UsbController
import com.example.usbclightcontroller.viewmodel.LightControlViewModel
import com.example.usbclightcontroller.viewmodel.LightControlViewModelFactory

class MainActivity : ComponentActivity() {

    private lateinit var usbManager: UsbManager
    private lateinit var usbController: UsbController
    private lateinit var viewModel: LightControlViewModel

    companion object {
        const val ACTION_USB_PERMISSION = "com.example.usbclightcontroller.USB_PERMISSION"
    }

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_PERMISSION -> {
                    synchronized(this) {
                        val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                        }
                        if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                            device?.let { usbController.connectDevice(it) }
                        } else {
                            viewModel.setConnectionStatus(ConnectionStatus.PERMISSION_DENIED)
                        }
                    }
                }
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device: UsbDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(UsbManager.EXTRA_DEVICE)
                    }
                    device?.let { requestUsbPermission(it) }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    usbController.disconnectDevice()
                    viewModel.setConnectionStatus(ConnectionStatus.DISCONNECTED)
                }
            }
        }
    }

    private val requestAudioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        viewModel.setAudioPermissionGranted(isGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        usbManager = getSystemService(Context.USB_SERVICE) as UsbManager
        usbController = UsbController(usbManager)
        viewModel = ViewModelProvider(
            this,
            LightControlViewModelFactory(usbController)
        )[LightControlViewModel::class.java]

        registerUsbReceiver()
        checkAudioPermission()
        checkAlreadyConnectedDevices()

        setContent {
            UsbCLightControllerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val uiState by viewModel.uiState.collectAsState()
                    MainScreen(
                        uiState = uiState,
                        onBrightnessChange = { viewModel.setBrightness(it) },
                        onStrobeFrequencyChange = { viewModel.setStrobeFrequency(it) },
                        onStrobeToggle = { viewModel.toggleStrobe() },
                        onMusicSyncToggle = { viewModel.toggleMusicSync() },
                        onPowerToggle = { viewModel.togglePower() },
                        onScanDevices = { scanForDevices() },
                        onModeChange = { viewModel.setMode(it) }
                    )
                }
            }
        }
    }

    private fun registerUsbReceiver() {
        val filter = IntentFilter().apply {
            addAction(ACTION_USB_PERMISSION)
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(usbReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(usbReceiver, filter)
        }
    }

    private fun checkAudioPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED -> {
                viewModel.setAudioPermissionGranted(true)
            }
            else -> {
                requestAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun checkAlreadyConnectedDevices() {
        val deviceList = usbManager.deviceList
        if (deviceList.isNotEmpty()) {
            val device = deviceList.values.first()
            requestUsbPermission(device)
        }
    }

    private fun scanForDevices() {
        val deviceList = usbManager.deviceList
        if (deviceList.isNotEmpty()) {
            val device = deviceList.values.first()
            requestUsbPermission(device)
        } else {
            viewModel.setConnectionStatus(ConnectionStatus.NO_DEVICE)
        }
    }

    private fun requestUsbPermission(device: UsbDevice) {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE
        } else {
            0
        }
        val permissionIntent = PendingIntent.getBroadcast(
            this, 0,
            Intent(ACTION_USB_PERMISSION),
            flags
        )
        if (usbManager.hasPermission(device)) {
            usbController.connectDevice(device)
            viewModel.setConnectionStatus(ConnectionStatus.CONNECTED)
        } else {
            usbManager.requestPermission(device, permissionIntent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(usbReceiver)
        viewModel.cleanup()
    }
}
