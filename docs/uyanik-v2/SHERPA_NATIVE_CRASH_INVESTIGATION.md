# Uyanık V2 — Sherpa-ONNX Native Crash Investigation & Resolution

**Date:** 2026-12-15  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Branch:** `feature/uyanik-v2-foundation`  
**Platform:** Android 15 (API 35) — `sdk_gphone16k_x86_64` (16 KB page-size x86_64 emulator, `emulator-5554`)

---

## 1. Root Cause Summary (Verified)

Two distinct native-library packaging issues on Android 15 16 KB `x86_64` were identified from direct tombstone and logcat inspection:

### Primary Crash — `SIGSEGV` in `libsherpa-onnx-jni.so` During `dlopen`
- **Tombstone Evidence (`C:\Users\cemal\Desktop\uyanik-mic-log.txt`, lines 196–237):**
  - `ABI: 'x86_64'`, `Guest architecture: 'arm64'`, `Page size: 16384 bytes`
  - `signal 11 (SIGSEGV), code 1 (SEGV_MAPERR), fault addr 0x0000000000000008` (`Cause: null pointer dereference`) on thread `DefaultDispatch` (right after `W/libc: Access denied finding property "ro.hardware.chipname"`).
  - Backtrace: `#08 __loader_android_dlopen_ext` → `#07 do_dlopen` → `#06 __dl__ZN6soinfo17call_constructorsEv` → `#01 pthread_once` → `#00 base.apk!libsherpa-onnx-jni.so`.
  - **Verified Finding:** The crash occurred inside C++ static constructors during **`dlopen`**, *before* `OnlineRecognizer` construction, `AudioRecord` initialization, or `createStream()` ever ran. It was **not** a microphone permission bug and **not** a Kotlin/JNI lifetime bug.
- **Why It Happened:**
  - `android/app/build.gradle.kts` excluded `x86_64` (`abiFilters += listOf("arm64-v8a", "armeabi-v7a")` and `packaging.jniLibs.excludes += listOf("lib/x86/**", "lib/x86_64/**")`) under the erroneous comment that `sherpa-onnx-static-link-onnxruntime-2.0.3.aar` bundled a conflicting `libonnxruntime.so` for `x86_64`.
  - Direct inspection of `sherpa-onnx-static-link-onnxruntime-2.0.3.aar` proved **only** `jni/x86/` (32-bit) ships `libonnxruntime.so` (`26,491,148` bytes). **`jni/x86_64/libsherpa-onnx-jni.so` (`28,177,728` bytes) statically links ONNX Runtime and has zero conflict with `onnxruntime-android`.**
  - Excluding `x86_64` forced Android 15's x86_64 emulator to load `arm64-v8a/libsherpa-onnx-jni.so` via **Berberis ARM64 binary translation**, which segfaulted inside `libsherpa-onnx-jni.so` static constructors.

### Secondary Failure Discovered During Live End-to-End Verification — `onnxruntime-android:1.20.0` 16 KB ELF Alignment
- Once `libsherpa-onnx-jni.so` loaded natively on `x86_64` and `MicRecognizer` recorded cleanly, finishing listening (`"Cevabımı Bitirdim"`) triggered `SignalClassifier` (`OrtEnvironment.<clinit>`), which threw:
  - `java.lang.UnsatisfiedLinkError: dlopen failed: empty/missing DT_HASH/DT_GNU_HASH in ".../lib/x86_64/libonnxruntime4j_jni.so"`
- **Verified Finding:** `com.microsoft.onnxruntime:onnxruntime-android:1.20.0` did not ship 16 KB ELF-aligned `x86_64` `.so` segments required by Android 15 16 KB page-size kernels (`emu64xa16k`). Upgrading to `com.microsoft.onnxruntime:onnxruntime-android:1.22.0` (which supports Android 15 16 KB page alignment) resolved the linker failure immediately.

---

## 2. Changed Files (Minimal Targeted Changes)
1. `android/app/build.gradle.kts`:
   - Moved `ndk.abiFilters` into `buildTypes`:
     - `debug`: `abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")` (enables native `x86_64` on emulators, eliminating Berberis translation).
     - `release`: `abiFilters += listOf("arm64-v8a", "armeabi-v7a")` (keeps release ARM-only).
   - Updated `packaging.jniLibs.excludes` to `listOf("lib/x86/**")` (removed `"lib/x86_64/**"`).
   - Upgraded `com.microsoft.onnxruntime:onnxruntime-android` from `1.20.0` to `1.22.0` for Android 15 16 KB page alignment.
