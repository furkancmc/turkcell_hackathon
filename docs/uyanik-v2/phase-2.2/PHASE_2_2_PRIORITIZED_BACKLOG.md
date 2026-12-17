# Uyanık V2 — Phase 2.2 Prioritized Development Backlog

**Date:** 2026-12-16  
**Ordering Principle:** Runtime stability & elderly safety first → Security & privacy hardening → UX safety & accessibility → ML calibration & evaluation → Build/size/licensing optimization. Every item is an independently testable increment; destructive/model/license changes require explicit coordinator approval.

---

## P0 — Increment 1: Non-Simultaneous ML Residency & Memory Orchestration (`Workstream A`)
- **Problem:** Simultaneous residency of `MicRecognizerRuntime.shared` (~170 MB) and `ClassifierRuntime.shared` (~202 MB) produces **`565.2 MB` VmRSS** (`431.6 MB` PSS), exceeding the `< 400 MB` threshold and risking LMK kills on 3–4 GB phones.
- **Root Cause:** Neither runtime releases its native session when the other runs or when the app is backgrounded (`onTrimMemory` not implemented); `ensureModelFile()` also checks only byte length, not version/hash.
- **User Impact:** Prevents sudden OOM/LMK crashes on budget elderly Android phones during or after a scam check.
- **Proposed Solution:** Implement a `ModelSlot` (LRU=1) memory orchestrator + `UyanikApplication : Application()` with `onTrimMemory()`:
  1. When `QuestionViewModel` finishes ASR (`MicRecognizerRuntime.listen()`), release/trim `MicRecognizerRuntime` before initializing `ClassifierRuntime` (or enforce `ModelSlot` LRU=1 so at most ONE heavy native runtime is resident at a time), AND release active native runtimes on `TRIM_MEMORY_UI_HIDDEN` / `TRIM_MEMORY_RUNNING_LOW`.
  2. Add `OrtSession.SessionOptions` memory-pattern tuning (`setMemoryPatternOptimization(false)` if beneficial) and an asset version/CRC marker in `ClassifierRuntime.ensureModelFile()`.
- **Files Affected:** `ClassifierRuntime.kt`, `MicRecognizer.kt`, `QuestionViewModel.kt`, new `UyanikApplication.kt`, `AndroidManifest.xml` (`android:name=".UyanikApplication"`), `RuntimeAndFlowTest.kt`.
- **Security Implications:** Zero new permissions; keeps RAM-only audio guarantee intact.
- **Test Strategy:** JVM/Robolectric tests for LRU=1 mutual-exclusion residency, `onTrimMemory()` disposal, re-init after eviction, and 5-session emulator `dumpsys meminfo`/`VmRSS` verification.
- **Acceptance Criteria:** Emulator peak steady-state `VmRSS < 400 MB` across 5 consecutive sessions; 0 ANR/OOM; all 45+ Android unit tests pass.
- **Dependencies:** Coordinator approval of Phase 2.2 plan.
- **Complexity:** Medium (1–2 focused edits + tests).

---

## P0 — Increment 2: Native Keystore AES-256-GCM Storage Encryption & KVKK Data Deletion (`Workstream D`)
- **Problem:** `uyanik_yakin.xml` stores trusted contact PII (`yakin_ad`, `yakin_tel`) in plaintext `SharedPreferences` (`SEC-M1`); no `KeyPermanentlyInvalidatedException` recovery tests; no one-tap "Delete All Local Data" control.
- **Root Cause:** Phase 1 prioritized `SEC-H1` (caller hashes) and backup exclusions while deferring `uyanik_yakin.xml` encryption to avoid deprecated Jetpack Security (`security-crypto`).
- **User Impact:** Protects elderly user's family contact PII at rest with hardware-backed encryption and fulfills KVKK user data-deletion rights.
- **Proposed Solution:**
  1. Implement zero-dependency native `AndroidKeyStore` **AES-256-GCM** (`KeyGenParameterSpec`, `PURPOSE_ENCRYPT or PURPOSE_DECRYPT`, `BLOCK_MODE_GCM`, `ENCRYPTION_PADDING_NONE`, `setRandomizedEncryptionRequired(true)`, 12-byte IV + ciphertext + AAD bound to key name).
  2. Transparently migrate existing plaintext `yakin_ad`/`yakin_tel` to encrypted blobs and delete plaintext keys; fail closed on decryption/invalidation error (clear corrupted ciphertext, prompt re-entry, never fall back to plaintext).
  3. Add `"Tüm Yerel Verileri Sil"` (clears `TrustedContactStore`, `CallTracker` counters/safe hashes, and extracted ML cache if desired) + concise in-app KVKK privacy card in `MainActivity`.
