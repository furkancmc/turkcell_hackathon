# Uyanık V2 — Phase 1 Closure Record

**Closure Date:** 2026-12-15  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Branch:** `feature/uyanik-v2-foundation`  
**Status:** **ACCEPTED & CLOSED** (by Central Coordinator)  
**Next Authorized Step:** Coordinator review of [PHASE_2_1_EXECUTION_PLAN.md](PHASE_2_1_EXECUTION_PLAN.md). Phase 2 implementation has **not** begun.

---

## 1. Phase 1 Delivered Scope (All Completed & Verified)

| Workstream | Delivered Changes | Status |
|---|---|---|
| **Task A — ML Runtime** | File-backed singleton `ClassifierRuntime` (`noBackupFilesDir/ml_cache/classifier/`, 64 KB streaming atomic `.tmp`→rename, `OrtEnvironment.createSession(path, opts)`), eliminating 118.2 MB JVM `ByteArray` heap loads; coroutine `Mutex` guarding init/inference/disposal; `isEffectivelyBlank()` short-circuit. | **DONE** |
| **Task B — ASR Threading** | Off-Main-Thread singleton `MicRecognizerRuntime` (`Dispatchers.IO` `initMutex` + `sessionMutex`); `AudioRecord.STATE_INITIALIZED` check & guarded `finally` release; `QuestionViewModel` + `VoiceSessionCoordinator` (`audioMutex`) enforcing strict TTS/mic mutual exclusion; `QuestionActivity.onNewIntent()` + safe localized errors. | **DONE** |
| **Task C — Call State Machine** | Pure-Kotlin `CallStateMachine` (`IDLE \| RINGING_UNKNOWN \| ACTIVE_UNKNOWN`) using monotonic `SystemClock.elapsedRealtime()` + `Settings.Global.BOOT_COUNT`; eliminates missed-call → outgoing-call race; `OngoingCallGuardReceiver` uses `ELAPSED_REALTIME_WAKEUP` + `EXTRA_CALL_ID`. | **DONE** |
| **Task D — Security (`SEC-H1..H4`)** | `SEC-H1`: `SecureCallerHasher` (Android Keystore `HmacSHA256`, E.164 normalization, `SCHEMA_VERSION=2` deleting legacy plaintext `tuz` & hashes, fail-closed `null`, `data_extraction_rules.xml` & `backup_rules.xml`). `SEC-H2`: `CallStateReceiver` `TelephonyManager.callState` cross-check + `UyanikScreeningService` gating. `SEC-H3`: E.164 validation at `TrustedContactStore.save()` + `ACTION_DIAL` validation & `ActivityNotFoundException` catch. `SEC-H4`: `LockScreenGuard` scrubbing UI + TTS PII when locked and fail-closed `requestDismissKeyguard()` gate. | **DONE** |
| **Task E — Python/Kotlin Parity** | Unicode `Cc`/`Cf` stripping + `MAX_INPUT_CHARS = 4096` in `WordPieceTokenizer.kt` & `wordpiece_ref.py`; raw-float pre-threshold comparison in `demo/engine.py`; 200-text + 64-decision golden vector harness (`parity_golden_200.json`). | **DONE** |
| **Android 15 `CALL_SCREENING` Role Fix** | Corrected `UyanikScreeningService` binding permission in `AndroidManifest.xml` from nonexistent `BIND_SCREEN_CALL_SERVICE` to official `android.permission.BIND_SCREENING_SERVICE`; added exact manifest regression check in `ManifestSecurityTest.kt`. Verified `cmd role add-role-holder` & `get-role-holders` → `com.uyanik.app` on Android 15 emulator. | **RESOLVED** |
| **Sherpa-ONNX Native Crash & 16 KB Alignment Fixes** | **ABI Fix:** Enabled native `x86_64` in `debug` `abiFilters` (keeping `release` ARM-only and `lib/x86/**` excluded) after tombstone/AAR proof showed `SIGSEGV` in `linker64::call_constructors` under Berberis ARM64 translation and zero `libonnxruntime.so` conflict on `x86_64`. **16 KB Page-Size Fix:** Upgraded `onnxruntime-android` `1.20.0` → `1.22.0` to resolve Android 15 16 KB ELF `DT_HASH` `UnsatisfiedLinkError` in `libonnxruntime4j_jni.so`. Verified 2 consecutive live voice sessions on Android 15 x86_64 emulator (`PID 7714`, zero crashes). | **RESOLVED** |

---

## 2. Preserved Final Verification & Test Results

