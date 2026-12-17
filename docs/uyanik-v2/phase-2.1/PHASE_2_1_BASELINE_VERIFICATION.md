# Uyanık V2 — Phase 2.1 Baseline Verification

**Date:** 2026-12-15  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Status:** `PHASE 2.1 — IN PROGRESS`  
**Code Freeze Verification:** Zero application source files, manifests, Gradle dependencies, or model assets were modified in Phase 2.1.

---

## 1. Document Path Discovery
The prompt referenced `docs/uyanik-v2/phase-1/PHASE_1_CLOSURE.md` and `docs/uyanik-v2/phase-2.1/PHASE_2_1_EXECUTION_PLAN.md`. Actual verified locations in the repository are:
- `C:\Users\cemal\Desktop\UYANIK-V2\docs\uyanik-v2\PHASE_1_CLOSURE.md`
- `C:\Users\cemal\Desktop\UYANIK-V2\docs\uyanik-v2\PHASE_2_1_EXECUTION_PLAN.md`

Both documents were read in full prior to execution.

---

## 2. Git & Workspace Baseline (Freshly Verified)
- **Active Branch:** `feature/uyanik-v2-foundation`
- **Last Committed HEAD:** `5ee19fb` (`data: sentetik serbest anlatım test seti (LLM üretimi 50 kayıt, 10'u seçildi)`), with all Phase 1 accepted hardening changes present in the working tree (uncommitted per Phase 1 & Phase 2.1 no-commit rules).
- **Model Assets:** Untouched (`outputs/clf4/onnx/`, `models/seda-v0.2/`, `android/app/src/main/assets/`).

---

## 3. Android Gradle, ABI & Runtime Configuration (Verified from `android/app/build.gradle.kts`)
- **ONNX Runtime Mobile:** `com.microsoft.onnxruntime:onnxruntime-android:1.22.0` (line 62 — supports Android 15 16 KB ELF alignment).
- **Sherpa-ONNX AAR:** `files("libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar")` (line 65).
- **Debug vs. Release ABI Split:**
  - `debug`: `ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }` (line 21 — enables native `x86_64` on Android Studio emulators without Berberis ARM64 translation).
  - `release`: `ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }` (line 25 — ARM-only for production).
- **JNI Packaging Excludes:** `packaging { jniLibs { excludes += listOf("lib/x86/**") } }` (line 38 — excludes 32-bit `x86` duplicate `libonnxruntime.so` only).

---

## 4. Live Automated Test Baseline (Freshly Re-Executed)

| Suite | Exact Command | Exit Code | Result |
|---|---|---:|---|
| Android Unit Tests | `cd android; .\gradlew.bat testDebugUnitTest` | `0` | **45 passed, 0 failed, 0 skipped** (UP-TO-DATE / green across 11 classes incl. `ManifestSecurityTest` & `ParityGoldenTest`) |
| Python Test Suite | `.venv\Scripts\python.exe -m pytest -q asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py` | `0` | **43 passed, 2 skipped, 0 failed** (`2.30s`) |

---

## 5. Doze Threshold Clarification (Verified Directly from `PHASE_2_1_EXECUTION_PLAN.md`)
From `docs/uyanik-v2/PHASE_2_1_EXECUTION_PLAN.md` Section 6:
- **`< 30s`:** Warning / target drift threshold for `AlarmManager` ongoing-call guard under Doze (`Doze alarm drift < 30s (warn)`).
- **`< 60s`:** Hard-fail / blocker threshold (`< 60s (hard fail)` — delay `> 60s` is a FAIL/blocker).
