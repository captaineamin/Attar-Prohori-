package com.example

import com.attarprohori.shared.RecurringBlockSchedule
import com.attarprohori.shared.ScheduleAppGroup
import com.attarprohori.shared.WebsiteCategoryCatalog
import com.example.data.local.EmergencyCodeCodec
import com.example.data.local.RecurringScheduleCodec
import com.example.engine.EmergencyCodeEngine
import com.example.engine.LocalDnsPacketParser
import com.example.engine.VisualShieldConfig
import com.example.engine.VisualShieldEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CompetitorGapFeaturesTest {

    @Test
    fun emergencyCodeEngineGeneratesSaltedHashesAndAllowsOneTimeRedeem() {
        val batch = EmergencyCodeEngine.generateBatch(count = 3, nowMillis = 1_700_000_000_000L)
        assertEquals(3, batch.size)

        val records = batch.map { it.record }
        val firstPlain = batch[0].plaintextOnce
        val encoded = EmergencyCodeCodec.encode(records)

        // Plaintext codes must NEVER appear in serialized storage
        batch.forEach { generated ->
            assertFalse("Plaintext leaked into storage!", encoded.contains(generated.plaintextOnce))
            assertEquals(6, generated.plaintextOnce.length)
        }

        // Different salts produce different hashes even for identical code inputs
        val h1 = EmergencyCodeEngine.hashCodeValue("123456", "saltA")
        val h2 = EmergencyCodeEngine.hashCodeValue("123456", "saltB")
        assertNotEquals(h1, h2)

        // Round-trip codec + one-time consume
        val decoded = EmergencyCodeCodec.decode(encoded)
        val matchedId = EmergencyCodeEngine.findMatchingUnusedCodeId(firstPlain, decoded)
        assertNotNull(matchedId)
        assertEquals(batch[0].record.id, matchedId)

        val afterUse = EmergencyCodeEngine.markUsed(decoded, matchedId!!, nowMillis = 1_700_000_005_000L)
        assertNull(EmergencyCodeEngine.findMatchingUnusedCodeId(firstPlain, afterUse))
        assertNull(EmergencyCodeEngine.findMatchingUnusedCodeId("000000", afterUse))
    }

    @Test
    fun recurringScheduleCodecRoundTripsOvernightAndGroupSettings() {
        val schedules = listOf(
            RecurringBlockSchedule.defaultDeepSleep().copy(enabled = true),
            RecurringBlockSchedule(
                id = "study_morning",
                name = "Morning Study",
                startMinuteOfDay = 8 * 60,
                endMinuteOfDay = 11 * 60 + 30,
                daysOfWeek = setOf(1, 2, 3, 4, 5),
                appGroup = ScheduleAppGroup.GAMING,
                enabled = true
            )
        )
        val json = RecurringScheduleCodec.encode(schedules)
        val restored = RecurringScheduleCodec.decode(json)
        assertEquals(2, restored.size)
        assertEquals("Deep Sleep", restored[0].name)
        assertTrue(restored[0].isOvernight)
        assertEquals(ScheduleAppGroup.SOCIAL_MEDIA, restored[0].appGroup)
        assertEquals("Weekdays", restored[1].daysSummary)
        assertEquals(ScheduleAppGroup.GAMING, restored[1].appGroup)
        assertTrue(restored[1].isActiveAt(dayOfWeekZeroSun = 3, minuteOfDay = 9 * 60))
        assertFalse(restored[1].isActiveAt(dayOfWeekZeroSun = 0, minuteOfDay = 9 * 60))
    }

    @Test
    fun websiteCategoriesBlockDomainsInLocalDnsParser() {
        val blockedMeta = WebsiteCategoryCatalog.expandDomainsForCategories(setOf("meta"))
        assertTrue(
            LocalDnsPacketParser.shouldBlockDomain(
                domain = "www.facebook.com",
                blockAdult = false,
                blockGambling = false,
                customDomains = blockedMeta,
                allowlistMode = false,
                allowedWebsites = emptySet()
            )
        )
        assertFalse(
            LocalDnsPacketParser.shouldBlockDomain(
                domain = "wikipedia.org",
                blockAdult = false,
                blockGambling = false,
                customDomains = blockedMeta,
                allowlistMode = false,
                allowedWebsites = emptySet()
            )
        )
    }

    @Test
    fun visualShieldMosaicBlurConfigGeneratesPixelateScript() {
        val cfg = VisualShieldConfig(
            enabled = true,
            blurIntensityPx = 20,
            mosaicPixelateEnabled = true
        )
        val script = VisualShieldEngine.buildSafeBrowserBlurScript(
            blurImages = true,
            blurVideos = true,
            hideShortFeeds = true,
            blurPx = cfg.blurIntensityPx,
            allowTapToReveal = true,
            mosaicPixelate = cfg.mosaicPixelateEnabled
        )
        assertTrue(script.contains("attar-mosaic-filter"))
        assertTrue(script.contains("feComposite"))
        assertTrue(script.contains("pixelated"))
    }
}
