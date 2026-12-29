# SOLDIER & Sentinel Shield Pro — Cross-Platform Architecture

Maps directly to **Personal Device Security Blueprint v2**, **SOLDIER Exam OS**, and **Sentinel Shield Pro Folder Structure**.

## Modules Implemented in SOLDIER Android (Live Today)
1. **Local DNS Firewall & Sinkhole** — `app/src/main/java/com/example/sentinel/SentinelDnsFirewall.kt` (reversed-label Trie + HashSet + Lockdown TLD rules + per-app quarantine) integrated with `LocalShieldVpnService`.
2. **Zero-Click Link & File Sandbox Scanner** — `SentinelFileHeuristicScanner.kt` + `AndroidFileSecurityScanner.kt` (SHA-256 + magic-byte masquerading + Shannon entropy + suspicious script patterns + pre-click URL phishing analyzer).
3. **Spyware & Permission Auditor** — `SentinelPermissionAuditor.kt` (USB debugging, Developer Options, Private DNS, Accessibility, Notification Listeners + 5-layer cross-platform hardening checklist).
4. **Clipboard Auto-Clear (30s) & EXIF Scrubber** — `SentinelClipboardGuard.kt` & `SentinelExifScrubber.kt` (zero-permission Photo Picker metadata stripper via `FileProvider`).
5. **Local Wi-Fi Intrusion Detector (LAN Guard)** — `SentinelLanGuard.kt` (captive portal, VPN check, gateway/DNS baseline drift, ARP duplicate-MAC spoofing parser).
6. **On-Device Zero-Day Behavioral AI** — `SentinelBehavioralAi.kt` (7-day rolling Welford baseline per app, 0–100 risk score, automatic `QUARANTINE_NETWORK` when score >= 80).
7. **SOLDIER Exam OS (100% Offline B2B)** — `app/src/main/java/com/example/examos/` (Teacher Studio, Student Runner, Relay Protocol, AutoMap, ATLE Templates, AES-256 QR, Merit List PDF).

## Shared Rust Core & All 5 Platforms UI/UX
- `sentinel-shield-pro/core-engine-rust/` — Shared Rust FFI core (`dns_firewall.rs`, `file_scanner.rs`, `anomaly_ai.rs`, `rules_db.rs`, `lib.rs`).
- `sentinel-shield-pro/native-bridges/ios/` — `SentinelShieldProView.swift` (Splash + 5-pillar Welcome/Login + Adaptive iPhone/iPad UI + Exam OS) + `PacketTunnelProvider.swift` + `Config.example.xcconfig` + `Entitlements.example.plist`.
- `sentinel-shield-pro/native-bridges/macos/` — `SentinelMacAppView.swift` (Splash + 5-pillar Desktop Welcome + `NavigationSplitView` + Exam OS) + `README.md`.
- `sentinel-shield-pro/native-bridges/windows/` — `MainWindow.xaml` + `MainWindow.xaml.cs` (Splash + 5-pillar Desktop Welcome + WinUI 3 `NavigationView` + Exam OS) + `Package.example.appxmanifest` + `README.md`.
- `sentinel-shield-pro/native-bridges/linux/` — `sentinel_gtk_ui.py` (Splash + 5-pillar Welcome + GTK4/Libadwaita Workspace + Exam OS) + `nftables_hook.conf` + `sentinel-shield.desktop`.
- `.github/workflows/build-sentinel-platforms.yml` — Opt-in GitHub Actions workflow compiling `sentinel-core` for Linux, Windows, and macOS + syntax-checking Linux GTK UI.

## What Can Build via GitHub Actions vs. Local PC / Developer Account
| Target | GitHub Actions | Requires Local PC / Dev Account |
|---|---|---|
| **Android APK** | Yes (`quality-gate.yml`) | Play Store signing keystore only for release |
| **Rust Core (`sentinel-core`)** | Yes (`ubuntu`, `windows`, `macos`) | None |
| **Linux GTK4 App + `nftables`** | Yes (syntax + Rust `.so` + AppImage bundle) | Live `nftables` root daemon testing on Linux PC |
| **Windows WinUI 3 (`.exe`/`.msix`)** | Unsigned Rust `.dll` + XAML build on `windows-latest` once `.csproj` is initialized | Visual Studio / Windows PC + EV Code Signing cert for WFP kernel driver & Microsoft Store |
| **iOS (`.ipa`) & macOS (`.dmg`)** | Unsigned Rust `.a` static lib on `macos-latest` | Mac + Xcode + Paid Apple Developer Account (`DEVELOPMENT_TEAM`) for signing, TestFlight/App Store, `NEPacketTunnelProvider` & Endpoint Security |

## Plugging In Your Developer Account Later
1. **Apple (iOS & macOS)**: Copy `ios/Config.example.xcconfig` → `Config.xcconfig`, replace `TODO_APPLE_TEAM_ID` & OAuth client IDs, copy `ios/Entitlements.example.plist` → `Entitlements.plist`.
2. **Windows**: Copy `windows/Package.example.appxmanifest` → `Package.appxmanifest`, replace `CN=TODO_WINDOWS_PUBLISHER_ID`.
3. **GitHub Actions Secrets** (optional future signing): `APPLE_TEAM_ID`, `APPLE_CERT_BASE64`, `WINDOWS_CERT_BASE64`, `WINDOWS_CERT_PASSWORD`.