- **Files Affected:** New `SecurePrefsCipher.kt`, `TrustedContactStore.kt`, `MainActivity.kt`, `SecureCallerHasher.kt`, `TrustedContactStoreTest.kt`, `SecureCallerHasherTest.kt`.
- **Security Implications:** Eliminates last plaintext PII file (`SEC-M1`); zero external crypto dependencies (no deprecated `security-crypto` / Tink bloat); zero new permissions.
- **Test Strategy:** Robolectric tests for encrypt/decrypt round-trip, plaintext-to-GCM migration & legacy key purge, tampered-ciphertext rejection (GCM tag failure), `KeyPermanentlyInvalidatedException` fail-closed recovery, and full local-data deletion.
- **Acceptance Criteria:** Zero plaintext `yakin_ad`/`yakin_tel` written to `uyanik_yakin.xml`; all tamper/invalidation/migration tests pass.
- **Dependencies:** Independent of Increment 1 (can run immediately after Increment 1).
- **Complexity:** Medium.

---

## P1 — Increment 3: Elderly Voice Safety UX & Accessibility Hardening (`Workstreams C & F`)
- **Problem:** (1) Silent/inaudible speech (`heard.isBlank()`) currently transitions to `Alert.GREEN` (`"SORUN GÖRÜNMÜYOR"`), which can falsely reassure an elderly user whose mic didn't pick up their voice; (2) Missing TalkBack `contentDescription` on icons/badges, unverified 1.5x–2.0x font scaling, and missing localized `android:label` on `UyanikScreeningService`.
- **Root Cause:** `QuestionViewModel` sends empty `heard` directly to `SignalClassifier` (`GREEN`) instead of detecting inaudible input; Compose screens were built as a hackathon prototype without TalkBack semantics tests.
- **User Impact:** Prevents dangerous false-green reassurance when mic audio is silent/garbled; makes screens readable for visually impaired 65+ users with TalkBack or 200% font size.
- **Proposed Solution:**
  1. In `QuestionViewModel`: if `WordPieceTokenizer.isEffectivelyBlank(heard)` after listening finishes, transition to a calm `Phase.Failed("Sesinizi duyamadım. Lütfen telefona biraz daha yaklaşarak tekrar anlatın.")` with prominent `"Tekrar Dene"` button (and TTS narration) instead of `Alert.GREEN`. *(Preserve `SignalClassifier.classify("") -> GREEN` parity for direct API/parity tests!)*
  2. Add Turkish `semantics { contentDescription = ... }` across `MainActivity.kt` and `AlertScreens.kt`, verify `verticalScroll` + large font scaling, and add `android:label="@string/screening_service_label"` to `UyanikScreeningService` in `AndroidManifest.xml`.
- **Files Affected:** `QuestionViewModel.kt`, `AlertScreens.kt`, `MainActivity.kt`, `strings.xml`, `AndroidManifest.xml`, `RuntimeAndFlowTest.kt`.
- **Security Implications:** None; preserves `LockScreenGuard` & `ManifestSecurityTest`.
- **Test Strategy:** Unit tests for blank-speech → retry state (not false `GREEN`), parity tests untouched (200/200), emulator UI inspection at large font scale.
- **Acceptance Criteria:** Silent voice session prompts `"Sesinizi duyamadım"` with TTS + Retry instead of `GREEN`; all accessibility semantics present; 0 regressions.
- **Dependencies:** Increment 1.
- **Complexity:** Low–Medium.

---

## P1 — Increment 4: ML Calibration (ECE / Brier), OOD Suite & `fp16` ONNX Benchmark (`Workstream B` — Python Evaluation Only, No Model Swap Yet)
- **Problem:** Missing ECE & Brier calibration metrics; `sifre_bilgi_talebi` recall is `0.583–0.638`; `kurye_teslim` precision is `0.391`; evasive `"yarım ağız"` Red recall is `0.286`; no OOD rejection benchmark; `clf4` fp32 is `118.2 MB`.
- **Root Cause:** Thresholds in `esikler.json` were picked by grid-search F-beta on small synthetic `val` (`n=132`) without probability calibration; `fp16` ONNX export was never benchmarked.
- **User Impact:** Better calibrated warnings reduce both missed password scams (FN) and false courier alarms (FP); `fp16` could cut model RAM/APK size by ~59 MB without F1 loss.
- **Proposed Solution (Evaluation First — Zero Production Model Swap Without Coordinator Approval):**
  1. Add `eval/calibration.py` computing per-class & overall **ECE**, **Brier score**, temperature-scaling calibration on `val`, and an **OOD / adversarial Turkish test suite** (non-Turkish, gibberish, SMS phishing, ZWSP obfuscation).
  2. Benchmark `clf4` ONNX **`fp16`** (~59 MB) vs `fp32` (`118.2 MB`) on `val`, `test`, `test_model`, and `test_yeni` (recording exact Macro F1, Red Recall, False Alarm, and max logit delta).
  3. Document reproducible data-expansion plan for `sifre_bilgi_talebi` + `"yarım ağız"` + real 65+ voice pilot (`docs/kullanici_dogrulama/`).
