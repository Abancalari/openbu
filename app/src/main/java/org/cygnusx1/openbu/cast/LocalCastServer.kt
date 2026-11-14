package org.cygnusx1.openbu.cast

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.cygnusx1.openbu.network.PrinterStatus
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Lightweight, embedded local HTTP & Server-Sent Events (SSE) server.
 * Serves the cast widget HTML layout on `/` and `/widget` and streams
 * live print telemetry updates over `/events` to Google Nest Displays.
 */
class LocalCastServer(
    private val context: Context,
    private val preferredPort: Int = 8888,
) {
    companion object {
        private const val TAG = "LocalCastServer"

        /**
         * Resolves the device's local IPv4 address on the Wi-Fi or LAN interface.
         */
        fun getLocalIpAddress(context: Context): String? {
            // First try WifiManager IP
            try {
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                val ipInt = wifiManager?.connectionInfo?.ipAddress ?: 0
                if (ipInt != 0) {
                    val ipStr = String.format(
                        "%d.%d.%d.%d",
                        ipInt and 0xff,
                        ipInt shr 8 and 0xff,
                        ipInt shr 16 and 0xff,
                        ipInt shr 24 and 0xff
                    )
                    if (ipStr != "0.0.0.0") return ipStr
                }
            } catch (e: Exception) {
                Log.d(TAG, "WifiManager IP lookup failed, falling back to NetworkInterfaces", e)
            }

            // Fallback: iterate active network interfaces
            try {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
                for (intf in interfaces) {
                    if (intf.isLoopback || !intf.isUp) continue
                    val addrs = intf.inetAddresses
                    for (addr in addrs) {
                        if (!addr.isLoopbackAddress && addr is Inet4Address) {
                            val hostAddress = addr.hostAddress
                            if (hostAddress != null && (hostAddress.startsWith("192.168.") ||
                                        hostAddress.startsWith("10.") ||
                                        hostAddress.startsWith("172."))) {
                                return hostAddress
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error resolving network interfaces", e)
            }
            return null
        }
    }

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private val sseClients = CopyOnWriteArrayList<OutputStream>()

    @Volatile
    var boundPort: Int = preferredPort
        private set

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    private var lastStatusJson: String? = null

    /**
     * Starts the embedded server. Tries ports starting from [preferredPort].
     */
    @Synchronized
    fun start(): Boolean {
        if (isRunning) return true

        var portToTry = preferredPort
        var socket: ServerSocket? = null
        while (portToTry < preferredPort + 20) {
            try {
                socket = ServerSocket(portToTry)
                boundPort = portToTry
                break
            } catch (_: Exception) {
                portToTry++
            }
        }

        if (socket == null) {
            Log.e(TAG, "Could not bind LocalCastServer to any port in range $preferredPort..${preferredPort + 20}")
            return false
        }

        serverSocket = socket
        isRunning = true
        Log.i(TAG, "LocalCastServer started on port $boundPort")

        serverJob = scope.launch {
            while (isActive && isRunning) {
                try {
                    val clientSocket = socket.accept()
                    launch {
                        handleClient(clientSocket)
                    }
                } catch (e: Exception) {
                    if (!isRunning) break
                    Log.w(TAG, "Error accepting client connection", e)
                }
            }
        }
        return true
    }

    /**
     * Stops the embedded server and disconnects active SSE subscribers.
     */
    @Synchronized
    fun stop() {
        if (!isRunning) return
        isRunning = false
        serverJob?.cancel()
        serverJob = null

        for (client in sseClients) {
            try {
                client.close()
            } catch (_: Exception) {}
        }
        sseClients.clear()

        try {
            serverSocket?.close()
        } catch (_: Exception) {}
        serverSocket = null
        Log.i(TAG, "LocalCastServer stopped")
    }

    /**
     * Returns the full HTTP URL for the widget on the local network.
     */
    fun getWidgetUrl(): String? {
        val ip = getLocalIpAddress(context) ?: return null
        return "http://$ip:$boundPort/widget"
    }

    /**
     * Broadcasts the latest printer status to all connected Google Nest Display SSE clients.
     */
    fun broadcastStatus(status: PrinterStatus, printerName: String) {
        val json = JSONObject().apply {
            put("printerName", printerName)
            put("state", status.gcodeState)
            put("jobName", status.cleanJobName)
            put("stageLabel", status.stageLabel)
            put("percent", status.mcPercent)
            put("remainingMin", status.mcRemainingTime)
            put("layer", status.layerNum)
            put("totalLayers", status.totalLayerNum)
            put("nozzleTemp", status.nozzleTemper)
            put("nozzleTarget", status.nozzleTargetTemper)
            put("bedTemp", status.bedTemper)
            put("bedTarget", status.bedTargetTemper)
        }.toString()

        lastStatusJson = json
        broadcastSseData(json)
    }

    private fun broadcastSseData(data: String) {
        val payload = "data: $data\n\n".toByteArray(Charsets.UTF_8)
        val deadClients = mutableListOf<OutputStream>()
        for (client in sseClients) {
            try {
                client.write(payload)
                client.flush()
            } catch (e: Exception) {
                deadClients.add(client)
            }
        }
        if (deadClients.isNotEmpty()) {
            sseClients.removeAll(deadClients)
        }
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.soTimeout = 0 // Keep alive for SSE
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: run {
                socket.close()
                return
            }

            val parts = requestLine.split(" ")
            if (parts.size < 2) {
                socket.close()
                return
            }

            val method = parts[0].uppercase()
            val path = parts[1].substringBefore("?")

            if (method != "GET") {
                sendResponse(socket, 405, "Method Not Allowed", "Method Not Allowed", "text/plain")
                socket.close()
                return
            }

            when (path) {
                "/", "/widget" -> {
                    serveWidgetHtml(socket)
                }
                "/events" -> {
                    serveSseStream(socket, reader)
                }
                "/status", "/health" -> {
                    val statusJson = lastStatusJson ?: "{}"
                    sendResponse(socket, 200, "OK", statusJson, "application/json")
                    socket.close()
                }
                else -> {
                    sendResponse(socket, 404, "Not Found", "Not Found", "text/plain")
                    socket.close()
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Client handling exception: ${e.message}")
            try { socket.close() } catch (_: Exception) {}
        }
    }

    private fun serveWidgetHtml(socket: Socket) {
        try {
            val htmlBytes = context.assets.open("cast_widget.html").use { it.readBytes() }
            val header = buildString {
                append("HTTP/1.1 200 OK\r\n")
                append("Content-Type: text/html; charset=utf-8\r\n")
                append("Content-Length: ${htmlBytes.size}\r\n")
                append("Access-Control-Allow-Origin: *\r\n")
                append("Connection: close\r\n")
                append("\r\n")
            }.toByteArray(Charsets.UTF_8)

            val out = socket.getOutputStream()
            out.write(header)
            out.write(htmlBytes)
            out.flush()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to serve cast_widget.html", e)
            sendResponse(socket, 500, "Internal Server Error", "Error reading widget asset", "text/plain")
        } finally {
            try { socket.close() } catch (_: Exception) {}
        }
    }

    private fun serveSseStream(socket: Socket, reader: BufferedReader) {
        val out = socket.getOutputStream()
        val sseHeader = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: text/event-stream\r\n")
            append("Cache-Control: no-cache, no-transform\r\n")
            append("Connection: keep-alive\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("\r\n")
        }.toByteArray(Charsets.UTF_8)

        out.write(sseHeader)
        out.flush()

        // Send current cached status immediately on connection
        val currentJson = lastStatusJson
        if (currentJson != null) {
            out.write("data: $currentJson\n\n".toByteArray(Charsets.UTF_8))
            out.flush()
        } else {
            out.write("data: {}\n\n".toByteArray(Charsets.UTF_8))
            out.flush()
        }

        sseClients.add(out)

        // Block on read to detect client socket closure
        try {
            val buf = CharArray(128)
            while (isRunning && socket.isConnected && !socket.isClosed) {
                val read = reader.read(buf)
                if (read == -1) break
            }
        } catch (_: Exception) {
        } finally {
            sseClients.remove(out)
            try { socket.close() } catch (_: Exception) {}
        }
    }

    private fun sendResponse(
        socket: Socket,
        statusCode: Int,
        statusText: String,
        body: String,
        contentType: String
    ) {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 $statusCode $statusText\r\n")
            append("Content-Type: $contentType; charset=utf-8\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }.toByteArray(Charsets.UTF_8)

        val out = socket.getOutputStream()
        out.write(header)
        out.write(bodyBytes)
        out.flush()
    }
}
