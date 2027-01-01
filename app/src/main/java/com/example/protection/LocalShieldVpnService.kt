package com.example.protection

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.OsConstants
import androidx.core.app.NotificationCompat
import com.example.HikmatixApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.FilterRuleType
import com.example.data.local.GuardSettingsState
import com.example.engine.AdultFilterEngine
import com.example.engine.LocalDnsPacketParser
import com.example.sentinel.SentinelDnsFirewall
import com.example.xdr.OmniShieldAndroidBridge
import com.example.xdr.OmniShieldDohClient
import com.example.xdr.OmniShieldFeedSyncManager
import com.omnishield.xdr.bridge.NetworkPacketInfo
import com.omnishield.xdr.bridge.OmniShieldPolicyEngine
import com.omnishield.xdr.bridge.PacketVerdict
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * 100% On-Device Local DNS Firewall VpnService.
 * Intercepts ONLY local DNS UDP port-53 lookups (10.8.8.2/32) so normal internet traffic flows
 * untouched at full wire speed, while blocking adult, gambling, and custom domains system-wide offline.
 */
class LocalShieldVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var tunnelJob: Job? = null

    @Volatile
    private var cachedSettings = GuardSettingsState()

    @Volatile
    private var cachedCustomDomains: Set<String> = emptySet()

    @Volatile
    private var sentinelLockdownActive: Boolean = false

    @Volatile
    private var sentinelQuarantinedPackages: Set<String> = emptySet()

    @Volatile
    private var sentinelBlockedDomains: Set<String> = emptySet()

    @Volatile
    private var sentinelFirewall = SentinelDnsFirewall()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dnsForwardDispatcher = Dispatchers.IO.limitedParallelism(8)
    private val upstreamSemaphore = Semaphore(MAX_IN_FLIGHT_DNS_QUERIES)
    private val activeBlockedLogWrites = AtomicInteger(0)

    private val isRunningFlag = AtomicBoolean(false)

    override fun onCreate() {
        super.onCreate()
        val app = applicationContext as? HikmatixApp
        app?.ensureUnlockedStorageInitialized()
        OmniShieldFeedSyncManager.ensureCacheLoaded(applicationContext)
        app?.repository?.let { repo ->
            scope.launch {
                repo.settingsFlow.collectLatest { s ->
                    cachedSettings = s
                }
            }
            scope.launch {
                repo.customFilterRulesFlow.collectLatest { rules ->
                    cachedCustomDomains = rules
                        .filter { it.isEnabled && it.ruleType == FilterRuleType.DOMAIN.name }
                        .map { AdultFilterEngine.normalizeDomainInput(it.pattern) }
                        .filter { it.length >= 3 }
                        .toSet()
                }
            }
        }
    }

    private fun reloadSentinelPolicies() {
        val sp = getSharedPreferences("sentinel_shield_pro", Context.MODE_PRIVATE)
        sentinelLockdownActive = sp.getBoolean("lockdown_shield", false)
        sentinelQuarantinedPackages = sp.getStringSet("quarantined_packages", emptySet())
            .orEmpty()
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
        sentinelBlockedDomains = sp.getStringSet("user_blocked_domains", emptySet())
            .orEmpty()
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.contains('.') }
            .toSet()
        sentinelFirewall = SentinelDnsFirewall(
            SentinelDnsFirewall.DEFAULT_BLOCKED_DOMAINS + sentinelBlockedDomains
        )
    }

    private fun resolveSourcePackage(parsed: LocalDnsPacketParser.ParsedDnsPacket): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        if (sentinelQuarantinedPackages.isEmpty()) return null
        return runCatching {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return null
            val src = InetSocketAddress(InetAddress.getByAddress(parsed.srcIp), parsed.srcPort)
            val dst = InetSocketAddress(InetAddress.getByAddress(parsed.dstIp), parsed.dstPort)
            val uid = cm.getConnectionOwnerUid(OsConstants.IPPROTO_UDP, src, dst)
            if (uid <= 0) return null
            packageManager.getPackagesForUid(uid)?.firstOrNull()?.lowercase(Locale.ROOT)
        }.getOrNull()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpnInternal()
            return START_NOT_STICKY
        }
        reloadSentinelPolicies()
        if (intent?.action == ACTION_REFRESH_POLICIES) {
            return if (isRunningFlag.get()) START_STICKY else START_NOT_STICKY
        }

        startForegroundNotification()
        startTunnelIfNeeded()
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val openIntent = PendingIntent.getActivity(
            this,
            901,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            902,
            Intent(this, LocalShieldVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, HikmatixApp.CHANNEL_GUARD)
            .setSmallIcon(R.drawable.ic_stat_hikmatix)
            .setContentTitle("SOLDIER Local DNS Shield Active")
            .setContentText("On-device adult & gambling DNS filter running offline.")
            .setContentIntent(openIntent)
            .addAction(0, "Pause Filter", stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure { err ->
            android.util.Log.w("LocalShieldVpnService", "startForeground failed: ${err.javaClass.simpleName}")
            stopSelf()
        }
    }

    @Synchronized
    private fun startTunnelIfNeeded() {
        if (vpnInterface != null && tunnelJob?.isActive == true) return
        val builder = Builder()
            .setSession("SOLDIER Local DNS Shield")
            .setMtu(1500)
            .addAddress(LOCAL_TUN_IP, 32)
            .addDnsServer(LOCAL_DNS_IP)
            .addRoute(LOCAL_DNS_IP, 32)

        runCatching { builder.addDisallowedApplication(packageName) }

        val tun = runCatching { builder.establish() }.getOrNull()
        if (tun == null) {
            stopVpnInternal()
            return
        }
        vpnInterface = tun
        isRunningFlag.set(true)
        isServiceRunning = true
        _isRunningFlow.value = true

        tunnelJob = scope.launch {
            val fd = tun.fileDescriptor
            val input = FileInputStream(fd)
            val output = FileOutputStream(fd)
            val writeLock = Any()
            val buf = ByteArray(2048)
            val xdrBridge = OmniShieldAndroidBridge(applicationContext)
            var cachedXdrState = xdrBridge.loadState()
            var lastXdrRefreshMs = System.currentTimeMillis()

            while (isActive && isRunningFlag.get()) {
                val len = try {
                    input.read(buf)
                } catch (_: Exception) {
                    break
                }
                if (len <= 0) continue

                val packetCopy = buf.copyOfRange(0, len)
                val parsed = LocalDnsPacketParser.parseIpv4UdpDnsQuery(packetCopy, len)
                if (parsed == null) continue

                val settings = cachedSettings
                val allCustomDomains = cachedCustomDomains +
                    settings.globalBlockedDomains +
                    settings.expandedBlockedCategoryDomains +
                    if (settings.isChildModeActive) settings.childBlockedDomains else emptySet()

                OmniShieldFeedSyncManager.recordDnsEvaluated()
                val queryDomain = parsed.queryDomain.trim().trimEnd('.').lowercase(Locale.ROOT)
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastXdrRefreshMs >= 5_000L) {
                    cachedXdrState = xdrBridge.loadState()
                    reloadSentinelPolicies()
                    lastXdrRefreshMs = nowMs
                }
                val xdrState = cachedXdrState

                val blockedByCoreFilter = LocalDnsPacketParser.shouldBlockDomain(
                    domain = queryDomain,
                    blockAdult = settings.effectiveBlockAllAdultWebsites,
                    blockGambling = settings.localVpnBlockGambling,
                    customDomains = allCustomDomains + sentinelBlockedDomains,
                    allowlistMode = settings.resolvedWebsiteFilterMode == AdultFilterEngine.WebsiteFilterMode.ALLOWLIST,
                    allowedWebsites = settings.allowedWebsites
                )
                val blockedByFeed = !blockedByCoreFilter &&
                    OmniShieldFeedSyncManager.isBlockedByThreatFeed(queryDomain)

                val isControlPlaneDomain = CONTROL_PLANE_DOMAINS.any { d ->
                    queryDomain == d || queryDomain.endsWith(".$d")
                }
                val sourcePkg = resolveSourcePackage(parsed)
                val blockedByQuarantine = sourcePkg != null && sourcePkg in sentinelQuarantinedPackages && !isControlPlaneDomain
                val sentinelVerdict = if (!blockedByCoreFilter && !blockedByFeed && !blockedByQuarantine && !isControlPlaneDomain) {
                    sentinelFirewall.checkDomain(
                        rawDomain = queryDomain,
                        sourceAppId = sourcePkg,
                        lockdownActive = sentinelLockdownActive
                    )
                } else {
                    null
                }
                val blockedBySentinel = sentinelVerdict?.action == com.example.sentinel.DnsAction.BLOCK
                val blockedByKillSwitch = xdrState.networkKillSwitch && !isControlPlaneDomain

                val xdrEval = if (!blockedByCoreFilter && !blockedByFeed && !blockedByQuarantine && !blockedBySentinel && !blockedByKillSwitch) {
                    OmniShieldPolicyEngine.evaluatePacket(
                        packet = NetworkPacketInfo(
                            sourceAppId = sourcePkg ?: "android.dns.resolver",
                            processId = 0,
                            destinationIp = "10.8.8.2",
                            destinationPort = 443,
                            domain = queryDomain,
                            protocol = "DNS/UDP",
                            payloadSize = parsed.dnsPayload.size,
                            timestampMs = System.currentTimeMillis()
                        ),
                        profile = xdrState.activeProfile,
                        anomalyGuardEnabled = xdrState.anomalyGuardEnabled,
                        customBlockedDomains = emptySet()
                    )
                } else {
                    null
                }
                val blockedByXdr = xdrEval != null && xdrEval.verdict != PacketVerdict.ALLOW
                val blocked = blockedByCoreFilter || blockedByFeed || blockedByQuarantine || blockedBySentinel || blockedByKillSwitch || blockedByXdr

                if (blocked) {
                    val blockReason = when {
                        blockedByQuarantine -> "App Quarantined"
                        blockedByKillSwitch -> "SOAR Kill-Switch"
                        blockedBySentinel -> sentinelVerdict?.reasonCode ?: "Sentinel Lockdown"
                        blockedByFeed -> "Threat Feed"
                        blockedByCoreFilter -> "SOLDIER Shield"
                        else -> xdrEval?.stage?.label ?: "OmniShield XDR"
                    }
                    OmniShieldFeedSyncManager.recordDnsBlocked(queryDomain, blockReason)
                    val nxResp = LocalDnsPacketParser.buildNxDomainResponsePacket(parsed)
                    synchronized(writeLock) {
                        runCatching { output.write(nxResp) }
                    }
                    val app = applicationContext as? HikmatixApp
                    if (activeBlockedLogWrites.get() < MAX_PENDING_BLOCK_LOGS) {
                        activeBlockedLogWrites.incrementAndGet()
                        scope.launch {
                            try {
                                runCatching { app?.preferences?.recordLocalVpnBlocked(queryDomain) }
                            } finally {
                                activeBlockedLogWrites.decrementAndGet()
                            }
                        }
                    }
                } else if (upstreamSemaphore.tryAcquire()) {
                    scope.launch(dnsForwardDispatcher) {
                        try {
                            val replyPayload = forwardDnsUpstream(parsed.dnsPayload, parsed.transactionId)
                            if (replyPayload != null) {
                                val wrapped = LocalDnsPacketParser.wrapDnsReplyInIpv4Udp(parsed, replyPayload)
                                synchronized(writeLock) {
                                    runCatching { output.write(wrapped) }
                                }
                            }
                        } finally {
                            upstreamSemaphore.release()
                        }
                    }
                }
            }
            if (isRunningFlag.get()) {
                stopVpnInternal()
            }
        }
    }

    private fun forwardDnsUpstream(dnsQueryPayload: ByteArray, expectedTxId: Int): ByteArray? {
        // Primary: Encrypted RFC 8484 DNS-over-HTTPS (Cloudflare Family & Quad9).
        // App traffic bypasses the local TUN via addDisallowedApplication(packageName).
        OmniShieldDohClient.resolveWireQuery(dnsQueryPayload)?.let { reply ->
            if (LocalDnsPacketParser.isValidDnsReply(expectedTxId, reply)) return reply
        }

        // Fallback: Family-safe UDP 53 only when HTTPS DoH is blocked on restrictive Wi-Fi.
        val upstreams = listOf("94.140.14.15", "1.1.1.3")
        for (ip in upstreams) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket()
                protect(socket)
                socket.soTimeout = 2500
                val addr = InetAddress.getByName(ip)
                val outPkt = DatagramPacket(dnsQueryPayload, dnsQueryPayload.size, addr, 53)
                socket.send(outPkt)
                val rxBuf = ByteArray(1500)
                val inPkt = DatagramPacket(rxBuf, rxBuf.size)
                socket.receive(inPkt)
                if (LocalDnsPacketParser.isValidDnsReply(expectedTxId, rxBuf, inPkt.length)) {
                    return rxBuf.copyOfRange(0, inPkt.length)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { socket?.close() }
            }
        }
        return null
    }

    private fun stopVpnInternal() {
        isRunningFlag.set(false)
        isServiceRunning = false
        _isRunningFlow.value = false
        tunnelJob?.cancel()
        tunnelJob = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        val app = applicationContext as? HikmatixApp
        if (app != null && app.ensureUnlockedStorageInitialized()) {
            app.appScope.launch(NonCancellable) {
                runCatching { app.preferences.setLocalVpnEnabled(false) }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onRevoke() {
        stopVpnInternal()
        super.onRevoke()
    }

    override fun onDestroy() {
        isServiceRunning = false
        _isRunningFlow.value = false
        isRunningFlag.set(false)
        tunnelJob?.cancel()
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.protection.VPN_START"
        const val ACTION_STOP = "com.example.protection.VPN_STOP"
        const val ACTION_REFRESH_POLICIES = "com.example.protection.VPN_REFRESH_POLICIES"
        private const val NOTIFICATION_ID = 4208
        private const val LOCAL_TUN_IP = "10.8.8.1"
        private const val LOCAL_DNS_IP = "10.8.8.2"
        private const val MAX_IN_FLIGHT_DNS_QUERIES = 24
        private const val MAX_PENDING_BLOCK_LOGS = 8
        private val CONTROL_PLANE_DOMAINS = listOf(
            "googleapis.com",
            "firebaseio.com",
            "google.com",
            "gstatic.com"
        )

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        private val _isRunningFlow = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

        fun start(context: Context) {
            val i = Intent(context, LocalShieldVpnService::class.java).apply { action = ACTION_START }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(i)
                } else {
                    context.startService(i)
                }
            }
        }

        fun notifyPolicyChanged(context: Context) {
            if (!isServiceRunning) return
            val i = Intent(context, LocalShieldVpnService::class.java).apply { action = ACTION_REFRESH_POLICIES }
            runCatching { context.startService(i) }
        }

        fun stop(context: Context) {
            if (!isServiceRunning) return
            val i = Intent(context, LocalShieldVpnService::class.java).apply { action = ACTION_STOP }
            runCatching { context.startService(i) }
        }
    }
}
