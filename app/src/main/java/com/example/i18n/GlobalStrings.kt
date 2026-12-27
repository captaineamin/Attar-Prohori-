package com.example.i18n

/**
 * Strongly typed localization contract covering SOLDIER's core screens and flows.
 * Every non-English language pack falls back to English for any omitted field so
 * blank or missing labels can never appear at runtime.
 */
data class GlobalStrings(
    val appName: String,
    val tagline: String,
    // Splash / Launch Intro
    val introPillarDiscipline: String,
    val introPillarWellbeing: String,
    val introPillarSafety: String,
    val introPhase1: String,
    val introPhase2: String,
    val introPhase3: String,
    val skip: String,
    // Bottom Navigation & Navigation Rail
    val navHome: String,
    val navUsage: String,
    val navSchedule: String,
    val navSettings: String,
    // Auth & Onboarding
    val authPreparing: String,
    val authSigningIn: String,
    val authTagline: String,
    // Home / Dashboard
    val homeFocusRoom: String,
    val homeSmartAlarm: String,
    val homeAppBlock: String,
    val homeProtection: String,
    val homeStudyLock: String,
    val homePrayerGuardian: String,
    val homeReadingRoom: String,
    val homeNotifications: String,
    val homeActiveShield: String,
    val homeCleanStreak: String,
    // Settings & Language Picker
    val settingsTitle: String,
    val appearanceTitle: String,
    val appearanceSubtitle: String,
    val languageTitle: String,
    val languageSubtitle: String,
    val languagePickerTitle: String,
    val languageSearchHint: String,
    val languageFilterAll: String,
    val languageFilterPhase1: String,
    val languageFilterPhase2: String,
    val languageFilterRtl: String,
    val offlinePackReady: String,
    val rtlBadge: String,
    val nativeReviewNote: String,
    val activeLabel: String,
    val adminEnglishOnlyNote: String,
    val privacyPolicy: String,
    val termsOfUse: String,
    val signOut: String,
    // Common Actions
    val save: String,
    val cancel: String,
    val back: String,
    val close: String,
    val enable: String,
    val disable: String,
    val done: String,
    val retry: String,
    val search: String,
    val noResults: String
)
