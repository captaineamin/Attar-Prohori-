package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.campus.CampusControlRegistry
import com.example.campus.CampusExtendedPolicies
import com.example.campus.InstitutionDoc
import com.example.campus.InstitutionPolicyEngine
import com.example.data.local.GuardPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampusExtendedPoliciesTest {

    @Test
    fun extendedPolicies_mapAndJsonRoundTrip_preservesFields() {
        val original = CampusExtendedPolicies(
            dnsGuardForced = true,
            dnsPreset = "CLOUDFLARE_FAMILY",
            nightCurfewForced = true,
            focusModeForced = true,
            studyTargetMinutes = 180,
            mindfulLoopForced = true,
            focusDigestForced = true,
            strictAntiUninstallForced = true,
            strictSplitFloatingForced = true,
            offlineShieldForced = true,
            readingRoomEnabled = false,
            hopeCenterEnabled = false,
            apicInsightsEnabled = true,
            smartAlarmForced = true,
            soldierPrayerForced = true
        )

        val fromMap = CampusExtendedPolicies.fromMap(original.toFirestoreMap())
        assertEquals(original, fromMap)

        val fromJson = CampusExtendedPolicies.fromJsonString(original.toJsonString())
        assertEquals(original, fromJson)
    }

    @Test
    fun extendedPolicies_clampsStudyTargetAndRejectsInvalidDnsPreset() {
        val low = CampusExtendedPolicies.fromMap(
            mapOf("studyTargetMinutes" to -10, "dnsPreset" to "UNKNOWN_DNS")
        )
        assertEquals(0, low.studyTargetMinutes)
        assertEquals("ADGUARD_FAMILY", low.dnsPreset)

        val high = CampusExtendedPolicies.fromMap(
            mapOf("studyTargetMinutes" to 999, "dnsPreset" to "")
        )
        assertEquals(480, high.studyTargetMinutes)
        assertEquals("ADGUARD_FAMILY", high.dnsPreset)

        val malformed = CampusExtendedPolicies.fromJsonString("{not valid json")
        assertEquals(CampusExtendedPolicies(), malformed)
    }

    @Test
    fun mergeEffectivePolicy_propagatesExtendedPoliciesFromInstitution() {
        val inst = InstitutionDoc(
            instId = "inst_1",
            name = "Test Madrasa",
            extendedPolicies = mapOf(
                "dnsGuardForced" to true,
                "dnsPreset" to "OPENDNS_FAMILY",
                "studyTargetMinutes" to 120,
                "soldierPrayerForced" to true
            )
        )
        val merged = InstitutionPolicyEngine.mergeEffectivePolicy(inst, null, null)
        assertTrue(merged.extendedPolicies.dnsGuardForced)
        assertEquals("OPENDNS_FAMILY", merged.extendedPolicies.dnsPreset)
        assertEquals(120, merged.extendedPolicies.studyTargetMinutes)
        assertTrue(merged.extendedPolicies.soldierPrayerForced)
    }

    @Test
    fun campusControlRegistry_hidesPhoneOnlyModulesOnWideScreens() {
        val phoneModules = CampusControlRegistry.modulesForFormFactor(isWideDesktopOrTablet = false)
        val wideModules = CampusControlRegistry.modulesForFormFactor(isWideDesktopOrTablet = true)

        val phoneRoutes = phoneModules.map { it.route }
        val wideRoutes = wideModules.map { it.route }

        assertEquals(21, phoneRoutes.size)
        assertEquals(phoneRoutes.size, phoneRoutes.distinct().size)

        assertTrue(phoneRoutes.containsAll(listOf("alarm", "soldier", "prayer_silence")))
        assertFalse(wideRoutes.contains("alarm"))
        assertFalse(wideRoutes.contains("soldier"))
        assertFalse(wideRoutes.contains("prayer_silence"))
        assertEquals(18, wideRoutes.size)
    }

    @Test
    fun guardPreferences_applyCampusPolicySnapshot_persistsAndEnforcesExtendedFlags() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        try {
            val ext = CampusExtendedPolicies(
                dnsGuardForced = true,
                dnsPreset = "CLEANBROWSING_FAMILY",
                nightCurfewForced = true,
                mindfulLoopForced = true,
                strictAntiUninstallForced = true,
                strictSplitFloatingForced = true,
                offlineShieldForced = true,
                studyTargetMinutes = 90,
                smartAlarmForced = true,
                soldierPrayerForced = true
            )

            prefs.applyCampusPolicySnapshot(
                instId = "inst_test",
                instName = "Attar Campus",
                instType = "SCHOOL",
                classId = "cls_1",
                className = "Grade 10",
                rollNumber = "101",
                protectionLocked = true,
                adultBlockForced = true,
                reelsBlockForced = true,
                youtubeStudyForced = true,
                examLockActive = false,
                examLockUntilMillis = 0L,
                examLockLabel = "",
                scheduleEnabled = false,
                scheduleStartMinute = 540,
                scheduleEndMinute = 840,
                scheduleDays = setOf(1, 2, 3, 4, 5),
                dailyLimitMinutes = 60,
                blockedDomains = setOf("example.com"),
                blockedPackages = setOf("com.zhiliaoapp.musically"),
                individualPaused = false,
                approvedExceptionUntilMillis = 0L,
                lastNoticeTitle = "Welcome",
                lastNoticeMessage = "Stay focused",
                extendedPolicies = ext
            )

            val state = prefs.settingsFlow.first()
            assertEquals(ext, state.parsedCampusExtendedPolicies())
            assertTrue(state.nightCurfewEnabled)
            assertTrue(state.mindfulLoopEnabled)
            assertTrue(state.strictBlockUninstall)
            assertTrue(state.strictBlockSplitScreen)
            assertTrue(state.strictBlockFloatingWindow)
            assertTrue(state.localVpnEnabled)

            prefs.clearCampusMode()
            val cleared = prefs.settingsFlow.first()
            assertEquals("", cleared.campusExtendedPoliciesJson)
            assertEquals(CampusExtendedPolicies(), cleared.parsedCampusExtendedPolicies())
        } finally {
            prefs.clearCampusMode()
        }
    }
}
