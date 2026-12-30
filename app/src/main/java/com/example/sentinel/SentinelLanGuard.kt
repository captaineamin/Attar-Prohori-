package com.example.sentinel

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import java.io.File
import java.util.Locale

data class ArpEntry(
    val ipAddress: String,
    val macAddress: String
)

data class LanAuditReport(
    val isWifiConnected: Boolean,
    val isVpnProtected: Boolean,
    val isCaptivePortal: Boolean,
    val gatewayIp: String,
    val dnsServers: List<String>,
    val arpReadable: Boolean,
    val arpEntries: List<ArpEntry>,
    val duplicateMacIps: Map<String, List<String>>,
    val riskLevel: ThreatLevel,
    val alerts: List<String>
)

/**
 * Module 5 — Local Wi-Fi Intrusion & MITM Detector (LAN Guard).
 * Audits active Wi-Fi transport, DNS/gateway baseline changes, captive portals,
 * and parses ARP tables for duplicate-MAC spoofing indicators.
 */
object SentinelLanGuard {

    private const val PREFS = "sentinel_lan_guard_prefs"
    private const val KEY_GATEWAY = "last_gateway"
    private const val KEY_DNS = "last_dns"

    fun auditCurrentNetwork(context: Context): LanAuditReport {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = cm?.activeNetwork
        val caps = if (network != null) cm.getNetworkCapabilities(network) else null
        val linkProps = if (network != null) cm.getLinkProperties(network) else null

        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isCaptive = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL) == true
        val dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()
        val gatewayIp = linkProps?.routes?.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress.orEmpty()

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prevGateway = prefs.getString(KEY_GATEWAY, "").orEmpty()
        val prevDns = prefs.getString(KEY_DNS, "").orEmpty()

        val alerts = mutableListOf<String>()
        var riskScore = 0

        if (isCaptive) {
            riskScore += 35
            alerts.add("Captive portal Wi-Fi detected — avoid logins/banking or enable encrypted VPN.")
        }
        if (isWifi && !isVpn) {
            riskScore += 18
            alerts.add("Wi-Fi active without local VPN tunnel.")
        }
        if (isWifi && prevGateway.isNotEmpty() && gatewayIp.isNotEmpty() && prevGateway != gatewayIp) {
            riskScore += 22
            alerts.add("Default gateway changed ($prevGateway -> $gatewayIp). Confirm this is your trusted router.")
        }
        val joinedDns = dnsServers.sorted().joinToString(",")
        if (isWifi && prevDns.isNotEmpty() && joinedDns.isNotEmpty() && prevDns != joinedDns) {
            riskScore += 20
            alerts.add("Router DNS servers changed since last check ($joinedDns).")
        }

        if (isWifi && gatewayIp.isNotEmpty()) {
            prefs.edit().putString(KEY_GATEWAY, gatewayIp).putString(KEY_DNS, joinedDns).apply()
        }

        val (arpReadable, arpEntries) = readLocalArpTable()
        val dupes = detectArpSpoofing(arpEntries)
        if (dupes.isNotEmpty()) {
            riskScore += 55
            dupes.forEach { (mac, ips) ->
                alerts.add("ARP spoofing indicator: MAC $mac claims multiple IPs (${ips.joinToString(", ")}).")
            }
        } else if (!arpReadable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            alerts.add("Active network protection enabled (VPN, DNS & gateway monitoring). Raw ARP scanning is limited by Android 10+ privacy.")
        }

        val level = when {
            riskScore >= 55 -> ThreatLevel.HIGH_RISK
            riskScore >= 25 -> ThreatLevel.CAUTION
            else -> ThreatLevel.SAFE
        }
        if (alerts.isEmpty()) alerts.add("Local network transport looks clean.")

        return LanAuditReport(
            isWifiConnected = isWifi,
            isVpnProtected = isVpn,
            isCaptivePortal = isCaptive,
            gatewayIp = gatewayIp.ifBlank { "Unavailable" },
            dnsServers = dnsServers,
            arpReadable = arpReadable,
            arpEntries = arpEntries,
            duplicateMacIps = dupes,
            riskLevel = level,
            alerts = alerts
        )
    }

    /**
     * Pure-Kotlin ARP table parser & duplicate-MAC spoofing detector (100% unit-testable).
     */
    fun parseArpLines(lines: List<String>): List<ArpEntry> {
        return lines.drop(1).mapNotNull { line ->
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size < 4) return@mapNotNull null
            val ip = cols[0]
            val mac = cols[3].lowercase(Locale.ROOT)
            if (mac == "00:00:00:00:00:00" || !mac.contains(':')) return@mapNotNull null
            ArpEntry(ipAddress = ip, macAddress = mac)
        }
    }

    fun detectArpSpoofing(entries: List<ArpEntry>): Map<String, List<String>> {
        return entries
            .groupBy { it.macAddress }
            .filterValues { list -> list.map { it.ipAddress }.distinct().size >= 2 }
            .mapValues { (_, list) -> list.map { it.ipAddress }.distinct() }
    }

    private fun readLocalArpTable(): Pair<Boolean, List<ArpEntry>> {
        return runCatching {
            val file = File("/proc/net/arp")
            if (!file.exists() || !file.canRead()) return false to emptyList()
            val lines = file.readLines()
            true to parseArpLines(lines)
        }.getOrDefault(false to emptyList())
    }
}
