package org.cygnusx1.openbu.cast

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class CastMessage(
    val sourceId: String,
    val destinationId: String,
    val namespace: String,
    val payloadUtf8: String,
)

data class CastDevice(
    val name: String,
    val host: String,
    val port: Int = 8009,
    val model: String = "Google Cast Device",
)

/**
 * Pure Kotlin CastV2 client for discovering, launching, and controlling DashCast (App ID 84912283)
 * on Google Nest Displays and Chromecast devices over port 8009 without external SDK dependencies.
 */
class CastV2Client(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    companion object {
        private const val TAG = "CastV2Client"
        const val DASHCAST_APP_ID = "84912283"
        private const val NS_CONNECTION = "urn:x-cast:com.google.cast.tp.connection"
        private const val NS_HEARTBEAT = "urn:x-cast:com.google.cast.tp.heartbeat"
        private const val NS_RECEIVER = "urn:x-cast:com.google.cast.receiver"
        private const val NS_DASHCAST = "urn:x-cast:com.madmod.dashcast"
    }

    private var sslSocket: SSLSocket? = null
    private var dataInput: DataInputStream? = null
    private var dataOutput: DataOutputStream? = null

    private var readerJob: Job? = null
    private var heartbeatJob: Job? = null

    private val requestId = AtomicInteger(1)

    @Volatile
    var connectedDevice: CastDevice? = null
        private set

    @Volatile
    var currentSessionId: String? = null
        private set

    @Volatile
    var currentTransportId: String? = null
        private set

    @Volatile
    var isConnected: Boolean = false
        private set

    var onConnectionStateChanged: ((Boolean) -> Unit)? = null
    var onCastError: ((String) -> Unit)? = null

    private fun createTrustAllSslSocketFactory(): SSLSocketFactory {
        val trustAll = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        }
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf<TrustManager>(trustAll), SecureRandom())
        return sslContext.socketFactory
    }

    /**
     * Connects to the given Cast device and launches the DashCast URL.
     */
    suspend fun castUrl(device: CastDevice, urlToLoad: String): Boolean {
        disconnect()

        try {
            Log.i(TAG, "Connecting to Cast device ${device.name} at ${device.host}:${device.port}...")
            val factory = createTrustAllSslSocketFactory()
            val socket = factory.createSocket(device.host, device.port) as SSLSocket
            socket.soTimeout = 15000
            socket.startHandshake()

            sslSocket = socket
            dataInput = DataInputStream(socket.inputStream)
            dataOutput = DataOutputStream(socket.outputStream)
            connectedDevice = device

            startReaderLoop(urlToLoad)

            // Step 1: Connect to receiver-0
            sendMessage(
                sourceId = "sender-0",
                destinationId = "receiver-0",
                namespace = NS_CONNECTION,
                payloadJson = "{\"type\":\"CONNECT\"}"
            )

            // Step 2: Start Heartbeat Loop
            startHeartbeat()

            // Step 3: Launch DashCast App
            val reqId = requestId.getAndIncrement()
            val launchPayload = "{\"type\":\"LAUNCH\",\"appId\":\"$DASHCAST_APP_ID\",\"requestId\":$reqId}"
            sendMessage(
                sourceId = "sender-0",
                destinationId = "receiver-0",
                namespace = NS_RECEIVER,
                payloadJson = launchPayload
            )

            isConnected = true
            onConnectionStateChanged?.invoke(true)
            return true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to Cast device: ${e.message}", e)
            disconnect()
            onCastError?.invoke("Connection failed: ${e.message}")
            return false
        }
    }

    /**
     * Gracefully disconnects and stops the Cast app on the display.
     */
    fun disconnect() {
        val session = currentSessionId
        if (session != null && isConnected) {
            try {
                val reqId = requestId.getAndIncrement()
                val stopPayload = "{\"type\":\"STOP\",\"sessionId\":\"$session\",\"requestId\":$reqId}"
                sendMessage("sender-0", "receiver-0", NS_RECEIVER, stopPayload)
            } catch (_: Exception) {}
        }

        isConnected = false
        connectedDevice = null
        currentSessionId = null
        currentTransportId = null

        heartbeatJob?.cancel()
        heartbeatJob = null
        readerJob?.cancel()
        readerJob = null

        try {
            dataInput?.close()
            dataOutput?.close()
            sslSocket?.close()
        } catch (_: Exception) {}

        sslSocket = null
        dataInput = null
        dataOutput = null

        onConnectionStateChanged?.invoke(false)
        Log.i(TAG, "CastV2Client disconnected")
    }

    private fun startHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && isConnected) {
                try {
                    sendMessage("sender-0", "transport-0", NS_HEARTBEAT, "{\"type\":\"PING\"}")
                    delay(5000)
                } catch (e: Exception) {
                    if (isConnected) {
                        Log.w(TAG, "Heartbeat failed, disconnecting: ${e.message}")
                        disconnect()
                    }
                    break
                }
            }
        }
    }

    private fun startReaderLoop(urlToLoad: String) {
        readerJob = scope.launch {
            val input = dataInput ?: return@launch
            while (isActive) {
                try {
                    val length = input.readInt()
                    if (length <= 0 || length > 65536) continue
                    val payload = ByteArray(length)
                    input.readFully(payload)

                    val message = decodeCastMessage(payload) ?: continue
                    handleIncomingMessage(message, urlToLoad)
                } catch (e: Exception) {
                    if (isActive && isConnected) {
                        Log.w(TAG, "Socket read error: ${e.message}")
                        disconnect()
                    }
                    break
                }
            }
        }
    }

    private fun handleIncomingMessage(msg: CastMessage, urlToLoad: String) {
        if (msg.namespace == NS_HEARTBEAT) {
            // Heartbeat PING from device -> respond with PONG
            if (msg.payloadUtf8.contains("PING")) {
                sendMessage("sender-0", "transport-0", NS_HEARTBEAT, "{\"type\":\"PONG\"}")
            }
        } else if (msg.namespace == NS_RECEIVER) {
            try {
                val json = JSONObject(msg.payloadUtf8)
                val status = json.optJSONObject("status") ?: return
                val apps = status.optJSONArray("applications") ?: return

                for (i in 0 until apps.length()) {
                    val app = apps.getJSONObject(i)
                    if (app.optString("appId") == DASHCAST_APP_ID) {
                        val transportId = app.optString("transportId")
                        val sessionId = app.optString("sessionId")
                        if (transportId.isNotEmpty() && transportId != currentTransportId) {
                            currentTransportId = transportId
                            currentSessionId = sessionId
                            Log.i(TAG, "DashCast running with transportId=$transportId, sessionId=$sessionId")

                            // Connect to transport
                            sendMessage("sender-0", transportId, NS_CONNECTION, "{\"type\":\"CONNECT\"}")

                            // Send URL to display
                            val loadCmd = JSONObject().apply {
                                put("url", urlToLoad)
                                put("force", true)
                                put("reload", false)
                                put("reload_time", 0)
                            }.toString()

                            sendMessage("sender-0", transportId, NS_DASHCAST, loadCmd)
                            Log.i(TAG, "Dispatched widget URL to DashCast: $urlToLoad")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error parsing RECEIVER_STATUS: ${e.message}")
            }
        }
    }

    @Synchronized
    private fun sendMessage(
        sourceId: String,
        destinationId: String,
        namespace: String,
        payloadJson: String
    ) {
        val out = dataOutput ?: return
        try {
            val bytes = encodeCastMessage(sourceId, destinationId, namespace, payloadJson)
            out.write(bytes)
            out.flush()
        } catch (e: Exception) {
            Log.w(TAG, "Error sending Cast message ($namespace): ${e.message}")
            throw e
        }
    }

    private fun encodeCastMessage(
        sourceId: String,
        destinationId: String,
        namespace: String,
        payloadUtf8: String
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        // Field 1: protocol_version = 0 (varint) -> tag 0x08, value 0x00
        baos.write(0x08)
        baos.write(0x00)
        // Field 2: source_id (string)
        writeStringField(baos, 2, sourceId)
        // Field 3: destination_id (string)
        writeStringField(baos, 3, destinationId)
        // Field 4: namespace (string)
        writeStringField(baos, 4, namespace)
        // Field 5: payload_type = 0 (STRING) -> tag 0x28, value 0x00
        baos.write(0x28)
        baos.write(0x00)
        // Field 6: payload_utf8 (string)
        writeStringField(baos, 6, payloadUtf8)

        val protoBytes = baos.toByteArray()
        val framed = ByteArrayOutputStream()
        val dos = DataOutputStream(framed)
        dos.writeInt(protoBytes.size)
        dos.write(protoBytes)
        dos.flush()
        return framed.toByteArray()
    }

    private fun writeStringField(baos: ByteArrayOutputStream, fieldNum: Int, value: String) {
        val tag = (fieldNum shl 3) or 2
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeVarint(baos, tag)
        writeVarint(baos, bytes.size)
        baos.write(bytes)
    }

    private fun writeVarint(baos: ByteArrayOutputStream, value: Int) {
        var v = value
        while (v and 0x7F.inv() != 0) {
            baos.write((v and 0x7F) or 0x80)
            v = v ushr 7
        }
        baos.write(v and 0x7F)
    }

    private fun decodeCastMessage(bytes: ByteArray): CastMessage? {
        var index = 0
        var sourceId = ""
        var destId = ""
        var namespace = ""
        var payloadUtf8 = ""

        while (index < bytes.size) {
            val tagByte = bytes[index++].toInt() and 0xFF
            val fieldNum = tagByte ushr 3
            val wireType = tagByte and 0x07

            when (wireType) {
                0 -> {
                    // varint
                    while (index < bytes.size && (bytes[index++].toInt() and 0x80) != 0) {}
                }
                2 -> {
                    // length-delimited
                    var len = 0
                    var shift = 0
                    while (index < bytes.size) {
                        val b = bytes[index++].toInt() and 0xFF
                        len = len or ((b and 0x7F) shl shift)
                        if ((b and 0x80) == 0) break
                        shift += 7
                    }
                    if (index + len <= bytes.size) {
                        val str = String(bytes, index, len, Charsets.UTF_8)
                        when (fieldNum) {
                            2 -> sourceId = str
                            3 -> destId = str
                            4 -> namespace = str
                            6 -> payloadUtf8 = str
                        }
                        index += len
                    } else {
                        break
                    }
                }
                else -> break
            }
        }
        return CastMessage(sourceId, destId, namespace, payloadUtf8)
    }
}
