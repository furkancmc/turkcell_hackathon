# Uyanık V2 — M3.4.1 Privacy & Security Review

**Date:** 2026-12-17  

---

## Verified Invariants

- **Strict scope:** Only 3 new files in `com.uyanik.app.safety` and 1 new test file `SafetyIntelligenceTest.kt`. Zero UI, `MainActivity`, `QuestionActivity`, `AndroidManifest.xml`, Gradle, model, SMS, URL, or protected-component edits.
- **`@ConsistentCopyVisibility` hardening (DeepSeek finding):** Both `SafetyContextSnapshot` and `RedactedProtectionSummary` declare `@ConsistentCopyVisibility` with `private constructor` and factory methods (`.of()` / `.from()`), closing Kotlin's `copy()` allowlist-bypass vector and eliminating Kotlin 2.1 compiler warnings.
- **Static source guard (`SafetyIntelligenceTest.safetyPackageIsPureKotlinWithNoAndroidOrProtectedImports`):** Asserts zero occurrences of 22 forbidden tokens across all 3 files: `import android.`, `import androidx.`, `com.uyanik.app.notify`, `com.uyanik.app.call`, `com.uyanik.app.speech`, `com.uyanik.app.ui`, `ClassifierRuntime`, `ModelSlot`, `SignalClassifier`, `SharedPreferences`, `SQLite`, `Room`, `HttpURLConnection`, `OkHttpClient`, `ACTION_VIEW`, `WebView`, `rawSms`, `rawUrl`, `phoneNumber`, `contactName`, `prefillUrl`, `transcript`.
- **No persistence or profiling:** `SafetyContextSnapshot` is strictly transient and never persisted. `OpenUrlCheck` carries no raw URL; `OpenFamilyHelp` carries only `(UnifiedRiskCategory, ProtectionSource)` enums.
