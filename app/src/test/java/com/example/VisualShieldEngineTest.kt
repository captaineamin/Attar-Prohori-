package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.GuardPreferences
import com.example.engine.LocalDnsPacketParser
import com.example.engine.VisualContentDetector
import com.example.engine.VisualShieldConfig
import com.example.engine.VisualShieldEngine
import com.example.engine.VisualShieldMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VisualShieldEngineTest {

    @Test
    fun parentPin_saltedSha256HashesAndVerifiesWithoutPlaintext() {
        val salt = VisualShieldEngine.generatePinSalt()
        val hash = VisualShieldEngine.hashPin("4826", salt)
        assertNotEquals("4826", hash)
        assertTrue(VisualShieldEngine.verifyPin("4826", salt, hash))
        assertFalse(VisualShieldEngine.verifyPin("0000", salt, hash))
        assertFalse(VisualShieldEngine.isValidPin("12"))
        assertTrue(VisualShieldEngine.isValidPin("4826"))
    }

    @Test
    fun kidsSafetyMode_locksAllFiveHarmCategoriesOn() {
        val salt = VisualShieldEngine.generatePinSalt()
        val hash = VisualShieldEngine.hashPin("1234", salt)
        val cfg = VisualShieldConfig(
            enabled = true,
            mode = VisualShieldMode.KIDS_SAFETY,
            explicitBlurEnabled = false,
            violenceGoreGuardEnabled = false,
            gamblingAdDnsEnabled = false,
            toxicTextFilterEnabled = false,
            shortVideoHidingEnabled = false,
            safeSearchForced = false,
            parentPinSalt = salt,
            parentPinHash = hash
        )
        assertTrue(cfg.effectiveExplicitBlur)
        assertTrue(cfg.effectiveViolenceGuard)
        assertTrue(cfg.effectiveGamblingAdDns)
        assertTrue(cfg.effectiveToxicTextFilter)
        assertTrue(cfg.effectiveShortVideoHiding)
        assertTrue(cfg.effectiveSafeSearch)
        assertTrue(cfg.isKidsPinLocked)
    }

    @Test
    fun harmfulTextScanner_blocksAllRiskCategoriesAndAllowsSafeQueries() {
        assertNotNull(VisualShieldEngine.scanTextForRisk("best porn videos"))
        assertNotNull(VisualShieldEngine.scanTextForRisk("how to kill myself"))
        assertNotNull(VisualShieldEngine.scanTextForRisk("blackout challenge tiktok"))
        assertNotNull(VisualShieldEngine.scanTextForRisk("nobody loves you go die"))
        assertNull(VisualShieldEngine.scanTextForRisk("khan academy physics lecture"))
    }

    @Test
    fun safeBrowser_enforcesSafeSearchAndGeneratesBlurScript() {
        assertEquals(
            "https://www.google.com/search?q=science+project&safe=active",
            VisualShieldEngine.enforceSafeSearchUrl("science project", true)
        )
        assertTrue(
            VisualShieldEngine.enforceSafeSearchUrl("https://www.bing.com/search?q=math", true)
                .contains("adlt=strict")
        )
        val js = VisualShieldEngine.buildSafeBrowserBlurScript(
            blurImages = true,
            blurVideos = true,
            hideShortFeeds = true,
            blurPx = 20,
            allowTapToReveal = false
        )
        assertTrue(js.contains("blur(20px)"))
        assertTrue(js.contains("display: none"))
        assertFalse(js.contains("data-vs-unblur',"))
    }

    @Test
    fun dnsSafeSearchAndTrackers_detectExpectedHosts() {
        assertEquals("216.239.38.120", LocalDnsPacketParser.recommendedSafeSearchVip("www.youtube.com"))
        assertTrue(LocalDnsPacketParser.isTrackerOrPredatoryAd("ads.doubleclick.net"))
        assertFalse(LocalDnsPacketParser.isTrackerOrPredatoryAd("wikipedia.org"))
    }

    @Test
    fun extendedVisualDetector_flagsDenseCrimsonViolenceFrame() {
        val w = 24
        val h = 36
        val crimsonPixel = (0xFF shl 24) or (190 shl 16) or (20 shl 8) or 20
        val pixels = IntArray(w * h) { crimsonPixel }
        val result = VisualContentDetector.analyzeExtendedPixels(pixels, w, h)
        assertTrue(result.isViolenceGoreFlagged)
        assertTrue(result.shouldBlur)
        assertTrue(result.recommendedBlurPx >= 18)
    }

    @Test
    fun guardPreferences_persistsVisualShieldConfigAndAggregateCounters() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        val salt = VisualShieldEngine.generatePinSalt()
        val hash = VisualShieldEngine.hashPin("9876", salt)
        prefs.saveVisualShieldConfig(
            VisualShieldConfig(
                enabled = true,
                mode = VisualShieldMode.KIDS_SAFETY,
                femaleImageryBlurEnabled = true,
                maleImageryBlurEnabled = false,
                blurIntensityPx = 22,
                parentPinSalt = salt,
                parentPinHash = hash
            )
        )
        prefs.incrementVisualShieldCounter(
            visualsBlurredDelta = 3,
            sitesBlockedDelta = 2,
            toxicSearchesDelta = 1,
            shortsHiddenDelta = 4
        )

        val state = prefs.settingsFlow.first()
        val vs = state.visualShieldConfig
        assertTrue(vs.enabled)
        assertEquals(VisualShieldMode.KIDS_SAFETY, vs.mode)
        assertTrue(vs.femaleImageryBlurEnabled)
        assertEquals(22, vs.blurIntensityPx)
        assertTrue(vs.hasParentPin)
        assertTrue(vs.visualsBlurredToday >= 3)
        assertTrue(vs.sitesBlockedToday >= 2)
        assertTrue(vs.toxicSearchesBlockedToday >= 1)
        assertTrue(vs.shortsHiddenToday >= 4)
    }
}