- **Files Affected:** New `eval/calibration.py`, new `eval/test_calibration.py`, `eval/sonuc/clf4_calibration.json`, `eval/sonuc/clf4_fp16_benchmark.json`. *(No production `assets/classifier/model.onnx` overwritten without explicit coordinator approval!)*
- **Security Implications:** Offline Python evaluation only; no real user data transmitted.
- **Test Strategy:** `pytest` unit tests for ECE/Brier math & OOD suite; reproducible JSON outputs.
- **Acceptance Criteria:** Verified ECE, Brier, temperature-scaling, OOD, and `fp16` vs `fp32` report produced with zero fabricated metrics.
- **Dependencies:** None (can run in parallel or after Increment 3).
- **Complexity:** Medium.

---

## P2 — Increment 5: Release Build Hardening (R8 + AAB) & ASR License Decision Prep (`Workstreams A & D`)
- **Problem:** `release { isMinifyEnabled = false }` (`SEC-M4`); debug APK is 337 MB (`x86_64`+ARM) / release ARM is ~288 MB; `seda-v0.2` is `CC-BY-SA-4.0`.
- **Root Cause:** Release ProGuard rules for `onnxruntime-android` + `sherpa-onnx` not yet verified; commercial ASR alternative (`seda-v0.1` Apache-2.0) not yet benchmarked against `seda-v0.2`.
- **User Impact:** Smaller, harder-to-reverse-engineer release builds and legally clean commercial distribution path.
- **Proposed Solution:**
  1. Enable `isMinifyEnabled = true` and `isShrinkResources = true` for `release` with verified `proguard-rules.pro` (`assembleRelease` + `bundleRelease` check).
  2. Benchmark `seda-v0.1` (Apache-2.0) vs `seda-v0.2` (CC-BY-SA-4.0) WER in Python (`asr/asr_eval.py`) to inform a formal coordinator licensing ADR (do NOT swap ASR model without approval).
- **Files Affected:** `android/app/build.gradle.kts`, `android/app/proguard-rules.pro`, evaluation report.
- **Security Implications:** Remediates `SEC-M4`.
- **Test Strategy:** `assembleRelease` / `bundleRelease` build verification + unit/manifest tests.
- **Acceptance Criteria:** Clean R8-minified release build + documented `seda-v0.1` vs `seda-v0.2` WER comparison.
- **Dependencies:** Increment 1–4.
- **Complexity:** Medium.

---

## Deferred Gate — Final Validation Cycle (Phase 2.1 Completion)
- Physical Samsung, Xiaomi, and Google Pixel validation (real `arm64-v8a` performance, real cellular `CALL_SCREENING`, Doze alarm drift `< 30s`/`< 60s`, physical battery drain `< 0.5%/hr`, MIUI/One UI lock-screen `requestDismissKeyguard()`, hardware Keystore HMAC & AES-GCM reboot survival, real Turkish 65+ speech).

---

## Incremental Product Roadmap (Post-Hardening — Do NOT Implement Before Coordinator Review)

> **Preserves Phase 2.2 Increments 1–5 as P0/P1 foundation prerequisites.** New product areas ship incrementally only after coordinator approval:

| Stage | Product Area | Scope & Strategic Asset Reuse | Key Dependencies & Risks |
|---|---|---|---|
| **Phase 3.1** | **Protect-Centered Shell + Assistant Core** | Upgrade `MainActivity` to Protect-centered home with 4-state security status, persistent labeled navigation (`Protect \| Asistan \| Aile \| Akademi`), minimal non-PII Recent Events, and `Assistant` (voice + text) reusing `LocalAiEngine` (`seda-v0.2` + `clf4` + `Decision.kt` + `SpeechTts`). | Depends on Phase 2.2 Inc 1 (`ModelSlot` LRU=1) & Inc 3 (blank-speech UX & TalkBack). Risk: keeping 65+ UI clutter-free. |
| **Phase 3.2** | **Protect: Sharesheet SMS & Offline URL** | User-initiated Android Sharesheet (`ACTION_SEND`, `text/plain`, **no `READ_SMS`**) + offline lexical URL inspector (PSL, Punycode/IDN homographs, Turkish brand lookalikes, risky TLDs, `@` spoofing) + **dedicated Turkish SMS phishing model** (separate from `clf4`). | **Hard Blocker:** Dedicated Turkish SMS dataset & evaluated model required (`clf4` scores `0.026` on PTT SMS). Zero `INTERNET` preserved. |
| **Phase 3.3** | **Academy & Family Enhancements** | **Academy:** Offline short Turkish scam lessons + audio playback via `SpeechTts`. **Family:** Multi-contact encrypted `TrustedContactStore` (AES-256-GCM), user-initiated help requests (`ACTION_DIAL` / `ACTION_SENDTO`). Automated push (FCM/BiP) remains deferred pending separate Security ADR. | Zero new permissions; preserves offline-first privacy guarantee. |
