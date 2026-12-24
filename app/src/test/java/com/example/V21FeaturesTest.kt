package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.WakeUpQrEngine
import com.example.alarm.WakeUpSessionGuard
import com.example.data.local.GuardPreferences
import com.example.data.local.GuardSettingsState
import com.example.parental.ParentalControlUiState
import com.example.parental.ParentalPinHelper
import com.example.parental.ParentalPolicyEvaluator
import com.example.protection.GuardPermissionsStatus
import com.example.protection.PrivateDnsHelper
import com.example.ui.screens.ParentalControlScreen
import com.example.ui.screens.ProtectionScreen
import com.example.ui.theme.HikmatixGuardTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V21FeaturesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `wake up session guard persists synchronously across context queries and clears on new trigger`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WakeUpSessionGuard.clearDismissalForNewTrigger(context)
        assertFalse(WakeUpSessionGuard.isRecentlyDismissed(context = context, alarmId = 101))

        WakeUpSessionGuard.markVerifiedDismissed(
            context = context,
            alarmId = 101,
            altAlarmId = 202
        )
        assertTrue(WakeUpSessionGuard.isRecentlyDismissed(context = context, alarmId = 101))
        assertTrue(WakeUpSessionGuard.isRecentlyDismissed(context = context, alarmId = 202))
        assertTrue(WakeUpSessionGuard.isRecentlyDismissed(context = context, alarmId = null))
        assertFalse(WakeUpSessionGuard.isRecentlyDismissed(context = context, alarmId = 303))

        // Verify persisted SharedPreferences mirror survives even if in-memory guard is cleared selectively
        val prefs = context.getSharedPreferences("wakeup_sync_guard", Context.MODE_PRIVATE)
        assertTrue(prefs.getBoolean("is_dismissed", false))

        WakeUpSessionGuard.clearDismissalForNewTrigger(context)
        assertFalse(prefs.getBoolean("is_dismissed", true))
        assertFalse(WakeUpSessionGuard.isRecentlyDismissed(context = context, alarmId = 101))
    }

    @Test
    fun `wake up qr engine decodes 180 and 270 rotated and inverted yuv frames`() {
        val size = 180
        val bmp = WakeUpQrEngine.generateQrBitmap(
            payload = WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD,
            sizePx = size
        )

        // 1) Inverted dark-mode display poster (180 degrees)
        val inverted180 = ByteArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val pixel = bmp.getPixel(x, y)
                // Invert black/white luminance
                val lum = if ((pixel and 0xFF) < 128) 235 else 16
                val rx = size - 1 - x
                val ry = size - 1 - y
                inverted180[ry * size + rx] = lum.toByte()
            }
        }
        val decodedInv = WakeUpQrEngine.decodeYuvFrame(inverted180, size, size, rotationDegrees = 180)
        assertNotNull("Expected inverted QR frame to decode", decodedInv)
        assertEquals(WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD, decodedInv)

        // 2) 270 degrees rotated normal polarity
        val rot270 = ByteArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val pixel = bmp.getPixel(x, y)
                val lum = if ((pixel and 0xFF) < 128) 16 else 235
                val rx = y
                val ry = size - 1 - x
                rot270[ry * size + rx] = lum.toByte()
            }
        }
        val decoded270 = WakeUpQrEngine.decodeYuvFrame(rot270, size, size, rotationDegrees = 90)
        assertNotNull("Expected 270-deg rotated QR frame to decode", decoded270)
        assertEquals(WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD, decoded270)
    }

    @Test
    fun `parental pin helper validates format hashes with salt and generates pairing code`() {
        assertFalse(ParentalPinHelper.isValidPinFormat("123"))
        assertFalse(ParentalPinHelper.isValidPinFormat("12ab"))
        assertFalse(ParentalPinHelper.isValidPinFormat("123456789"))
        assertTrue(ParentalPinHelper.isValidPinFormat("4829"))
        assertTrue(ParentalPinHelper.isValidPinFormat("12345678"))

        val salt = ParentalPinHelper.generateSalt()
        val hash = ParentalPinHelper.hashPin("4829", salt)
        assertTrue(hash.startsWith("pbkdf2"))
        assertTrue(ParentalPinHelper.isStoredHashFormat(hash))
        assertTrue(ParentalPinHelper.verifyPin("4829", hash, salt))
        assertFalse(ParentalPinHelper.verifyPin("9999", hash, salt))
        assertFalse(ParentalPinHelper.verifyPin("4829", hash, ""))

        // Verify backward compatibility with pre-upgrade 64-hex SHA-256 hashes
        val legacyHash = ParentalPinHelper.legacySha256Hash("4829", salt)
        assertEquals(64, legacyHash.length)
        assertTrue(ParentalPinHelper.isStoredHashFormat(legacyHash))
        assertTrue(ParentalPinHelper.verifyPin("4829", legacyHash, salt))
        assertFalse(ParentalPinHelper.verifyPin("0000", legacyHash, salt))

        val code = ParentalPinHelper.generatePairingCode()
        assertEquals(8, code.length)
        val allowedChars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        assertTrue(code.all { it in allowedChars })
    }

    @Test
    fun `parental policy evaluator handles midnight bedtime wrap and daily quota`() {
        val start = 21 * 60 + 30 // 9:30 PM
        val end = 6 * 60        // 6:00 AM

        assertTrue(ParentalPolicyEvaluator.isWithinBedtime(true, start, end, 22 * 60))
        assertTrue(ParentalPolicyEvaluator.isWithinBedtime(true, start, end, 23 * 60 + 59))
        assertTrue(ParentalPolicyEvaluator.isWithinBedtime(true, start, end, 0))
        assertTrue(ParentalPolicyEvaluator.isWithinBedtime(true, start, end, 5 * 60 + 59))
        assertFalse(ParentalPolicyEvaluator.isWithinBedtime(true, start, end, 6 * 60))
        assertFalse(ParentalPolicyEvaluator.isWithinBedtime(true, start, end, 14 * 60))
        assertFalse(ParentalPolicyEvaluator.isWithinBedtime(false, start, end, 23 * 60))

        assertFalse(ParentalPolicyEvaluator.isDailyLimitExceeded(dailyLimitMinutes = 0, todayUsageMinutes = 500))
        assertFalse(ParentalPolicyEvaluator.isDailyLimitExceeded(dailyLimitMinutes = 90, todayUsageMinutes = 89))
        assertTrue(ParentalPolicyEvaluator.isDailyLimitExceeded(dailyLimitMinutes = 90, todayUsageMinutes = 90))
    }

    @Test
    fun `child mode lock prevents disabling shields and adult blocking in guard preferences`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GuardPreferences(context)
        prefs.resetParentalControl()
        try {
            prefs.setParentalRole("CHILD")
            prefs.applyChildParentalPolicy(
                protectionLocked = true,
                forcedShield = true,
                forcedReelsBlock = true,
                forcedYouTubeStudy = false,
                instantLocked = false,
                dailyLimitMinutes = 90,
                bedtimeEnabled = true,
                bedtimeStartMinute = 21 * 60 + 30,
                bedtimeEndMinute = 6 * 60,
                blockedDomains = setOf("instagram.com", "https://www.tiktok.com/")
            )

            // Attempt to turn off shields as child user -> must stay ON
            prefs.setProtectionEnabled(false)
            prefs.setBlockAllAdultWebsites(false)
            prefs.setVisualDetectionEnabled(false)
            prefs.setAntiTamperEnabled(false)
            prefs.setReelsBlockEnabled(false)

            val snap = prefs.getSnapshot()
            assertTrue(snap.isChildModeActive)
            assertTrue(snap.isChildProtectionLocked)
            assertTrue(snap.effectiveProtectionEnabled)
            assertTrue(snap.effectiveBlockAllAdultWebsites)
            assertTrue(snap.effectiveAntiTamperEnabled)
            assertTrue(snap.effectiveReelsBlockEnabled)
            assertTrue(snap.childBlockedDomains.contains("instagram.com"))
            assertTrue(snap.childBlockedDomains.contains("tiktok.com"))
            assertEquals(90, snap.childDailyLimitMinutes)
        } finally {
            prefs.resetParentalControl()
            prefs.setReelsBlockEnabled(false)
        }
    }

    @Test
    fun `private dns helper validates AdGuard Family DNS hostnames`() {
        assertEquals("family.adguard-dns.com", PrivateDnsHelper.ADGUARD_FAMILY_HOSTNAME)
        assertTrue(PrivateDnsHelper.isKnownFamilyHostname("family.adguard-dns.com"))
        assertTrue(PrivateDnsHelper.isKnownFamilyHostname("dns-family.adguard.com"))
        assertFalse(PrivateDnsHelper.isKnownFamilyHostname("dns.google"))
    }

    @Test
    fun `parental control screen displays both parent and child cards and opens child pin setup`() {
        composeRule.setContent {
            HikmatixGuardTheme {
                ParentalControlScreen(
                    settings = GuardSettingsState(parentalRole = "NONE"),
                    uiState = ParentalControlUiState(signedInUid = "parent_123", signedInName = "Parent"),
                    onSelectParentMode = {},
                    onActivateChildMode = { _, _, _, _, _, _, _, _, _ -> },
                    onPairChildByCode = {},
                    onSelectChild = {},
                    onPushParentPolicy = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    onUnlinkChild = {},
                    onSwitchBackFromParent = {},
                    onVerifyChildPin = { false },
                    onLockChildSession = {},
                    onRegeneratePairingCode = {},
                    onUpdateLocalChildPolicy = { _, _, _, _, _, _, _, _, _ -> },
                    onExitChildModeWithPin = {},
                    onSyncChildTelemetryNow = {},
                    onClearMessages = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNodeWithTag("select_parent_mode_card").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("select_child_mode_card"))
        composeRule.onNodeWithTag("select_child_mode_card").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("child_mode_setup_button"))
        composeRule.onNodeWithTag("child_mode_setup_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("child_setup_pin_input").assertIsDisplayed()
        composeRule.onNodeWithTag("child_activate_button").assertIsDisplayed()
    }

    @Test
    fun `protection screen shows Private DNS AdGuard Family and Notification Batching controls`() {
        composeRule.setContent {
            HikmatixGuardTheme {
                ProtectionScreen(
                    settings = GuardSettingsState(),
                    ayahs = emptyList(),
                    activeFiveHourLocks = emptyList(),
                    recentEvents = emptyList(),
                    customFilterRules = emptyList(),
                    permissions = GuardPermissionsStatus(
                        accessibilityEnabled = true,
                        usageStatsGranted = true,
                        overlayGranted = true,
                        deviceAdminEnabled = true,
                        exactAlarmGranted = true,
                        privateDnsVerified = false,
                        notificationListenerEnabled = false
                    ),
                    initialSection = "permissions",
                    onToggleProtection = {},
                    onToggleVisualDetection = {},
                    onToggleBlur = {},
                    onToggleAntiTamper = {},
                    onToggleCustomFiveHourLock = {},
                    onAddCustomFilterRule = { _, _ -> },
                    onToggleCustomFilterRule = { _, _ -> },
                    onDeleteCustomFilterRule = {},
                    onRefreshPermissions = {},
                    onBack = {}
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("grant_notification_batching_button"))
        composeRule.onNodeWithTag("grant_notification_batching_button").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("copy_private_dns_button"))
        composeRule.onNodeWithTag("copy_private_dns_button").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("open_private_dns_settings_button"))
        composeRule.onNodeWithTag("open_private_dns_settings_button").assertIsDisplayed()
    }
}
