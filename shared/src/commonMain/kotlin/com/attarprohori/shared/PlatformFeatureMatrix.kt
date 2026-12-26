package com.attarprohori.shared

/**
 * Supported target operating systems for Attar Prohori KMP.
 */
enum class TargetPlatform(
    val displayName: String,
    val isPhone: Boolean,
    val isDesktop: Boolean
) {
    ANDROID("Android", isPhone = true, isDesktop = false),
    IOS("iOS", isPhone = true, isDesktop = false),
    WINDOWS("Windows", isPhone = false, isDesktop = true),
    MACOS("macOS", isPhone = false, isDesktop = true),
    LINUX("Linux", isPhone = false, isDesktop = true)
}

enum class PlatformCapability {
    CROSS_PLATFORM,
    PHONE_ONLY
}

/**
 * Single source of truth describing a feature module across Android, iOS, Windows, macOS, and Linux.
 */
data class SharedModuleSpec(
    val route: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val capability: PlatformCapability = PlatformCapability.CROSS_PLATFORM,
    val iosImplementationNote: String = ""
) {
    val isPhoneOnly: Boolean
        get() = capability == PlatformCapability.PHONE_ONLY

    fun isSupportedOn(platform: TargetPlatform): Boolean {
        return when (capability) {
            PlatformCapability.CROSS_PLATFORM -> true
            PlatformCapability.PHONE_ONLY -> platform.isPhone
        }
    }
}

/**
 * Authoritative KMP platform feature matrix for Attar Prohori.
 *
 * Enforces the strict rule:
 * - Phone (`ANDROID`, `IOS`): ALL modules including `alarm`, `soldier`, and `prayer_silence`.
 * - Desktop (`WINDOWS`, `MACOS`, `LINUX`): EXCLUDES `alarm`, `soldier`, and `prayer_silence`.
 */
object AttarProhoriPlatformCatalog {

    val PHONE_ONLY_ROUTES: Set<String> = setOf("alarm", "soldier", "prayer_silence")

