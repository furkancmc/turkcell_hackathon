# UYANIK V2 — Version 4.1 Security & Privacy Regression Report

**Date:** 2026-12-20  
**Scope:** Version 4.1 code changes (WS1–WS4) and Engineering Control Center (`tools/engineering-control-center/`).

---

## 1. Protected Components Boundary Check
Zero modifications were made to any mandatory protected security or ML component:
- `TrustedContactStore.kt` — **UNTOUCHED**
- `SecurePrefsCipher.kt` — **UNTOUCHED**
- `LocalDataCleaner.kt` — **UNTOUCHED**
- `CallTracker.kt` — **UNTOUCHED**
- `UyanikScreeningService.kt` — **UNTOUCHED**
- `FamilyNotifier.kt` — **UNTOUCHED**
- `SpeechTts.kt` — **UNTOUCHED**
- `ModelSlot.kt` — **UNTOUCHED**
- `SmsAnalyzer.kt` / `UrlAnalyzer.kt` — **UNTOUCHED**
- ONNX (`clf4`) & Sherpa-ONNX (`seda-v0.2`) model assets — **UNTOUCHED**

---

## 2. AndroidManifest Permission Audit
- **Only Manifest Change:** Added `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"`.
- **Declared Permissions (`5` — unchanged):** `RECORD_AUDIO`, `READ_PHONE_STATE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`.
- **Forbidden Permissions (`0`):** No `INTERNET`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `READ_CONTACTS`, `MODIFY_PHONE_STATE`, or `BIND_ACCESSIBILITY_SERVICE`.

---

## 3. New Components Privacy & Security Audit
1. **`LocalAiDiagnostics.kt`:**
   - Bounded 32-entry in-memory ring buffer (`ArrayDeque` under synchronized lock).
   - Stores ONLY `LocalAiDiagnosticEvent` enum, `ActiveModel` enum, `durationMs: Long`, `timestampMs: Long`.
   - Zero strings, zero transcripts, zero `android.util.Log`, zero `SharedPreferences`, zero disk writes. Verified by `Version41LifecycleTest`.
2. **`ModelIdleCoordinator.kt`:**
   - External 60 s coroutine timer calling `LocalAiEngine.shared.releaseIdleAsync()`.
   - Never directly closes native handles; relies on `ModelSlot`'s mutex-protected idle release (no-op during active inference).
3. **`proguard-rules.pro` & R8 Release Build:**
   - Explicit keep rules for native methods, `ai.onnxruntime.**`, `com.k2fsa.sherpa.onnx.**`, Kotlin metadata, and manifest entry points.
   - No signing keystore or credentials added to the repository.
4. **Engineering Control Center (`tools/engineering-control-center/`):**
   - Strictly developer-only local static files outside `android/`.
   - Zero network calls, zero external services, zero user data, zero runtime telemetry.

---

## 4. Independent EVREN Security Review Summary
- **DeepSeek (`deepseek-v4.1-flash`) — `CONDITIONAL`:** Confirmed zero security or permission regressions and privacy-safe `LocalAiDiagnostics` by construction. Flagged one open release gate: **runtime JNI/R8 verification on a signed minified release APK** is currently `BLOCKED` until the owner signs the release APK locally outside the repository.
- **Qwen (`qwen3.8-flash-next`) — `APPROVE`:** Confirmed safe R8 rules, bounded zero-PII diagnostics, and zero-bloat local Control Center.
- **Gemma (`gemma-4-31b`) — `APPROVE`:** Confirmed elderly accessibility and UI safety.
- **GLM (`glm-5.3`) — `UNAVAILABLE`:** Timed out during review pass; recorded honestly without fabrication.
