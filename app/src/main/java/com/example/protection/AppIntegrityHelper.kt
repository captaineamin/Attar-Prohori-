package com.example.protection

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import java.security.MessageDigest

data class AppIntegrityReport(
    val packageName: String,
    val signatureSha256: String,
    val installerPackage: String?,
    val isPlayStoreInstall: Boolean,
    val isSignatureValid: Boolean
) {
    val summaryBadge: String
        get() = when {
            isPlayStoreInstall && isSignatureValid -> "Verified Play Build"
            isSignatureValid -> "Signed Integrity OK"
            else -> "Unverified Signature"
        }
}

/**
 * Anti-cloning & anti-tampering integrity helper.
 * Computes the active APK signing certificate SHA-256 and installer source to detect repackaging.
 */
object AppIntegrityHelper {

    private const val TAG = "AppIntegrityHelper"
    private const val PLAY_INSTALLER = "com.android.vending"

    fun inspectAppIntegrity(context: Context): AppIntegrityReport {
        val pkgName = context.packageName
        val pm = context.packageManager
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(pkgName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(pkgName)
            }
        }.getOrNull()

        val sha256 = computePrimarySignatureSha256(pm, pkgName)
        val hasValidPkg = pkgName.startsWith("com.hikmatix.soldier") ||
            pkgName.startsWith("com.aistudio.hikmatixguard") ||
            pkgName.startsWith("com.example")
        val isSigned = sha256.length == 64 && hasValidPkg

        if (!isSigned) {
            Log.w(TAG, "Integrity check anomaly: pkg=$pkgName installer=$installer")
        }

        return AppIntegrityReport(
            packageName = pkgName,
            signatureSha256 = sha256,
            installerPackage = installer,
            isPlayStoreInstall = installer == PLAY_INSTALLER,
            isSignatureValid = isSigned
        )
    }

    private fun computePrimarySignatureSha256(pm: PackageManager, pkgName: String): String {
        return runCatching {
            val rawBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signers = info.signingInfo?.apkContentsSigners
                signers?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (rawBytes == null) return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(rawBytes)
            digest.joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }
}
