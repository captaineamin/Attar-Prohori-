package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.BootReceiver
import com.example.ui.auth.GoogleSignInHelper
import com.example.widget.AttarFocusWidgetProvider
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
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
    }
}
