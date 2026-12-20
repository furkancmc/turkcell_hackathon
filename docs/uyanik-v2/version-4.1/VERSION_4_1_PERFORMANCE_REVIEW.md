# Version 4.1 — Performance & Memory Review

**Date:** 2026-12-20  
**Hardware Reference:** Physical Samsung Galaxy Tab A8 (`SM-X207`, `arm64-v8a`, Android 14, `2,564,172 KB` / ~2.45 GB usable RAM, 4 KB kernel).

---

## 1. Measured Physical Memory & Latency Baseline (`SM-X207`)

| Scenario | Total PSS | Total RSS | Native Heap PSS | Latency / Notes |
|---|---:|---:|---:|---|
| Cold launch (`MainActivity`) | 103.7 MB | 181.5 MB | 11.7 MB | `TotalTime: 2869 ms` |
| Idle Protect Home | 78.5 MB | 147.1 MB | 9.0 MB | No ML model loaded |
| Sherpa-ONNX `seda-v0.2` ASR active | 290.5 MB | 361.7 MB | 192.2 MB | `load_asr` ~9.0 s |
| After ASR close (still resident) | 298.3 MB | **371.7 MB** (380,620 KB) | **199.0 MB** (203,766 KB) | Stays resident until switch/release/trim |
| `clf4` after ASR eviction | 244.9 MB | 296.4 MB | 141.0 MB | ASR evicted cleanly before `clf4` load |
| `clf4` Cycle 2 reload + infer | 305.3 MB | **371.1 MB** (379,964 KB) | 206.5 MB | `6.47 s` UI-poll wall time (warm/ml_cache) |
| After `releaseIdle()` #2 | 172.1 MB | 237.9 MB | 73.0 MB | Lower than Release #1 → **zero leaks** |

---

## 2. Prioritized Performance Findings

### PERF-41-01 — Idle Native Heap Residency After Voice/Text Sessions
- **Classification:** Improvement Opportunity
- **Exact File / Component:** `ml/ModelSlot.kt`, `UyanikApplication.kt`
- **Observed Evidence:** `203.8 MB` Native Heap remains allocated after `QuestionActivity` closes until evicted. On a 2.45 GB usable RAM device, this increases LMK (low-memory killer) pressure during multitasking.
- **Root Cause:** No bounded idle timeout eviction; `UyanikApplication.kt:16-17` relies on deprecated `TRIM_MEMORY_RUNNING_LOW`/`CRITICAL` constants.
- **Impact:** Higher background RAM footprint on 3 GB RAM devices.
- **Severity / Priority:** High / P1
- **Proposed Remediation:** Replace deprecated `TRIM_MEMORY_RUNNING_*` checks with `TRIM_MEMORY_UI_HIDDEN` / `TRIM_MEMORY_BACKGROUND` (API 29–35 compatible) and add a bounded idle auto-eviction policy (owner-approved if touching `ModelSlot.kt`).
- **Required Regression Tests:** `ModelSlotTest` idle-eviction timing + `SM-X207` `dumpsys meminfo` before/after backgrounding.
- **Touches Protected Component?** `UyanikApplication.kt` (No); `ModelSlot.kt` (Yes — requires owner approval).

### PERF-41-02 — First-Run 118 MB `model.onnx` Copy Latency Without Progress Feedback
- **Classification:** Improvement Opportunity (Perceived Performance + UX)
- **Exact File / Component:** `ml/SignalClassifier.kt` (`ml_cache` extraction) & `ui/prototype/AssistantScreen.kt`
- **Observed Evidence:** On `SM-X207`, first-ever `clf4` invocation (including copying `118.19 MB` `model.onnx` from APK assets into `noBackupFilesDir/ml_cache/` + ORT session creation) took significantly longer than subsequent `ml_cache` reloads (~6.47 s). UI only showed static `"Cihaz içinde inceliyorum..."`.
- **Root Cause:** Synchronous first-run asset copy runs inside cold classifier initialization with no distinct preparation state surfaced to UI.
- **Impact:** Elderly users may assume the app froze on first use and abandon or force-close it.
- **Severity / Priority:** Medium / P2
- **Proposed Remediation:** Surface a clear first-run Turkish preparation state (`"Yerel model ilk kez hazırlanıyor, lütfen bekleyin..."` + indeterminate progress indicator) in `AssistantScreen` when `ml_cache/model.onnx` does not yet exist.
- **Required Regression Tests:** Unit test for preparation-state helper + `SM-X207` fresh-cache cold-start check.
- **Touches Protected Component?** No (UI state check against existing cache path; `SignalClassifier.kt` unchanged).

### PERF-41-03 — Compose `AutoboxingStateCreation` (9 Lint Warnings)
- **Classification:** Confirmed Defect (Minor Allocation Overhead)
- **Exact File / Component:** `ui/prototype/ProtectPrototypeApp.kt`, `ui/prototype/AssistantScreen.kt` (9 sites reported by `lintDebug`)
- **Observed Evidence:** `lintDebug` flagged 9 `mutableStateOf<Int>` / `mutableStateOf<Long>` allocations that box primitives on every state update.
- **Root Cause:** Legacy `mutableStateOf(0)` / `mutableStateOf(1L)` instead of `mutableIntStateOf(0)` / `mutableLongStateOf(1L)`.
- **Impact:** Minor unnecessary GC allocations during recomposition; clutters lint output.
- **Severity / Priority:** Low / P3
- **Proposed Remediation:** Replace all 9 sites with `mutableIntStateOf` / `mutableLongStateOf`.
- **Required Regression Tests:** `lintDebug` confirms `AutoboxingStateCreation = 0`; `147/147` unit tests pass.
- **Touches Protected Component?** No.

### PERF-41-04 — Release APK Size (`271.33 MB`)
- **Classification:** Improvement Opportunity
- **Exact File / Component:** `android/app/build.gradle.kts`
- **Observed Evidence:** `app-release-unsigned.apk` is `271.33 MB` (`isMinifyEnabled = false`; bundles both `arm64-v8a` and `armeabi-v7a` native libs + `118.19 MB` FP32 `model.onnx` + `72.8 MB` `seda`).
- **Root Cause:** Unminified DEX/resources + dual-ABI fat APK (rather than AAB / per-ABI splits) + FP32 classifier weights.
- **Impact:** Large download/install footprint for elderly users on limited mobile data or 32 GB storage devices.
- **Severity / Priority:** Medium / P2
- **Proposed Remediation:** (1) Enable R8 + resource shrinking (WS2); (2) evaluate Android App Bundle (`bundleRelease`) for Play Store ABI delivery without dropping `armeabi-v7a` support unless owner explicitly approves dropping 32-bit ARM. *(Do NOT replace FP32 `model.onnx` without separate owner approval and Phase 2.2 Increment 4 calibration gate.)*
- **Required Regression Tests:** `assembleRelease` + `bundleRelease` + physical ARM64 verification.
- **Touches Protected Component?** No (model assets untouched).
