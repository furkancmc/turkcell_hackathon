# Version 4.1 — Local AI Reliability & Lifecycle Review

**Date:** 2026-12-20  
**Scope:** Sherpa-ONNX `2.0.3` (`seda-v0.2`), ONNX Runtime `1.22.0` (`clf4` BERT FP32), `ModelSlot` LRU=1 (`LocalAiEngine.shared`), `AssistantScreen`, `QuestionActivity`.

---

## 1. Verified Physical Hardware Behavior (`SM-X207`, `arm64-v8a`)
- **Sherpa-ONNX `2.0.3` (`seda-v0.2`):** Loaded and processed live microphone audio cleanly (~9.0 s cold load, `290.5 MB` PSS / `361.7 MB` RSS), closed cleanly with zero `SIGSEGV` or `UnsatisfiedLinkError`.
- **ONNX Runtime `1.22.0` (`clf4`):** Loaded, inferred, released (`releaseIdle()`), reloaded, and released cleanly across 2 cycles (zero memory leaks, `0` crashes/ANRs).
- **`ModelSlot` LRU=1 Mutual Exclusion:** Verified in `logcat` (`load_asr` → `evict_asr` → `load_classifier` → `evict_classifier` → `trim_idle_complete`); RSS dropped from `380.6 MB` to `303.5 MB` on ASR→`clf4` switch.
- **Honest Non-Generative Disclosure:** `AssistantScreen` explicitly discloses it is not a generative chatbot; `YEREL ÖNİZLEME` remains removed; failed inferences surface `UNVERIFIED` + retry.

---

## 2. Prioritized Local AI Findings

### AI-41-01 — Bounded Idle Auto-Eviction Policy vs. Reload Latency Trade-Off
- **Classification:** Improvement Opportunity (EVREN Tension Recorded)
- **Exact File / Component:** `ml/ModelSlot.kt` (`LocalAiEngine`)
- **Observed Evidence:** After `QuestionActivity` closes, `seda-v0.2` remains resident (`380.6 MB` RSS / `203.8 MB` Native Heap). DeepSeek recommended immediate `release()` on `onStop` to shrink the RAM residency window; however, immediate eviction on every tab switch would re-incur ~9.0 s ASR / ~6.5 s `clf4` reload penalties on `SM-X207`.
- **Impact:** Trade-off between 3 GB RAM safety and elderly-user responsiveness during consecutive questions.
- **Severity / Priority:** High / P1
- **Proposed Remediation:** Owner-approved **bounded idle timer** (e.g. 60 seconds after the last `runAsr`/`runClassifier` finishes, plus immediate `releaseIdleAsync()` on `TRIM_MEMORY_UI_HIDDEN`), preserving `slotMutex` non-interrupting guarantees.
- **Required Regression Tests:** `ModelSlotTest` timer expiry, timer cancellation on follow-up request, and zero interruption during active inference.
- **Touches Protected Component?** **Yes** (`ModelSlot.kt`) — requires explicit owner approval.

### AI-41-02 — First-Run `ml_cache` Extraction Transparency
- **Classification:** Improvement Opportunity
- **Exact File / Component:** `ui/prototype/AssistantScreen.kt` (reading `noBackupFilesDir/ml_cache/model.onnx` presence)
- **Observed Evidence:** First-ever `clf4` run on `SM-X207` includes copying `118.19 MB` `model.onnx` to `ml_cache` without showing a distinct preparation message or progress bar.
- **Impact:** Elderly users may misinterpret first-run extraction latency as a freeze.
- **Severity / Priority:** Medium / P2
- **Proposed Remediation:** Show `"Yerel model ilk kez hazırlanıyor..."` + progress bar when `ml_cache/model.onnx` is not yet extracted; show standard `"Cihaz içinde inceliyorum..."` once cached.
- **Required Regression Tests:** Unit test for cache-check helper + emulator/device cold-cache verification.
- **Touches Protected Component?** No.

### AI-41-03 — Zero-PII Runtime Telemetry Ring Buffer
- **Classification:** Improvement Opportunity
- **Exact File / Component:** New pure-Kotlin `ml/LocalAiMetrics.kt` (or `safety/`-adjacent diagnostic holder)
- **Observed Evidence:** Currently latency and eviction counts are only visible via `adb logcat`.
- **Impact:** No structured on-device visibility into model load times or trim events during QA/field testing.
- **Severity / Priority:** Low / P3
- **Proposed Remediation:** Memory-only bounded ring buffer storing only `{timestampMs, eventEnum, activeModelEnum, durationMs}` — strictly zero text, transcripts, or PII.
- **Required Regression Tests:** Unit tests verifying fixed capacity, zero string payload fields, and clean reset.
- **Touches Protected Component?** No (if recorded at caller boundary) or minimal hook in `ModelSlot.kt` (requires approval).

### AI-41-04 — Model Weights & FP16 Status (Explicitly Out of V4.1 Scope)
- **Classification:** Deferred / Governance-Gated
- **Exact File / Component:** `assets/classifier/model.onnx` (FP32, 118.19 MB)
- **Evidence:** Phase 2.2 Increment 4 evaluated FP16 offline; production FP32 model must **not** be replaced without explicit coordinator/owner approval and real-world Turkish validation data.
- **Touches Protected Component?** Yes (ONNX assets — **do NOT modify** in V4.1).
