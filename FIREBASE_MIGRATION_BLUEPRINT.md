# SOLDIER — Firebase Architecture, Security Rules & Migration Blueprint

> **Purpose:** Keep this file in the GitHub repository so that when you import this repo into a **new AI Studio project** (or hand it to any engineer), everything powered by Firebase, every Firestore collection, every security rule, and every step to switch to a **new Package Name + new Firebase Project** is crystal clear.

---

## 1. Firebase Services Used by SOLDIER

| Firebase Product | Used For | Key Source Files |
|---|---|---|
| **Firebase Auth (Google Sign-In ONLY)** | User sign-in via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` + silent `GetGoogleIdOption`). No anonymous or email/password auth. | `app/src/main/java/com/example/ui/auth/GoogleSignInHelper.kt`, `AuthScreen.kt` |
| **Cloud Firestore (Enterprise / Named DB)** | Cloud sync for user profiles, custom filters, 5-hour locks, events, SOAR devices, global app config, Reading Room, Motivations, Parental Control, Campus/School Control, Support & Admin Console. *(Startup Contest Edition: billing/payment gateway disabled and locked down.)* | `app/src/main/java/com/example/data/remote/FirebaseSyncRepository.kt`, `AdminRepository.kt`, `app/src/main/java/com/example/parental/ParentalControlRepository.kt`, `app/src/main/java/com/example/campus/InstitutionRepository.kt`, `app/src/main/java/com/example/xdr/OmniShieldSoarSyncRepository.kt` |
| **Firebase AI Logic (`Firebase.ai`)** | Optional online cloud AI visual verification when explicitly enabled by the user (zero direct `GEMINI_API_KEY` calls). | `app/src/main/java/com/example/engine/FirebaseAiOnlineVisionProvider.kt`, `app/src/main/java/com/example/ui/screens/AiVisionEnginePanel.kt` |
| **Firebase App Check** | Protects Firebase AI Logic & backend requests. Debug builds use `DebugAppCheckProviderFactory` (with `FIREBASE_APPCHECK_DEBUG_TOKEN`); release builds use `RecaptchaAppCheckProviderFactory` (`R.string.recaptcha_site_key`). | `app/src/main/java/com/example/security/AppCheckInit.kt`, `MainActivity.kt` |

**Not used / Disabled:** Firebase Storage, Firebase Cloud Messaging (FCM), Anonymous Auth, Email/Password Auth, Payment Gateway (`payment_requests` & `license_codes` locked down in Startup Contest Edition).

---

## 2. Features That Do NOT Depend on Firebase (100% Local / Offline)

Even without Firebase, all of these continue working locally via Room (`HikmatixDatabase`), SharedPreferences/DataStore, and `:shared` KMP:
- **OmniShield XDR Local Core:** Local DoH VPN (`LocalShieldVpnService`), Public Threat Feed Sync (StevenBlack & URLhaus), KMP Anti-Phishing Engine, Zero-Permission SAF SHA-256 Malware Scanner, Ransomware Canary Traps, Device Hardening & Permission Auditor.
- **5-Waqt Prayer Shield & Namaz OS:** 1-year hybrid timetable (AlAdhan API + offline astronomical fallback), Musalla QR lock/unlock, Prayer QR Poster PDF, 4 Madhabs, Auto-Silent DND + Time-Lock.
- **Multi-Faith Sacred Tools:** Qibla Compass, Hijri Calendar & Ayyamul Bidh, Digital Tasbih, Zakat & Miras Calculators, Hindu Panchanga & Gita, Buddhist Uposatha & Singing Bowl, Christian Lectio Divina & Sabbath Mode, Offline Wisdom Search & Stoic Drills.
- **Smart Alarm & Focus OS:** Math/QR Smart Alarm, Wake-Up QR Poster PDF, `BootReceiver`, Focus Sanctuary timers, Ambient Soundscapes, Mindful Loop Guard, YouTube Study Mode, Night Curfew, Home Widget.
- **Wellness & Adaptive AI:** On-device LiteRT Visual Shield, Offline Shield, Grayscale Veil, Posture Monitor, 4-7-8 Breathing, AES-256 Encrypted Private Journal (`JournalCryptoEngine`), APIC & AP-HIF (`HifLocalStore`).
- **Global 15-Language Engine + True RTL (`ar`, `ur`, `fa`).**

---

## 3. Complete Firestore Collections & Security Rules (`firestore.rules`)

All rules live in **`firestore.rules`** (1,309 lines, `rules_version = '2'`). Global safety net: **`match /{document=**} { allow read, write: if false; }`** (default-deny).

**Admin Identity Rule:**
- `isAdmin()` grants Owner Admin Console access **ONLY** when `request.auth.token.email_verified == true` AND `request.auth.token.email == 'yeaminunstoppable@gmail.com'`.
- If you ever change the owner email, update `isAdmin()` in `firestore.rules` (line 23) and `ADMIN_EMAIL` in `FirebaseSyncModels.kt`.

**Every Active Collection Path & Access Model:**

| Path | Feature / Purpose | Access Summary |
|---|---|---|
| `/users/{userId}` | User guard profile (language, religion, country, studyGroup, protection toggles, streak, subscription tier, suspension) | Owner or Admin `get`/`list`/`delete`; Owner creates with non-admin defaults; Owner updates safe profile fields (self-upgrade branch removed in Startup Contest Edition); Admin updates status/suspension/note fields. |
| `/users/{userId}/custom_filters/{ruleId}` | User custom blocked domains & keywords | Owner only (`get`/`list`/`create`/`update`/`delete`). |
| `/users/{userId}/five_hour_locks/{lockId}` | Active 5-hour cooldown lock records | Owner only (`get`/`list`/`create`/`update`/`delete`). |
| `/users/{userId}/protection_events/{eventId}` | Blocked trigger history log | Owner only (`create`/`get`/`list`/`delete`); `update: if false` (immutable). |
| `/users/{userId}/xdr_devices/{deviceId}` | **OmniShield Multi-Device SOAR** (active profile, `networkKillSwitch`, `focusLockActive`, `safetyScore`, `platform`) | Owner only (`get`/`list`/`create`/`update`/`delete`); validated enums & timestamps. |
| `/app_config/{configId}` | Global app config, live notice banner, global blocked domains/keywords, maintenance mode, emergency shutdown, rollout %, DNS preset, APIC/SIC/Hope flags, focus leaderboard settings | Any signed-in user `get`; Admin only `list`/`create`/`update`/`delete`. |
| `/admin_logs/{logId}` | Immutable Admin audit logs | Admin only `get`/`list`/`create`; `update`/`delete: if false`. |
| `/support_tickets/{ticketId}` | User support, bug reports, feature requests, data export & delete-account requests | Owner or Admin `get`/`list`; signed-in creates own ticket; Admin only `update`/`delete`. |
| `/payment_requests/{requestId}` | *(Disabled — Startup Contest Edition)* | `allow read, write: if false;` |
| `/license_codes/{code}` | *(Disabled — Startup Contest Edition)* | `allow read, write: if false;` |
| `/license_codes/{code}/redemptions/{uid}` | *(Disabled — Startup Contest Edition)* | `allow read, write: if false;` |
| `/reading_room_members/{memberUid}` | Live Reading Room study presence & Focus Leaderboard | Signed-in `get`/`list`; Owner `create`; Owner or Admin `update`/`delete`. |
| `/reading_groups/{groupId}` | Private/public study reading groups | Signed-in members/owners; Owner or Admin `delete`. |
| `/reading_group_invites/{inviteCode}` | Invite code lookup for reading groups | Signed-in `get`/`create`; `list`/`update: if false`; Owner or Admin `delete`. |
| `/motivations/{motivationId}` | Hope & Motivation Center campaigns, quotes, posters, audio/video | Signed-in `get`/`list`; Admin `create`/`delete`; signed-in can ONLY increment `viewCount`/`listenCount`/`savedCount`/`dismissCount` by `+1`. |
| `/parental_links/{childUid}` | Parental Control links (limits, curfew, DNS, Shorts/YT forced locks, instant lock) | Child or linked Parent or Admin; strict field validation. |
| `/parental_pairing_codes/{code}` | Temporary pairing code lookup | Signed-in `get`/`create`; `list`/`update: if false`. |
| `/institutions/{instId}` | Campus / School / Madrasa / Coaching tenant root + 18 `extendedPolicies` | Signed-in `get`; staff/admin/student scoped `list`/`update`; Admin/owner `delete`. |
| `/institutions/{instId}/classes/{classId}` | Class/batch overrides & teacher assignment | Signed-in `get`/`list`; staff/admin write rules. |
| `/institutions/{instId}/students/{studentUid}` | Enrolled students, consent, screen time & exception expiry | Student/staff/admin scoped rules. |
| `/institutions/{instId}/notices/{noticeId}` | Campus notices (`NORMAL`/`EXAM`/`URGENT`) | Scoped to institution members/staff. |
| `/institutions/{instId}/exceptions/{exceptionId}` | Student exam-lock exception requests (`PENDING`/`APPROVED`/`REJECTED`) | Student creates own; staff/admin reviews. |
| `/institution_codes/{code}` | Campus student/teacher join invite codes | Signed-in lookup; staff/admin management. |

> Deprecated collections (`study_sessions`, `study_squads`, `squad_invites`) are blocked by default-deny.

---

## 4. Existing Firebase Support Files in This Repo

Keep all 4 files committed to GitHub:
- `firestore.rules` — complete zero-trust security rules
- `firebase.json` — maps the Firestore named database ID to `firestore.rules` (and emulator port `8085`)
- `firebase-blueprint.json` — schema blueprint
- `firestore.test.js` — rules integration tests run in GitHub Actions (`quality-gate.yml`)

---

## 5. Fixed Code Note & Current Target Configuration

- **Current Firebase Project ID:** `soldier-abe1b` (project number `926399041926`)
- **Current Android Package Name:** `com.hikmatix.soldier`
- **Current Sole Verified Admin Email:** `yeaminunstoppable@gmail.com`
- **Named DB consistency (FIXED):** `AdminRepository`, `FirebaseSyncRepository`, `InstitutionRepository`, `ParentalControlRepository`, `OmniShieldSoarSyncRepository`, and `MainActivity` all connect to the **named** Firestore Enterprise database using:
  `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))`
- **Startup Contest Mode:** All payment gateways, bKash/Nagad UI, paywalls, `UpgradeProScreen`, `BillingViewModel`, `BillingRepository`, and `AdminCommerceTab` have been removed so every feature is unlocked.

---

## 6. Files Updated for Package Name (`com.hikmatix.soldier`)

Update these files when switching to a new `applicationId`:
1. `app/build.gradle.kts` — line 16 (`applicationId = "com.hikmatix.soldier"`)
2. `app/src/main/java/com/example/protection/FocusNotificationFilter.kt` — default `ownPackageName`
3. `app/src/test/java/com/example/V30FeaturesTest.kt` — line 100
4. `app/src/test/java/com/example/InstitutionPolicyEngineTest.kt` — line 23
5. `.github/workflows/quality-gate.yml` — package ID checks
6. `app/docs/APIC_V1_MATHEMATICS.md` — documentation reference

**Auto-regenerated by Firebase Setup (DO NOT hand-edit):**
- `app/google-services.json`
- `app/src/main/res/values/firebase_applet_config.xml` (`firestore_database_id` and `recaptcha_site_key`)
- `firebase.json` (`firestore[0].database` — verify it matches the new `firestore_database_id`!)

---

## 7. Checklist for Connecting a New AI Studio Project + New Firebase Project

1. **Push this entire repo to GitHub** (ensure `FIREBASE_MIGRATION_BLUEPRINT.md`, `firestore.rules`, `firebase.json`, `firestore.test.js`, `.github/workflows/quality-gate.yml`, and `.github/workflows/build-omnishield.yml` are all pushed).
2. **Create a brand-new AI Studio project** and import this GitHub repo.
3. **Create a new Firebase project** in Firebase Console (same Google account as AI Studio) and copy its **Project ID** (lowercase + hyphens from URL).
4. **In your first message in the new AI Studio project, paste this prompt:**
   > "Read `FIREBASE_MIGRATION_BLUEPRINT.md` and `firestore.rules` first. Change the Android `applicationId` to `<YOUR_NEW_PACKAGE_NAME>` (update all 4 code/test files listed in section 6), update `OmniShieldSoarSyncRepository.kt` to use `R.string.firestore_database_id`, provision Firebase into project ID `<YOUR_NEW_FIREBASE_PROJECT_ID>` with `firestore` and `ai_logic`, update `firebase.json` database ID if changed, deploy `firestore.rules`, verify `app/google-services.json` contains our debug SHA-1 `certificate_hash`, and confirm the app builds cleanly."
5. **Update GitHub Actions Secret:** After setup finishes, copy the new `app/google-services.json` contents into **GitHub → Repository → Settings → Secrets and variables → Actions → `GOOGLE_SERVICES_JSON`**.
6. **Verify CI:** Re-run `.github/workflows/quality-gate.yml` on GitHub and confirm `APK_HAS_FIREBASE=true` and all Firestore rules tests pass.
