# Uyanık V2 — Phase 2.1 Battery & Memory Results

**Date:** 2026-12-15  
**Status:** `PHASE 2.1 — IN PROGRESS` (Emulator Baseline Collected; Physical Devices Pending)

---

## 1. Repeated-Session Memory & Leak Tracking (`emulator-5554`, PID `8531`)

**Test Conditions:**
- Device: `emulator-5554` (`sdk_gphone16k_x86_64`, Android 15 / API 35, 3.83 GiB RAM, AC/emulator power).
- Scenario: Fresh process (`am force-stop com.uyanik.app`) → `MainActivity` → **5 consecutive full `QuestionActivity` voice sessions** (TTS prompt → `"2. Dinliyor"` → `"Cevabımı Bitirdim"` → `SignalClassifier` → `AlertScreen` + TTS → `"Tamam, Kapat"`), duration ~2m 11s.
- Tools: `adb shell dumpsys meminfo com.uyanik.app` and `adb shell grep VmRSS /proc/<pid>/status`.

| Snapshot | Native Heap PSS (kB) | Dalvik Heap PSS (kB) | Total PSS (kB) | Total RSS (kB) | `/proc/<pid>/status` VmRSS (kB) | ANR / OOM |
|---|---:|---:|---:|---:|---:|---|
| Before Session 1 (`MainActivity` idle) | `10,367` (10.4 MB) | `4,357` (4.4 MB) | `61,386` (61.4 MB) | `184,896` (184.9 MB) | `185,800` (185.8 MB) | 0 / 0 |
| After Session 1 (both singletons loaded) | `331,155` (331.2 MB) | `6,628` (6.6 MB) | `426,249` (426.2 MB) | `559,076` (559.1 MB) | `559,428` (559.4 MB) | 0 / 0 |
| After Session 3 | `333,383` (333.4 MB) | `8,376` (8.4 MB) | `430,466` (430.5 MB) | `564,160` (564.2 MB) | `563,200` (563.2 MB) | 0 / 0 |
| After Session 5 | `334,063` (334.1 MB) | `8,196` (8.2 MB) | `431,574` (431.6 MB) | `565,704` (565.7 MB) | `565,208` (565.2 MB) | 0 / 0 |

### Memory Analysis (Verified Findings)
1. **Stability Across Repeated Sessions:** After Session 1 loads both singletons (`MicRecognizerRuntime.shared` + `ClassifierRuntime.shared`), Native Heap stabilizes (`+2.2 MB` S1→S3, `+0.7 MB` S3→S5) and Dalvik Heap stays flat (`6.6 → 8.2 MB`). Zero crashes, zero ANRs, zero OOMs on PID `8531`.
2. **CRITICAL MEMORY FINDING (Threshold Violation on Combined Residency):**
   - Holding **both** `clf4` fp32 (`~202 MB` PSS delta) and `seda-v0.2` (`~170 MB` PSS delta) resident simultaneously pushes steady-state **Total PSS to `431.6 MB`** and **VmRSS to `565.2 MB`**, exceeding the `< 400 MB` ASR RSS threshold!
   - Even after `BenchmarkActivity` explicitly closed both `clf.close()` and `rec.close()` (`task-435`), post-benchmark `VmRSS` dropped back to `265.6 MB` (`Total PSS 164.9 MB`), proving that releasing unused native sessions frees ~270–300 MB of RSS immediately.
   - **Implication:** On 3–4 GB physical Samsung/Xiaomi devices, keeping both singletons permanently resident risks Android LMK (Low Memory Killer) background eviction. This is flagged as a **Phase 2.1/2.2 architectural finding** (no code modified during Phase 2.1 freeze).

---

## 2. Battery & Background Resource Measurements (`dumpsys batterystats`)

**Emulator Harness Run (NOT Valid for Physical Battery Acceptance):**
- Command: `adb shell dumpsys batterystats --reset` before the 5 consecutive sessions (~2m 11s), followed by `adb shell dumpsys batterystats com.uyanik.app`.
- Observed UID `u0a207` (`com.uyanik.app`): `Estimated power use: 0.00139 mAh` (`cpu=0.000973`, `audio=0.000414` over `13s 531ms`), zero runaway wake-locks.
- **Limitation:** Emulators run on virtual power profiles without real cellular/audio/PMIC hardware. Physical battery drain (`< 0.5%/hr` idle over 2 hours, `< 2%/min` active sessions, 10-session physical leak check) and real OEM Doze alarm drift (`< 30s` warn / `< 60s` hard fail) remain **PENDING PHYSICAL DEVICES**.
