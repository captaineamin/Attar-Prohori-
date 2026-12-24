package com.example.qa

import com.example.data.remote.AdminConfig

/**
 * Enforces the permanent Attar Prohori Release Gate Policy.
 *
 * Production releases are BLOCKED whenever:
 * 1. Unresolved CRITICAL security vulnerabilities exist.
 * 2. Critical functional tests fail.
 * 3. Core regression tests fail.
 * 4. Release build verification fails.
 * 5. Required privacy/security checks fail.
 *
 * Documented exceptions are permitted ONLY for non-CRITICAL findings via explicit
 * owner approval with reason, risk summary, and future expiry timestamp.
 * No exception can EVER waive a CRITICAL security vulnerability.
 */
object ReleaseGateController {

    fun evaluate(
        engines: List<QaEngineReport>,
        buildStatus: QaStatus,
        exceptions: List<ReleaseExceptionRecord> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): ReleaseGateDecision {
        val allChecks = engines.flatMap { it.checks }
        val activeExceptions = mutableMapOf<String, ReleaseExceptionRecord>()
        val appliedExceptions = mutableListOf<ReleaseExceptionRecord>()
        val rejectedExceptions = mutableListOf<String>()

        // Validate owner exceptions strictly
        for (ex in exceptions) {
            val check = allChecks.firstOrNull { it.id == ex.checkId }
            val isOwner = AdminConfig.isAdminUser(ex.approvedByEmail, isEmailVerified = true)
            val isExpired = ex.expiresAtMillis <= nowMillis
            val hasAuditFields = ex.reason.trim().length >= 8 && ex.riskSummary.trim().length >= 8
            val isCriticalSecurity = check != null &&
                check.category == QaCategory.SECURITY &&
                check.severity == QaSeverity.CRITICAL

            when {
                check == null -> rejectedExceptions += "Exception ${ex.id}: unknown check '${ex.checkId}'."
                isCriticalSecurity -> rejectedExceptions += "Exception ${ex.id}: REFUSED — CRITICAL security check '${ex.checkId}' can never be bypassed."
                !isOwner -> rejectedExceptions += "Exception ${ex.id}: unauthorized approver '${ex.approvedByEmail}'."
                isExpired -> rejectedExceptions += "Exception ${ex.id}: expired exception for '${ex.checkId}'."
                !hasAuditFields -> rejectedExceptions += "Exception ${ex.id}: incomplete reason or risk summary."
                else -> {
                    activeExceptions[ex.checkId] = ex
                    appliedExceptions += ex
                }
            }
        }

        val blockingReasons = mutableListOf<String>()
        var critSecFail = 0
        var critFuncFail = 0
        var coreRegFail = 0
        var relBuildFail = 0
        var reqPrivacyFail = 0

        if (buildStatus == QaStatus.FAIL) {
            relBuildFail++
            blockingReasons += "Release/compile build verification failed."
        }

        for (check in allChecks) {
            if (check.status != QaStatus.FAIL) continue
            val waived = activeExceptions.containsKey(check.id)
            when {
                check.category == QaCategory.SECURITY && check.severity == QaSeverity.CRITICAL -> {
                    critSecFail++
                    blockingReasons += "CRITICAL security failure: ${check.title}"
                }
                check.category == QaCategory.FEATURE && check.requiredForRelease -> {
                    if (!waived) {
                        critFuncFail++
                        blockingReasons += "Critical feature check failed: ${check.title}"
                    }
                }
                check.category == QaCategory.REGRESSION && check.requiredForRelease -> {
                    if (!waived) {
                        coreRegFail++
                        blockingReasons += "Core regression suite failed: ${check.title}"
                    }
                }
                check.category == QaCategory.RELEASE_BUILD && check.requiredForRelease -> {
                    if (!waived) {
                        relBuildFail++
                        blockingReasons += "Release build check failed: ${check.title}"
                    }
                }
                check.category == QaCategory.SECURITY && check.requiredForRelease -> {
                    if (!waived) {
                        reqPrivacyFail++
                        blockingReasons += "Required security/privacy check failed: ${check.title}"
                    }
                }
            }
        }

        val readiness = when {
            blockingReasons.isNotEmpty() -> ReleaseReadiness.BLOCKED
            appliedExceptions.isNotEmpty() -> ReleaseReadiness.READY_WITH_EXCEPTIONS
            else -> ReleaseReadiness.READY
        }

        return ReleaseGateDecision(
            readiness = readiness,
            blockingReasons = blockingReasons,
            appliedExceptions = appliedExceptions,
            rejectedExceptions = rejectedExceptions,
            criticalSecurityFailures = critSecFail,
            criticalFunctionalFailures = critFuncFail,
            coreRegressionFailures = coreRegFail,
            releaseBuildFailures = relBuildFail,
            requiredPrivacyFailures = reqPrivacyFail
        )
    }
}
