package org.cygnusx1.openbu.cast

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.cygnusx1.openbu.network.PrinterStatus

class CastManager private constructor(context: Context) {
    companion object {
        private const val TAG = "CastManager"

        @Volatile
        private var instance: CastManager? = null

        fun getInstance(context: Context): CastManager {
            return instance ?: synchronized(this) {
                instance ?: CastManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.IO)

    val localServer = LocalCastServer(appContext, preferredPort = 8888)
    val castClient = CastV2Client(scope)
    val scanner = CastDeviceScanner(appContext, scope)

    private val _isCasting = MutableStateFlow(false)
    val isCasting: StateFlow<Boolean> = _isCasting.asStateFlow()

    private val _connectedDevice = MutableStateFlow<CastDevice?>(null)
    val connectedDevice: StateFlow<CastDevice?> = _connectedDevice.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val discoveredDevices: StateFlow<List<CastDevice>> = scanner.discoveredDevices

    init {
        castClient.onConnectionStateChanged = { connected ->
            _isCasting.value = connected
            _connectedDevice.value = if (connected) castClient.connectedDevice else null
            if (!connected && localServer.isRunning) {
                localServer.stop()
            }
        }

        castClient.onCastError = { err ->
            _errorMessage.value = err
        }
    }

    fun startScanning() {
        scanner.startScan()
    }

    fun stopScanning() {
        scanner.stopScan()
    }

    fun addManualDevice(ip: String) {
        scanner.addManualDevice(ip)
    }

    fun castTo(device: CastDevice) {
        scope.launch {
            try {
                _errorMessage.value = null
                Log.i(TAG, "Starting cast to ${device.name} (${device.host})")

                // 1. Ensure local HTTP server is running
                if (!localServer.isRunning) {
                    val started = localServer.start()
                    if (!started) {
                        _errorMessage.value = "Failed to start local web server on phone"
                        return@launch
                    }
                }

                // 2. Resolve widget URL
                val widgetUrl = localServer.getWidgetUrl()
                if (widgetUrl == null) {
                    _errorMessage.value = "Cannot resolve phone's local Wi-Fi IP address"
                    localServer.stop()
                    return@launch
                }
                Log.i(TAG, "Resolved local widget URL: $widgetUrl")

                // 3. Launch DashCast on target Cast device
                val success = castClient.castUrl(device, widgetUrl)
                if (!success) {
                    localServer.stop()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error initiating cast: ${e.message}", e)
                _errorMessage.value = "Cast error: ${e.message}"
                localServer.stop()
            }
        }
    }

    fun stopCasting() {
        scope.launch {
            castClient.disconnect()
            localServer.stop()
            _isCasting.value = false
            _connectedDevice.value = null
        }
    }

    fun updatePrinterStatus(status: PrinterStatus, printerName: String) {
        if (localServer.isRunning) {
            localServer.broadcastStatus(status, printerName)
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
