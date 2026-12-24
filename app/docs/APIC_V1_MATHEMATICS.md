# HIKMATIX — APIC v1.0 Technical & Mathematical Specification

**Product:** Attar Prohori (`com.aistudio.hikmatixguard.hxqmpv`)  
**Core Engine:** APIC v1.0 (`Attar Prohori Intelligence Core`)  
**Mode:** 100% On-Device, Offline-First, Privacy-First

---

## 1. Architecture Overview

APIC is organized into pure-Kotlin, Android-framework-independent modules under `com.example.intelligence`:

- **`ApicModels.kt`**: Contracts, thresholds, baseline state, control levels (0–3), outcomes, and explainable decision output.
- **`DigitalGuardianEngine.kt` (Engine A — DGE)**:
  1. `HBA` — Human Behavior Analysis
  2. `PUA` — Predictive Usage Algorithm
  3. `ACR` — Adaptive Control Regulation (with hysteresis)
  4. `RPA` — Repetitive Pattern Analysis
  5. `IEM` — Intelligent Enforcement Mechanism
- **`HabitTransformationEngine.kt` (Engine B — HTE)**:
  6. `DCI` — Digital Compulsion Index (0–100 non-medical behavioral indicator)
  7. `FDI` — Focus Drift Intelligence
  8. `ULI` — Unnecessary Launch Identification
  9. `BRI` — Break Recovery Intelligence
  10. `HAI` — Habit Adaptation Intelligence (EWMA baseline learning)
  11. `SRI` — Self-Regulation Intelligence (friction relief rewarding resistance)
  12. `RRI` — Recovery & Relapse Intelligence (non-punitive setback recovery)
- **`OfflineCognitiveEngine.kt` (Engine C — OCI)**:
  13. `NFI` — Notification Fatigue Intelligence
  14. `FPI` — Focus Protection Intelligence
  15. `EAI` — Emergency-Aware Intelligence
- **`ApicDecisionEngine.kt`**: Unified 9-step explainable decision orchestrator.
- **`ApicRuntime.kt`**: Thread-safe bounded-memory runtime bridge connecting services & Compose UI.

---

## 2. Mathematical Formulas & Normalization

All scores are normalized to `[0, 100]` using smooth saturating transforms (`tanh`) and orthogonal weights so correlated metrics are never double-counted.

1. **Unlock Frequency Score (`HBA`)**
   $$r_u = 0.78 \cdot U_{10m} + 0.22 \cdot \frac{U_{60m}}{6}, \quad S_{\text{unlock}} = 100 \cdot \tanh\!\left(\frac{r_u}{R_u}\right)$$
   *(Default $R_u = 5.0$ unlocks/10m)*

2. **Repetitive Usage Score (`RPA`)**
   $$I_{\text{loop}} = 100 \cdot \tanh\!\left(0.55 \frac{L_{5m}}{R_L} + 0.30 \frac{W_{10m}}{R_W} + 0.45 \min(0.55, 0.22 P_{5m})\right)$$
   $$I_{\text{check}} = 0.55 \cdot 100\tanh(C_{30m}/5) + 0.45 \cdot 100\tanh(G_{30m}/4)$$
   $$S_{\text{rep}} = 0.58 I_{\text{loop}} + 0.42 I_{\text{check}}$$

3. **Session Duration Score (`HBA`)**
   $$S_{\text{dur}} = 65 \cdot \frac{\min(1.5, D_{\text{cont}}/R_D)}{1.5} + 35 \cdot \frac{\min(1.5, D_{\text{day}}/L_{\text{day}})}{1.5}$$

4. **Behavioral Deviation Score (`HBA`)**
   $$z_u = \max\!\left(0, \frac{U_{10m} - \hat{U}}{\hat{U}}\right), \quad z_w = \max\!\left(0, \frac{W_{10m} - \hat{W}}{\hat{W}}\right)$$
   $$S_{\text{dev}} = 100 \cdot \tanh\!\left(\frac{0.55 z_u + 0.45 z_w}{1.6}\right)$$

5. **Focus Interruption Score (`FDI`)**
   - Active Focus/Study: $S_{\text{focus}} = 65\tanh(I_{\text{sess}}/4) + 35\tanh(W_{10m}/6)$
   - Outside Focus: $S_{\text{focus}} = 45\tanh(W_{10m}/14)$

