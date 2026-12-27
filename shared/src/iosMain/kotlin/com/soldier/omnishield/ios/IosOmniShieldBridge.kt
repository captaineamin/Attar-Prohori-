package com.soldier.omnishield.ios

import com.omnishield.xdr.bridge.NetworkPacketInfo
import com.omnishield.xdr.bridge.OmniShieldPolicyEngine
import com.omnishield.xdr.bridge.PacketVerdict
import com.omnishield.xdr.bridge.SecurityProfile
import com.soldier.omnishield.core.AntiPhishingEngine
import com.soldier.omnishield.core.Sha256MalwareAnalyzer

/**
 * Clean Kotlin/Native bridge exported inside `AttarProhoriShared.framework` for iOS.
 * Consumed by Swift `NEDNSSettingsManager` / `NEPacketTunnelProvider` targets.
 */
object IosOmniShieldBridge {

    fun shouldBlockDomain(
        domain: String,
        profileCode: String,
        emergencyNetworkLock: Boolean,
        customBlockedDomains: List<String>
    ): Boolean {
        if (emergencyNetworkLock) return true
        val blockedSet = customBlockedDomains.toSet()
        val phishing = AntiPhishingEngine.analyzeDomain(domain, blockedSet)
        if (phishing.shouldBlock) return true

        val eval = OmniShieldPolicyEngine.evaluatePacket(
            packet = NetworkPacketInfo(
                sourceAppId = "ios.networkext",
                processId = 0,
                destinationIp = "127.0.0.1",
                destinationPort = 443,
                domain = domain,
                protocol = "DNS",
                payloadSize = 0,
                timestampMs = 0L
            ),
            profile = SecurityProfile.fromCode(profileCode),
            anomalyGuardEnabled = false,
            customBlockedDomains = blockedSet
        )
        return eval.verdict != PacketVerdict.ALLOW
    }

    fun sha256Hex(text: String): String = Sha256MalwareAnalyzer.sha256Hex(text)
}