2. `android/app/src/test/java/com/uyanik/app/RuntimeAndFlowTest.kt`:
   - Added `rapidCancellationDuringListenRecoversCleanlyForNextSession` (verifies cancellation during active recording cleans up without lock leaks and recovers cleanly for TTS + classification).
   - Added `multipleConsecutiveVoiceSessionsCompleteWithoutOverlap` (verifies 4 consecutive TTS → mic → classify → TTS sessions with zero overlap).

Zero prohibited permissions were added (`INTERNET`, `READ_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `AccessibilityService` remain absent). Zero model assets were modified.

---

## 3. EVREN Specialist Reviews (All 4 Completed)

| Specialist | Model | Verdict | Summary |
|---|---|---|---|
| **DeepSeek** | `deepseek-v4.1-flash` | **CONFIRMED / APPROVE** | Confirmed `SIGSEGV` at `dlopen`/`call_constructors` → `pthread_once` is a Berberis arm64→x86_64 translation failure, not app code; endorsed shipping native `x86_64` and checking 16 KB alignment. |
| **GLM** | `glm-5.3` | **APPROVE** *(succeeded on retry with concise prompt; 17s)* | Confirmed crash was Berberis translation, not a JNI lifetime bug; verified `initMutex`/`sessionMutex`/`audioMutex` have disjoint scopes (no lock-order inversion) and `finally` releases `stream`/`AudioRecord`. |
| **Gemma** | `gemma-4-31b` | **APPROVE** | Endorsed `debug`-only `x86_64` ABI inclusion (avoids inflating production ARM release) and `MicRecognizerRuntime` singleton `Dispatchers.IO` + dual-mutex lifecycle. |
| **Qwen** | `qwen3.8-flash-next` | **APPROVE** | Approved root-cause fix and regression tests; noted multi-thread rapid toggle stress and long-run memory checks as useful future physical-device QA additions. |

---

## 4. Test & Build Results
- **Android Unit Tests:** `cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks`
  - **Exit Code:** `0` — **45 passed, 0 failed, 0 errors, 0 skipped** across all 11 test classes (including `RuntimeAndFlowTest` 7/7, `ManifestSecurityTest` 3/3, `ParityGoldenTest` 200 text + 64 decision vectors).
- **Android Debug Build:** `cd android; .\gradlew.bat assembleDebug`
  - **Exit Code:** `0` (`BUILD SUCCESSFUL`).
- **Python Test Suite:** `.venv\Scripts\python.exe -m pytest -v asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py`
  - **Exit Code:** `0` — **43 passed, 2 skipped, 0 failed**.

---

## 5. Live Android 15 x86_64 Emulator Verification (`emulator-5554`)
- **Reinstall:** `adb -s emulator-5554 install -r android\app\build\outputs\apk\debug\app-debug.apk` → **`Success` (`INSTALL_EXIT=0`)**.
- **Native ABI Confirmed:** `dumpsys package com.uyanik.app` → **`primaryCpuAbi=x86_64`** (zero Berberis ARM translation).
- **Native Library Loads Confirmed in `logcat`:**
  - `Load .../base.apk!/lib/x86_64/libsherpa-onnx-jni.so ...: ok`
  - `Load .../base.apk!/lib/x86_64/libonnxruntime4j_jni.so ...: ok`
- **Two Consecutive End-to-End Voice Sessions (`PID_START=7714` → `PID_FINAL=7714`, Zero Crashes):**
  1. **Session 1:** Opened `MainActivity` → tapped `"Biri Aradı / Şüphelendim"` → TTS read Turkish prompt → `MicRecognizer` loaded `seda-v0.2` natively and entered `"2. Dinliyor"` (`S1_PID_LISTEN=7714`, past the 12s crash window) → tapped `"Cevabımı Bitirdim"` → `SignalClassifier` loaded `clf4` ONNX natively and completed classification → `AlertScreen` displayed `"SORUN GÖRÜNMÜYOR"` + TTS response (`S1_PID_DONE=7714`) → tapped `"Tamam, Kapat"` cleanly.
  2. **Session 2:** Immediately launched a second voice session → `"2. Dinliyor"` (`S2_PID_LISTEN=7714`) → `"Cevabımı Bitirdim"` → `"SORUN GÖRÜNMÜYOR"` (`S2_PID_DONE=7714`) → `"Tamam, Kapat"` (`PID_FINAL=7714`).
  3. **Logcat Crash Check:** Zero `SIGSEGV`, zero `FATAL EXCEPTION`, zero `berberis`.

---

## 6. Remaining Limitations
- The emulator automated verification exercised silence/ambient mic input (producing empty/non-fraud transcript → `GREEN` `"SORUN GÖRÜNMÜYOR"`). Live spoken Turkish microphone audio (human voice speaking scam phrases into host mic routed to emulator) should be spot-checked interactively by the user, and physical ARM64 Android device testing remains a Phase 2 gate.
- No commits, pushes, or deployments were performed. Waiting for central coordinator review.
