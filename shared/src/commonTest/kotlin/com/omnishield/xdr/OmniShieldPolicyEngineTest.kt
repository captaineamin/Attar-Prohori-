package com.omnishield.xdr.bridge

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OmniShieldPolicyEngineTest {

    @Test
    fun fastPathBlocklistDropsMalwareAndCustomDomains() {
        val malware = NetworkPacketInfo("com.app.browser", 101, "198.51.100.5", 443, "free-phish-portal.net", "TCP/TLS", 512, 1000L)
        val res1 = OmniShieldPolicyEngine.evaluatePacket(malware, SecurityProfile.AUTOPILOT)
        assertEquals(PacketVerdict.BLOCK, res1.verdict)
        assertEquals(PipelineStage.FAST_PATH_BLOCKLIST, res1.stage)

        val custom = NetworkPacketInfo("com.app.browser", 101, "198.51.100.6", 443, "sub.blocked.example", "TCP/TLS", 512, 1000L)
        val res2 = OmniShieldPolicyEngine.evaluatePacket(
            custom,
            SecurityProfile.AUTOPILOT,
            customBlockedDomains = setOf("blocked.example")
        )
        assertEquals(PacketVerdict.BLOCK, res2.verdict)
    }

    @Test
    fun contextProfilesBlockDistractionsAndUnapprovedBankingTraffic() {
        val tiktok = NetworkPacketInfo("com.ss.android.ugc.trill", 202, "198.51.100.8", 443, "tiktok.com", "TCP/TLS", 2048, 2000L)
        val deepWorkRes = OmniShieldPolicyEngine.evaluatePacket(tiktok, SecurityProfile.DEEP_WORK)
        assertEquals(PacketVerdict.BLOCK, deepWorkRes.verdict)
        assertEquals(PipelineStage.ZTNA_CONTEXT_POLICY, deepWorkRes.stage)

        val unapproved = NetworkPacketInfo("com.random.tracker", 303, "198.51.100.9", 443, "tracker-host.io", "TCP/TLS", 1024, 3000L)
        val bankingRes = OmniShieldPolicyEngine.evaluatePacket(unapproved, SecurityProfile.BANKING_LOCK)
        assertEquals(PacketVerdict.BLOCK, bankingRes.verdict)

        val trusted = NetworkPacketInfo("com.wallet.app", 304, "198.51.100.10", 443, "api.bkash.com", "TCP/TLS", 1024, 3000L)
        val trustedRes = OmniShieldPolicyEngine.evaluatePacket(trusted, SecurityProfile.BANKING_LOCK)
        assertEquals(PacketVerdict.ALLOW, trustedRes.verdict)
    }

    @Test
    fun anomalyEngineQuarantinesSuspiciousUtilityUpload() {
        val pkt = NetworkPacketInfo("com.fake.calculator", 404, "203.0.113.42", 8080, null, "TCP", 90_000, 4000L)
        val res = OmniShieldPolicyEngine.evaluatePacket(pkt, SecurityProfile.AUTOPILOT)
        assertEquals(PacketVerdict.QUARANTINE, res.verdict)
        assertEquals(PipelineStage.AI_ANOMALY_SCORER, res.stage)
        assertTrue(res.riskScore > 0.85f)
    }

    @Test
    fun ransomwareHeuristicDetectsRapidBurstOnlyAboveThreshold() {
        val normal = List(6) { 1000L + it * 400L }
        assertFalse(OmniShieldPolicyEngine.evaluateRansomwareHeuristic(normal).shouldKillProcess)

        val burst = List(12) { 5000L + it * 250L }
        val result = OmniShieldPolicyEngine.evaluateRansomwareHeuristic(burst)
        assertTrue(result.shouldKillProcess)
        assertEquals(12, result.eventsInWindow)
    }

    @Test
    fun bridgeMatrixCoversRealBuildablePlatforms() {
        val labels = OmniShieldPolicyEngine.PLATFORM_BRIDGE_MATRIX.map { it.platform }
        assertTrue(labels.any { it.contains("Android") })
        assertTrue(labels.any { it.contains("Desktop") && it.contains("macOS") && it.contains("Linux") })
        assertTrue(labels.any { it.contains("iOS") })
        assertEquals(1, OmniShieldPolicyEngine.PLATFORM_BRIDGE_MATRIX.count { it.isActiveHere })
    }
}
