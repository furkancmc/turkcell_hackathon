# Uyanık V2 — Phase 2.2 Increment 1 Test & Build Results

**Date:** 2026-12-16  
**Note:** Automated tests executed in JVM / Robolectric SDK 34 / Python `.venv`, plus live memory smoke test on `emulator-5554` (Android 15 x86_64). Physical-device validation remains deferred in Phase 2.1 (`IN PROGRESS`).

---

## 1. Test & Build Execution Summary

| Suite | Exact Command | Exit Code | Result |
|---|---|---:|---|
| **Android Unit Tests** | `cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks` | `0` | **51 passed, 0 failed, 0 errors, 0 skipped** (12 classes, 34s) |
| **Android Debug Build** | `cd android; .\gradlew.bat assembleDebug` | `0` | **BUILD SUCCESSFUL** (6s) |
| **Python Test Suite** | `.venv\Scripts\python.exe -m pytest -q asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py` | `0` | **43 passed, 2 skipped, 0 failed** (`3.11s`) |
| **Emulator Non-Empty ASR→Clf→ASR** | `adb -s emulator-5554 shell am start -W -n com.uyanik.app/.bench.BenchmarkActivity --ez verify_slot true` | `0` | **PASS** (5.44s offline Turkish speech → `seda-v0.2` exact match → `evict_asr` → `clf4` `RED` [4 signals] → `evict_classifier` → `seda-v0.2` #2 → `releaseIdle()`, peak `VmRSS = 381.1 MB < 400 MB`, 0 ANR/OOM/crash) |

---

## 2. Android Per-Class Breakdown (`testDebugUnitTest`)
- `com.uyanik.app.BenchUtilTest`: 3 passed
- `com.uyanik.app.CallPolicyTest`: 6 passed
- `com.uyanik.app.CallStateMachineTest`: 5 passed
- `com.uyanik.app.DecisionTest`: 4 passed
- `com.uyanik.app.FamilyMessageTest`: 7 passed
- `com.uyanik.app.ManifestSecurityTest`: **3 passed** (confirms zero prohibited permissions, backup rules, `BIND_SCREENING_SERVICE`)
- `com.uyanik.app.ModelSlotTest` *(New + Follow-Up)*: **6 passed** (`lruCapacityOneEnforcesMutualExclusivityBetweenAsrAndClassifier`, `concurrentRequestsSerializeWithoutClosingInFlightSession`, `closeFailureAndInitFailureLeaveSlotRecoverable`, `blankTextShortCircuitsWithoutEvictingAsr`, `trimMemoryDuringActiveInferenceDefersEvictionUntilCompletion`, `cancellationDuringAsrCleansUpAndAllowsClassifierSwitch`)
- `com.uyanik.app.ParityGoldenTest`: **1 passed** (200/200 text token-ID vectors + 64/64 decision subsets unchanged)
- `com.uyanik.app.RuntimeAndFlowTest`: 7 passed
- `com.uyanik.app.SecureCallerHasherTest`: 3 passed
- `com.uyanik.app.TrustedContactStoreTest`: 3 passed
- `com.uyanik.app.WordPieceTokenizerTest`: 3 passed

*(Compiler note: 2 benign Kotlin deprecation warnings on `TRIM_MEMORY_RUNNING_LOW` / `TRIM_MEMORY_RUNNING_CRITICAL` in `UyanikApplication.kt` — kept for Android 10–13 backward compatibility alongside `TRIM_MEMORY_UI_HIDDEN`.)*
