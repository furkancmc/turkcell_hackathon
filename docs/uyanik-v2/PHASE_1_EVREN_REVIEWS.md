# Uyanık V2 — Phase 1 EVREN Specialist Reviews

**Date:** 2026-12-15  
**Timing:** All 4 independent EVREN specialist reviews were collected **before** modifying any application source files. Splitting GLM into 2 focused security prompts resolved the Phase 0 timeouts; **all 4 models returned complete, independent reviews.**

---

## 1. Review Execution Summary

| Specialist | Model ID | Status | Duration | Key Actions Adopted in Phase 1 |
|---|---|---|---:|---|
| **GEMMA** (Architecture) | `gemma-4-31b` | **COMPLETED** | 31s | Moved model cache to `noBackupFilesDir`; enforced strict stop/join before TTS in `repeatQuestion()`; unconditional `IDLE` reset in `CallStateMachine`. |
| **DEEPSEEK** (Implementation) | `deepseek-v4.1-flash` | **COMPLETED** | 55s | Guarded `dispose()` vs `run()` under `Mutex` + post-dispose rejection; unique `.tmp` filenames + `mkdirs()`; `AudioRecord.STATE_INITIALIZED` check; `setIntent(intent)` in `onNewIntent`; `bootCount` reboot guard on monotonic clock; `isEffectivelyBlank` after `Cc`/`Cf` strip. |
| **GLM** (Security — Part 1: SEC-H1/H2) | `glm-5.3` | **COMPLETED** | 57s | **Rejected `MODIFY_PHONE_STATE` on `CallStateReceiver`** due to OEM/work-profile breakage risk; implemented `TelephonyManager` authoritative call-state cross-check instead. Added `fullBackupContent` alongside `dataExtractionRules`. |
| **GLM** (Security — Part 2: SEC-H3/H4) | `glm-5.3` | **COMPLETED** | 43s | **Scrubbed trusted contact name from TTS `spokenText()` when locked** (not just UI); added fail-closed `!km.isKeyguardLocked` re-check inside `onDismissSucceeded()` for dial, SMS, and whitelist actions. |
| **QWEN** (QA & Validation) | `qwen3.8-flash-next` | **COMPLETED** | 17s | Asserted **exact `input_ids` token-ID equality** on all 200 golden vectors (including exact 192-boundary & `[CLS]`/`[SEP]`); injected fake monotonic clock & `CallerHmacKeyProvider` for deterministic non-flaky tests; checked `exported="false"` & backup attributes in `ManifestSecurityTest`. |

---

## 2. Notable Cross-Model Findings & How They Shaped Phase 1

1. **GLM Caught a Critical Design Flaw in `SEC-H2`:** Our initial plan proposed adding `android:permission="android.permission.MODIFY_PHONE_STATE"` to `CallStateReceiver`. GLM flagged that this signature|privileged permission can cause silent breakage across OEMs/work profiles and recommended validating against authoritative telephony state instead. We adopted GLM's recommendation: `CallStateReceiver.matchesSystemCallState()` cross-checks `TelephonyManager.callState` and only transitions calls previously verified by `UyanikScreeningService` (`BIND_SCREEN_CALL_SERVICE`).
2. **GLM Caught Locked-Screen TTS PII Leakage (`SEC-H4`):** Hiding `trusted.name` in Compose UI while leaving `spokenText(..., trusted.name)` intact would still speak the relative's name aloud on a locked device. We implemented `LockScreenGuard.visibleRelativeName()` for **both** UI and TTS.
3. **DEEPSEEK Caught Monotonic Reboot & Concurrent Disposal Traps:** `elapsedRealtime()` resets to 0 on reboot, so `elapsedMs < markedElapsedMs` alone is insufficient; we added `Settings.Global.BOOT_COUNT` to `CallSnapshot`. We also serialized `dispose()` and `classify()` under `ClassifierRuntime`'s `Mutex` with a `disposed` guard.
4. **QWEN Enforced Token-ID Parity & Non-Flaky Mocking:** Rather than testing only high-level decisions, `ParityGoldenTest` and `test_parity_golden.py` assert bit-exact token IDs across 200 vectors and all 64 decision subsets.

---

## 3. Items Explicitly Deferred to Phase 2 (Not Implemented in Phase 1)
- **GEMMA:** Runtime SHA-256 verification of extracted ONNX model before `createSession` (currently relies on APK signature + asset byte-length match; adding full SHA-256 check on 118 MB on cold boot would add ~300–500 ms startup latency; benchmark on physical device first).
- **GLM:** Secondary PIN/auth on `TrustedContactStore.save()`/`clear()` and tamper-evident audit logging (product UX decision for 65+ elderly users, deferred to Phase 2/3).
- **QWEN:** Unicode NFC/NFD combining-character fuzzing and automated logcat PII-leakage tree (Phase 2 QA expansion).
