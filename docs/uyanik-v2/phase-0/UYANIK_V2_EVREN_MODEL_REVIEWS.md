# Uyanık V2 — EVREN Multi-Model Specialist Reviews

**Audit Date:** 2026-12-15  
**Integration Used:** Existing `evren-worker` MCP server (`evren_list_models`, `evren_chat`).  
**Note on Tool Selection:** `evren_run_worker` in the local MCP schema is bound to an unrelated staging directory (`C:\HULL-HiT-Research\staging\...`), so `evren_chat` was used to deliver verified repository evidence independently to each specialist model without modifying files.

---

## 1. Execution Status Summary

| Specialist | Model ID | Status | Duration | Notes |
|---|---|---|---:|---|
| **GEMMA** (Architecture & System Design) | `gemma-4-31b` | **COMPLETED** | 32s | Complete 5-section independent assessment (`max_tokens=2048`). |
| **DEEPSEEK** (Implementation & Technical Feasibility) | `deepseek-v4.1-flash` | **PARTIAL (TRUNCATED)** | 46s | Detailed technical review; truncated mid-section 4 at the `max_tokens=2048` cap. No missing text fabricated. |
| **GLM** (Security & Privacy Review) | `glm-5.3` | **FAILED (TIMEOUT ×2)** | Timeout | Timed out on Attempt 1 (`max_tokens=2048`) and Attempt 2 (`max_tokens=1500`, concise prompt). **No output fabricated.** Security audit completed independently by Lead Orchestrator from verified source code. |
| **QWEN** (QA & Validation) | `qwen3.8-flash-next` | **COMPLETED** | 38s | Complete 5-section independent assessment (`max_tokens=2048`). |

*(Note: An initial parallel batch of all 4 models at `max_tokens=4096` timed out across all 4 calls; switching to sequential calls at `max_tokens=2048` succeeded for GEMMA, DEEPSEEK, and QWEN, while GLM timed out twice.)*

---

## 2. Independent Specialist Reports

### 2.1 GEMMA (`gemma-4-31b`) — Architecture & System Design
- **Prototype vs. Production:** Classifies current app as a prototype (single-module monolith, logic in Activities/Receivers, per-run model reloading, plaintext `SharedPreferences`, no DI/ViewModel, manual `refresh` counter). Production requires multi-module Gradle structure, Repository pattern, `@Singleton` lazy-loaded ML Engine with memory-mapped I/O, `EncryptedSharedPreferences`, and lifecycle-aware ViewModels.
- **Critical Architectural Weaknesses:**
  1. `clf4` (118 MB) `readBytes()` -> JVM heap GC pressure / OOM risk on 65+ low-end devices.
  2. `MicRecognizer` instantiation on Main thread -> ANR risk.
  3. Non-atomic `CallStateReceiver -> AlarmManager -> CallTracker` plaintext prefs race conditions.
  4. Missing `Cc`/`Cf` stripping causing Python/Kotlin tokenization drift.
  5. `QuestionActivity` missing `onNewIntent` and `ViewModel`.
- **Proposed Modular V2 Structure:** `:app` (composition root, Nav, Hilt), `:feature:screening`, `:feature:analysis`, `:core:ml` (singleton memory-mapped model manager), `:core:data` (encrypted Room DB + DataStore), `:core:common`.
- **Future Capabilities Feasibility:**
  - *Protect (SMS/URL):* Feasible via Sharesheet Intent filters *(also mentioned `ContentObserver` "if permission granted" — see Disagreements below)*.
  - *Assistant:* High difficulty for local LLM (e.g., Gemma-2B quantized) on elderly phones; likely constrained to rule-based intent parsing.
  - *Family:* Partial — push alerts require opt-in explicit-approval internet tunnel.
  - *Academy:* Highly feasible via static embedded assets / local SQLite.
- **Phase 1 Priorities:** Singleton memory-mapped ML, background threading for ML/tokenizer, `ViewModel` + DataStore migration, `Cc`/`Cf` tokenizer alignment, `EncryptedSharedPreferences`.

