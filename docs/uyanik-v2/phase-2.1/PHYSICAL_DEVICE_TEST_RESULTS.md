# Uyanık V2 — Phase 2.1 Physical Device Test Results

**Date:** 2026-12-17  
**Phase Status:** **IN PROGRESS** — **PHYSICAL DEVICE VALIDATION DEFERRED**  
**Physical Device Connected:** **NONE** (`0` physical devices attached; only `emulator-5554` `x86_64` detected).  
**Planned Future Physical Device (Not Validated):** Samsung Galaxy Tab A8 (`SM-X207`, Android 14) — ABI **not** assumed; must be verified via ADB. All physical-device test cases below remain **`NOT TESTED`** until actual execution on the device.  
**Overall Execution Status:** **BLOCKED — PHYSICAL DEVICE REQUIRED**

---

## Matrix A–H Status (Zero Fabricated Results)

| Group | Status | Blocker / Reason |
|---|---|---|
| **A. Installation & Startup** | **BLOCKED (NOT TESTED)** | No physical ARM64 device connected (`emulator-5554` is `x86_64`, excluded as substitute). |
| **B. Native Runtime Compatibility** | **BLOCKED (NOT TESTED)** | Requires real ARM64 kernel/CPU execution (`dlopen`, Sherpa-ONNX, ONNX Runtime, `VmRSS`, RTF). *Static ELF64 16 KB alignment: PASS (see `ARM64_COMPATIBILITY_AUDIT.md`).* |
| **C. Call Protection** | **BLOCKED (NOT TESTED)** | Requires real SIM/telephony stack & OEM `ROLE_CALL_SCREENING` (Samsung/Xiaomi/Pixel). |
| **D. SMS Protection** | **BLOCKED (NOT TESTED)** | Requires physical ARM64 device. *(Previously verified on `x86_64` emulator in Phase 3.2.1; not counted as physical ARM64.)* |
| **E. URL Protection** | **BLOCKED (NOT TESTED)** | Requires physical ARM64 device. *(Previously verified on `x86_64` emulator in Phase 3.2.2; not counted as physical ARM64.)* |
| **F. Unified Protection** | **BLOCKED (NOT TESTED)** | Requires physical ARM64 device. *(Previously verified on `x86_64` emulator in Phase 3.2.3; not counted as physical ARM64.)* |
| **G. Accessibility & Device Behavior** | **BLOCKED (NOT TESTED)** | Requires physical ARM64 device (live TalkBack audio, rotation, Keystore reboot survival). |
| **H. Stability & Resource Use** | **BLOCKED (NOT TESTED)** | Requires physical ARM64 device (`batterystats`, Doze alarm latency, CPU/thermal, 10-session RSS). |

## Static / Automated Checks Verified Without Physical Hardware

| Check | Status | Evidence |
|---|---|---|
| APK ARM64 ABI packaging & ELF64 16 KB alignment | **PASS** | All 4 `lib/arm64-v8a/*.so` are `EM_AARCH64`, stored uncompressed, 16 KB ZIP-offset aligned, `PT_LOAD p_align = 16384`. |
| Uncompressed ML assets | **PASS** | All 7 `.onnx`/`.txt`/`.json` assets stored uncompressed. |
| Android unit tests (latest verified tree, untouched in Phase 2.1) | **PASS** | `112/112 PASS` (`0` fail, `0` err, `0` skip). |
| Debug APK build (latest verified tree, untouched in Phase 2.1) | **PASS** | `assembleDebug` `BUILD_EXIT=0` (`339,755,048` bytes). |
