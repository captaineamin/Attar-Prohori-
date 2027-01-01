package com.example

import com.example.engine.MindfulLoopGuardEngine
import com.example.engine.YouTubeChannelSearchService
import com.example.engine.YouTubeGuardAction
import com.example.engine.YouTubeNodeSnapshot
import com.example.engine.YouTubeStudyGuardEngine
import com.example.intelligence.ApicControlLevel
import com.example.intelligence.ApicDecisionEngine
import com.example.intelligence.ApicRuntime
import com.example.intelligence.ApicTelemetryInput
import com.example.intelligence.DigitalGuardianEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class ApicSicYouTubeUpgradeTest {

    @Before
    fun setUp() {
        ApicRuntime.resetLocalState()
    }

    @Test
    fun apicRecognizesExpandedDistractingApps() {
        assertTrue(ApicDecisionEngine.isLikelyDistractingPackage("com.instagram.barcelona.threads"))
        assertTrue(ApicDecisionEngine.isLikelyDistractingPackage("com.viewlift.hoichoi"))
        assertTrue(ApicDecisionEngine.isLikelyDistractingPackage("com.roblox.client"))
        assertTrue(ApicDecisionEngine.isLikelyDistractingPackage("video.like.likee"))
        assertFalse(ApicDecisionEngine.isLikelyDistractingPackage("com.android.dialer"))
    }

    @Test
    fun acrMinimumDwellHoldsModerateLevelBeforeSteppingDown() {
        val baseTime = 1_700_000_000_000L
        val holdingResult = DigitalGuardianEngine.regulateLevel(
            rawCompositeRisk = 10f,
            confidence = 0.9f,
            sriReliefFactor = 1.0f,
            puaFactor = 1.0f,
            input = ApicTelemetryInput(
                nowMillis = baseTime + 20_000L,
                previousLevel = ApicControlLevel.MODERATE,
                previousLevelEnteredAtMillis = baseTime
            )
        )
        assertEquals(ApicControlLevel.MODERATE, holdingResult.nextLevel)
        assertTrue(holdingResult.hysteresisHeld)

        val releasedResult = DigitalGuardianEngine.regulateLevel(
            rawCompositeRisk = 10f,
            confidence = 0.9f,
            sriReliefFactor = 1.0f,
            puaFactor = 1.0f,
            input = ApicTelemetryInput(
                nowMillis = baseTime + 50_000L,
                previousLevel = ApicControlLevel.MODERATE,
                previousLevelEnteredAtMillis = baseTime
            )
        )
        assertEquals(ApicControlLevel.NORMAL, releasedResult.nextLevel)
        assertFalse(releasedResult.hysteresisHeld)
    }

    @Test
    fun emergencyBypassOverridesDwellInstantly() {
        val now = 1_700_000_000_000L
        val output = ApicDecisionEngine.evaluate(
            input = ApicTelemetryInput(
                nowMillis = now + 5_000L,
                packageName = "com.android.dialer",
                previousLevel = ApicControlLevel.STRICT,
                previousLevelEnteredAtMillis = now
            ),
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertTrue(output.emergencyOverrideActive)
        assertEquals(ApicControlLevel.NORMAL, output.controlLevel)
    }

    @Test
    fun apicRuntimeTracksNotificationRecencyAndRiskVelocity() {
        val t0 = 1_700_000_000_000L
        ApicRuntime.recordNotification("com.instagram.android", t0)
        assertTrue(ApicRuntime.wasNotificationRecent(t0 + 30_000L))
        assertFalse(ApicRuntime.wasNotificationRecent(t0 + 120_000L))

        // Low samples followed by high samples should classify velocity as RISING
        repeat(3) { idx ->
            ApicRuntime.evaluateNow(
                ApicTelemetryInput(
                    nowMillis = t0 + (idx * 2_000L),
                    packageName = "com.instagram.android",
                    unlocksLast10Min = 0,
                    sameAppLaunchesLast5Min = 0
                ),
                minDebounceMs = 0L
            )
        }
        repeat(3) { idx ->
            ApicRuntime.evaluateNow(
                ApicTelemetryInput(
                    nowMillis = t0 + 10_000L + (idx * 2_000L),
                    packageName = "com.instagram.android",
                    unlocksLast10Min = 12,
                    sameAppLaunchesLast5Min = 8,
                    rapidSwitchesLast10Min = 14,
                    continuousSessionMinutes = 35,
                    todayScreenMinutes = 300,
                    personalDailyLimitMinutes = 180
                ),
                minDebounceMs = 0L
            )
        }
        assertTrue(ApicRuntime.riskTrendFlow.value.size >= 6)
        assertEquals("RISING", ApicRuntime.riskVelocityFlow.value)
    }

    @Test
    fun mindfulLoopPreservesContinuousDistractingTimerAcrossKeyboardAndSystemUi() {
        val t0 = 1_700_000_000_000L
        var w = MindfulLoopGuardEngine.BehaviorWindow()
        w = MindfulLoopGuardEngine.recordAppSwitch(w, "com.instagram.android", t0)
        assertEquals("com.instagram.android", w.activeDistractingApp)
        assertEquals(t0, w.activeDistractingSinceMillis)

        // User opens keyboard / pulls down quick settings briefly
        w = MindfulLoopGuardEngine.recordAppSwitch(w, "com.google.android.inputmethod.latin", t0 + 60_000L)
        w = MindfulLoopGuardEngine.recordAppSwitch(w, "com.android.systemui", t0 + 90_000L)
        assertEquals("com.instagram.android", w.activeDistractingApp)
        assertEquals(t0, w.activeDistractingSinceMillis)

        // User genuinely switches to a productive study app -> timer resets
        w = MindfulLoopGuardEngine.recordAppSwitch(w, "org.khanacademy.android", t0 + 120_000L)
        assertEquals("", w.activeDistractingApp)
        assertEquals(0L, w.activeDistractingSinceMillis)
    }

    @Test
    fun youtubeNormalizationStripsBadgesAndIgnoresWatchUrls() {
        assertEquals("Khan Academy", YouTubeStudyGuardEngine.normalizeChannelInput("Khan Academy, Verified"))
        assertEquals("3Blue1Brown", YouTubeStudyGuardEngine.normalizeChannelInput("@3Blue1Brown (Official)"))
        assertEquals("10 Minute School", YouTubeStudyGuardEngine.normalizeChannelInput("10 Minute School ✓"))
        assertEquals("", YouTubeStudyGuardEngine.normalizeChannelInput("https://www.youtube.com/watch?v=abc123"))
        assertEquals("", YouTubeStudyGuardEngine.normalizeChannelInput("https://www.youtube.com/shorts/xyz789"))
    }

    @Test
    fun youtubeRuleTesterMatchesAllowedAndBlocksUnlisted() {
        val allowed = setOf("Khan Academy", "@3Blue1Brown", "10 Minute School")
        assertNotNull(YouTubeStudyGuardEngine.testChannelAllowed("Khan Academy, Verified", allowed))
        assertNotNull(YouTubeStudyGuardEngine.testChannelAllowed("@3blue1brown", allowed))
        assertNull(YouTubeStudyGuardEngine.testChannelAllowed("Random Comedy Clips", allowed))
    }

    @Test
    fun youtubeSessionTrackerHandlesClockRollbackSafely() {
        val tracker = YouTubeStudyGuardEngine.SessionTracker()
        val nodes = listOf(
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/player_collapse_button", contentDesc = "Minimize player"),
            YouTubeNodeSnapshot(viewId = "com.google.android.youtube:id/channel_name", text = "Disallowed Channel")
        )
        val first = tracker.evaluate(nodes, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 100_000L)
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, first.action)

        // Simulated backward clock jump should reset gracefully and still enforce
        val afterJump = tracker.evaluate(nodes, blockShorts = true, allowedChannels = setOf("Khan Academy"), nowMillis = 5_000L)
        assertEquals(YouTubeGuardAction.SILENT_BACK_OUT, afterJump.action)
    }

    @Test
    fun youtubeHtmlParserSupportsWebCommandMetadataHandleFallbackAndBundles() {
        val html = """
            "channelRenderer":{"title":{"simpleText":"Study With Me"},"navigationEndpoint":{"commandMetadata":{"webCommandMetadata":{"url":"/@StudyWithMeBD"}}},"subscriberCountText":{"simpleText":"400K subscribers"}}
        """.trimIndent()
        val parsed = YouTubeChannelSearchService.parseYouTubeHtmlChannels(html)
        assertEquals(1, parsed.size)
        assertEquals("Study With Me", parsed[0].title)
        assertEquals("@StudyWithMeBD", parsed[0].handleOrToken)

        assertTrue(YouTubeChannelSearchService.studyBundles.isNotEmpty())
        YouTubeChannelSearchService.studyBundles.forEach { (_, channels) ->
            assertTrue(channels.size >= 3)
        }
    }
}
