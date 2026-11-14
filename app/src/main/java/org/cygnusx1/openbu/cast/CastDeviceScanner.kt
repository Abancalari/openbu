package org.cygnusx1.openbu.cast

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

class CastDeviceScanner(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    companion object {
        private const val TAG = "CastDeviceScanner"
        private const val SERVICE_TYPE = "_googlecast._tcp."
    }

    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private val _discoveredDevices = MutableStateFlow<List<CastDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<CastDevice>> = _discoveredDevices.asStateFlow()

    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var scanJob: Job? = null

    @Volatile
    var isScanning: Boolean = false
        private set

    /**
     * Starts discovering Google Cast / Nest Hub devices via NsdManager (mDNS)
     * and a supplementary LAN sweep for routers with mDNS multicast filtering.
     */
    fun startScan() {
        if (isScanning) return
        isScanning = true

        startNsdDiscovery()
        startLanSweep()
    }

    fun stopScan() {
        if (!isScanning) return
        isScanning = false

        scanJob?.cancel()
        scanJob = null

        stopNsdDiscovery()
    }

    private fun addOrUpdateDevice(device: CastDevice) {
        val current = _discoveredDevices.value.toMutableList()
        val index = current.indexOfFirst { it.host == device.host }
        if (index >= 0) {
            current[index] = device
        } else {
            current.add(device)
        }
        _discoveredDevices.value = current
    }

    private fun startNsdDiscovery() {
        val nsd = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                Log.d(TAG, "Cast mDNS discovery started: $regType")
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType.contains("googlecast")) {
                    resolveService(service)
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                val hostName = service.host?.hostAddress
                if (hostName != null) {
                    _discoveredDevices.value = _discoveredDevices.value.filter { it.host != hostName }
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                Log.d(TAG, "Cast mDNS discovery stopped: $serviceType")
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Start discovery failed: $errorCode")
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "Stop discovery failed: $errorCode")
            }
        }

        try {
            nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
            discoveryListener = listener
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start NsdManager discovery", e)
        }
    }

    private fun stopNsdDiscovery() {
        val listener = discoveryListener ?: return
        discoveryListener = null
        try {
            nsdManager?.stopServiceDiscovery(listener)
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping NsdManager discovery: ${e.message}")
        }
    }

    private fun resolveService(service: NsdServiceInfo) {
        val nsd = nsdManager ?: return
        try {
            nsd.resolveService(service, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    Log.d(TAG, "Resolve failed for ${serviceInfo.serviceName}: $errorCode")
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    val host = serviceInfo.host?.hostAddress ?: return
                    val port = if (serviceInfo.port > 0) serviceInfo.port else 8009
                    val attributes = serviceInfo.attributes

                    var friendlyName = serviceInfo.serviceName
                    attributes["fn"]?.let {
                        try { friendlyName = String(it, Charsets.UTF_8) } catch (_: Exception) {}
                    }

                    var model = "Google Nest Display"
                    attributes["md"]?.let {
                        try { model = String(it, Charsets.UTF_8) } catch (_: Exception) {}
                    }

                    val device = CastDevice(name = friendlyName, host = host, port = port, model = model)
                    Log.i(TAG, "Discovered Cast device via mDNS: $friendlyName ($host)")
                    addOrUpdateDevice(device)
                }
            })
        } catch (e: Exception) {
            Log.d(TAG, "Exception initiating service resolve: ${e.message}")
        }
    }

    /**
     * Supplementary quick sweep for Google Cast HTTP Eureka setup port (8008)
     * or TLS Cast port (8009) on the local subnet in case Wi-Fi router blocks multicast mDNS.
     */
    private fun startLanSweep() {
        scanJob?.cancel()
        scanJob = scope.launch {
            val localIp = LocalCastServer.getLocalIpAddress(context) ?: return@launch
            val prefix = localIp.substringBeforeLast(".") + "."

            // Scan local /24 subnet asynchronously
            for (i in 1..254) {
                if (!isScanning) break
                val targetIp = "$prefix$i"
                if (targetIp == localIp) continue

                launch {
                    probeCastDevice(targetIp)
                }
                delay(10) // Smooth spread
            }
        }
    }

    private fun probeCastDevice(ip: String) {
        // Quick probe on port 8009
        try {
            Socket().use { s ->
                s.connect(InetSocketAddress(ip, 8009), 500)
            }
        } catch (_: Exception) {
            return // Port 8009 closed, not a Cast device
        }

        // Port 8009 is open! Query Eureka setup API on 8008 for friendly name
        var friendlyName = "Google Cast ($ip)"
        var model = "Nest Display / Chromecast"
        try {
            val url = URL("http://$ip:8008/setup/eureka_info?params=name,device_info")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 800
                readTimeout = 800
            }
            if (conn.responseCode == 200) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                json.optString("name").takeIf { it.isNotBlank() }?.let { friendlyName = it }
                json.optJSONObject("device_info")?.optString("model_name")?.takeIf { it.isNotBlank() }?.let { model = it }
            }
        } catch (_: Exception) {}

        val device = CastDevice(name = friendlyName, host = ip, port = 8009, model = model)
        Log.i(TAG, "Discovered Cast device via TCP probe: $friendlyName ($ip)")
        addOrUpdateDevice(device)
    }

    /**
     * Allows adding a device manually by IP address.
     */
    fun addManualDevice(ip: String) {
        val cleanIp = ip.trim()
        if (cleanIp.isBlank()) return
        scope.launch {
            probeCastDevice(cleanIp)
            // Even if eureka_info fails, add it so the user can test
            if (_discoveredDevices.value.none { it.host == cleanIp }) {
                addOrUpdateDevice(CastDevice(name = "Nest Hub ($cleanIp)", host = cleanIp, port = 8009))
            }
        }
    }
}
