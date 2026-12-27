package com.omnishield.xdr.bridge

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OmniShieldBlocklistParserTest {

    @Test
    fun parsesHostsAdblockAndPlainDomainsSafely() {
        val sample = """
            # Comment line
            127.0.0.1 localhost
            0.0.0.0 0.0.0.0
            0.0.0.0 malware.example.com # inline note
            127.0.0.1 tracker.badsite.org
            ||ads.double.net^
            plain-phish.test
            @@||allow.example.com^
            [Adblock Plus 2.0]
            invalid line with spaces
            192.168.1.1
            router.local
        """.trimIndent()

        val parsed = OmniShieldBlocklistParser.parseText(sample)
        assertEquals(
            setOf("malware.example.com", "tracker.badsite.org", "ads.double.net", "plain-phish.test"),
            parsed
        )
    }

    @Test
    fun enforcesMaxEntriesCap() {
        val lines = (1..50).asSequence().map { "0.0.0.0 host$it.example.com" }
        val parsed = OmniShieldBlocklistParser.parseLines(lines, maxEntries = 10)
        assertEquals(10, parsed.size)
    }

    @Test
    fun matchesExactAndParentSubdomainsOnly() {
        val blocked = setOf("bad.example", "tracker.org")
        assertTrue(OmniShieldBlocklistParser.matchesDomain("bad.example", blocked))
        assertTrue(OmniShieldBlocklistParser.matchesDomain("sub.deep.bad.example", blocked))
        assertTrue(OmniShieldBlocklistParser.matchesDomain("TRACKER.ORG.", blocked))
        assertFalse(OmniShieldBlocklistParser.matchesDomain("notbad.example", blocked))
        assertFalse(OmniShieldBlocklistParser.matchesDomain("safe.google.com", blocked))
    }

    @Test
    fun publicFeedsUseHttpsOnly() {
        assertTrue(OmniShieldBlocklistParser.PUBLIC_FEEDS.isNotEmpty())
        assertTrue(OmniShieldBlocklistParser.PUBLIC_FEEDS.all { it.url.startsWith("https://") })
    }
}