### 2.2 DEEPSEEK (`deepseek-v4.1-flash`) — Implementation & Technical Feasibility
*(Returned complete sections 1–3 and start of section 4; truncated at 2048-token cap before finishing offline URL/Assistant/section 5.)*
- **Ship-Blocker Bugs Identified:**
  1. 118.2 MB `model.onnx` read into JVM `ByteArray` on every `QuestionActivity.start()` -> doubles residency, OOM risk alongside 73 MB SEDA. Must extract to `filesDir` once or load via uncompressed asset FD / file path for ORT mmap.
  2. `MicRecognizer` constructed on Main thread (`QuestionActivity.kt:139`) -> ANR / StrictMode violation.
  3. `onRepeatQuestion` -> `tts.say()` while `MicRecognizer.listen()` is recording -> acoustic feedback logic bug.
  4. `singleTop` without `onNewIntent` + no `ViewModel`.
  5. `callAction` bypasses `FamilyMessage.normalizePhone()` and lacks `try/catch (ActivityNotFoundException)`.
  6. `CallTracker` wall-clock `System.currentTimeMillis()` + inexact `AlarmManager.set(RTC_WAKEUP)` + missed-call -> outgoing-call race condition (needs explicit `RINGING -> IDLE` state machine).
  7. `CallPolicy.hashWithSalt()` only trims whitespace (needs E.164 normalization before hashing).
- **Product-Viability Blocker:** `clf4` returning `yesil` (`0.026`) on textbook PTT phishing SMS proves `turkish-small-bert-uncased` as trained is unfit for SMS; requires Turkish SMS retraining + deterministic URL/keyword escalation layer.
- **APK / RAM / Latency Optimization:**
  - Dynamic `int8` is non-viable (-12.9 F1); test **`fp16`** (~59 MB, near-zero F1 delta) and/or **4–6 layer distillation** (<15 MB fp16).
  - Use **App Bundle (AAB)** per-ABI splits + `useLegacyPackaging=false` + `isMinifyEnabled=true` (R8) -> brings install size from 287.8 MB debug down to ~30–40 MB (with fp16) or ~90–110 MB (with fp32).
  - File-backed ORT + singleton session + `setIntraOpNumThreads(min(4, cores))` + `ALL_OPT` + `setCPUArenaAllocator(false)` -> cuts ~118 MB peak RSS and avoids 2–4s cold reloads.
- **Parity Fixes:** Port `Cc`/`Cf` strip to `WordPieceTokenizer.kt`; add empty-string short-circuit to `SignalClassifier.kt`; remove pre-threshold 4-decimal rounding in `demo/engine.py`; build a 200–500 vector CI golden parity harness (`1e-5` tol).
- **Sharesheet SMS Feasibility:** Feasible via `ACTION_SEND` (`text/plain`) + singleton session warmed in `Application`, *after* size/RAM optimization. *(Truncated while starting Offline URL checks.)*

### 2.3 GLM (`glm-5.3`) — Security & Privacy Review
- **Status:** **UNAVAILABLE — TIMED OUT TWICE** (`evren_chat` tool aborted due to timeout at both `max_tokens=2048` and `max_tokens=1500`).
- **Action Taken:** Recorded failure transparently per Phase 0 rules. No GLM review was fabricated. Independent security analysis is documented in `UYANIK_V2_SECURITY_ASSESSMENT.md` based strictly on verified repository source code.

### 2.4 QWEN (`qwen3.8-flash-next`) — QA & Validation
- **Test Quality & Coverage Gaps:** 23/23 JVM unit tests only cover pure utilities; 0% coverage on Android runtime integration (`CallStateReceiver`, `UyanikScreeningService`, `CallTracker`, `QuestionActivity`, `SignalClassifier`, `MicRecognizer`). Zero `androidTest`, zero UI tests, zero physical device runs.
- **ML Failure Modes:**
  - PTT SMS phishing miss (`max_p=0.026`) is a critical vulnerability.
  - `sifre_bilgi_talebi` recall (`0.583–0.638`) misses ~40% of password scams; `kurye_teslim` precision (`0.391`) causes excessive false positives.
  - Missing calibration metrics (ECE, Brier) make current thresholds heuristic guesses.
  - Evasive speech collapses (`Macro F1` drops to `0.35` on `test_model` clean); 100% synthetic training/eval data creates major real-world 65+ voice risk.