6. **Digital Compulsion Index (`DCI`, non-medical indicator)**
   $$\text{DCI} = \text{round}\big(0.25 S_{\text{unlock}} + 0.28 S_{\text{rep}} + 0.25 S_{\text{dur}} + 0.22 S_{\text{overrun}}\big)$$

7. **Adaptive Risk Score (`ACR`) with Hysteresis**
   $$R_{\text{raw}} = 0.44\,\text{DCI} + 0.16\,S_{\text{dev}} + 0.16\,S_{\text{focus}} + 0.12\,S_{\text{nfi}} + 0.12\,(100 \cdot p_{\text{uli}})$$
   $$R_{\text{adj}} = \text{round}\big(R_{\text{raw}}(0.72 + 0.28 c) \cdot F_{\text{pua}} \cdot F_{\text{sri}} \cdot F_{\text{sens}}\big)$$
   Stepping **down** requires dropping below $\text{enterThreshold} - \text{hysteresisBand}$ (default `6`).

8. **Intervention Effectiveness Score (`SRI`)**
   Evaluated from actual outcomes (`complied`: +60, no reopen in 60s: +25, risk drop: up to +15). High daily resistance (`>= 80%`) applies a `0.85x` relief multiplier to gradually lower friction and build independence.

9. **Habit Improvement Score (`HAI`)**
   $$S_{\text{imp}} = \text{clamp}_{0..100}\big(50 + 0.9(\widehat{\text{DCI}} - \text{DCI}) + 28(\rho_{\text{resist}} - 0.5)\big)$$
   Local EWMA baseline updates gently ($\alpha = 0.25$ cold start, $\alpha = 0.08$ mature).

### Worked Example
Suppose: $U_{10m}=6$, $U_{60m}=20$, $L_{5m}=4$, $W_{10m}=9$, $D_{\text{cont}}=25\text{m}$, $D_{\text{day}}=210\text{m}$, $L_{\text{day}}=180\text{m}$:
- $r_u = 4.68 + 0.73 = 5.41 \Rightarrow S_{\text{unlock}} \approx 79.4$
- $S_{\text{dur}} \approx 43.3 + 27.2 = 70.5$
- DCI reflects elevated compulsion cleanly bounded in `[0, 100]` without double-counting overlapping unlock thresholds.

---

## 3. Room Database Migration (`v6 → v7`)

All 12 existing tables remain intact. Two indexed tables are added via `HikmatixDatabase.MIGRATION_6_7`:
- `apic_behavior_snapshots` (indexed on `timestampMillis`, `dateKey`)
- `apic_interventions` (indexed on `timestampMillis`, `packageName`)

Both enforce automatic **30-day retention pruning** and provide one-tap local wipe (`clearAllApicLocalData()`).

---

## 4. Privacy, Security & Android Compliance

- Zero external AI API calls or cloud uploads for APIC telemetry.
- Firebase remains scoped exclusively to pre-existing Auth, Pro/Billing, Admin Console, and Parental sync.
- `EAI` unconditionally exempts emergency dialers, telecom, contacts, alarms, maps, messaging, keyboards, and system UI.
- Notification content is never copied into APIC — only package-level timestamps feed `NFI`.
- Bounded `ArrayDeque` / `ConcurrentHashMap` queues keep RAM footprint strictly constant.

---

## 5. Build, Verification & Delivery Status

- **Implemented:** Full 15-algorithm APIC v1.0 core (`com.example.intelligence.*`), Room v6→v7 safe migration, `GuardAccessibilityService` / `GuardNotificationListenerService` / `MainViewModel` integration, OLED Dark Theme (`#0A0A0C`, `#16161A`, `#27272A`), dedicated `ApicDashboardScreen` wired from `HomeScreen`, comprehensive `ApicIntelligenceCoreTest.kt` suite.
- **Preserved:** Smart Math Alarm, Morning QR Alarm, App Block, Study Lock, Focus Mode, YouTube Study Mode, Night Curfew, Local VPN DNS Guard, Adult Filter, SOLDIER/Fajr Guardian, Prayer Silence, Offline Journal/Vault, Sacred Suite, Quantum Predictor, Weekly Reports, Parental Control, Auth/Pro/Admin.
- **Known Environment Limits:** Robolectric tests requiring remote SDK 36 jars cannot download offline; JVM unit tests run locally against all APIC formulas and legacy engines. No device-owner bypass guarantees are claimed.
