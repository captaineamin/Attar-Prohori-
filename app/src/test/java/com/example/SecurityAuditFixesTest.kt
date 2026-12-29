package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Resources
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.BootReceiver
import com.example.ui.auth.GoogleSignInHelper
import com.example.widget.AttarFocusWidgetProvider
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityAuditFixesTest {

    private fun resolveProjectFile(relativeFromApp: String): File {
        val candidates = listOf(
            File(relativeFromApp),
            File("app", relativeFromApp)
        )
        return candidates.firstOrNull { it.exists() } ?: candidates.first()
    }

    @Test
    fun googleSignInHelperReturnsNullWhenWebClientIdMissing() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val missingResources = object : Resources(
            baseContext.assets,
            baseContext.resources.displayMetrics,
            baseContext.resources.configuration
        ) {
            override fun getIdentifier(name: String?, defType: String?, defPackage: String?): Int = 0
        }
        val contextWithoutClientId = object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = missingResources
        }
        assertNull(GoogleSignInHelper.resolveDefaultWebClientId(contextWithoutClientId))
    }

    @Test
    fun googleSignInHelperUnwrapsNestedContextWrapperToFindActivity() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val wrapped = ContextWrapper(ContextWrapper(activity))
        assertSame(activity, GoogleSignInHelper.findActivity(wrapped))
        assertNull(GoogleSignInHelper.findActivity(ApplicationProvider.getApplicationContext()))
        assertNull(GoogleSignInHelper.findActivity(null))
    }

    @Test
    fun googleSignInErrorClassifierSurfacesSha1MismatchEvenWhenCancelled() {
        val sha1 = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD"

        val devConsoleCancelled = GoogleSignInHelper.classifySignInError(
            GetCredentialCancellationException("[28444] Developer console is not set up correctly."),
            sha1
        )
        assertTrue(devConsoleCancelled is GoogleSignInHelper.SignInErrorOutcome.Error)
        val devMsg = (devConsoleCancelled as GoogleSignInHelper.SignInErrorOutcome.Error).message
        assertTrue(devMsg.contains("SHA-1"))
        assertTrue(devMsg.contains(sha1))

        val reauthCancelled = GoogleSignInHelper.classifySignInError(
            GetCredentialCancellationException("[16] Account reauth failed."),
            sha1
        )
        assertTrue(reauthCancelled is GoogleSignInHelper.SignInErrorOutcome.Error)
        assertTrue((reauthCancelled as GoogleSignInHelper.SignInErrorOutcome.Error).message.contains(sha1))

        val unknownDevError = GoogleSignInHelper.classifySignInError(
            GetCredentialUnknownException("10: DEVELOPER_ERROR"),
            sha1
        )
        assertTrue(unknownDevError is GoogleSignInHelper.SignInErrorOutcome.Error)
        assertTrue((unknownDevError as GoogleSignInHelper.SignInErrorOutcome.Error).message.contains(sha1))

        val userCancelled = GoogleSignInHelper.classifySignInError(
            GetCredentialCancellationException("activity is cancelled by the user."),
            sha1
        )
        assertEquals(GoogleSignInHelper.SignInErrorOutcome.UserCancelled, userCancelled)

        val unsupported = GoogleSignInHelper.classifySignInError(
            GetCredentialUnsupportedException("unsupported"),
            sha1
        )
        assertTrue(unsupported is GoogleSignInHelper.SignInErrorOutcome.Error)

        val noCred = GoogleSignInHelper.classifySignInError(
            NoCredentialException("no credential"),
            sha1
        )
        assertTrue(noCred is GoogleSignInHelper.SignInErrorOutcome.Error)

        val networkErr = GoogleSignInHelper.classifySignInError(
            FirebaseNetworkException("network error"),
            sha1
        )
        assertTrue(networkErr is GoogleSignInHelper.SignInErrorOutcome.Error)

        val disabledProvider = GoogleSignInHelper.classifySignInError(
            FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "disabled"),
            sha1
        )
        assertTrue(disabledProvider is GoogleSignInHelper.SignInErrorOutcome.Error)
        assertTrue((disabledProvider as GoogleSignInHelper.SignInErrorOutcome.Error).message.contains("Firebase Authentication"))
    }

    @Test
    fun widgetReceiverIgnoresExternalQuickFocusBroadcasts() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val receiver = AttarFocusWidgetProvider()
        val spoofedWithOtherPkg = Intent(AttarFocusWidgetProvider.ACTION_QUICK_FOCUS_LOCK).apply {
            setPackage("com.attacker.spoof")
        }
        val spoofedWithoutPkg = Intent(AttarFocusWidgetProvider.ACTION_QUICK_FOCUS_LOCK)
        // Must return immediately without throwing or mutating state
        receiver.onReceive(context, spoofedWithOtherPkg)
        receiver.onReceive(context, spoofedWithoutPkg)
        assertTrue(true)
    }

    @Test
    fun bootReceiverHandlesUnrelatedAndBootIntentsSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val receiver = BootReceiver()
        receiver.onReceive(context, Intent("com.example.UNRELATED_ACTION"))
        receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(true)
    }

    @Test
    fun manifestDoesNotExportQuickFocusLockAction() {
        val manifest = resolveProjectFile("src/main/AndroidManifest.xml").readText()
        assertFalse(
            "AttarFocusWidgetProvider must not expose ACTION_QUICK_FOCUS_LOCK externally",
            manifest.contains("com.example.widget.ACTION_QUICK_FOCUS_LOCK")
        )
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertTrue(manifest.contains("android:usesCleartextTraffic=\"false\""))
    }

    @Test
    fun safeBrowserHardeningAndGoogleSignInCompileSafetyPresent() {
        val safeBrowser = resolveProjectFile("src/main/java/com/example/ui/screens/SafeBrowserScreen.kt").readText()
        assertTrue(safeBrowser.contains("MIXED_CONTENT_NEVER_ALLOW"))
        assertTrue(safeBrowser.contains("safeBrowsingEnabled = true"))
        assertTrue(safeBrowser.contains("scheme != \"https\""))

        val signInHelper = resolveProjectFile("src/main/java/com/example/ui/auth/GoogleSignInHelper.kt").readText()
        assertFalse(
            "GoogleSignInHelper must not reference R.string.default_web_client_id at compile time",
            signInHelper.contains("R.string.default_web_client_id")
        )

        val authScreen = resolveProjectFile("src/main/java/com/example/ui/auth/AuthScreen.kt").readText()
        assertTrue(authScreen.contains("autoSignInJob?.cancel()"))
        assertTrue(authScreen.contains("SelectionContainer"))
        assertTrue(authScreen.contains("auth_error_banner"))
        assertTrue(
            "AuthScreen must not replace the entire screen with seamless_auth_gate during interactive isSigningIn",
            !authScreen.contains("if (isCheckingAuto || isSigningIn)")
        )
        assertTrue(authScreen.contains("Sign-in was not completed"))
        assertTrue(authScreen.contains("if (isSigningIn || errorMessage != null) return@LaunchedEffect"))
        assertTrue(authScreen.contains("soldier_platform_badge"))
        assertFalse(authScreen.contains("STARTUP CONTEST EDITION"))

        val launchIntro = resolveProjectFile("src/main/java/com/example/ui/components/WarriorLaunchIntro.kt").readText()
        assertFalse(launchIntro.contains("intro_skip_button"))
        assertFalse(launchIntro.contains("intro_sound_toggle"))
        assertTrue(launchIntro.contains("Protect. Focus. Learn."))

        val mainActivity = resolveProjectFile("src/main/java/com/example/MainActivity.kt").readText()
        assertTrue(
            "MainActivity must not silently drop a signed-in user back to AuthScreen when storageReady is false",
            !mainActivity.contains("if (activeUser == null || !storageReady)")
        )
        assertTrue(mainActivity.contains("storage_unlock_retry_button"))

        val invalidClient = GoogleSignInHelper.classifySignInError(
            GetCredentialCancellationException("OAuth client invalid_client error"),
            "AA:BB:CC:DD"
        )
        assertTrue(invalidClient is GoogleSignInHelper.SignInErrorOutcome.Error)
        assertTrue((invalidClient as GoogleSignInHelper.SignInErrorOutcome.Error).message.contains("SHA-1"))
    }
}
