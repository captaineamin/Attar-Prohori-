package com.soldier.omnishield.desktop

import com.omnishield.xdr.bridge.OmniShieldPolicyEngine
import com.omnishield.xdr.bridge.NetworkPacketInfo
import com.omnishield.xdr.bridge.PacketVerdict
import com.omnishield.xdr.bridge.SecurityProfile
import com.soldier.omnishield.core.AntiPhishingEngine
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Real embedded loopback (`127.0.0.1`) HTTP / CONNECT filtering proxy for Desktop.
 * Enforces :shared AntiPhishingEngine, SecurityProfile rules, blocklists, and emergencyNetworkLock.
 */
class DesktopFilteringProxy(
    private val port: Int = 8899,
    private val profileProvider: () -> SecurityProfile = { SecurityProfile.AUTOPILOT },
    private val blockedDomainsProvider: () -> Set<String> = { emptySet() },
    private val emergencyNetworkLockProvider: () -> Boolean = { false }
) {
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private val pool = Executors.newCachedThreadPool()

    fun evaluateHost(host: String, destinationPort: Int): Boolean {
        val cleanHost = AntiPhishingEngine.normalizeDomain(host)
        if (cleanHost.isEmpty()) return false
        if (emergencyNetworkLockProvider()) return false

        val phishing = AntiPhishingEngine.analyzeDomain(cleanHost, blockedDomainsProvider())
        if (phishing.shouldBlock) return false

        val eval = OmniShieldPolicyEngine.evaluatePacket(
            packet = NetworkPacketInfo(
                sourceAppId = "desktop.proxy",
                processId = 0,
                destinationIp = "127.0.0.1",
                destinationPort = destinationPort,
                domain = cleanHost,
                protocol = "TCP",
                payloadSize = 0,
                timestampMs = System.currentTimeMillis()
            ),
            profile = profileProvider(),
            anomalyGuardEnabled = false,
            customBlockedDomains = blockedDomainsProvider()
        )
        return eval.verdict == PacketVerdict.ALLOW
    }

    fun start() {
        if (!running.compareAndSet(false, true)) return
        val socket = ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"))
        serverSocket = socket
        pool.submit {
            while (running.get() && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                pool.submit { handleClient(client) }
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.use { sock ->
            sock.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
            val requestLine = reader.readLine() ?: return
            val parts = requestLine.split(' ')
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val target = parts[1]

            val (host, dstPort) = if (method == "CONNECT") {
                val h = target.substringBefore(':')
                val p = target.substringAfter(':', "443").toIntOrNull() ?: 443
                h to p
            } else {
                val cleaned = target.substringAfter("://").substringBefore('/')
                cleaned.substringBefore(':') to (cleaned.substringAfter(':', "80").toIntOrNull() ?: 80)
            }

            if (!evaluateHost(host, dstPort)) {
                val out = sock.getOutputStream()
                out.write("HTTP/1.1 403 Forbidden\r\nContent-Type: text/plain\r\n\r\nBlocked by SOLDIER OmniShield.\r\n".toByteArray())
                out.flush()
                return
            }

            if (method == "CONNECT") {
                val out = sock.getOutputStream()
                val upstream = runCatching { Socket(host, dstPort) }.getOrNull()
                if (upstream == null) {
                    out.write("HTTP/1.1 502 Bad Gateway\r\n\r\n".toByteArray())
                    out.flush()
                    return
                }
                upstream.use { up ->
                    out.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                    out.flush()
                    val t1 = pool.submit {
                        runCatching { sock.getInputStream().copyTo(up.getOutputStream()) }
                    }
                    runCatching { up.getInputStream().copyTo(out) }
                    t1.cancel(true)
                }
            }
        }
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        pool.shutdownNow()
    }
}
