# Attar Prohori — Flutter Cross-Platform Source Code (Android • iOS • macOS • Windows)

This folder contains the standalone **Flutter 3 + Material 3** source code for **Attar Prohori**.
Your original native Android project in the root folder was kept intact.

## Included Highlights
- **Responsive Material 3 UI (`useMaterial3: true`)**: Automatically switches between `NavigationBar` (phones) and `NavigationRail` + multi-column grids (tablets, macOS, Windows).
- **Platform-Aware Features (`lib/core/platform_capabilities.dart`)**:
  - **Phone-Only** (`Android` / `iOS` handhelds only): **Smart Math / QR Alarm**, **SOLDIER Prayer Guard (1–365 Day Unbreakable Strict Mode)**, **Prayer Silence (DND)**.
  - Automatically hidden on **Windows**, **macOS**, and wide desktop layouts.
- **Updated Campus Control Hub (`lib/screens/campus_control_screen.dart`)**: Controls & launches all **21 Attar Prohori modules** with remote policy switches, DNS presets, Study Target chips, Classes, Students, and Notices.
- **SOLDIER Strict Mode (`lib/screens/soldier_screen.dart`)**: Only **1–365 day monotonic strict lock** (Custom Mission Timer and Scheduled Daily Lock removed).
- **Local persistence**: Uses `shared_preferences` out of the box and matches the Firestore `extendedPolicies` schema.

## How to Generate Platform Runners & Compile on Your Machine
Inside `flutter_app/`:

```bash
# 1. Create missing platform folders (android, ios, macos, windows) without overwriting lib/
flutter create --platforms=android,ios,macos,windows .

# 2. Fetch packages
flutter pub get

# 3. Verify static analysis & unit tests
flutter analyze
flutter test

# 4. Run or build for each platform
flutter run -d android     # or: flutter build apk --release
flutter run -d ios         # macOS + Xcode required
flutter run -d macos       # macOS required
flutter run -d windows     # Windows required
```

## Optional Firebase Cloud Sync
To connect the live Firebase project for real-time Campus Control sync:
1. Run `dart pub global activate flutterfire_cli && flutterfire configure`.
2. Uncomment `firebase_core`, `firebase_auth`, and `cloud_firestore` in `pubspec.yaml`.
3. Replace the local list mutations in `lib/state/attar_controller.dart` with Firestore `institutions/{instId}` snapshots matching `CampusExtendedPolicies.toMap()`.

## Note on OS-Level Blockers
UI, Campus policy control, timers, alarms, and cross-platform sync run natively on all 4 OSes via Flutter. Low-level OS enforcement (Android Accessibility/Local VPN DNS, iOS Family Controls/Screen Time API, macOS Network Extension, Windows DNS/HOSTS filter) requires platform-specific native plugins wired via `MethodChannel`.
