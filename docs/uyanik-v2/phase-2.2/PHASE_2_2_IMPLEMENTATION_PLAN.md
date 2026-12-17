# Uyanık V2 — Phase 2.2 Phased Implementation Plan

**Date:** 2026-12-16  
**Status:** **PROPOSED PLAN — AWAITING COORDINATOR REVIEW BEFORE SOURCE EDITS**  
**Phase 2.1 Status:** Remains **`IN PROGRESS`** (Physical Device Validation consolidated into the Final Validation Cycle).  
**Production Readiness:** **NOT PRODUCTION-READY** until Phase 2.2 increments AND Phase 2.1 physical-device validation pass.

---

## 1. Execution Order (Small, Independently Testable Increments)

Each increment will be implemented, unit-tested (Android JVM/Robolectric + Python `pytest` + 200-vector golden parity + `ManifestSecurityTest`), built (`assembleDebug`), and smoke-tested on `emulator-5554` before moving to the next increment.

### Increment 1 (FIRST — Highest Priority): Non-Simultaneous ML Residency & Memory Orchestration
- **Goal:** Eliminate `[BLK-P21-2]` (`565.2 MB` combined VmRSS) without reducing model accuracy or adding permissions.
- **Changes:**
  - Introduce `ModelSlot` (LRU=1) coordination between `MicRecognizerRuntime` and `ClassifierRuntime` so ASR releases its native recognizer before `ClassifierRuntime` loads (and vice versa), plus `UyanikApplication` (`ComponentCallbacks2.onTrimMemory`) to dispose idle native runtimes in background.
  - Add asset metadata marker to `ClassifierRuntime.ensureModelFile()` to prevent stale cache on same-size model updates.
- **Verification Gate:**
  - New JVM/Robolectric tests for LRU=1 eviction, `onTrimMemory()` cleanup, and post-eviction re-initialization.
  - Re-run 5-consecutive-session `emulator-5554` memory script (`dumpsys meminfo` + `/proc/<pid>/status`): verify peak `VmRSS < 400 MB`, `0` ANR, `0` OOM, and all 45+ Android & 43 Python tests pass.

### Increment 2: Native Keystore AES-256-GCM Storage Encryption (`SEC-M1`) & KVKK Controls
- **Goal:** Encrypt `uyanik_yakin.xml` (`yakin_ad`, `yakin_tel`) at rest without deprecated Jetpack Security, harden Keystore invalidation tests, and add user local-data deletion + KVKK privacy summary.
- **Changes:**
  - Create `SecurePrefsCipher.kt` (`AndroidKeyStore` AES-256-GCM, random 12-byte IV, key-bound AAD, injectable provider for Robolectric).
  - Migrate `TrustedContactStore.kt` transparently from plaintext keys to encrypted keys (purging legacy plaintext immediately, fail-closed on tag/key failure).
  - Add `KeyPermanentlyInvalidatedException` & mid-migration crash-recovery tests for `SecureCallerHasher` + `TrustedContactStore`.
  - Add `"Tüm Yerel Verileri Sil"` action and concise KVKK privacy summary in `MainActivity.kt`.
- **Verification Gate:**
  - Robolectric tests for encrypt/decrypt, plaintext migration, tamper detection, key invalidation, and full data erasure.
  - `ManifestSecurityTest` confirms zero new permissions (`NO INTERNET`).

### Increment 3: Elderly-Safe Voice UX & Accessibility Hardening
- **Goal:** Prevent false-green reassurance on silent/inaudible speech and harden 65+ TalkBack & font-scale accessibility.
- **Changes:**
  - Update `QuestionViewModel` so blank/inaudible ASR transcript (`WordPieceTokenizer.isEffectivelyBlank(heard)`) shows a gentle `"Sesinizi duyamadım — Tekrar Dene"` retry state + TTS instead of `Alert.GREEN` (preserving `SignalClassifier.classify("") -> GREEN` parity).
  - Add Turkish TalkBack `contentDescription` semantics across `MainActivity.kt` & `AlertScreens.kt`, verify 200% font-scale scrolling, and add localized `android:label` to `UyanikScreeningService`.
- **Verification Gate:**
  - Unit tests for blank-speech retry flow + 200/200 golden parity untouched + emulator UI smoke check.

### Increment 4: ML Calibration (ECE/Brier), OOD Suite & `fp16` ONNX Benchmark *(Evaluation Only — No Model Swap)*
- **Goal:** Establish reproducible calibration, OOD rejection, and `fp16` size/accuracy evidence before any coordinator decision on model retraining or `fp16` replacement.
- **Changes:**
  - Create `eval/calibration.py` + `eval/test_calibration.py` computing per-class & overall ECE, Brier score, temperature scaling on `val`, and OOD/adversarial rejection metrics.
  - Benchmark `clf4` ONNX `fp16` (~59 MB) vs `fp32` (`118.2 MB`) on all splits (`val`, `test`, `test_model`, `test_yeni`).
- **Verification Gate:**
  - `pytest` passes on `eval/test_calibration.py` + full Python suite; verified JSON reports saved under `eval/sonuc/`; zero production model assets overwritten without explicit coordinator approval.

### Increment 5: Release Build Hardening (R8 + AAB) & ASR License Evaluation Prep
- **Goal:** Remediate `SEC-M4` (`isMinifyEnabled = true` for `release`) and benchmark `seda-v0.1` (Apache-2.0) vs `seda-v0.2` (CC-BY-SA-4.0) WER for a coordinator licensing ADR.
- **Verification Gate:**
  - Clean `assembleRelease` / `bundleRelease` build with ProGuard rules for `onnxruntime-android` and `sherpa-onnx`; documented WER comparison report (no ASR model swap without approval).

---

## 2. Incremental Product Expansion Sequence (After Phase 2.2 Hardening Approval)
- **Phase 3.1 — Protect-Centered Home & Local Assistant:** Protect home with 4-state honest security status (never implying "completely safe"), non-PII recent security events, and Assistant (voice + text) sharing `LocalAiEngine` (`seda-v0.2` + `clf4` + `SpeechTts` via `ModelSlot`).
- **Phase 3.2 — Suspicious Message (Sharesheet) & Offline URL Analysis:** Dedicated Turkish SMS phishing dataset/model (separate from `clf4`) + deterministic offline URL inspector + Android Sharesheet `ACTION_SEND` (zero `READ_SMS`, zero `INTERNET`).
- **Phase 3.3 — Offline Academy & Local Family:** Short Turkish audio-supported scam lessons (`SpeechTts`) and enhanced local encrypted Family help workflows.

---

## 3. Final Validation Cycle (Phase 2.1 Completion Gate — Deferred Until Physical Hardware Available)
Before any public beta or production claim, execute the full deferred Phase 2.1 physical-device protocol on **Samsung, Xiaomi, and Google Pixel** hardware:
- Physical `arm64-v8a` ONNX P95 (`< 150 ms`), ASR RTF (`< 0.7`), peak RSS (`< 400 MB`), 10-session stability (`0` ANR/OOM).
- Real cellular `CALL_SCREENING`, `CallStateReceiver` + `TelephonyManager.callState` radio timing, missed-call → outgoing-call race.
- OEM Doze 4m/6m alarm drift (`< 30s` warn / `< 60s` hard fail), physical battery drain (`< 0.5%/hr` idle).
- OEM lock-screen `requestDismissKeyguard()` (`SEC-H4`), hardware Keystore HMAC & AES-GCM survival across physical reboot.
- Consented real 65+ Turkish speech pilot (`docs/kullanici_dogrulama/`).
