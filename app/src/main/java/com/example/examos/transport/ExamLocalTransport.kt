package com.example.examos.transport

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.NetworkInfo
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.ArrayDeque
import java.util.Collections
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

data class DiscoveredPeer(
    val id: String,
    val name: String,
    val channel: String,
    val address: String = "",
    val port: Int = DEFAULT_SOCKET_PORT,
    val isGroupOwner: Boolean = false
)

data class TransportStatus(
    val serverRunning: Boolean = false,
    val serverPort: Int = DEFAULT_SOCKET_PORT,
    val localIpAddress: String = "",
    val activeMode: String = MODE_IDLE,
    val bleSupported: Boolean = false,
    val bleAdvertising: Boolean = false,
    val bleScanning: Boolean = false,
    val wifiDirectSupported: Boolean = false,
    val wifiDirectActive: Boolean = false,
    val wifiDirectGroupOwner: Boolean = false,
    val wifiDirectGroupIp: String = "",
    val hotspotActive: Boolean = false,
    val hotspotSsid: String = "",
    val hotspotPassphrase: String = "",
    val nsdRegistered: Boolean = false,
    val nsdDiscovering: Boolean = false,
    val activeClients: Int = 0,
    val connectedHostIp: String = "",
    val lastPingRttMs: Long? = null,
    val discoveredPeers: List<DiscoveredPeer> = emptyList(),
    val packetsSent: Int = 0,
    val packetsReceived: Int = 0,
    val lastStatusNote: String = "Offline transport idle"
) {
    companion object {
        const val MODE_IDLE = "IDLE"
        const val MODE_HOTSPOT = "HOTSPOT"
        const val MODE_WIFI_DIRECT_GO = "WIFI_DIRECT_GO"
        const val MODE_LAN = "LAN"
    }
}

const val DEFAULT_SOCKET_PORT = 41890
const val NSD_SERVICE_TYPE = "_soldierexam._tcp."
const val WIFI_DIRECT_DEFAULT_GO_IP = "192.168.49.1"
const val HOTSPOT_DEFAULT_GATEWAY_IP = "192.168.43.1"

/**
 * Pure JVM-testable concurrent TCP packet server used by both Android [ExamLocalTransport]
 * and local loopback unit tests. Dispatches each student socket on its own coroutine so
 * 30–50 simultaneous submissions never block one another.
 */
object ExamConcurrentSocketServer {

    const val MAX_PACKET_BYTES: Int = 256 * 1024
    const val MAX_CONCURRENT_CLIENTS: Int = 64

    sealed interface BoundedLineResult {
        data class Ok(val line: String) : BoundedLineResult
        data object TooLarge : BoundedLineResult
        data object Eof : BoundedLineResult
    }

    /**
     * Reads a single UTF-8 newline-delimited frame bounded by [maxBytes] raw bytes.
     * Prevents malicious or corrupted clients from triggering OutOfMemoryError via unbounded readLine().
     */
    fun readBoundedUtf8Line(input: InputStream, maxBytes: Int = MAX_PACKET_BYTES): BoundedLineResult {
        val buffered = if (input is BufferedInputStream) input else BufferedInputStream(input, 4096)
        val out = ByteArrayOutputStream(minOf(maxBytes, 1024))
        var total = 0
        var sawAny = false
        while (true) {
            val b = buffered.read()
            if (b == -1) {
                return if (!sawAny) BoundedLineResult.Eof
                else BoundedLineResult.Ok(String(out.toByteArray(), StandardCharsets.UTF_8))
            }
            sawAny = true
            if (b == '\n'.code) {
                val bytes = out.toByteArray()
                val trimmedLen = if (bytes.isNotEmpty() && bytes[bytes.size - 1] == '\r'.code.toByte()) {
                    bytes.size - 1
                } else {
                    bytes.size
                }
                return BoundedLineResult.Ok(String(bytes, 0, trimmedLen, StandardCharsets.UTF_8))
            }
            total++
            if (total > maxBytes) {
                return BoundedLineResult.TooLarge
            }
            out.write(b)
        }
    }

    fun isPingPacket(rawLine: String): Boolean {
        val compact = rawLine.replace(" ", "")
        return compact.contains("\"kind\":\"PING\"")
    }

    fun buildPongResponse(timestampMillis: Long = System.currentTimeMillis()): String {
        return "{\"ack\":true,\"kind\":\"PONG\",\"ts\":$timestampMillis}"
    }

    fun resolveBestHostIpFallback(
        connectedHostIp: String,
        wifiDirectGroupIp: String,
        hotspotActive: Boolean,
        wifiDirectActive: Boolean
    ): String {
        val direct = connectedHostIp.trim()
        if (direct.isNotEmpty()) return direct
        val p2pIp = wifiDirectGroupIp.trim()
        if (p2pIp.isNotEmpty()) return p2pIp
        return when {
            wifiDirectActive -> WIFI_DIRECT_DEFAULT_GO_IP
            hotspotActive -> HOTSPOT_DEFAULT_GATEWAY_IP
            else -> ""
        }
    }

