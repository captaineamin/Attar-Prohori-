# Attar Prohori — Permanent Quality Gate Guide

This document defines the permanent automated Quality Assurance, Security Verification, Performance Benchmarking, and Release Gate process for **Attar Prohori**.

## Architecture

All testing and audit engines live under `app/src/test/java/com/example/qa/` so **zero test or scanner code ships in the production APK**:

1. **`FeatureTestEngine`** — Verifies every core implemented module is mapped to real automated test suites.
2. **`SecurityAuditEngine`** — OWASP MASVS static baseline checks (exported components, least-privilege permissions, backup/extraction rules, hardcoded secrets, Firebase Security Rules, cleartext traffic, debug PII logging, dangerous APIs, release build flags, plus honest SCA/DAST status).
3. **`UIUXVerificationEngine`** — Checks Play Policy app title compliance, Compose `testTag` coverage, `48.dp` touch targets, responsive compact layout rules, and flash-free Android 12+ splash config.
4. **`PerformanceTestEngine`** — Runs deterministic JVM micro-benchmarks against `qa/benchmark_baseline.json` and transparently marks device-only benchmarks (cold/warm startup, UI jank, battery, background overhead) `NOT_TESTED` without hardware.
5. **`RegressionTestEngine`** — Parses real Gradle JUnit XML reports (`app/build/test-results/testDebugUnitTest/TEST-*.xml`) across the permanent regression suite catalog.
6. **`DeviceCompatibilityEngine`** — Checks SDK alignment (API 24–36), optional hardware flags, `PendingIntent` mutability, and CI emulator matrix coverage (`24, 29, 34, 36`).
7. **`ReleaseGateController`** — Enforces release blocking rules and validates owner-approved exceptions.

## Running Locally

```bash
# 1. Compile debug APK
./gradlew :app:assembleDebug --no-configuration-cache

# 2. Run Android Lint
./gradlew :app:lintDebug --no-configuration-cache

# 3. Run unit, Robolectric & Quality Gate engines
./gradlew :app:testDebugUnitTest --no-configuration-cache

# 4. Consolidate real XML/JSON results, history & Admin QC asset
python3 scripts/run_quality_gate.py --sync-assets

# 5. Update benchmark baseline (only after intentional optimization)
python3 scripts/run_quality_gate.py --save-baseline --sync-assets
```

## CI Pipeline (GitHub Actions)

`.github/workflows/quality-gate.yml` runs on pull requests and pushes to `main`, `master`, or `develop`:
- Debug compilation, Android Lint, full unit/Robolectric/QA Gate suite
- Release build configuration check
- Dependency inventory & OSV-Scanner check
- Firestore Security Rules emulator test suite (`firestore.test.js`)
- Android Emulator matrix across API **24**, **29**, **34**, and **36**
- Artifact upload of JUnit XMLs, Lint HTML, QA JSON, and `docs/PRODUCTION_READINESS_REPORT.md`

## Release Gate Policy

A production release is automatically **`BLOCKED`** when any of the following occur:
- Any unresolved **`CRITICAL`** security vulnerability
- Any failed **critical functional** check
- Any failed **core regression** suite
- Failed **release/compile build** verification
- Any failed **required privacy/security** check

Documented owner exceptions:
- Permitted **only** for non-`CRITICAL` findings
- Require verified owner identity (`mstrotnakhatun24ph@gmail.com`), explicit reason, risk summary, and future expiry timestamp
- Recorded permanently in the immutable Firestore `/admin_logs` audit trail
- **Never** permitted to bypass a `CRITICAL` security vulnerability

## Truthfulness Rule

Never invent passing counts. Any check that requires physical devices, KVM emulators, dynamic penetration testing, or external CI scanners reports **`NOT_TESTED`** until actually executed.