    val ALL_CAMPUS_MODULES: List<SharedModuleSpec> = listOf(
        // Protection & Web
        SharedModuleSpec(
            route = "protection",
            title = "Protection & DNS Guard",
            subtitle = "Adult filter, Safe Web & Reels guard",
            category = "Protection",
            iosImplementationNote = "NEDNSSettingsManager (DoH/DoT) + NetworkExtension filter"
        ),
        SharedModuleSpec(
            route = "app_block",
            title = "App Block",
            subtitle = "Block distracting & gaming apps",
            category = "Protection",
            iosImplementationNote = "FamilyControls + ManagedSettings app shield"
        ),
        SharedModuleSpec(
            route = "offline_shield",
            title = "Offline Shield Suite",
            subtitle = "Local VPN DNS, Detox Veil & Posture",
            category = "Protection",
            iosImplementationNote = "On-device DNS blocklist + Safe Browser blur"
        ),
        SharedModuleSpec(
            route = "activation_guide",
            title = "7-Step Activation",
            subtitle = "Permissions, DNS & setup checks",
            category = "Protection",
            iosImplementationNote = "Guided Screen Time, DNS & Focus Filter setup"
        ),
        // Focus & Study
        SharedModuleSpec(
            route = "focus_mode",
            title = "Focus Sanctuary",
            subtitle = "Deep focus sessions & soundscapes",
            category = "Study & Focus",
            iosImplementationNote = "Identical timer + zero-cost leaderboard + CoreAudio"
        ),
        SharedModuleSpec(
            route = "study_lock",
            title = "Study Lock",
            subtitle = "Daily target, exam countdown & plan",
            category = "Study & Focus",
            iosImplementationNote = "DeviceActivitySchedule + ManagedSettings shield"
        ),
        SharedModuleSpec(
            route = "youtube_study",
            title = "YouTube Study Mode",
            subtitle = "Academic channels & Shorts blocker",
            category = "Study & Focus",
            iosImplementationNote = "SFSafariWebExtension + Safe Browser DOM hiding"
        ),
        SharedModuleSpec(
            route = "night_curfew",
            title = "Night Curfew Lock",
            subtitle = "Communication-only bedtime curfew",
            category = "Study & Focus",
            iosImplementationNote = "DeviceActivity bedtime schedule"
        ),
        SharedModuleSpec(
            route = "mindful_loop",
            title = "Impulse Control (SIC)",
            subtitle = "Stop mindless pickups & loops",
            category = "Study & Focus",
            iosImplementationNote = "Shared reflection pause & shield intervention"
        ),
        // Intelligence & Community
        SharedModuleSpec(
            route = "apic_dashboard",
            title = "APIC Intelligence",
            subtitle = "Focus & distraction analytics",
            category = "Insights & Care"
        ),
        SharedModuleSpec(
            route = "ap_hif_hub",
            title = "AP-HIF Lab",
            subtitle = "Adaptive habit friction engine",
            category = "Insights & Care"
        ),
        SharedModuleSpec(
            route = "hope_center",
            title = "Hope & Motivation",
            subtitle = "Daily reminders & reflection feed",
            category = "Insights & Care"
        ),
        SharedModuleSpec(
            route = "usage_report",
            title = "Usage Report",
            subtitle = "Daily screen time & block metrics",
            category = "Insights & Care",
            iosImplementationNote = "DeviceActivityReport extension"
        ),
        SharedModuleSpec(
            route = "weekly_report",
            title = "Weekly Report",
            subtitle = "Trend summary & progress",
            category = "Insights & Care"
        ),
        SharedModuleSpec(
            route = "schedule",
            title = "App Schedule",
            subtitle = "Timed daily app rules",
            category = "Insights & Care",
            iosImplementationNote = "DeviceActivityMonitor schedule windows"
        ),
        SharedModuleSpec(
            route = "parental_control",
            title = "Parent & Kids Control",
            subtitle = "Family safety pairing & PIN",
            category = "Insights & Care",
            iosImplementationNote = "ManagedSettings.denyAppRemoval + salted PIN"
        ),
        SharedModuleSpec(
            route = "sacred_tools",
            title = "Sacred Tools",
            subtitle = "Tasbih, Khatam & quiet hours",
            category = "Insights & Care"
        ),
        SharedModuleSpec(
            route = "settings",
            title = "Settings & Sync",
            subtitle = "Theme, backup & cloud account",
            category = "Insights & Care"
        ),
        // Phone-Only Mobile Modules (Android & iOS ONLY — strictly excluded from Windows, macOS, Linux)
        SharedModuleSpec(
            route = "alarm",
            title = "Smart Math / QR Alarm",
            subtitle = "Morning wake-up challenge (QR/Barcode scan)",
            category = "Phone Only",
            capability = PlatformCapability.PHONE_ONLY,
            iosImplementationNote = "AlarmKit (iOS 26+) / Critical Alert chain + AVFoundation QR scan"
        ),
        SharedModuleSpec(
            route = "soldier",
            title = "SOLDIER Prayer Guard",
            subtitle = "1-365 day strict prayer lock",
            category = "Phone Only",
            capability = PlatformCapability.PHONE_ONLY,
            iosImplementationNote = "FamilyControls + denyAppRemoval + requireAutomaticDateAndTime"
        ),
        SharedModuleSpec(
            route = "prayer_silence",
            title = "Prayer Silence (DND)",
            subtitle = "Auto-silent during waqt",
            category = "Phone Only",
            capability = PlatformCapability.PHONE_ONLY,
            iosImplementationNote = "App Intents + iOS Focus Filter & Shortcuts automation"
        )
    )

    val UNIVERSAL_SAFETY_MODULES: List<SharedModuleSpec> = listOf(
        SharedModuleSpec(
            route = "visual_shield",
            title = "AI Visual Shield & Kids Safety",
            subtitle = "Offline LiteRT/CoreML + Opt-in Cloud Vision",
            category = "Protection",
            iosImplementationNote = "CoreML/LiteRT in Safe Browser & Photo Scan + opt-in Cloud Vision"
        ),
        SharedModuleSpec(
            route = "safe_browser",
            title = "Safe Browser & Video Player",
            subtitle = "Real-time blur, Shorts hiding & SafeSearch",
            category = "Protection",
            iosImplementationNote = "WKWebView + SFSafariWebExtension CSS/JS blur injection"
        )
    )

    fun modulesFor(platform: TargetPlatform): List<SharedModuleSpec> {
        return ALL_CAMPUS_MODULES.filter { it.isSupportedOn(platform) }
    }

    fun modulesForFormFactor(isWideDesktopOrTablet: Boolean): List<SharedModuleSpec> {
        val platform = if (isWideDesktopOrTablet) TargetPlatform.WINDOWS else TargetPlatform.ANDROID
        return modulesFor(platform)
    }

    fun isModuleAllowed(route: String, platform: TargetPlatform): Boolean {
        val normalized = route.trim().lowercase()
        if (platform.isDesktop && normalized in PHONE_ONLY_ROUTES) return false
        return true
    }

    fun desktopAllowedModules(): List<SharedModuleSpec> = modulesFor(TargetPlatform.WINDOWS)
}