    suspend fun serve(
        server: ServerSocket,
        scope: CoroutineScope,
        isRunning: () -> Boolean,
        onClientCountChanged: (Int) -> Unit,
        onPacketReceived: (String) -> Unit,
        onPayload: suspend (String) -> String,
        maxPacketBytes: Int = MAX_PACKET_BYTES,
        maxConcurrentClients: Int = MAX_CONCURRENT_CLIENTS
    ) {
        val activeCounter = AtomicInteger(0)
        while (isRunning() && !server.isClosed) {
            val client = runCatching { server.accept() }.getOrElse { break }
            val slot = activeCounter.incrementAndGet()
            if (slot > maxConcurrentClients) {
                activeCounter.decrementAndGet()
                runCatching {
                    client.use { s ->
                        s.soTimeout = 1_500
                        val w = BufferedWriter(OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8))
                        w.write("{\"ack\":false,\"error\":\"SERVER_BUSY\"}")
                        w.newLine()
                        w.flush()
                    }
                }
                continue
            }
            onClientCountChanged(slot)
            scope.launch(Dispatchers.IO) {
                try {
                    client.use { socket ->
                        socket.soTimeout = 12_000
                        socket.tcpNoDelay = true
                        val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
                        val lineResult = readBoundedUtf8Line(socket.getInputStream(), maxPacketBytes)
                        val response = when (lineResult) {
                            BoundedLineResult.TooLarge -> "{\"ack\":false,\"error\":\"PAYLOAD_TOO_LARGE\"}"
                            BoundedLineResult.Eof -> null
                            is BoundedLineResult.Ok -> {
                                val line = lineResult.line
                                if (line.isBlank()) {
                                    null
                                } else if (isPingPacket(line)) {
                                    buildPongResponse()
                                } else {
                                    onPacketReceived(line)
                                    onPayload(line)
                                }
                            }
                        }
                        if (response != null) {
                            writer.write(response)
                            writer.newLine()
                            writer.flush()
                        }
                    }
                } catch (_: Throwable) {
                    // Individual client drop never brings down the exam server.
                } finally {
                    onClientCountChanged(activeCounter.decrementAndGet().coerceAtLeast(0))
                }
            }
        }
    }
}

/**
 * Multi-layer zero-internet offline transport for SOLDIER Exam OS (pure Android SDK, zero GMS lock-in):
 * 1. LocalOnlyHotspot (best 1-to-many host for 20–40+ student phones; captures SSID + WPA2 PSK)
 * 2. Full Wi-Fi Direct (`WifiP2pManager` BroadcastReceiver, `createGroup`, `discoverPeers`, `connect`, `requestConnectionInfo`)
 * 3. `NsdManager` mDNS (`_soldierexam._tcp.`) + `WifiManager.MulticastLock` for zero-config auto-discovery
 * 4. BLE beacon advertise/scan for low-power room join code discovery
 * 5. Concurrent multi-student TCP socket server (`SupervisorJob` + per-connection coroutine + `PING`/`PONG` heartbeat)
 */
class ExamLocalTransport(private val context: Context) {

    private val appContext = context.applicationContext
    private val serviceUuid: ParcelUuid = ParcelUuid(UUID.fromString("0000F1E0-0000-1000-8000-00805F9B34FB"))
    private val mainHandler = Handler(Looper.getMainLooper())
    private val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow(
        TransportStatus(
            localIpAddress = detectLocalIpv4Address(),
            bleSupported = hasBleHardware(),
            wifiDirectSupported = hasWifiDirectHardware()
        )
    )
    val status: StateFlow<TransportStatus> = _status.asStateFlow()

    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var serverActive = false

    private var advertiseCallback: AdvertiseCallback? = null
    private var scanCallback: ScanCallback? = null

    // Wi-Fi Direct lifecycle state
    private var p2pManager: WifiP2pManager? = null
    private var p2pChannel: WifiP2pManager.Channel? = null
    private var p2pReceiver: BroadcastReceiver? = null
    private var p2pReceiverRegistered = false

    // LocalOnlyHotspot state (API 26+)
    private var hotspotReservation: WifiManager.LocalOnlyHotspotReservation? = null

    // NSD mDNS + MulticastLock state
    private val nsdManager: NsdManager? by lazy {
        appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    }
    private var multicastLock: WifiManager.MulticastLock? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null
    private val nsdResolveQueue = ArrayDeque<NsdServiceInfo>()
    private val nsdLock = Any()
    @Volatile
    private var nsdResolving = false

