# Uyanık V2 — Phase 1 Test & Build Results

**Date:** 2026-12-15  
**Important Note:** All automated tests executed in JVM / Robolectric / Python `.venv`. **No physical Android device was used in Phase 1**; physical-device validation remains a Phase 2 gate.

---

## 1. Pre-Implementation Baseline vs. Phase 1 Final Results

| Suite | Phase 0 / Pre-Phase 1 Baseline | Phase 1 Final Result |
|---|---|---|
| Android Unit Tests (`testDebugUnitTest`) | 23 passed, 0 failed, 0 skipped (5 classes) | **43 passed, 0 failed, 0 skipped** (11 classes, 11s) |
| Android Debug Build (`assembleDebug`) | Exit 0 (`287,829,303` bytes) | **Exit 0 (`288,245,216` bytes / 288.2 MB)** |
| Python `pytest` (`.venv`, Python 3.12.9) | 42 passed, 2 skipped (baseline in new `.venv`) | **43 passed, 2 skipped** (2.08s, incl. 200 golden vectors) |
| Doc/Metric Consistency (`metrik_tablolari.py --check`, `sayi_dogrula.py --check`) | Exit 0 / Exit 0 | **Exit 0 / Exit 0** |

---

## 2. Exact Commands & Verified Outputs

### 2.1 Android Unit Tests (`cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks`)
- **Exit Code:** `0` (`BUILD SUCCESSFUL in 11s`, 26 actionable tasks executed)
- **Per-Class Breakdown (`android/app/build/test-results/testDebugUnitTest/*.xml`):**
  - `com.uyanik.app.BenchUtilTest`: 3 tests, 0 failures, 0 errors, 0 skipped (`0.003s`)
  - `com.uyanik.app.CallPolicyTest`: 6 tests, 0 failures, 0 errors, 0 skipped (`0.004s`)
  - `com.uyanik.app.CallStateMachineTest`: 5 tests, 0 failures, 0 errors, 0 skipped (`0.002s`)
  - `com.uyanik.app.DecisionTest`: 4 tests, 0 failures, 0 errors, 0 skipped (`0.001s`)
  - `com.uyanik.app.FamilyMessageTest`: 7 tests, 0 failures, 0 errors, 0 skipped (`0.006s`)
  - `com.uyanik.app.ManifestSecurityTest`: 3 tests, 0 failures, 0 errors, 0 skipped (`0.006s`)
  - `com.uyanik.app.ParityGoldenTest`: 1 test (asserting 200/200 text token-ID vectors + 64/64 decision subsets), 0 failures, 0 errors, 0 skipped (`0.056s`)
  - `com.uyanik.app.RuntimeAndFlowTest`: 5 tests (Robolectric SDK 34), 0 failures, 0 errors, 0 skipped (`2.723s`)
  - `com.uyanik.app.SecureCallerHasherTest`: 3 tests (Robolectric SDK 34), 0 failures, 0 errors, 0 skipped (`0.153s`)
  - `com.uyanik.app.TrustedContactStoreTest`: 3 tests (Robolectric SDK 34), 0 failures, 0 errors, 0 skipped (`0.100s`)
  - `com.uyanik.app.WordPieceTokenizerTest`: 3 tests, 0 failures, 0 errors, 0 skipped (`0.016s`)
- **Total:** **43 tests, 43 passed, 0 failed, 0 errors, 0 skipped.**

*(Note: During initial Robolectric setup on Turkish-locale Windows, Conscrypt threw `UnsatisfiedLinkError: no conscrypt_openjdk_jni-wındows-x86_64` due to `"Windows".toLowerCase()` with Turkish locale. Resolved cleanly by adding `jvmArgs("-Duser.language=en", "-Duser.country=US")` in `android/app/build.gradle.kts:testOptions.unitTests.all` and `@Config(sdk = [34])` for Robolectric 4.13.)*

### 2.2 Android Debug Build (`cd android; .\gradlew.bat assembleDebug`)
- **Exit Code:** `0` (`BUILD SUCCESSFUL in 3s`)
- **Artifact:** `android/app/build/outputs/apk/debug/app-debug.apk` — `288,245,216` bytes (`288.2 MB` decimal / `274.9 MiB`, +415 KB from `lifecycle-viewmodel-ktx` and new hardened Kotlin classes).

### 2.3 Python Test Suite (`.venv\Scripts\python.exe -m pytest -v ...`)
- **Command:** `.venv\Scripts\python.exe -m pytest -v asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py`
- **Exit Code:** `0`
- **Result:** **43 passed, 2 skipped, 0 failed** in `2.08s`.
  - The 2 skipped tests are in `demo/test_demo.py` (which checks for a local PyTorch/HF model directory or specific fixture path).
  - `classifier/test_parity_golden.py::test_parity_golden_200_vectors`: **PASSED** (200/200 text vectors + 64/64 decision subsets).
- **Consistency Checks:**
  - `.venv\Scripts\python.exe scripts/metrik_tablolari.py --check`: **Exit 0**
  - `.venv\Scripts\python.exe scripts/sayi_dogrula.py --check`: **Exit 0**
