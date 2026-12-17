# Uyanık V2 — Domain E: Application Maturity Plan

**Date:** 2026-12-17  

---

## 1. State Restoration & Lifecycle Policy (Resolving DeepSeek vs. Qwen)

During EVREN review, DeepSeek required zero PII persistence in `rememberSaveable` beyond `selectedTab`, while Qwen asked to prevent data loss on process death/activity recreation for safety-critical flows. **Explicit architectural decision:**

| State | Storage Mechanism | Survives Config Change / Process Death? | Rationale |
|---|---|---|---|
| `selectedTab` (`PrototypeTab`) | `rememberSaveable` (enum ordinal/name) | Yes | Zero PII; prevents jarring reset to Koruma on rotation/font-scale change. |
| `AcademyRoute` (home / category name / lesson ID) | `rememberSaveable` (optional string IDs) | Yes | Zero PII; static catalog IDs only. |
| `AcademyProgressStore` | `SharedPreferences` (`uyanik_academy_progress`) | Yes (atomic `.commit()`) | Zero PII; static lesson IDs only; user-resettable via `resetProgress()`. |
| `ProtectionRoute` (`prefillUrl`, `originNote`) | `remember` (RAM only) | **No** | Privacy-first: raw URLs must never be serialized to Android's SavedState `Bundle` on disk. |
| Raw SMS body / sender / entered URL | `remember` (RAM only) | **No** | Privacy-first: zero disk serialization of personal messages/URLs. |
| `recentEvents` & `SafetyContextSnapshot` | `remember` (RAM only) | **No** | Cleared on `"Temizle"` or process death; additionally cleared on `ON_STOP` only if user opts in? No — keep during brief app switching (e.g., checking a phone number or Messages) and clear on process death or `"Temizle"`, matching user expectation for *"BU OTURUM"*. |
| `AssistantScreen` `messages` | `remember` (RAM only) | **No** | May contain user-typed call descriptions; never serialized to disk. |

## 2. Memory, Lower-End Devices & Tablet Readiness

- **Memory:** `com.uyanik.app.safety` is pure Kotlin with zero heavy allocations; `ModelSlot` (LRU=1, `pendingTrim` on `onTrimMemory`/`onLowMemory`) remains the sole native memory governor (peak `381.1 MB` on Pixel 6 emulator).
- **Tablet (`SM-X207` — planned, NOT validated):** Wrap scrollable content columns with `widthIn(max = 720.dp)` centered horizontally in a later milestone so 10.5" screens stay readable without stretching lines across the full width. **Do not claim `SM-X207` compatibility until physical Phase 2.1 validation executes.**
- **Release R8 / Minification:** `release.isMinifyEnabled = false` in `android/app/build.gradle.kts` remains tracked as a separate release-hardening task (requires verifying keep rules for Sherpa-ONNX JNI and ONNX Runtime on real ARM64 hardware).
- **Error Recovery:** Honest `AssistantScreen` error/retry state replacing `"YEREL ÖNİZLEME"`.
