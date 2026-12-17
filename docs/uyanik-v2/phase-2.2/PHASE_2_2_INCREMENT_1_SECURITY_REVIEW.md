# Uyanık V2 — Phase 2.2 Increment 1 Security & Thread-Safety Review

**Date:** 2026-12-16  
**Auditor Note:** `glm-5.3` returned `HTTP 503 model_capacity_exhausted` (`request_id: bb2e30ca-d0bb-4081-8d1a-4c37d6cdc51e`). No GLM output was fabricated. Independent review performed directly from implemented source code by Lead Orchestrator.

---

## 1. Mandatory Privacy & Permission Invariants
- **`ManifestSecurityTest` (3/3 PASS):** Confirmed zero prohibited permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `WRITE_CALL_LOG`, `BIND_ACCESSIBILITY_SERVICE`, `READ/WRITE_EXTERNAL_STORAGE`).
- **`UyanikApplication` Registration:** Adding `android:name=".UyanikApplication"` introduces zero exported components, zero IPC surfaces, and zero new permissions.
- **Audio & Data Privacy:** PCM audio remains strictly in RAM (`MicRecognizer.kt`); extracted `model.onnx` + `model.onnx.meta` reside inside `noBackupFilesDir/ml_cache/classifier/` (excluded from cloud backup and Android 12+ D2D transfer via `data_extraction_rules.xml`).

---

## 2. Thread-Safety & JNI Lifecycle Audit (`ModelSlot.kt`, `SignalClassifier.kt`, `MicRecognizer.kt`)
- **No Use-After-Free / Close-During-Inference:** Every operation touching `asrInstance` or `classifierInstance` (`runAsr`, `runAsrSamples`, `runClassifier`, `releaseIdle`, `dispose`) executes exclusively inside `slotMutex.withLock { ... }`.
- **Deferred Trim (`pendingTrim`) Fix Verified:** During coordinator follow-up review, a subtle gap was fixed in `releaseIdleAsync()`: previously, if `tryLock()` failed during active inference, the trim request was silently dropped. Now `releaseIdleAsync()` sets `@Volatile pendingTrim = true` before `tryLock()`; if busy, `runAsr`/`runAsrSamples`/`runClassifier` execute `applyDeferredTrimLocked()` in their `finally` block inside `slotMutex` — **never interrupting active inference AND never permanently dropping an idle eviction**. Verified by `ModelSlotTest.trimMemoryDuringActiveInferenceDefersEvictionUntilCompletion`.
- **No Lock-Order Inversion:** `VoiceSessionCoordinator.audioMutex` wraps `LocalAiEngine.slotMutex` in a strict outer→inner hierarchy; `LocalAiEngine` never calls back into `VoiceSessionCoordinator`.
- **Exception & Cancellation Safety:** `evictAsrLocked()` and `evictClassifierLocked()` null the reference and reset `activeModel` *before* calling `runCatching { close() }`. Verified by `ModelSlotTest.cancellationDuringAsrCleansUpAndAllowsClassifierSwitch` and `closeFailureAndInitFailureLeaveSlotRecoverable`.
- **Zero-PII Transition Logging:** `LocalAiEngine` logs only event names and `ActiveModel` enum values (`load_asr`, `evict_asr`, `load_classifier`, `evict_classifier`, `trim_deferred_while_busy`, `trim_deferred_executed`) — zero transcripts, zero phone numbers.
- **Post-Dispose Protection:** `check(!isDisposed)` under `slotMutex` prevents post-dispose use.

---

## 3. Residual Security Items (Unchanged — Scheduled for Increment 2)
- `SEC-M1` (`uyanik_yakin.xml` plaintext PII, backup-excluded) → **Phase 2.2 Increment 2** (native Android Keystore AES-256-GCM).
- `SEC-M4` (`release { isMinifyEnabled = false }`) → **Phase 2.2 Increment 5**.
- Physical-device OEM Keystore/lock-screen/call-state checks → **Deferred Phase 2.1 Final Validation Cycle**.
