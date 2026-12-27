package com.soldier.omnishield.desktop

import com.omnishield.xdr.bridge.SecurityProfile
import com.soldier.omnishield.core.RansomwareCanarySpec
import com.soldier.omnishield.core.Sha256MalwareAnalyzer
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopSecurityModulesTest {

    @Test
    fun downloadsWatchdogQuarantinesDoubleExtensionSpoof() {
        val tempDownloads = Files.createTempDirectory("soldier_dl_")
        val tempQuarantine = Files.createTempDirectory("soldier_q_")
        try {
            val spoof = tempDownloads.resolve("receipt.pdf.exe")
            Files.writeString(spoof, "fake-payload")

            var alerted = false
            val watchdog = DesktopDownloadsWatchdog(
                downloadsDir = tempDownloads,
                quarantineDir = tempQuarantine,
                onAlert = { report, dest ->
                    alerted = report.verdict == Sha256MalwareAnalyzer.FileVerdict.MALICIOUS && dest != null
                }
            )
            val report = watchdog.inspectAndQuarantineIfMalicious(spoof)
            assertEquals(Sha256MalwareAnalyzer.FileVerdict.MALICIOUS, report.verdict)
            assertTrue(alerted)
            assertFalse(Files.exists(spoof), "Spoofed file should have been moved to quarantine")
        } finally {
            tempDownloads.toFile().deleteRecursively()
            tempQuarantine.toFile().deleteRecursively()
        }
    }

    @Test
    fun canaryGuardDetectsUnauthorizedModification() {
        val dir = Files.createTempDirectory("soldier_canary_")
        try {
            val guard = DesktopRansomwareCanaryGuard(listOf(dir))
            assertEquals(RansomwareCanarySpec.CanaryStatus.INTACT, guard.deploy().status)

            val first = dir.resolve(RansomwareCanarySpec.CANARY_FILES.first().fileName)
            Files.writeString(first, "ENCRYPTED_BY_RANSOMWARE")
            val audit = guard.audit()
            assertEquals(RansomwareCanarySpec.CanaryStatus.MODIFIED, audit.status)
            assertTrue(audit.triggerAlertAndKillSwitch)
        } finally {
            dir.toFile().deleteRecursively()
        }
    }

    @Test
    fun filteringProxyBlocksPhishingAndEmergencyLock() {
        var lock = false
        val proxy = DesktopFilteringProxy(
            profileProvider = { SecurityProfile.DEEP_WORK },
            blockedDomainsProvider = { setOf("evil-drop.org") },
            emergencyNetworkLockProvider = { lock }
        )
        assertTrue(proxy.evaluateHost("google.com", 443))
        assertFalse(proxy.evaluateHost("paypa1.com", 443))
        assertFalse(proxy.evaluateHost("sub.evil-drop.org", 443))
        assertFalse(proxy.evaluateHost("tiktok.com", 443))

        lock = true
        assertFalse(proxy.evaluateHost("google.com", 443))
    }
}
