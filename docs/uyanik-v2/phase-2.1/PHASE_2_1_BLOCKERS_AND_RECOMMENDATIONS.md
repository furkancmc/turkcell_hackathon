# Uyanık V2 — Phase 2.1 Blockers & Recommendations

**Date:** 2026-12-15  
**Current Status:** `PHASE 2.1 — IN PROGRESS`

---

## 1. Active Blockers Preventing Phase 2.1 Completion

### [BLK-P21-1] Zero Physical Android Devices Connected (Hardware Blocker)
- **Evidence:** `adb devices -l` shows only `emulator-5554` (`sdk_gphone16k_x86_64`, `ro.kernel.qemu=1`). Zero physical Samsung, Xiaomi, or Google Pixel devices are attached.
- **Impact:** All physical hardware acceptance gates (real cellular `CALL_SCREENING`, physical `arm64-v8a` latency/thermals, real battery drain `< 0.5%/hr`, OEM Doze alarm drift `< 30s`/`< 60s`, MIUI/One UI lock-screen `requestDismissKeyguard()`, and hardware Keystore HMAC reboot survival) remain **PENDING**.
- **Required Action (User):** Connect at least one physical Android phone (ideally Samsung/Xiaomi 3–4 GB RAM + Pixel Android 14/15) via USB with USB Debugging enabled and a test SIM installed, then authorize the next Phase 2.1 hardware run.

### [BLK-P21-2] Combined Singleton Steady-State Memory (`565.2 MB` VmRSS > `400 MB` Threshold)
- **Evidence:** On `emulator-5554`, holding both `MicRecognizerRuntime.shared` (`seda-v0.2`) and `ClassifierRuntime.shared` (`clf4` fp32) resident simultaneously yielded `Total PSS = 431.6 MB` and `VmRSS = 565.2 MB` after 5 consecutive sessions — exceeding the `< 400 MB` ASR RSS threshold (flagged as **FAIL (Memory)** by Qwen and LMK risk by Gemma & GLM).
- **Root Cause:** Neither singleton currently releases its native session when `QuestionActivity` finishes or on `onTrimMemory()`, AND `clf4` is currently `fp32` (`118.2 MB` on disk → `~202 MB` PSS resident). Notably, when `BenchmarkActivity` closed both sessions, `VmRSS` dropped back to `265.6 MB`.
- **Code Freeze Respected:** No source code was modified during Phase 2.1.
- **Proposed Remediation (Requires Coordinator Approval — Either Late Phase 2.1 or Phase 2.2):**
  1. **Minimal Memory-Residency Fix (Zero Model Change):** Add `ComponentCallbacks2.onTrimMemory()` / post-session idle release (or release `MicRecognizerRuntime` once ASR finishes and before `ClassifierRuntime` runs, or release `ClassifierRuntime` after returning `AlertScreen`) so ASR (`~170 MB`) and Classifier (`~202 MB`) do not sit resident simultaneously in background.
  2. **Phase 2.2 Model Compression:** Convert `clf4` ONNX `fp32` → `fp16` (~59 MB) to cut classifier native residency roughly in half while keeping `test` Macro F1 parity.

---

## 2. Recommended Next Step for Central Coordinator
1. Keep status at **`PHASE 2.1 — IN PROGRESS`** (do **not** advance to Phase 2.2 yet).
2. **Option A (Hardware First — Recommended):** Connect >=1 physical Android device (Samsung or Xiaomi 3–4 GB RAM preferred) via USB/ADB and run the exact same zero-edit Phase 2.1 protocol (performance, `dumpsys meminfo`/`VmRSS`, real cellular `CALL_SCREENING`, Doze alarm drift, lock-screen `SEC-H4`, Keystore reboot `SEC-H1`, and physical battery drain) to measure true `arm64-v8a` hardware behavior before approving any code change.
3. **Option B (Memory Residency Pre-Fix):** If the coordinator prefers fixing `[BLK-P21-2]` (`565.2 MB` combined VmRSS) before physical testing, authorize a minimal targeted Phase 2.1.1 code change to avoid simultaneous ASR + Classifier residency (bringing peak VmRSS `< 400 MB`) and re-verify before physical-device runs.
