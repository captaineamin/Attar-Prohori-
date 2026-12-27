package com.soldier.omnishield.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OmniShieldCoreTests {

    @Test
    fun sha256MatchesFips180TestVectors() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            Sha256MalwareAnalyzer.sha256Hex("")
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Sha256MalwareAnalyzer.sha256Hex("abc")
        )
        val multiBlock = "abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"
        assertEquals(
            "248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1",
            Sha256MalwareAnalyzer.sha256Hex(multiBlock)
        )
    }

    @Test
    fun fileAnalyzerDetectsDoubleExtensionsAndRealHashMatches() {
        val spoof = Sha256MalwareAnalyzer.analyzeFile(
            fileName = "invoice.pdf.exe",
            sizeBytes = 12345L,
            sha256Hex = "0".repeat(64)
        )
        assertEquals(Sha256MalwareAnalyzer.FileVerdict.MALICIOUS, spoof.verdict)

        val apk = Sha256MalwareAnalyzer.analyzeFile(
            fileName = "app-update.apk",
            sizeBytes = 2048L,
            sha256Hex = "1".repeat(64)
        )
        assertEquals(Sha256MalwareAnalyzer.FileVerdict.SUSPICIOUS, apk.verdict)

        val knownBad = Sha256MalwareAnalyzer.sha256Hex("bad-binary")
        val hashHit = Sha256MalwareAnalyzer.analyzeFile(
            fileName = "readme.txt",
            sizeBytes = 10L,
            sha256Hex = knownBad,
            knownMaliciousHashes = setOf(knownBad)
        )
        assertEquals(Sha256MalwareAnalyzer.FileVerdict.MALICIOUS, hashHit.verdict)

        val clean = Sha256MalwareAnalyzer.analyzeFile(
            fileName = "notes.txt",
            sizeBytes = 42L,
            sha256Hex = "2".repeat(64)
        )
        assertEquals(Sha256MalwareAnalyzer.FileVerdict.CLEAN, clean.verdict)
    }

    @Test
    fun antiPhishingEngineCatchesPunycodeTyposquattingAndProtectsOfficialBrands() {
        assertEquals(AntiPhishingEngine.PhishingRiskLevel.SAFE, AntiPhishingEngine.analyzeDomain("google.com").level)
        assertEquals(AntiPhishingEngine.PhishingRiskLevel.SAFE, AntiPhishingEngine.analyzeDomain("api.bkash.com").level)

        val typo = AntiPhishingEngine.analyzeDomain("paypa1.com")
        assertTrue(typo.shouldBlock, "Expected paypa1.com to be flagged HIGH_RISK")

        val spoofTld = AntiPhishingEngine.analyzeDomain("bkash-login.top")
        assertTrue(spoofTld.shouldBlock, "Expected bkash-login.top to be flagged HIGH_RISK")

        val punycode = AntiPhishingEngine.analyzeDomain("xn--pypal-4ve.com")
        assertTrue(punycode.shouldBlock, "Expected punycode spoof to be flagged HIGH_RISK")

        val ipHit = AntiPhishingEngine.analyzeDomain("198.51.100.77", blockedIps = setOf("198.51.100.77"))
        assertTrue(ipHit.shouldBlock)
    }

    @Test
    fun ransomwareCanarySpecDetectsIntactModifiedAndMissingFiles() {
        val intactMap = RansomwareCanarySpec.CANARY_FILES.associate {
            it.fileName to RansomwareCanarySpec.expectedSha256(it)
        }
        val intact = RansomwareCanarySpec.evaluate(intactMap)
        assertEquals(RansomwareCanarySpec.CanaryStatus.INTACT, intact.status)
        assertFalse(intact.triggerAlertAndKillSwitch)

        val modifiedMap = intactMap.toMutableMap().apply {
            this[RansomwareCanarySpec.CANARY_FILES.first().fileName] = "deadbeef".repeat(8)
        }
        val modified = RansomwareCanarySpec.evaluate(modifiedMap)
        assertEquals(RansomwareCanarySpec.CanaryStatus.MODIFIED, modified.status)
        assertTrue(modified.triggerAlertAndKillSwitch)

        val missingMap: MutableMap<String, String?> = HashMap(intactMap)
        missingMap[RansomwareCanarySpec.CANARY_FILES.first().fileName] = null
        val missing = RansomwareCanarySpec.evaluate(missingMap)
        assertEquals(RansomwareCanarySpec.CanaryStatus.MISSING, missing.status)
        assertTrue(missing.triggerAlertAndKillSwitch)
    }
}
