# Attar Prohori — Kotlin Multiplatform (KMP) Architecture

The workspace has migrated from the old Flutter side-folder (`flutter_app/`, removed) to a native **Kotlin Multiplatform (`:shared`)** architecture powered by **Kotlin 2.4.21** and consumed directly by Android (`:app`).

## Module Layout

- `:shared` (`shared/`)
  - `commonMain` (`com.attarprohori.shared`):
    - `PlatformFeatureMatrix.kt` — single source of truth for **Android, iOS, Windows, macOS, and Linux** module availability.
    - `SharedFocusPolicy.kt` — monotonic anti-cheat validator & masked codenames.
    - `SharedVisualShieldScanner.kt` — SafeSearch URL enforcer, harmful/toxic query filter, and Safe Browser blur script generator.
    - `PlatformAdapterContracts.kt` — `expect fun currentTargetPlatform()` & `PlatformProtectionAdapter` interface.
  - `jvmMain` — OS runtime detection for Android, Windows, macOS, and Linux.
  - `iosMain` — iOS native target stub (activates automatically when compiled on macOS/Xcode).
  - `commonTest` — KMP unit tests enforcing platform feature gating.
- `:app` (`app/`)
  - Full native Android Kotlin + Jetpack Compose + Material 3 app consuming `implementation(project(":shared"))`.
  - Includes Accessibility Service, Device Admin, Local DNS VPN, Overlay Blur, Google Play services LiteRT (YOLOv8/Classifier), and Firebase AI Logic Gemini Vision.

## Platform Feature Matrix (Strictly Enforced)

| Feature | Android | iOS | Windows | macOS | Linux |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Smart Math / QR Alarm (`alarm`) | Yes | Yes | **No** | **No** | **No** |
| SOLDIER 1–365 Day Streak Lock (`soldier`) | Yes | Yes | **No** | **No** | **No** |
| Prayer Silence / Auto DND (`prayer_silence`) | Yes | Yes | **No** | **No** | **No** |
| Focus Mode, Study Lock, Leaderboard | Yes | Yes | Yes | Yes | Yes |
| App Block, DNS Guard, Safe Browser | Yes | Yes | Yes | Yes | Yes |
| AI Visual Shield (Offline + Opt-in Online) | Yes | Yes | Yes | Yes | Yes |
| Campus Control, Usage Reports, Settings | Yes | Yes | Yes | Yes | Yes |

## iOS Technical Solutions

- **QR / Barcode Alarm**: `AlarmKit` (iOS 26+) or Critical Alerts / Time-Sensitive looping notification chain + `AVFoundation` / `VisionKit` QR scanner.
- **SOLDIER Streak Lock & Anti-Uninstall**: `FamilyControls` + `ManagedSettingsStore` (`denyAppRemoval = true`, `requireAutomaticDateAndTime = true`) + `DeviceActivitySchedule` (1–365 days).
- **Prayer Silence (DND)**: `App Intents` + iOS Focus Filter & Shortcuts time-based automation + `ManagedSettings` shield.
- **DNS Guard & SafeSearch**: `NEDNSSettingsManager` (DoH/DoT) + NetworkExtension content filter.
- **Visual Blur & Shorts Hiding**: `WKWebView` Safe Browser + `SFSafariWebExtension` CSS/JS blur injection + CoreML/LiteRT on-device scanning.

## Build & Test Commands

```bash
# Shared KMP tests (platform matrix, anti-cheat, SafeSearch/blur scanner)
./gradlew :shared:jvmTest --no-configuration-cache

# Android unit + Robolectric + Quality Gate tests
./gradlew :app:testDebugUnitTest --no-configuration-cache

# Android APK
./gradlew :app:assembleDebug --no-configuration-cache
```

*Note: Native iOS frameworks (`iosArm64`, `iosSimulatorArm64`) activate automatically in `shared/build.gradle.kts` when run on macOS with Xcode (or GitHub Actions `macos-latest`).*
