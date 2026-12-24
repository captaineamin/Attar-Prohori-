package com.example

import com.example.engine.MindfulLoopGuardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class MindfulLoopGuardEngineTest {

    private fun utcMillis(hour: Int, minute: Int = 0): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.MAY, 10, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    @Test
    fun emptyWindowEvaluatesLevel1Normal() {
        val now = utcMillis(14, 0)
        val eval = MindfulLoopGuardEngine.evaluate(
            window = MindfulLoopGuardEngine.BehaviorWindow(),
            nowMillis = now,
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertEquals(0, eval.riskScore)
        assertEquals(MindfulLoopGuardEngine.InterventionTier.CALM, eval.tier)
        assertEquals(1, eval.tier.level)
        assertEquals(0, eval.pickupsLast10Min)
    }

    @Test
    fun compulsivePickupsSameAppLoopsAndContinuousUsageTriggerHighRiskOrCritical() {
        var now = utcMillis(14, 0)
        var w = MindfulLoopGuardEngine.BehaviorWindow()

        repeat(5) { idx ->
            val pickupRes = MindfulLoopGuardEngine.recordPickup(w, now)
            assertTrue("Expected unprompted check with no notification", pickupRes.second)
            w = pickupRes.first
            w = MindfulLoopGuardEngine.recordAppSwitch(w, if (idx % 2 == 0) "com.instagram.android" else "com.google.android.youtube", now + 2_000L)
            w = MindfulLoopGuardEngine.recordAppSwitch(w, if (idx % 2 == 0) "com.google.android.youtube" else "com.instagram.android", now + 5_000L)
            val offResult = MindfulLoopGuardEngine.recordScreenOff(w, now + 9_000L)
            assertTrue("Expected ghost check for 9s session", offResult.second)
            w = offResult.first
            now += 20_000L
        }
        w = MindfulLoopGuardEngine.recordPickup(w, now).first
        w = MindfulLoopGuardEngine.recordAppSwitch(w, "com.instagram.android", now + 1_000L)
        repeat(14) { i ->
            w = MindfulLoopGuardEngine.recordInteraction(w, isScroll = i % 2 == 0, now + 1_500L + i * 350L)
        }
        now += 7_000L

        val eval = MindfulLoopGuardEngine.evaluate(
            window = w,
            nowMillis = now,
            sensitivity = MindfulLoopGuardEngine.Sensitivity.BALANCED,
            lateNightBoostEnabled = false,
            currentPackageName = "com.instagram.android",
            timeZone = TimeZone.getTimeZone("UTC")
        )

        assertTrue("Expected risk >= 50 (Level 3+), got ${eval.riskScore}", eval.riskScore >= 50)
        assertTrue("Expected tier level >= 3, got ${eval.tier}", eval.tier.level >= 3)
        assertTrue(eval.noNotifChecksLast30Min >= 5)
        assertTrue(eval.maxSameAppOpens5Min >= 3)
        assertTrue(eval.pingPongLoopsLast5Min >= 2)
    }

    @Test
    fun notificationPreventsUnpromptedCompulsiveTag() {
        val now = utcMillis(11, 0)
        var w = MindfulLoopGuardEngine.BehaviorWindow()
        w = MindfulLoopGuardEngine.recordNotificationReceived(w, now)
        val res = MindfulLoopGuardEngine.recordPickup(w, now + 20_000L)
        assertFalse("Unlock within 90s of real notification should not count as unprompted check", res.second)
    }

    @Test
    fun longRestDecaysRiskAndEssentialProductiveAppsAvoidFalsePositives() {
        var now = utcMillis(15, 0)
        var w = MindfulLoopGuardEngine.BehaviorWindow()
        repeat(5) {
            w = MindfulLoopGuardEngine.recordPickup(w, now).first
            w = MindfulLoopGuardEngine.recordScreenOff(w, now + 8_000L).first
            now += 18_000L
        }
        val tz = TimeZone.getTimeZone("UTC")
        val peak = MindfulLoopGuardEngine.evaluate(w, now, currentPackageName = "com.instagram.android", timeZone = tz)
        val onQuranApp = MindfulLoopGuardEngine.evaluate(w, now, currentPackageName = "com.example.quranreader", timeZone = tz)
        val rested = MindfulLoopGuardEngine.evaluate(w, now + 20L * 60_000L, currentPackageName = "com.instagram.android", timeZone = tz)

        assertTrue("Productive app (${onQuranApp.riskScore}) must stay much lower than social (${peak.riskScore})", onQuranApp.riskScore < peak.riskScore)
        assertTrue("Rest decay must lower risk score (${peak.riskScore} -> ${rested.riskScore})", rested.riskScore < peak.riskScore)
        assertTrue(rested.restDecayFactor < 0.5f)
    }

    @Test
    fun habitLearningSmartCooldownEscalationAndSelfControlScoreWork() {
        val hist = MutableList(24) { 0 }
        hist[22] = 10
        hist[14] = 2
        val insight = MindfulLoopGuardEngine.analyzeHabitProfile(hist)
        assertEquals(22, insight.peakHourOfDay)
        val boostAtPeak = MindfulLoopGuardEngine.habitLearnedMultiplier(utcMillis(22, 15), hist, TimeZone.getTimeZone("UTC"))
        val boostOffPeak = MindfulLoopGuardEngine.habitLearnedMultiplier(utcMillis(14, 15), hist, TimeZone.getTimeZone("UTC"))
        assertTrue(boostAtPeak > boostOffPeak)

        // Smart cooldown escalates then recovers after 45+ minutes calm
        var now = utcMillis(16, 0)
        var w = MindfulLoopGuardEngine.BehaviorWindow()
        w = MindfulLoopGuardEngine.recordInterventionTriggered(w, now)
        assertEquals(2, MindfulLoopGuardEngine.computeSmartCooldownMinutes(2, w.escalationLevel))
        w = MindfulLoopGuardEngine.recordInterventionTriggered(w, now + 10L * 60_000L)
        w = MindfulLoopGuardEngine.recordInterventionTriggered(w, now + 20L * 60_000L)
        assertEquals(5, MindfulLoopGuardEngine.computeSmartCooldownMinutes(2, w.escalationLevel))
        w = MindfulLoopGuardEngine.pruneWindow(w, now + 70L * 60_000L)
        assertEquals(1, w.escalationLevel)

        // Self-control score rewards resisting impulses
        val highControl = MindfulLoopGuardEngine.computeSelfControlScore(triggeredImpulses = 5, resistedImpulses = 5, ghostChecks = 0)
        val lowControl = MindfulLoopGuardEngine.computeSelfControlScore(triggeredImpulses = 5, resistedImpulses = 0, ghostChecks = 8)
        assertTrue(highControl > lowControl)
    }

    @Test
    fun emergencyAndSystemPackagesAreAlwaysExempt() {
        assertTrue(MindfulLoopGuardEngine.isAlwaysExemptPackage("com.android.dialer", "com.example.attar"))
        assertTrue(MindfulLoopGuardEngine.isAlwaysExemptPackage("com.google.android.apps.maps", "com.example.attar"))
        assertTrue(MindfulLoopGuardEngine.isAlwaysExemptPackage("com.android.settings", "com.example.attar"))
        assertTrue(MindfulLoopGuardEngine.isAlwaysExemptPackage("com.example.attar", "com.example.attar"))
        assertFalse(MindfulLoopGuardEngine.isAlwaysExemptPackage("com.instagram.android", "com.example.attar"))
        assertFalse(MindfulLoopGuardEngine.isAlwaysExemptPackage("com.facebook.katana", "com.example.attar"))
    }
}
