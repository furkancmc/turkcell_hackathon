# Version 4.1 — Security & Privacy Review

**Date:** 2026-12-20  
**EVREN Contributors:** DeepSeek (`deepseek-v4.1-flash`); GLM (`glm-5.3`) `UNAVAILABLE (HTTP 503 model_capacity_exhausted, request_id: 04958369-5ccc-43bc-a956-7383d42273a9)`.

---

## 1. Current Security Posture (Verified Intact)
- `AndroidManifest.xml`: `allowBackup="false"`, 5 permissions (`READ_PHONE_STATE`, `READ_CONTACTS`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`), zero `INTERNET`/`LOCATION`/`READ_SMS`/`SEND_SMS`/`READ_CALL_LOG`/`MODIFY_PHONE_STATE`/`AccessibilityService`.
- `TrustedContactStore` (AES-256-GCM + Keystore + fail-closed recovery), `FamilyNotifier` (`VISIBILITY_PRIVATE`, `publicVersion`, `contact.name` removed, `setAuthenticationRequired(true)` on API 31+), `CallResultSanitizer`, `RedactedProtectionSummary`, and `data_extraction_rules.xml` (`lintVitalRelease` 0 errors) all verified intact.

---

## 2. Prioritized Security & Privacy Findings

### SEC-41-01 — Post-Session Native ML Arena Residency (~380.6 MB RSS / 203.8 MB Native Heap)
- **Classification:** Improvement Opportunity (Privacy + Memory Defense-in-Depth)
- **Exact File / Component:** `ml/ModelSlot.kt` (`LocalAiEngine`), `ui/QuestionActivity.kt`, `UyanikApplication.kt`
- **Observed Evidence:** On `SM-X207`, after closing `QuestionActivity`, `seda-v0.2` ASR remained resident (`305.5 MB` PSS / `380.6 MB` RSS / `203.8 MB` Native Heap) until the user switched to `clf4`, manually tapped `"Bellekteki Modeli Serbest Bırak"`, or the OS fired `onTrimMemory`.
- **Root Cause:** `LocalAiEngine` holds the active native session indefinitely while idle unless evicted by a model switch, manual button, or `onTrimMemory`.
- **Impact:** Increases exposure window of native audio/inference arenas in RAM and holds ~200 MB of native heap on 3 GB RAM devices.
- **Severity / Priority:** High / P1
- **Proposed Remediation:** Add a bounded idle auto-eviction timer (e.g. 60–90s after session completion, cancelled if a new inference begins) plus explicit `releaseIdleAsync()` when the app moves to background (`ProcessLifecycleOwner` / `onTrimMemory(TRIM_MEMORY_UI_HIDDEN)`). Keep `ModelSlot` LRU=1 mutex invariant intact.
- **Required Regression Tests:** `ModelSlotTest` verifying idle timer fires `evict_*` cleanly, cancels when a new request arrives, and never interrupts active inference.
- **Touches Protected Component?** **Yes** (`ModelSlot.kt`) — requires owner approval and EVREN review before modifying.

### SEC-41-02 — Unminified Release APK (`isMinifyEnabled = false`)
- **Classification:** Confirmed Release-Hardening Gap
- **Exact File / Component:** `android/app/build.gradle.kts` (`buildTypes.release`)
- **Observed Evidence:** `release.isMinifyEnabled = false` leaves full unobfuscated Kotlin symbols and unused library bytecode in the `271.33 MB` unsigned release APK.
- **Root Cause:** Intentionally deferred in V4.0 pending an ONNX Runtime (`1.22.0`) and Sherpa-ONNX (`2.0.3`) JNI keep-rule audit.
- **Impact:** Larger attack surface for reverse engineering and larger APK distribution size.
- **Severity / Priority:** High / P1
- **Proposed Remediation:** Author explicit `proguard-rules.pro` keeping `com.k2fsa.sherpa.onnx.**`, `ai.onnxruntime.**`, JNI callbacks, and Android manifest components; enable `isMinifyEnabled = true` and `isShrinkResources = true`; test release APK on physical ARM64 hardware (`SM-X207`) for both `seda-v0.2` ASR and `clf4`.
- **Required Regression Tests:** Automated `assembleRelease` + physical ARM64 release-APK install, launch, ASR, `clf4`, and `TrustedContactStore` smoke test.
- **Touches Protected Component?** No (build config + keep rules only).

### SEC-41-03 — Zero-PII Operational Observability Boundary
- **Classification:** Improvement Opportunity
- **Exact File / Component:** `ml/ModelSlot.kt` (`Log.i`), `UyanikApplication.kt`
- **Observed Evidence:** Only `LocalAiEngine` emits structured transition logs; no unified zero-PII diagnostic summary exists for troubleshooting user-reported slow loads or low-memory evictions.
- **Impact:** Harder to diagnose device-specific slowdowns without risking accidental PII logging.
- **Severity / Priority:** Medium / P2
- **Proposed Remediation:** Introduce an in-memory-only, bounded (e.g. 32-entry) zero-PII diagnostic ring buffer recording strictly enum events + numeric counters (load latency ms, PSS/RSS bucket, `ActiveModel`, trim level) — zero strings, zero transcripts, zero contacts, zero URLs/SMS.
- **Required Regression Tests:** Source guard + unit test verifying zero free-text fields and bounded size.
- **Touches Protected Component?** Optional (can wrap `LocalAiEngine` call sites in UI/ViewModel without modifying `ModelSlot.kt`).

### SEC-41-04 — Unverified Live Cellular `onScreenCall` Path
- **Classification:** Unverified Hardware Prerequisite
- **Exact File / Component:** `call/UyanikScreeningService.kt`, `call/CallStateReceiver.kt`
- **Observed Evidence:** `UyanikScreeningService` is registered with `BIND_SCREENING_SERVICE`, and all 4 runtime permissions were granted on `SM-X207`, but `SM-X207` has `TELEPHONY=false` and `SIM_STATE=ABSENT`.
- **Impact:** Real incoming unknown-caller screening behavior has not been executed on physical cellular hardware.
- **Severity / Priority:** High / P1 (release gate for phone distribution)
- **Proposed Remediation:** Execute controlled incoming-call test on a physical Android 14+ ARM64 phone with active SIM before production distribution.
- **Required Regression Tests:** Physical phone `CALL_SCREENING` checklist (known contact vs unknown caller, lock-screen `QuestionActivity` guard).
- **Touches Protected Component?** No (validation only).
