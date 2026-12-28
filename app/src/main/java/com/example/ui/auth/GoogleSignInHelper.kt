package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleSignInHelper {

    internal sealed class SignInErrorOutcome {
        data object UserCancelled : SignInErrorOutcome()
        data class Error(val message: String) : SignInErrorOutcome()
    }

    internal fun safeAuth(context: Context): FirebaseAuth? {
        return try {
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                FirebaseApp.initializeApp(context.applicationContext)
            }
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) {
                null
            } else {
                Firebase.auth
            }
        } catch (e: Exception) {
            Log.w("Auth", "Firebase Auth unavailable: ${e.javaClass.simpleName}")
            null
        }
    }

    internal tailrec fun findActivity(context: Context?): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager?,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        onAuthSuccessWithUser: (FirebaseUser) -> Unit = { onAuthSuccess() }
    ): Job? {
        val auth = safeAuth(context)
        if (auth == null) {
            onUnauthenticated()
            return null
        }
        val existingUser = runCatching { auth.currentUser }.getOrNull()
        if (existingUser != null) {
            onAuthSuccessWithUser(existingUser)
            return null
        }
        val activity = findActivity(context)
        if (credentialManager == null || activity == null || activity.isFinishing || activity.isDestroyed) {
            onUnauthenticated()
            return null
        }
        val clientId = resolveDefaultWebClientId(context)
        if (clientId == null) {
            onUnauthenticated()
            return null
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    val authResult = auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val signedInUser = authResult.user ?: auth.currentUser
                    if (signedInUser != null) {
                        onAuthSuccessWithUser(signedInUser)
                    } else {
                        Log.w("Auth", "Auto sign-in succeeded without a FirebaseUser.")
                        onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: NoCredentialException) {
                Log.i("Auth", "No saved Google credentials available for silent auto sign-in.")
                onUnauthenticated()
            } catch (e: Throwable) {
                Log.w("Auth", "Silent auto sign-in skipped: ${e.javaClass.simpleName}: ${e.message}")
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager?,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        onAuthCancelled: () -> Unit = {},
        onAuthSuccessWithUser: (FirebaseUser) -> Unit = { onAuthSuccess() }
    ): Job? {
        val activity = findActivity(context)
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onAuthError("Unable to open Google Sign-In prompt right now. Please try again.")
            return null
        }
        val auth = safeAuth(context)
        if (auth == null) {
            onAuthError("Cloud sign-in is not configured in this build. Please use the configured app build.")
            return null
        }
        if (credentialManager == null) {
            onAuthError("Google Sign-In service is unavailable on this device. Please update Google Play Services.")
            return null
        }
        val clientId = resolveDefaultWebClientId(context)
        if (clientId == null) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return null
        }

        val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(primaryOption)
            .build()

        return scope.launch {
            try {
                val credential = try {
                    credentialManager.getCredential(activity, primaryRequest).credential
                } catch (firstNoCred: NoCredentialException) {
                    // Cold Play Services / Credential Manager bind on some OEM ROMs returns
                    // NoCredentialException on the very first tap. Wait briefly, then retry
                    // with a separate single-option GetGoogleIdOption request.
                    Log.w(
                        "Auth",
                        "Primary Google sign-in returned NoCredentialException (${firstNoCred.type}); retrying with GetGoogleIdOption fallback."
                    )
                    delay(300L)
                    if (activity.isFinishing || activity.isDestroyed) {
                        onAuthCancelled()
                        return@launch
                    }
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activity, fallbackRequest).credential
                }

                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authResult = auth.signInWithCredential(
                        GoogleAuthProvider.getCredential(token, null)
                    ).await()
                    val signedInUser = authResult.user ?: auth.currentUser
                    if (signedInUser != null) {
                        onAuthSuccessWithUser(signedInUser)
                    } else {
                        Log.e("Auth", "Firebase signInWithCredential completed but returned no user.")
                        onAuthError("Google account was selected, but Firebase session could not be created. Please try again.")
                    }
                } else {
                    Log.e("Auth", "Unexpected credential type: ${credential.javaClass.simpleName} (${credential.type})")
                    onAuthError("Unexpected credential type received (${credential.type}).")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val sha1 = getAppSigningSha1(activity)
                when (val outcome = classifySignInError(e, sha1)) {
                    is SignInErrorOutcome.UserCancelled -> {
                        val typeName = (e as? GetCredentialException)?.type ?: e.javaClass.simpleName
                        Log.i("Auth", "Google Sign-In did not complete ($typeName): ${e.message}")
                        onAuthCancelled()
                    }
                    is SignInErrorOutcome.Error -> {
                        Log.e("Auth", "Google Sign-In failed (${e.javaClass.simpleName}): ${e.message}", e)
                        onAuthError(outcome.message)
                    }
                }
            }
        }
    }

    internal fun classifySignInError(error: Throwable, appSha1: String? = null): SignInErrorOutcome {
        val rawDetail = buildString {
            when (error) {
                is GetCredentialException -> {
                    if (!error.errorMessage.isNullOrBlank()) append(error.errorMessage)
                    if (!error.message.isNullOrBlank() && error.message != error.errorMessage?.toString()) {
                        if (isNotEmpty()) append(" ")
                        append(error.message)
                    }
                }
                else -> append(error.localizedMessage ?: error.message.orEmpty())
            }
        }.trim()
        val normalized = rawDetail.lowercase()
        val shaSuffix = if (!appSha1.isNullOrBlank()) "\nAPK SHA-1: $appSha1" else ""

        // Check configuration / SHA-1 / Developer Console errors FIRST because Play Services
        // Credential Manager sometimes wraps them inside GetCredentialCancellationException!
        val isDeveloperConfigError =
            normalized.contains("28444") ||
                normalized.contains("developer console") ||
                normalized.contains("developer_error") ||
                normalized.contains("misconfigur") ||
                normalized.contains("sha-1") ||
                normalized.contains("sha1") ||
                normalized.contains("reauth failed") ||
                normalized.contains("[16]") ||
                normalized.contains("10:") ||
                normalized.contains("code 10") ||
                normalized.contains("status{statuscode=developer_error") ||
                normalized.contains("client_id") ||
                normalized.contains("invalid_client") ||
                normalized.contains("oauth client") ||
                normalized.contains("unregistered") ||
                normalized.contains("no matching oauth") ||
                normalized.contains("not authorized")

        if (isDeveloperConfigError) {
            return SignInErrorOutcome.Error(
                "Google Sign-In configuration mismatch (SHA-1 or OAuth client not registered in Firebase Console). " +
                    "Add this APK's SHA-1 fingerprint to Firebase Console and rebuild with a persistent keystore." +
                    shaSuffix
            )
        }

        if (error is GetCredentialCancellationException) {
            val looksLikeFailure =
                normalized.contains("error") ||
                    normalized.contains("fail") ||
                    normalized.contains("exception") ||
                    normalized.contains("12500") ||
                    normalized.contains("12502") ||
                    normalized.contains("apiexception") ||
                    normalized.contains("unavail") ||
                    normalized.contains("timeout") ||
                    normalized.contains("network")
            return if (looksLikeFailure) {
                SignInErrorOutcome.Error(
                    "Sign-in failed after account selection: $rawDetail$shaSuffix"
                )
            } else {
                SignInErrorOutcome.UserCancelled
            }
        }

        if (error is GetCredentialUnsupportedException) {
            return SignInErrorOutcome.Error(
                "Google Credential Manager is not supported on this device. Please update Google Play Services."
            )
        }

        if (error is GetCredentialProviderConfigurationException) {
            return SignInErrorOutcome.Error(
                "Google Sign-In provider is missing or outdated. Please update Google Play Services.$shaSuffix"
            )
        }

        if (error is NoCredentialException) {
            return SignInErrorOutcome.Error(
                "No Google account was returned by Play Services yet. Wait a second and tap Try Again, or check Settings → Accounts."
            )
        }

        if (error is GoogleIdTokenParsingException) {
            return SignInErrorOutcome.Error("Failed to read the selected Google account token. Please try again.")
        }

        if (error is FirebaseNetworkException || normalized.contains("network")) {
            return SignInErrorOutcome.Error("Network error while signing in. Please check your internet connection and try again.")
        }

        if (error is FirebaseAuthException) {
            return when (error.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> SignInErrorOutcome.Error(
                    "Google Sign-In is disabled in Firebase Authentication. Enable Google provider in Firebase Console."
                )
                "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_USER_TOKEN" -> SignInErrorOutcome.Error(
                    "Google sign-in token was rejected by Firebase. Please verify Firebase OAuth/SHA-1 setup.$shaSuffix"
                )
                else -> SignInErrorOutcome.Error(
                    "Firebase sign-in failed (${error.errorCode}): ${error.localizedMessage ?: "Please try again."}$shaSuffix"
                )
            }
        }

        if (normalized.contains("app check") || normalized.contains("attestation") || normalized.contains("403")) {
            return SignInErrorOutcome.Error(
                "Firebase App Check rejected sign-in. Register the debug token in Firebase Console or disable enforcement for testing."
            )
        }

        val fallbackMsg = rawDetail.ifBlank { "Sign in failed. Please try again." }
        return SignInErrorOutcome.Error(fallbackMsg)
    }

    @Suppress("DEPRECATION")
    internal fun getAppSigningSha1(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo ?: return null
                val signatures = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                signatures?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return null
            val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }

    fun signOut(
        credentialManager: CredentialManager?,
        scope: CoroutineScope,
        beforeFirebaseSignOut: suspend () -> Unit = {},
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    beforeFirebaseSignOut()
                } catch (e: Exception) {
                    Log.w("Auth", "Listener cleanup before sign-out warning: ${e.message}")
                }
                try {
                    credentialManager?.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w("Auth", "Failed to clear credential state: ${e.message}")
                } finally {
                    runCatching { Firebase.auth.signOut() }
                    onSignOutComplete()
                }
            }
        }
    }

    /**
     * Resolves the OAuth web client ID generated by the google-services plugin without
     * introducing a hard compile-time reference to `default_web_client_id`.
     */
    internal fun resolveDefaultWebClientId(context: Context): String? {
        return try {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId == 0) return null
            context.getString(resId).trim().takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }
}