- **Python/Android Parity Gaps:** Matching SHA-256 hashes prove file identity, not runtime numerical equivalence. Global Python lacks `pytest`; no Android-side golden-logit parity test exists.
- **3-Tier Test Plan:** Tier 1 (Robolectric/Espresso for call receivers + Android golden ONNX tests), Tier 2 (adversarial homoglyph/spacing/ZWSP + Mic/TTS memory/ANR stress tests), Tier 3 (physical device RTF/latency + Android 12+ permission checks + real-world evasive speech feedback loop).
- **Release Verdict:** **NO-GO.** Proposed Beta gates: ECE `< 0.05`, critical recall `> 0.90`, 100-input Python/Android parity `< 0.01` diff, `> 80%` instrumented coverage on core receivers/services, P95 latency `< 100 ms` on mid-range hardware, and `> 0.90` detection on known Turkish SMS phishing vectors (if SMS is shipped).

---

## 3. Cross-Model Consensus, Disagreements & Unresolved Questions

### Strong Consensus (All 3 Responding Models + Lead Orchestrator)
1. **Current app is a prototype, not Beta-ready (NO-GO).**
2. **ML lifecycle & threading fixes are top Phase 1 blockers:** Singleton file-backed ORT session (no `readBytes()` JVM copy) + background-thread `MicRecognizer` init + `ViewModel` state management.
3. **Call state & phone hashing must be rewritten:** Atomic state machine, E.164 normalization before hashing, and encrypted storage.
4. **Current `clf4` model is unsuitable for SMS phishing** and `WordPieceTokenizer.kt` must add Unicode `Cc`/`Cf` stripping + golden parity CI tests.

### Disagreements & Nuances Flagged by Lead Orchestrator
1. **SMS Access Mechanism (GEMMA vs. Mandatory Security Constraints):**
   - *GEMMA* mentioned `ContentObserver` for SMS "if permission granted" alongside Sharesheet Intent filters.
   - *Resolution:* **Rejected `ContentObserver`/SMS permissions.** Phase 0 mandatory constraints strictly forbid `READ_SMS` and `AccessibilityService`. Only explicit user-initiated **Android Sharesheet (`ACTION_SEND`)** is permitted for SMS evaluation.
2. **Model Compression Path (DEEPSEEK vs. Existing Repo Findings):**
   - *DEEPSEEK* recommended testing `fp16` ONNX (~59 MB) and 4–6 layer distillation (<15 MB) immediately, noting dynamic `int8` failed.
   - *Repo `ROADMAP.md`* suggested testing static calibrated `int8`.
   - *Resolution:* Both `fp16` and static calibrated `int8` are cheap to benchmark in Python before choosing; `fp16` is the lowest-risk first experiment.
3. **Storage Technology (GEMMA vs. Lightweight Needs):**
   - *GEMMA* proposed encrypted Room DB + DataStore + `EncryptedSharedPreferences`.
   - *Lead Orchestrator Assessment:* For Uyanık's tiny state footprint (1–5 trusted contacts, call state machine, safe-caller HMAC set), Keystore-backed encrypted DataStore / `EncryptedSharedPreferences` avoids Room/SQLCipher APK bloat (~5–10 MB) unless Uyanık Academy or local audit history genuinely requires relational storage.
4. **Release Recall Gate Strictness (QWEN):**
   - *QWEN* proposed `> 0.90` recall on `sifre_bilgi_talebi` and `para_altin` + `ECE < 0.05` + `P95 < 100 ms` for Phase 1 Beta.
   - *Resolution:* Pragmatic to split **Phase 1 (Engineering Hardening Gate)** from **V2 Beta (ML + Real-Voice Gate)** so engineering fixes aren't blocked while real 65+ voice data is being collected.

### Unresolved Questions
1. Why did `glm-5.3` time out twice on `evren-worker` (provider latency vs. reasoning-token overhead)? Needs verification if GLM is required for Phase 1 security sign-off.
2. What are the actual on-device Android P95 latency, `seda-v0.2` RTF, and peak PSS memory on a 3–4 GB RAM physical device?
3. Can `seda-v0.1` (Apache-2.0) replace `seda-v0.2` (CC-BY-SA-4.0) without unacceptable WER degradation on real 65+ Turkish voices?
4. What is the exact Android 14/15 Google Play policy path for `USE_FULL_SCREEN_INTENT` and `ROLE_CALL_SCREENING` for an anti-fraud assistant?