- **Android Unit Tests (`cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks`):** Exit `0` — **45 passed, 0 failed, 0 errors, 0 skipped** across 11 classes (`BenchUtilTest` 3, `CallPolicyTest` 6, `CallStateMachineTest` 5, `DecisionTest` 4, `FamilyMessageTest` 7, `ManifestSecurityTest` 3, `ParityGoldenTest` 1 [200 text + 64 decision vectors], `RuntimeAndFlowTest` 7, `SecureCallerHasherTest` 3, `TrustedContactStoreTest` 3, `WordPieceTokenizerTest` 3).
- **Android Debug Build (`cd android; .\gradlew.bat assembleDebug`):** Exit `0` (`BUILD SUCCESSFUL`).
- **Python Suite (`.venv\Scripts\python.exe -m pytest -v ...`):** Exit `0` — **43 passed, 2 skipped, 0 failed** (including `classifier/test_parity_golden.py::test_parity_golden_200_vectors`), plus `metrik_tablolari.py --check` (`0`) and `sayi_dogrula.py --check` (`0`).
- **Android 15 x86_64 Emulator (`emulator-5554`, API 35, 16 KB page size):**
  - `primaryCpuAbi=x86_64` (zero Berberis translation).
  - `ROLE_CALL_SCREENING` holder confirmed: `com.uyanik.app`.
  - Both `lib/x86_64/libsherpa-onnx-jni.so` and `lib/x86_64/libonnxruntime4j_jni.so` loaded cleanly (`ok`).
  - Two consecutive end-to-end voice sessions (TTS → `"2. Dinliyor"` → `"Cevabımı Bitirdim"` → `SignalClassifier` → `AlertScreen` + TTS → `"Tamam, Kapat"`) completed on the same PID (`7714`) with zero `SIGSEGV` and zero `FATAL EXCEPTION`.
- **Mandatory Privacy Invariants:** Zero prohibited permissions (`INTERNET`, `READ_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `BIND_ACCESSIBILITY_SERVICE`), zero model asset modifications, zero commits/pushes/deployments.

---

## 3. Preserved EVREN Specialist Review History (Phase 1)

| Gate | DeepSeek (`deepseek-v4.1-flash`) | Gemma (`gemma-4-31b`) | GLM (`glm-5.3`) | Qwen (`qwen3.8-flash-next`) |
|---|---|---|---|---|
| **Phase 1 Pre-Implementation** | Completed (Mutex/dispose, `bootCount`, `setIntent`, `AudioRecord` checks adopted) | Completed (`noBackupFilesDir`, strict stop/join before TTS, unconditional `IDLE` reset adopted) | Completed (2 split calls; rejected `MODIFY_PHONE_STATE`, caught locked TTS PII leak & fail-closed keyguard re-check) | Completed (exact 200-vector token-ID parity & fake clock/Keystore provider adopted) |
| **Phase 1 Final Verification Gate** | **ACCEPT** | **ACCEPT** | **ACCEPT** *(flagged `uyanik_yakin.xml` encryption)* | **NO-GO** *(for production until physical-device testing)* |
| **CALL_SCREENING Role Fix** | **APPROVE** | **APPROVE** | **APPROVE** | **APPROVE** |
| **Sherpa-ONNX Crash & ABI Fix** | **APPROVE** | **APPROVE** | **APPROVE** | **APPROVE** |

---

## 4. Outstanding Work Explicitly Deferred to Phase 2+
1. **Physical Android Device Validation (Phase 2.1 — Immediate Next Step):** Real hardware validation across >=2–3 physical Android devices (Samsung, Xiaomi, Pixel; 3–4 GB RAM; Android 10–15) covering ASR/ONNX latency & memory, battery/Doze behavior, real call-screening, OEM lockscreens, and Keystore HMAC reboot persistence.
2. **Storage Encryption at Rest (`uyanik_yakin.xml`):** Encrypt trusted-contact PII (`yakin_ad`, `yakin_tel`) using Android Keystore AES-GCM (currently excluded from cloud backup & D2D transfer via `allowBackup=false`, `data_extraction_rules.xml`, and `backup_rules.xml`).
3. **ML Calibration & Real 65+ Voice Pilot:** Execute consented 65+ Turkish voice pilot (`docs/kullanici_dogrulama/`), compute ECE/Brier calibration, improve `sifre_bilgi_talebi` recall (`0.583–0.638`) and evasive speech performance.
4. **ASR Commercial Licensing:** Benchmark `seda-v0.1` (Apache-2.0) vs `seda-v0.2` (CC-BY-SA-4.0) on real 65+ recordings.
5. **APK / AAB Size Optimization:** Benchmark ONNX `fp16` (~59 MB) and static calibrated `int8`, enable release R8 (`isMinifyEnabled = true`), and ship per-ABI Android App Bundles (AAB) targeting `< 100 MB` install size.
6. **Edge-Case Test Hardening:** Unit tests for `KeyPermanentlyInvalidatedException` key re-enrollment and partial-migration crash recovery, plus asset SHA-256/version cache marker in `ClassifierRuntime`.
