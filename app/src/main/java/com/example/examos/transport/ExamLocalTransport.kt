package com.example.examos.transport

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID

data class DiscoveredPeer(
    val id: String,
    val name: String,
    val channel: String,
    val address: String = ""
)

data class TransportStatus(
    val serverRunning: Boolean = false,
    val serverPort: Int = DEFAULT_SOCKET_PORT,
    val bleSupported: Boolean = false,
    val bleAdvertising: Boolean = false,
    val bleScanning: Boolean = false,
    val wifiDirectSupported: Boolean = false,
    val wifiDirectActive: Boolean = false,
    val discoveredPeers: List<DiscoveredPeer> = emptyList(),
    val packetsSent: Int = 0,
    val packetsReceived: Int = 0,
    val lastStatusNote: String = "Offline transport idle"
)

const val DEFAULT_SOCKET_PORT = 41890

/**
 * Real offline Android local transport for SOLDIER Exam OS:
 * - Local TCP socket server/client for reliable encrypted exam packages & submissions
 *   over Wi-Fi Direct group or local classroom Wi-Fi/hotspot (zero internet required).
 * - BLE advertising/scanning for low-power classroom beacon discovery (exam code + control).
 * - WifiP2pManager peer discovery helper.
 * Falls back cleanly to offline QR pairing / local file share when hardware/permissions are absent.
 */
class ExamLocalTransport(private val context: Context) {

    private val appContext = context.applicationContext
    private val serviceUuid: ParcelUuid = ParcelUuid(UUID.fromString("0000F1E0-0000-1000-8000-00805F9B34FB"))

