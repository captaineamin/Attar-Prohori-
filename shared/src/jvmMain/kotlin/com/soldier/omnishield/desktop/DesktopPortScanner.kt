package com.soldier.omnishield.desktop

import java.net.InetSocketAddress
import java.net.Socket

/**
 * Real localhost TCP port auditor for Windows, macOS, and Linux desktops.
 * Scans only loopback (127.0.0.1) for exposed high-risk services.
 */
object DesktopPortScanner {

    data class RiskyPortFinding(
        val port: Int,
        val serviceName: String,
        val isOpen: Boolean
    )

    val AUDITED_PORTS: Map<Int, String> = linkedMapOf(
        21 to "FTP",
        23 to "Telnet",
        445 to "SMB",
        3389 to "RDP",
        5900 to "VNC"
    )

    fun scanLocalhost(timeoutMs: Int = 250): List<RiskyPortFinding> =
        AUDITED_PORTS.map { (port, label) ->
            val open = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("127.0.0.1", port), timeoutMs)
                    true
                }
            }.getOrDefault(false)
            RiskyPortFinding(port = port, serviceName = label, isOpen = open)
        }
}
