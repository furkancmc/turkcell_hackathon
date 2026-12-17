# Uyanık V2 — Phase 2.2 EVREN Specialist Reviews & Cross-Model Challenges

**Date:** 2026-12-16  
**Methodology:** Each specialist was queried independently and explicitly asked to challenge other specialists' assumptions. Failures/timeouts are recorded honestly without fabrication.

---

## 1. Specialist Execution Status

| Specialist | Model ID | Status | Duration | Notes |
|---|---|---|---:|---|
| **Gemma** (Architecture) | `gemma-4-31b` | **COMPLETED** | 19s | Proposed strict mutual exclusivity (`Seda -> unload -> Clf4`), R8 + quantization, ECE/Platt scaling + oversampling `sifre_bilgi_talebi`, `EncryptedSharedPreferences` + delete local data; challenged emulator-to-low-tier-ARM64 LMK correlation. |
| **DeepSeek** (Engineering) | `deepseek-v4.1-flash` | **COMPLETED** *(succeeded on concise retry)* | 19s | Challenged Gemma's 3 proposals (`EncryptedSharedPreferences` deprecated, R8 doesn't shrink ONNX/AAR assets, naive unload causes 7.3s stall); proposed `ModelSlot` (LRU=1) + explicit native ORT release + native `AndroidKeyStore` AES-256-GCM. |
| **GLM** (Security) | `glm-5.3` | **UNAVAILABLE** *(Attempt 1: timeout; Attempt 2: `HTTP 503 model_capacity_exhausted`, `request_id: a7388c00-ee59-43cf-a87f-1c46ddea07cd`)* | — | **No output fabricated.** Security analysis in Phase 2.2 builds on GLM's verified Phase 1 & Phase 2.1 baseline (`uyanik_yakin.xml` encryption, zero `INTERNET` invariant, Keystore invalidation & OEM lockscreen risks). |
| **Qwen** (QA & ML Eval) | `qwen3.8-flash-next` | **COMPLETED** | 19s | Challenged Gemma's oversampling (distribution shift risk without ECE/Brier) and DeepSeek's on-demand download (violates `NO INTERNET`) & LRU=1 concurrency assumptions; defined crisp Phase 2.2 acceptance criteria; confirmed **NOT PRODUCTION-READY**. |

---

## 2. Explicit Cross-Model Conflicts & Lead Orchestrator Resolutions

| Topic | Conflict Between Models | Lead Orchestrator Resolution |
|---|---|---|
| **1. `uyanik_yakin.xml` Encryption Library** | **Gemma** recommended Jetpack `EncryptedSharedPreferences`. **DeepSeek** rejected it because `androidx.security:security-crypto` is deprecated by Google and pulls Tink/Conscrypt weight, recommending native `AndroidKeyStore` AES-256-GCM directly. | **Adopted DeepSeek's native `AndroidKeyStore` AES-256-GCM (`SecurePrefsCipher`)** with 12-byte random IV + AAD bound to key name + fail-closed migration. Zero deprecated dependencies, zero APK bloat. |
| **2. APK Size Reduction (`288 MB` → `< 100 MB`)** | **Gemma** cited R8 (`isMinifyEnabled=true`) as a primary lever to reach `< 100 MB`. **DeepSeek** challenged that R8 only shrinks DEX/Kotlin (~8–15 MB), NOT the 191 MB ONNX models or 40 MB AAR, and suggested ABI splits + asset compression + *on-demand model download*. **Qwen** rejected *on-demand model download* as a strict violation of the `NO INTERNET` invariant. | **Rejected on-demand model download** (preserves zero `INTERNET`). Adopted **R8 (`SEC-M4`) + AAB per-ABI splits + `fp16` ONNX evaluation (~59 MB)** as the offline-compliant size strategy. |
| **3. Memory Residency (`565.2 MB` → `< 400 MB` VmRSS)** | **Gemma** proposed strict `Load Seda → Unload → Load Clf4 → Unload` on every session. **DeepSeek** warned naive unload adds `4.25s + 3.11s` latency and ORT arenas may retain memory, proposing `ModelSlot` (LRU=1) + explicit native close + `memoryPattern=false`. **Qwen** warned LRU=1 could break if `Seda` and `Clf4` ever run concurrently or share weights. | **Verified from source:** `seda-v0.2` and `clf4` share **zero** weights and execute **strictly sequentially** (`listen()` finishes → `classify()` runs). Adopted **`ModelSlot` (LRU=1) + `onTrimMemory()`** so at most one heavy runtime is resident (`< 400 MB` VmRSS) while reusing whichever slot is warm when applicable, followed by `fp16` evaluation in Increment 4. |
| **4. `sifre_bilgi_talebi` Recall Improvement** | **Gemma** proposed synthetic oversampling + Temperature/Platt scaling. **Qwen** warned blind oversampling risks distribution shift and precision collapse unless gated by ECE `< 0.05` and Brier `< 0.15`. | **Adopted Qwen's gate:** Build the **ECE / Brier / OOD calibration harness FIRST** (Increment 4) before any retraining or threshold changes, and require explicit coordinator approval before swapping production weights. |
| **5. Physical Device Validation Timing** | **Qwen** & **Gemma** emphasized that emulator RAM/LMK results are optimistic compared to low-tier ARM64 MediaTek/Unisoc phones. | **Preserved Phase 2.1 as `IN PROGRESS` (Deferred)** — all Phase 2.2 increments are verified with JVM/Robolectric/Python/Emulator checks during development, and full physical Samsung/Xiaomi/Pixel validation remains a mandatory final release gate. |

---

## 3. Product Vision Update — Independent EVREN Reviews (2026-12-16)

| Specialist | Model ID | Status | Duration | Key Review Findings |
|---|---|---|---:|---|
| **Gemma** (Architecture & UX) | `gemma-4-31b` | **COMPLETED** | 15s | Endorsed Protect-centered home + `ModelSlot(LRU=1)` isolation between Protect and Assistant. Advised persistent labeled bottom navigation (no hidden drawers/deep nesting) for 65+ seniors and reassuring copy for State 4 (*"Checking..."* / *"Hazırlanıyor"*) to prevent anxiety. |
| **DeepSeek** (Engineering) | `deepseek-v4.1-flash` | **COMPLETED** | 56s | Recommended extracting a single `LocalAiEngine` singleton (`transcribe`, `classify`, `synthesize`) shared by Protect & Assistant with pure `Decision.kt` above it. Flagged missing local `data/splits_asr/` and `outputs/clf4/final/` checkpoints as a retraining/eval dependency and confirmed SMS needs a dedicated model. |
| **Qwen** (QA & UX Acceptance) | `qwen3.8-flash-next` | **COMPLETED** | — | Required strict wording for State 1 (*"No known threats found"*, never *"Safe"*), clear offline/loading copy for State 4, voice-first low-tap navigation, and text-input fallback in Assistant. Defined 4-stage QA gating (Protect 4-state → Assistant reuse → Sharesheet → Academy/Family). |
| **GLM** (Security & Licensing) | `glm-5.3` | **UNAVAILABLE (`HTTP 503 model_capacity_exhausted`)** | — | Request `b82d0c88-f3aa-4d3d-93d1-b48ce3bc0c2e` returned 503 capacity exhausted. Recorded transparently without fabrication. Licensing & privacy governance matrix documented from verified repository files and GLM's Phase 1/2.1 security baseline. |
