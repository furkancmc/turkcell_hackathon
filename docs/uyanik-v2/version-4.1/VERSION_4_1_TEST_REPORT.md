# UYANIK V2 — Version 4.1 Test Report & Execution Ledger

**Date:** 2026-12-20  
**Verification Policy:** Risk-based single Level 3 release pass + targeted physical `SM-X207` smoke check. Historical V4.0 baselines are never mixed with current V4.1 runs.

---

## 1. Test Execution Ledger (Version 4.1)

| Timestamp (UTC) | Level | Command | Reason | Result |
|---|---|---|---|---|
| 2026-12-19T21:30Z | Level 3 | `.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease bundleRelease lintDebug` | Single full release verification of all V4.1 changes | **PASS** (`GRADLE_EXIT=0`, 4m40s) |
| 2026-12-19T21:31Z | Level 2 | `adb -s R9PW408N3MZ install -r app-debug.apk` + cold launch `MainActivity` | Physical ARM64 install & startup smoke | **PASS** (Cold `4123 ms`, `APP_FATAL_COUNT=0`) |
| 2026-12-19T21:33Z | Level 2 | `ACTION_SEND` Turkish phishing SMS + tap `Mesajı İncele` + screenshot on `SM-X207` | Verify landscape (`1920x1200`) auto-scroll fix | **PASS** (Auto-scroll confirmed visually, `APP_FATAL_COUNT=0`) |
| 2026-12-19T21:34Z | Tooling | `.\.venv\Scripts\python.exe tools\engineering-control-center\collect_metrics.py` | Generate real `dashboard.json` from Gradle/Git/ADB | **PASS** (exit 0) |

---

## 2. Automated Unit Test Results (NEW V4.1 RUN)
- **Status:** `PASS` — **149 / 149 tests passed** (`0` failures, `0` errors, `0` skipped).
- **Delta vs V4.0:** `+2` new unit tests in `Version41LifecycleTest.kt`:
  1. `modelIdleCoordinatorSchedulesAndCancelsOnActivity`: verifies 60s idle auto-eviction schedules cleanly, cancels when `notifyActive()` is called, and fires once after inactivity.
  2. `localAiDiagnosticsRingBufferIsBoundedAndZeroPii`: verifies 32-entry ring buffer cap and static source guard confirming zero `android.util.Log` or `SharedPreferences` usage.
- **Note:** `Version41LifecycleTest.kt` emitted 3 non-blocking Kotlin test-only opt-in warnings (`ExperimentalCoroutinesApi` for `runTest` / `advanceTimeBy`). Main source compiled with **0 warnings**.

---

## 3. Android Lint Results (`lintDebug` — NEW V4.1 RUN)
- **Errors:** `0`
- **Warnings:** `19`
  - `MissingApplicationIcon`: **`1 → 0`** (FIXED)
  - `AutoboxingStateCreation`: **`9 → 1`** (FIXED in `ProtectPrototypeApp.kt` & `AssistantScreen.kt`; 1 remaining in untouched file)
  - `ModifierParameter`: `8`
  - `GradleDependency`: `5`
  - `ApplySharedPref`: `4`
  - `ChromeOsAbiSupport`: `1`
  - `ObsoleteSdkInt`: `1` (introduced by `mipmap-anydpi-v26` folder when `minSdk = 29`; harmless, can be moved to `mipmap-anydpi` in a future cleanup)

---

## 4. Physical Device Verification (`SM-X207`, `R9PW408N3MZ`)
- **Device:** Samsung Galaxy Tab A8 (`SM-X207`, Android 14, SDK 34, `arm64-v8a`, `PAGE_SIZE=4096`, `1920x1200` landscape).
- **Install & Launch:** Streamed install `Success`; cold start `4123 ms`; `APP_FATAL_COUNT=0`.
- **Landscape SMS Auto-Scroll:** Verified visually via [01_smx207_sms_autoscroll.png](screenshots/01_smx207_sms_autoscroll.png). Tapping `Mesajı İncele` automatically scrolled to reveal the risk guidance ("NE YAPMALISINIZ?" + "SONRAKİ ADIMLAR") without manual scrolling.
  - *UX Observation (Honest):* `scrollState.animateScrollTo(scrollState.maxValue)` scrolls to the bottom of the result card; a future enhancement using `BringIntoViewRequester` on the top risk badge header would surface the risk severity banner first.
- **Not Re-Run (Historical V4.0 Baselines Preserved):** ASR latency (`~9.0 s`), `ModelSlot` peak RSS (`380.6 MB`), and `clf4` reload latency (`6.44–6.47 s`) are explicitly marked `HISTORICAL` in the Engineering Control Center because neither `ModelSlot.kt` nor model assets changed.
- **Blocked (Hardware/Signing):** Cellular `CALL_SCREENING`, physical 16 KB kernel execution, and signed minified release APK device smoke remain `BLOCKED`.
