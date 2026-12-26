package com.attarprohori.shared

/**
 * Resolves the active operating system at runtime across KMP targets.
 */
expect fun currentTargetPlatform(): TargetPlatform

/**
 * Platform adapter contract separating Android, iOS, and Desktop implementations.
 *
 * Phone-only operations (`scheduleQrAlarm`, `activateSoldierStreakLock`, `applyPrayerSilence`)
 * are strictly supported on `ANDROID` and `IOS` only and no-op safely on desktop targets.
 */
interface PlatformProtectionAdapter {
    val platform: TargetPlatform

    fun supportsPhoneOnlyGuard(): Boolean = platform.isPhone

    fun applyDnsBlocklist(domains: Set<String>, enforceSafeSearch: Boolean)
    fun setFocusModeBlockedPackages(blockedIdentifiers: Set<String>, active: Boolean)

    // Phone-only operations (ignored on Windows / macOS / Linux)
    fun scheduleQrAlarm(alarmId: String, triggerEpochMillis: Long, expectedQrPayload: String): Boolean = false
    fun activateSoldierStreakLock(durationDays: Int, strictUntilEpochMillis: Long): Boolean = false
    fun applyPrayerSilence(active: Boolean): Boolean = false
}