    private val _status = MutableStateFlow(
        TransportStatus(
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

    suspend fun startLocalSocketServer(
        port: Int = DEFAULT_SOCKET_PORT,
        onPayloadReceived: suspend (String) -> String
    ) = withContext(Dispatchers.IO) {
        if (serverActive) return@withContext
        runCatching {
            val server = ServerSocket(port, 32, InetAddress.getByName("0.0.0.0"))
            serverSocket = server
            serverActive = true
            _status.value = _status.value.copy(
                serverRunning = true,
                serverPort = server.localPort,
                lastStatusNote = "Teacher socket listening on port ${server.localPort}"
            )
            while (serverActive && !server.isClosed) {
                val client = server.accept()
                client.use { socket ->
                    socket.soTimeout = 10_000
                    val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                    val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
                    val line = reader.readLine()
                    if (!line.isNullOrBlank()) {
                        _status.value = _status.value.copy(
                            packetsReceived = _status.value.packetsReceived + 1,
                            lastStatusNote = "Received offline packet (${line.length} bytes)"
                        )
                        val ack = onPayloadReceived(line)
                        writer.write(ack)
                        writer.newLine()
                        writer.flush()
                    }
                }
            }
        }.onFailure { err ->
            if (serverActive) {
                _status.value = _status.value.copy(
                    serverRunning = false,
                    lastStatusNote = "Socket listener stopped: ${err.message ?: "closed"}"
                )
            }
        }
    }

    fun stopLocalSocketServer() {
        serverActive = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        _status.value = _status.value.copy(
            serverRunning = false,
            lastStatusNote = "Socket listener stopped"
        )
    }

    suspend fun sendPayloadOverSocket(
        hostIp: String,
        port: Int = DEFAULT_SOCKET_PORT,
        payloadLine: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = hostIp.trim()
            require(cleanHost.isNotEmpty()) { "Teacher/Relay IP is required." }
            Socket().use { socket ->
                socket.connect(InetSocketAddress(cleanHost, port), 4_500)
                socket.soTimeout = 8_000
                val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                writer.write(payloadLine)
                writer.newLine()
                writer.flush()
                val response = reader.readLine().orEmpty()
                _status.value = _status.value.copy(
                    packetsSent = _status.value.packetsSent + 1,
                    lastStatusNote = "Delivered offline packet to $cleanHost:$port"
                )
                response
            }
        }.onFailure { err ->
            _status.value = _status.value.copy(
                lastStatusNote = "Send pending retry: ${err.message ?: "host unreachable"}"
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun startBleBeacon(examJoinCode: String) {
        if (!hasBleHardware()) {
            _status.value = _status.value.copy(lastStatusNote = "BLE unavailable — use QR or Wi-Fi socket")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED
        ) {
            _status.value = _status.value.copy(lastStatusNote = "Grant Bluetooth permission to broadcast beacon")
            return
        }
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val advertiser = bm?.adapter?.bluetoothLeAdvertiser ?: run {
            _status.value = _status.value.copy(lastStatusNote = "BLE advertiser unavailable on this phone")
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
                _status.value = _status.value.copy(
                    bleAdvertising = true,
                    lastStatusNote = "BLE beacon active for code $examJoinCode"
                )
            }

            override fun onStartFailure(errorCode: Int) {
                _status.value = _status.value.copy(
                    bleAdvertising = false,
                    lastStatusNote = "BLE beacon fallback active (code $errorCode)"
                )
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
        _status.value = _status.value.copy(bleAdvertising = false)
    }

    @SuppressLint("MissingPermission")
    fun startBleDiscovery() {
        if (!hasBleHardware()) {
            _status.value = _status.value.copy(lastStatusNote = "BLE scan unavailable — use QR pairing")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED
        ) {
            _status.value = _status.value.copy(lastStatusNote = "Grant Bluetooth scan permission first")
            return
        }
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val scanner = bm?.adapter?.bluetoothLeScanner ?: run {
            _status.value = _status.value.copy(lastStatusNote = "Turn on Bluetooth to discover nearby exams")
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
                addPeer(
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
            _status.value = _status.value.copy(
                bleScanning = true,
                lastStatusNote = "Scanning nearby SOLDIER Exam beacons..."
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun stopBleDiscovery() {
        val cb = scanCallback ?: return
        scanCallback = null
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        runCatching { bm?.adapter?.bluetoothLeScanner?.stopScan(cb) }
        _status.value = _status.value.copy(bleScanning = false)
    }

    @SuppressLint("MissingPermission")
    fun discoverWifiDirectPeers() {
        if (!hasWifiDirectHardware()) {
            _status.value = _status.value.copy(lastStatusNote = "Wi-Fi Direct unavailable — use local hotspot/QR")
            return
        }
        val manager = appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager ?: return
        val channel = manager.initialize(appContext, appContext.mainLooper, null) ?: return
        runCatching {
            manager.discoverPeers(channel, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _status.value = _status.value.copy(
                        wifiDirectActive = true,
                        lastStatusNote = "Wi-Fi Direct peer discovery running"
                    )
                    runCatching {
                        manager.requestPeers(channel) { peers ->
                            peers.deviceList.forEach { d: WifiP2pDevice ->
                                addPeer(
                                    DiscoveredPeer(
                                        id = "p2p_${d.deviceAddress}",
                                        name = d.deviceName.ifBlank { "Nearby Android" },
                                        channel = "Wi-Fi Direct",
                                        address = d.deviceAddress.orEmpty()
                                    )
                                )
                            }
                        }
                    }
                }

                override fun onFailure(reason: Int) {
                    _status.value = _status.value.copy(
                        wifiDirectActive = false,
                        lastStatusNote = "Wi-Fi Direct busy (code $reason) — QR fallback ready"
                    )
                }
            })
        }
    }

    fun shutdown() {
        stopBleBeacon()
        stopBleDiscovery()
        stopLocalSocketServer()
    }

    private fun addPeer(peer: DiscoveredPeer) {
        val current = _status.value.discoveredPeers
        if (current.any { it.id == peer.id }) return
        _status.value = _status.value.copy(discoveredPeers = (current + peer).takeLast(32))
    }

    private fun hasBleHardware(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

    private fun hasWifiDirectHardware(): Boolean =
        appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)
}