    fun requiredRuntimePermissions(): Array<String> {
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.NEARBY_WIFI_DEVICES)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
        }.toTypedArray()
    }

    fun hasRequiredPermissions(): Boolean {
        return requiredRuntimePermissions().all { perm ->
            ContextCompat.checkSelfPermission(appContext, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun hasNearbyWifiPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.NEARBY_WIFI_DEVICES
        } else {
            Manifest.permission.ACCESS_FINE_LOCATION
        }
        return ContextCompat.checkSelfPermission(appContext, perm) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun startLocalSocketServer(
        port: Int = DEFAULT_SOCKET_PORT,
        onPayloadReceived: suspend (String) -> String
    ) = withContext(Dispatchers.IO) {
        if (serverActive) return@withContext
        runCatching {
            val server = ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), port), 64)
            }
            serverSocket = server
            serverActive = true
            val detectedIp = detectLocalIpv4Address()
            _status.update { cur ->
                val mode = if (cur.activeMode == TransportStatus.MODE_IDLE) {
                    TransportStatus.MODE_LAN
                } else {
                    cur.activeMode
                }
                cur.copy(
                    serverRunning = true,
                    serverPort = server.localPort,
                    localIpAddress = detectedIp.ifBlank { cur.localIpAddress },
                    activeMode = mode,
                    lastStatusNote = "Concurrent TCP server live on ${detectedIp.ifBlank { "0.0.0.0" }}:${server.localPort}"
                )
            }
            ExamConcurrentSocketServer.serve(
                server = server,
                scope = serverScope,
                isRunning = { serverActive && !server.isClosed },
                onClientCountChanged = { count ->
                    _status.update { it.copy(activeClients = count) }
                },
                onPacketReceived = { line ->
                    _status.update {
                        it.copy(
                            packetsReceived = it.packetsReceived + 1,
                            lastStatusNote = "Received offline packet (${line.length} B)"
                        )
                    }
                },
                onPayload = onPayloadReceived
            )
        }.onFailure { err ->
            if (serverActive) {
                serverActive = false
                _status.update {
                    it.copy(
                        serverRunning = false,
                        activeClients = 0,
                        lastStatusNote = "Socket listener stopped: ${err.message ?: "closed"}"
                    )
                }
            }
        }
    }

    fun stopLocalSocketServer() {
        serverActive = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        _status.update { cur ->
            val nextMode = when {
                cur.hotspotActive -> TransportStatus.MODE_HOTSPOT
                cur.wifiDirectGroupOwner -> TransportStatus.MODE_WIFI_DIRECT_GO
                else -> TransportStatus.MODE_IDLE
            }
            cur.copy(
                serverRunning = false,
                activeClients = 0,
                activeMode = nextMode,
                lastStatusNote = "Socket listener stopped"
            )
        }
    }

    suspend fun sendPayloadOverSocket(
        hostIp: String,
        port: Int = DEFAULT_SOCKET_PORT,
        payloadLine: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = hostIp.trim().ifBlank { resolveBestHostIpFallback() }
            require(cleanHost.isNotEmpty()) { "Teacher/Relay IP is required (scan peers or pair QR)." }
            Socket().use { socket ->
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(cleanHost, port), 4_500)
                socket.soTimeout = 9_000
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
                writer.write(payloadLine)
                writer.newLine()
                writer.flush()
                val response = when (val res = ExamConcurrentSocketServer.readBoundedUtf8Line(socket.getInputStream())) {
                    is ExamConcurrentSocketServer.BoundedLineResult.Ok -> res.line
                    ExamConcurrentSocketServer.BoundedLineResult.TooLarge -> throw IllegalStateException("Host reply exceeded safety limit")
                    ExamConcurrentSocketServer.BoundedLineResult.Eof -> ""
                }
                _status.update {
                    it.copy(
                        packetsSent = it.packetsSent + 1,
                        connectedHostIp = cleanHost,
                        lastStatusNote = "Delivered offline packet to $cleanHost:$port"
                    )
                }
                response
            }
        }.onFailure { err ->
            _status.update {
                it.copy(lastStatusNote = "Send queued for retry: ${err.message ?: "host unreachable"}")
            }
        }
    }

    suspend fun pingHost(
        hostIp: String,
        port: Int = DEFAULT_SOCKET_PORT
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = hostIp.trim().ifBlank { resolveBestHostIpFallback() }
            require(cleanHost.isNotEmpty()) { "No host IP detected yet." }
            val startNs = System.nanoTime()
            Socket().use { socket ->
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(cleanHost, port), 3_000)
                socket.soTimeout = 3_000
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
                writer.write("{\"kind\":\"PING\"}")
                writer.newLine()
                writer.flush()
                val ack = when (val res = ExamConcurrentSocketServer.readBoundedUtf8Line(socket.getInputStream(), 4096)) {
                    is ExamConcurrentSocketServer.BoundedLineResult.Ok -> res.line
                    else -> ""
                }
                if (!ack.contains("PONG")) {
                    throw IllegalStateException("Unexpected heartbeat reply")
                }
            }
            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            _status.update {
                it.copy(
                    connectedHostIp = cleanHost,
                    lastPingRttMs = rttMs,
                    lastStatusNote = "Heartbeat OK from $cleanHost:$port (${rttMs}ms RTT)"
                )
            }
            rttMs
        }.onFailure { err ->
            _status.update {
                it.copy(
                    lastPingRttMs = null,
                    lastStatusNote = "Host unreachable: ${err.message ?: "timeout"}"
                )
            }
        }
    }

    fun resolveBestHostIpFallback(): String {
        val st = _status.value
        return ExamConcurrentSocketServer.resolveBestHostIpFallback(
            connectedHostIp = st.connectedHostIp,
            wifiDirectGroupIp = st.wifiDirectGroupIp,
            hotspotActive = st.hotspotActive,
            wifiDirectActive = st.wifiDirectActive
        )
    }

    // -------------------------------------------------------------------------
    // LocalOnlyHotspot (Best 1-to-many host for 20–40+ classroom devices)
    // -------------------------------------------------------------------------

    @SuppressLint("MissingPermission")
    fun startLocalOnlyHotspot() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            _status.update { it.copy(lastStatusNote = "LocalOnlyHotspot needs Android 8+ — use Wi-Fi Direct or LAN") }
            return
        }
        if (!hasNearbyWifiPermission()) {
            _status.update { it.copy(lastStatusNote = "Grant Nearby Wi-Fi / Location permission to start Hotspot Host") }
            return
        }
        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: run {
            _status.update { it.copy(lastStatusNote = "Wi-Fi service unavailable on this device") }
            return
        }
        if (hotspotReservation != null) {
            _status.update { it.copy(lastStatusNote = "Hotspot Host is already active (${it.hotspotSsid})") }
            return
        }
        runCatching {
            wifiManager.startLocalOnlyHotspot(object : WifiManager.LocalOnlyHotspotCallback() {
                override fun onStarted(reservation: WifiManager.LocalOnlyHotspotReservation?) {
                    if (reservation == null) return
                    hotspotReservation = reservation
                    val (ssid, psk) = extractHotspotCredentials(reservation)
                    val ip = detectLocalIpv4Address().ifBlank { HOTSPOT_DEFAULT_GATEWAY_IP }
                    _status.update {
                        it.copy(
                            hotspotActive = true,
                            hotspotSsid = ssid,
                            hotspotPassphrase = psk,
                            localIpAddress = ip,
                            activeMode = TransportStatus.MODE_HOTSPOT,
                            lastStatusNote = "Hotspot Host ready: $ssid ($ip)"
                        )
                    }
                }

                override fun onStopped() {
                    hotspotReservation = null
                    _status.update { cur ->
                        cur.copy(
                            hotspotActive = false,
                            hotspotSsid = "",
                            hotspotPassphrase = "",
                            activeMode = if (cur.wifiDirectGroupOwner) TransportStatus.MODE_WIFI_DIRECT_GO
                            else if (cur.serverRunning) TransportStatus.MODE_LAN else TransportStatus.MODE_IDLE,
                            lastStatusNote = "Hotspot Host stopped"
                        )
                    }
                }

                override fun onFailed(reason: Int) {
                    hotspotReservation = null
                    val reasonLabel = when (reason) {
                        ERROR_NO_CHANNEL -> "No Wi-Fi channel available"
                        ERROR_GENERIC -> "Generic failure (check Airplane mode)"
                        ERROR_INCOMPATIBLE_MODE -> "Turn off existing mobile hotspot first"
                        ERROR_TETHERING_DISALLOWED -> "Tethering restricted by device policy"
                        else -> "Code $reason"
                    }
                    _status.update {
                        it.copy(
                            hotspotActive = false,
                            lastStatusNote = "Hotspot unavailable: $reasonLabel — try Wi-Fi Direct GO"
                        )
                    }
                }
            }, mainHandler)
        }.onFailure { err ->
            _status.update {
                it.copy(lastStatusNote = "Hotspot permission/error: ${err.message ?: "denied"}")
            }
        }
    }

    fun stopLocalOnlyHotspot() {
        runCatching { hotspotReservation?.close() }
        hotspotReservation = null
        _status.update { cur ->
            val nextMode = when {
                cur.wifiDirectGroupOwner -> TransportStatus.MODE_WIFI_DIRECT_GO
                cur.serverRunning -> TransportStatus.MODE_LAN
                else -> TransportStatus.MODE_IDLE
            }
            cur.copy(
                hotspotActive = false,
                hotspotSsid = "",
                hotspotPassphrase = "",
                activeMode = nextMode,
                lastStatusNote = "Hotspot Host stopped"
            )
        }
    }

    private fun extractHotspotCredentials(reservation: WifiManager.LocalOnlyHotspotReservation): Pair<String, String> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val cfg = reservation.softApConfiguration
                val ssid = cfg.wifiSsid?.toString()?.trim('"').orEmpty().ifBlank { "SOLDIER-Exam" }
                ssid to cfg.passphrase.orEmpty()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cfg = reservation.softApConfiguration
                @Suppress("DEPRECATION")
                val ssid = cfg.ssid.orEmpty().trim('"').ifBlank { "SOLDIER-Exam" }
                ssid to cfg.passphrase.orEmpty()
            } else {
                @Suppress("DEPRECATION")
                val cfg = reservation.wifiConfiguration
                @Suppress("DEPRECATION")
                val ssid = cfg?.SSID.orEmpty().trim('"').ifBlank { "SOLDIER-Exam" }
                @Suppress("DEPRECATION")
                val psk = cfg?.preSharedKey.orEmpty().trim('"')
                ssid to psk
            }
        }.getOrElse { "SOLDIER-Exam" to "" }
    }

    // -------------------------------------------------------------------------
    // Full Wi-Fi Direct (`WifiP2pManager` + BroadcastReceiver + Group Owner)
    // -------------------------------------------------------------------------

    private fun ensureWifiDirectInitialized(): Pair<WifiP2pManager, WifiP2pManager.Channel>? {
        if (!hasWifiDirectHardware()) return null
        val manager = p2pManager ?: (appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager)?.also {
            p2pManager = it
        } ?: return null
        val channel = p2pChannel ?: manager.initialize(appContext, mainLooperOrDefault(), null)?.also {
            p2pChannel = it
        } ?: return null
        registerWifiDirectReceiver(manager, channel)
        return manager to channel
    }

    private fun mainLooperOrDefault(): Looper = appContext.mainLooper ?: Looper.getMainLooper()

    @SuppressLint("MissingPermission")
    private fun registerWifiDirectReceiver(manager: WifiP2pManager, channel: WifiP2pManager.Channel) {
        if (p2pReceiverRegistered) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                        val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                        val enabled = state == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                        _status.update {
                            it.copy(
                                wifiDirectActive = enabled && it.wifiDirectActive,
                                lastStatusNote = if (enabled) "Wi-Fi Direct ready" else "Enable Wi-Fi to use Wi-Fi Direct"
                            )
                        }
                    }

                    WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                        if (hasNearbyWifiPermission()) {
                            runCatching {
                                manager.requestPeers(channel) { peers ->
                                    peers?.deviceList?.forEach { d: WifiP2pDevice ->
                                        addOrUpdatePeer(
                                            DiscoveredPeer(
                                                id = "p2p_${d.deviceAddress}",
                                                name = d.deviceName.ifBlank { "Nearby Android" },
                                                channel = "Wi-Fi Direct",
                                                address = d.deviceAddress.orEmpty(),
                                                isGroupOwner = d.isGroupOwner
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                        @Suppress("DEPRECATION")
                        val networkInfo: NetworkInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
                        } else {
                            intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO)
                        }
                        @Suppress("DEPRECATION")
                        if (networkInfo == null || networkInfo.isConnected) {
                            requestWifiDirectConnectionInfo(manager, channel)
                        } else {
                            _status.update {
                                it.copy(
                                    wifiDirectGroupOwner = false,
                                    wifiDirectGroupIp = "",
                                    lastStatusNote = "Wi-Fi Direct peer disconnected"
                                )
                            }
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
            addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
        }
        runCatching {
            ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            p2pReceiver = receiver
            p2pReceiverRegistered = true
        }
    }

    private fun unregisterWifiDirectReceiver() {
        val r = p2pReceiver ?: return
        p2pReceiver = null
        p2pReceiverRegistered = false
        runCatching { appContext.unregisterReceiver(r) }
    }

    private fun requestWifiDirectConnectionInfo(manager: WifiP2pManager, channel: WifiP2pManager.Channel) {
        runCatching {
            manager.requestConnectionInfo(channel) { info: WifiP2pInfo? ->
                if (info == null || !info.groupFormed) return@requestConnectionInfo
                val goIp = info.groupOwnerAddress?.hostAddress.orEmpty().ifBlank { WIFI_DIRECT_DEFAULT_GO_IP }
                _status.update { cur ->
                    val mode = if (info.isGroupOwner) TransportStatus.MODE_WIFI_DIRECT_GO else cur.activeMode
                    cur.copy(
                        wifiDirectActive = true,
                        wifiDirectGroupOwner = info.isGroupOwner,
                        wifiDirectGroupIp = goIp,
                        localIpAddress = if (info.isGroupOwner) goIp else detectLocalIpv4Address().ifBlank { cur.localIpAddress },
                        connectedHostIp = if (!info.isGroupOwner) goIp else cur.connectedHostIp,
                        activeMode = mode,
                        lastStatusNote = if (info.isGroupOwner) {
                            "Wi-Fi Direct Group Owner live at $goIp"
                        } else {
                            "Connected to Teacher P2P host $goIp"
                        }
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun createWifiDirectGroup() {
        if (!hasWifiDirectHardware()) {
            _status.update { it.copy(lastStatusNote = "Wi-Fi Direct unavailable — use Hotspot Host or LAN") }
            return
        }
        if (!hasNearbyWifiPermission()) {
            _status.update { it.copy(lastStatusNote = "Grant Nearby Wi-Fi / Location permission first") }
            return
        }
        val (manager, channel) = ensureWifiDirectInitialized() ?: return
        runCatching {
            manager.createGroup(channel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _status.update {
                        it.copy(
                            wifiDirectActive = true,
                            wifiDirectGroupOwner = true,
                            wifiDirectGroupIp = WIFI_DIRECT_DEFAULT_GO_IP,
                            activeMode = TransportStatus.MODE_WIFI_DIRECT_GO,
                            lastStatusNote = "Creating Wi-Fi Direct Group ($WIFI_DIRECT_DEFAULT_GO_IP)..."
                        )
                    }
                    requestWifiDirectConnectionInfo(manager, channel)
                }

                override fun onFailure(reason: Int) {
                    val hint = when (reason) {
                        WifiP2pManager.BUSY -> "busy (close old group first)"
                        WifiP2pManager.P2P_UNSUPPORTED -> "unsupported hardware"
                        else -> "code $reason"
                    }
                    _status.update {
                        it.copy(lastStatusNote = "Wi-Fi Direct Group failed: $hint — try Hotspot Host")
                    }
                }
            })
        }
    }

    @SuppressLint("MissingPermission")
    fun removeWifiDirectGroup() {
        val manager = p2pManager
        val channel = p2pChannel
        if (manager != null && channel != null) {
            runCatching {
                manager.removeGroup(channel, object : WifiP2pManager.ActionListener {
                    override fun onSuccess() = Unit
                    override fun onFailure(reason: Int) = Unit
                })
            }
        }
        _status.update { cur ->
            val nextMode = when {
                cur.hotspotActive -> TransportStatus.MODE_HOTSPOT
                cur.serverRunning -> TransportStatus.MODE_LAN
                else -> TransportStatus.MODE_IDLE
            }
            cur.copy(
                wifiDirectActive = false,
                wifiDirectGroupOwner = false,
                wifiDirectGroupIp = "",
                activeMode = nextMode,
                lastStatusNote = "Wi-Fi Direct Group closed"
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToWifiDirectPeer(deviceAddress: String) {
        if (deviceAddress.isBlank()) return
        if (!hasNearbyWifiPermission()) {
            _status.update { it.copy(lastStatusNote = "Grant Nearby Wi-Fi / Location permission to connect") }
            return
        }
        val (manager, channel) = ensureWifiDirectInitialized() ?: return
        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
            wps.setup = WpsInfo.PBC
        }
        runCatching {
            manager.connect(channel, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _status.update {
                        it.copy(
                            wifiDirectActive = true,
                            lastStatusNote = "Connecting to Wi-Fi Direct peer $deviceAddress..."
                        )
                    }
                }

                override fun onFailure(reason: Int) {
                    _status.update {
                        it.copy(lastStatusNote = "P2P connect failed (code $reason) — retry or pair QR")
                    }
                }
            })
        }
    }

    @SuppressLint("MissingPermission")
    fun discoverWifiDirectPeers() {
        if (!hasWifiDirectHardware()) {
            _status.update { it.copy(lastStatusNote = "Wi-Fi Direct unavailable — use local hotspot/QR") }
            return
        }
        if (!hasNearbyWifiPermission()) {
            _status.update { it.copy(lastStatusNote = "Grant Nearby Wi-Fi / Location permission to scan P2P peers") }
            return
        }
        val (manager, channel) = ensureWifiDirectInitialized() ?: return
        runCatching {
            manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _status.update {
                        it.copy(
                            wifiDirectActive = true,
                            lastStatusNote = "Wi-Fi Direct + mDNS + BLE discovery running..."
                        )
                    }
                    runCatching {
                        manager.requestPeers(channel) { peers ->
                            peers?.deviceList?.forEach { d: WifiP2pDevice ->
                                addOrUpdatePeer(
                                    DiscoveredPeer(
                                        id = "p2p_${d.deviceAddress}",
                                        name = d.deviceName.ifBlank { "Nearby Android" },
                                        channel = "Wi-Fi Direct",
                                        address = d.deviceAddress.orEmpty(),
                                        isGroupOwner = d.isGroupOwner
                                    )
                                )
                            }
                        }
                    }
                }

                override fun onFailure(reason: Int) {
                    _status.update {
                        it.copy(
                            wifiDirectActive = false,
                            lastStatusNote = "Wi-Fi Direct busy (code $reason) — mDNS/QR fallback ready"
                        )
                    }
                }
            })
        }
    }

    // -------------------------------------------------------------------------
    // NSD mDNS (_soldierexam._tcp.) + MulticastLock
    // -------------------------------------------------------------------------

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
                multicastLock = wm.createMulticastLock("SOLDIER_ExamOS_mDNS").apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) multicastLock?.acquire()
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
    }

    fun registerNsdService(examJoinCode: String, port: Int = DEFAULT_SOCKET_PORT) {
        val manager = nsdManager ?: return
        unregisterNsdService()
        acquireMulticastLock()
        val info = NsdServiceInfo().apply {
            serviceName = "SOLDIER-${examJoinCode.take(6).ifBlank { "EXAM" }}"
            serviceType = NSD_SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo?) {
                _status.update {
                    it.copy(
                        nsdRegistered = true,
                        lastStatusNote = "mDNS broadcast active: ${serviceInfo?.serviceName ?: info.serviceName}"
                    )
                }
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                _status.update {
                    it.copy(
                        nsdRegistered = false,
                        lastStatusNote = "mDNS registration failed (code $errorCode)"
                    )
                }
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo?) {
                _status.update { it.copy(nsdRegistered = false) }
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) = Unit
        }
        nsdRegistrationListener = listener
        runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun unregisterNsdService() {
        val listener = nsdRegistrationListener ?: return
        nsdRegistrationListener = null
        runCatching { nsdManager?.unregisterService(listener) }
        _status.update { it.copy(nsdRegistered = false) }
        if (nsdDiscoveryListener == null) releaseMulticastLock()
    }

    fun startNsdDiscovery() {
        val manager = nsdManager ?: return
        stopNsdDiscovery()
        acquireMulticastLock()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String?) {
                _status.update { it.copy(nsdDiscovering = true) }
            }

            override fun onServiceFound(service: NsdServiceInfo?) {
                if (service == null) return
                if (!service.serviceType.contains("soldierexam", ignoreCase = true)) return
                enqueueNsdResolve(service)
            }

            override fun onServiceLost(service: NsdServiceInfo?) = Unit

            override fun onDiscoveryStopped(serviceType: String?) {
                _status.update { it.copy(nsdDiscovering = false) }
            }

            override fun onStartDiscoveryFailed(serviceType: String?, errorCode: Int) {
                _status.update { it.copy(nsdDiscovering = false) }
            }

            override fun onStopDiscoveryFailed(serviceType: String?, errorCode: Int) {
                _status.update { it.copy(nsdDiscovering = false) }
            }
        }
        nsdDiscoveryListener = listener
        runCatching {
            manager.discoverServices(NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun enqueueNsdResolve(service: NsdServiceInfo) {
        synchronized(nsdLock) {
            nsdResolveQueue.add(service)
            if (!nsdResolving) resolveNextNsd()
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveNextNsd() {
        val next = synchronized(nsdLock) {
            if (nsdResolveQueue.isEmpty()) {
                nsdResolving = false
                return
            }
            nsdResolving = true
            nsdResolveQueue.removeFirst()
        }
        val manager = nsdManager ?: run {
            synchronized(nsdLock) { nsdResolving = false }
            return
        }
        runCatching {
            manager.resolveService(next, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo?, errorCode: Int) {
                    resolveNextNsd()
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo?) {
                    val hostIp = serviceInfo?.host?.hostAddress.orEmpty()
                    val port = serviceInfo?.port ?: DEFAULT_SOCKET_PORT
                    if (hostIp.isNotBlank()) {
                        addOrUpdatePeer(
                            DiscoveredPeer(
                                id = "nsd_${hostIp}_$port",
                                name = serviceInfo?.serviceName ?: "SOLDIER Host",
                                channel = "mDNS LAN",
                                address = hostIp,
                                port = port,
                                isGroupOwner = true
                            )
                        )
                    }
                    resolveNextNsd()
                }
            })
        }.onFailure {
            resolveNextNsd()
        }
    }

    fun stopNsdDiscovery() {
        val listener = nsdDiscoveryListener ?: return
        nsdDiscoveryListener = null
        synchronized(nsdLock) {
            nsdResolveQueue.clear()
            nsdResolving = false
        }
        runCatching { nsdManager?.stopServiceDiscovery(listener) }
        _status.update { it.copy(nsdDiscovering = false) }
        if (nsdRegistrationListener == null) releaseMulticastLock()
    }

    // -------------------------------------------------------------------------
    // BLE Beacon (Low-power room join code broadcast/discovery)
    // -------------------------------------------------------------------------

    @SuppressLint("MissingPermission")
    fun startBleBeacon(examJoinCode: String) {
        if (!hasBleHardware()) {
            _status.update { it.copy(lastStatusNote = "BLE unavailable — Hotspot/Wi-Fi Direct/QR ready") }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED
        ) {
            _status.update { it.copy(lastStatusNote = "Grant Bluetooth permission to broadcast beacon") }
            return
        }
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val advertiser = bm?.adapter?.bluetoothLeAdvertiser ?: run {
            _status.update { it.copy(lastStatusNote = "BLE advertiser unavailable on this phone") }
            return
        }
        stopBleBeacon()
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(false)
            .build()
        val beaconBytes = "SEOS:${examJoinCode.take(6)}".toByteArray(StandardCharsets.UTF_8)
        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(false)
            .addServiceUuid(serviceUuid)
            .addServiceData(serviceUuid, beaconBytes)
            .build()

        val cb = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
                _status.update {
                    it.copy(
                        bleAdvertising = true,
                        lastStatusNote = "BLE beacon + TCP active for code $examJoinCode"
                    )
                }
            }

            override fun onStartFailure(errorCode: Int) {
                _status.update {
                    it.copy(
                        bleAdvertising = false,
                        lastStatusNote = "BLE beacon fallback active (code $errorCode)"
                    )
                }
            }
        }
        advertiseCallback = cb
        runCatching { advertiser.startAdvertising(settings, data, cb) }
    }

    @SuppressLint("MissingPermission")
    fun stopBleBeacon() {
        val cb = advertiseCallback ?: return
        advertiseCallback = null
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        runCatching { bm?.adapter?.bluetoothLeAdvertiser?.stopAdvertising(cb) }
        _status.update { it.copy(bleAdvertising = false) }
    }

    @SuppressLint("MissingPermission")
    fun startBleDiscovery() {
        if (!hasBleHardware()) {
            _status.update { it.copy(lastStatusNote = "BLE scan unavailable — mDNS/QR pairing active") }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED
        ) {
            _status.update { it.copy(lastStatusNote = "Grant Bluetooth scan permission first") }
            return
        }
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val scanner = bm?.adapter?.bluetoothLeScanner ?: run {
            _status.update { it.copy(lastStatusNote = "Turn on Bluetooth to discover nearby exams") }
            return
        }
        stopBleDiscovery()
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                val record = result?.scanRecord ?: return
                val payloadBytes = record.getServiceData(serviceUuid) ?: return
                val label = String(payloadBytes, StandardCharsets.UTF_8)
                if (!label.startsWith("SEOS:")) return
                val code = label.removePrefix("SEOS:")
                addOrUpdatePeer(
                    DiscoveredPeer(
                        id = "ble_$code",
                        name = "Exam Beacon $code",
                        channel = "BLE",
                        address = result.device?.address.orEmpty()
                    )
                )
            }
        }
        scanCallback = cb
        runCatching { scanner.startScan(cb) }.onSuccess {
            _status.update {
                it.copy(
                    bleScanning = true,
                    lastStatusNote = "Scanning BLE + mDNS + Wi-Fi Direct..."
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleDiscovery() {
        val cb = scanCallback ?: return
        scanCallback = null
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        runCatching { bm?.adapter?.bluetoothLeScanner?.stopScan(cb) }
        _status.update { it.copy(bleScanning = false) }
    }

    fun detectLocalIpv4Address(): String {
        return runCatching {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            val candidates = mutableListOf<Pair<Int, String>>()
            for (nif in interfaces) {
                if (!nif.isUp || nif.isLoopback) continue
                val name = nif.name.lowercase()
                val priority = when {
                    name.startsWith("p2p") -> 1
                    name.startsWith("ap") || name.startsWith("swlan") || name.startsWith("softap") -> 2
                    name.startsWith("wlan") -> 3
                    name.startsWith("eth") -> 4
                    else -> 5
                }
                for (addr in Collections.list(nif.inetAddresses)) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        candidates.add(priority to addr.hostAddress.orEmpty())
                    }
                }
            }
            candidates.minByOrNull { it.first }?.second.orEmpty()
        }.getOrDefault("")
    }

    fun shutdown() {
        stopBleBeacon()
        stopBleDiscovery()
        stopNsdDiscovery()
        unregisterNsdService()
        releaseMulticastLock()
        stopLocalOnlyHotspot()
        removeWifiDirectGroup()
        unregisterWifiDirectReceiver()
        stopLocalSocketServer()
        serverScope.cancel()
    }

    private fun addOrUpdatePeer(peer: DiscoveredPeer) {
        _status.update { cur ->
            val filtered = cur.discoveredPeers.filterNot { it.id == peer.id }
            cur.copy(discoveredPeers = (filtered + peer).takeLast(32))
        }
    }

    private fun hasBleHardware(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    private fun hasWifiDirectHardware(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
}
