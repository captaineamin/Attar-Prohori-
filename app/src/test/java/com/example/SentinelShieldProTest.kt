package com.example

import com.example.sentinel.AnomalyAction
import com.example.sentinel.DnsAction
import com.example.sentinel.SentinelBehavioralAi
import com.example.sentinel.SentinelClipboardGuard
import com.example.sentinel.SentinelDnsFirewall
import com.example.sentinel.SentinelFileHeuristicScanner
import com.example.sentinel.SentinelLanGuard
import com.example.sentinel.SentinelPermissionAuditor
import com.example.sentinel.TelemetryEvent
import com.example.sentinel.ThreatLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SentinelShieldProTest {

    @Test
    fun trieDnsFirewallBlocksExactSubdomainAndQuarantinedApp() {
        val fw = SentinelDnsFirewall(setOf("evil-c2.invalid", "doubleclick.net"))
        fw.addAllowedDomain("safe.doubleclick.net")

        assertEquals(DnsAction.BLOCK, fw.checkDomain("evil-c2.invalid").action)
        assertEquals(DnsAction.BLOCK, fw.checkDomain("beacon.sub.evil-c2.invalid").action)
        assertEquals(DnsAction.ALLOW, fw.checkDomain("safe.doubleclick.net").action)
        assertEquals(DnsAction.ALLOW, fw.checkDomain("wikipedia.org").action)

        // Lockdown TLD rule
        assertEquals(DnsAction.BLOCK, fw.checkDomain("payload.zip", lockdownActive = true).action)
        assertEquals(DnsAction.ALLOW, fw.checkDomain("payload.zip", lockdownActive = false).action)

        // Per-app quarantine
        fw.setAppQuarantined("com.bad.spyware", true)
        val qVerdict = fw.checkDomain("wikipedia.org", sourceAppId = "com.bad.spyware")
        assertEquals(DnsAction.BLOCK, qVerdict.action)
        assertEquals("APP_QUARANTINED", qVerdict.reasonCode)
        assertTrue(fw.blockedCount() >= 4L)
    }

    @Test
    fun behavioralAiLearnsBaselineAndQuarantinesExfiltrationSpike() {
        val ai = SentinelBehavioralAi(quarantineThreshold = 80)
        val baseTime = 1_700_000_000_000L

        // Train 7 normal foreground samples
        repeat(7) { i ->
            val normal = ai.evaluateAndLearn(
                TelemetryEvent(
                    appId = "com.notes.app",
                    timestampMillis = baseTime + i * 3_600_000L,
                    bytesUploaded = 20_000L + (i * 1_000L),
                    bytesDownloaded = 60_000L,
                    destinationIpEntropy = 1.4,
                    isBackground = false,
                    sensitiveApiFlag = 0
                )
            )
            assertEquals(AnomalyAction.ALLOW, normal.action)
            assertTrue(normal.riskScore < 30)
        }

        // Sudden huge background upload + high IP entropy + Accessibility + Mic abuse
        val attack = ai.evaluateAndLearn(
            TelemetryEvent(
                appId = "com.notes.app",
                timestampMillis = baseTime + 8 * 3_600_000L,
                bytesUploaded = 8_000_000L,
                bytesDownloaded = 15_000L,
                destinationIpEntropy = 5.1,
                isBackground = true,
                sensitiveApiFlag = SentinelBehavioralAi.FLAG_ACCESSIBILITY or SentinelBehavioralAi.FLAG_MIC
            )
        )
        assertTrue("Expected score >= 80 but got ${attack.riskScore}", attack.riskScore >= 80)
        assertEquals(AnomalyAction.QUARANTINE_NETWORK, attack.action)
        assertTrue(ai.recentAlerts().isNotEmpty())
    }

    @Test
    fun heuristicFileScannerAndUrlPhishingChecks() {
        // Disguised Windows PE (.exe) pretending to be .pdf
        val fakePdf = ByteArray(1024) { 0x00 }.also {
            it[0] = 0x4D // 'M'
            it[1] = 0x5A // 'Z'
        }
        val report = SentinelFileHeuristicScanner.inspectSampleBytes("invoice.pdf", fakePdf)
        assertEquals("WINDOWS_PE_EXE", report.detectedMagic)
        assertEquals(ThreatLevel.HIGH_RISK, report.level)

        // Clean PDF magic header
        val cleanPdf = ByteArray(256) { 0x20 }.also {
            it[0] = 0x25; it[1] = 0x50; it[2] = 0x44; it[3] = 0x46 // %PDF
        }
        val cleanRep = SentinelFileHeuristicScanner.inspectSampleBytes("notes.pdf", cleanPdf)
        assertEquals("PDF_DOC", cleanRep.detectedMagic)
        assertEquals(ThreatLevel.SAFE, cleanRep.level)

        // Phishing URL check
        val badUrl = SentinelFileHeuristicScanner.scanUrl("https://xn--pypal-4ve.tk/verify/login-account-suspended")
        assertEquals(ThreatLevel.HIGH_RISK, badUrl.level)
        val okUrl = SentinelFileHeuristicScanner.scanUrl("https://developer.android.com/jetpack")
        assertEquals(ThreatLevel.SAFE, okUrl.level)
    }

    @Test
    fun clipboardGuardDetectsSensitiveSecrets() {
        assertTrue(SentinelClipboardGuard.inspectText("0x742d35Cc6634C0532925a3b844Bc454e4438f44e").isSensitive)
        assertTrue(SentinelClipboardGuard.inspectText("ghp_1234567890abcdefghij12345").isSensitive)
        assertTrue(SentinelClipboardGuard.inspectText("849201").isSensitive)
        assertFalse(SentinelClipboardGuard.inspectText("meeting tomorrow at room 4").isSensitive)
    }

    @Test
    fun lanGuardDetectsArpSpoofingDuplicateMac() {
        val spoofedLines = listOf(
            "IP address       HW type     Flags       HW address            Mask     Device",
            "192.168.1.1      0x1         0x2         aa:bb:cc:dd:ee:01     *        wlan0",
            "192.168.1.44     0x1         0x2         aa:bb:cc:dd:ee:01     *        wlan0",
            "192.168.1.50     0x1         0x2         11:22:33:44:55:66     *        wlan0"
        )
        val entries = SentinelLanGuard.parseArpLines(spoofedLines)
        assertEquals(3, entries.size)
        val dupes = SentinelLanGuard.detectArpSpoofing(entries)
        assertEquals(1, dupes.size)
        assertTrue(dupes.containsKey("aa:bb:cc:dd:ee:01"))
    }

    @Test
    fun crossPlatformHardeningChecklistCoversAllPlatforms() {
        val platforms = SentinelPermissionAuditor.crossPlatformChecklist().map { it.platform }.toSet()
        assertTrue(platforms.contains("iOS"))
        assertTrue(platforms.contains("Windows"))
        assertTrue(platforms.contains("macOS"))
        assertTrue(platforms.contains("Linux"))
    }
}
