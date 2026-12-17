# Version 3.4 — Architecture & Implementation Report

**Date:** 2026-12-18  
**Release:** Version 3.4 — Intelligence & Personal Safety (completes M3.4.3 Assistant Evolution & M3.4.4 Cross-Domain Integration; builds on completed M3.4.1 & M3.4.2).  
**Branch:** `feature/uyanik-v2-foundation` (no commits/pushes/deploys).

## 1. Architectural Decisions

1. **Preserved M3.4.1 Pure-Kotlin Boundary:** Extended `com.uyanik.app.safety.SafetyGuidanceEngine` strictly in pure Kotlin (zero `android.*`/`androidx.*` imports) with `explainRedactedSummary`, `explainIndicatorCodeTr` (covers all `SafetyCodeAllowlist.ALLOWED_CODES`, never echoes unknown strings), and `buildStructuredExplanation(RedactedProtectionSummary) -> StructuredProtectionExplanation`.
2. **Honest Non-Generative Assistant:** `AssistantScreen` explicitly discloses that it is **not** a generative chatbot and only runs local `SEDA` ASR and `clf4` ONNX call-classification models. Removed the misleading `"YEREL ÖNİZLEME"` fallback; inference failures now surface `"İNCELEME TAMAMLANAMADI"` with `GuidanceKind.UNVERIFIED` and an explicit `"Tekrar Dene"` button (`48dp`) that re-runs the full classifier pipeline (no cached result).
3. **Explicit Epistemic Provenance:** Every non-user Assistant message and `SafetyGuidanceCardView` renders `GuidanceOriginAndKindRow` clearly distinguishing `MODEL_CLASSIFIER`, `DETERMINISTIC_RULE`, `EDUCATIONAL_GUIDE`, and `UNVERIFIED`.
4. **Structured Redacted Protection Explanations:** `StructuredProtectionExplanationCard` explains what the result means, contributing allowlisted indicators, what it establishes, what it does **not** establish, why `UNKNOWN` remains inconclusive, and recommended next steps — consuming only `RedactedProtectionSummary` (zero raw SMS, zero full URL query/path/userinfo).
5. **Redacted `QuestionActivity` `ActivityResult` Contract:** `QuestionActivity.buildRedactedResultIntent(alert, signals)` filters strictly through `CallResultSanitizer.sanitize(...)` (only `Alert.name` and allowlisted `Decision.SIGNALS`; zero raw transcript, contact name, or phone number). `MainActivity` consumes it via `ActivityResultContracts.StartActivityForResult` (`voiceLauncher`). Unrecognized/failed voice sessions emit `null` alert (`UNKNOWN`, never `SAFE`).
6. **Centralized Typed Cross-Domain Handoffs:** `ProtectPrototypeScreen.handleSafetyHandoff(SafetyHandoffAction)` routes between Protect, Assistant, Academy, and Family using closed types (`OpenSmsCheck`, `OpenUrlCheck`, `OpenAcademyLesson`, `OpenAssistantWithContext`, `OpenFamilyHelp`). `ProtectionHandoffBar` exposes explicit user-initiated buttons beneath SMS and URL results.
7. **Minimal Saveable State:** `ProtectPrototypeScreen` stores **only** `savedTabName` (non-PII enum name) in `rememberSaveable` (resolving the M3.4.2 `font_scale` Activity-recreation observation). `MainActivity` stores only `showSettings: Boolean` in `rememberSaveable`. All sensitive/session state (`recentEvents`, `SafetyContextSnapshot`, `activeSharedSms`, `assistantContextSummary`, `familyHelpCategory`, `familyHelpSource`, Assistant messages) stays strictly transient in memory.

## 2. Files Changed

- `android/app/src/main/java/com/uyanik/app/safety/SafetyGuidanceEngine.kt`
- `android/app/src/main/java/com/uyanik/app/ui/prototype/SharedResultComponents.kt`
- `android/app/src/main/java/com/uyanik/app/ui/prototype/AssistantScreen.kt`
- `android/app/src/main/java/com/uyanik/app/ui/QuestionActivity.kt`
- `android/app/src/main/java/com/uyanik/app/MainActivity.kt`
- `android/app/src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt`
- `android/app/src/main/java/com/uyanik/app/ui/prototype/SmsProtectionScreen.kt`
- `android/app/src/main/java/com/uyanik/app/ui/prototype/UrlProtectionScreen.kt`
- `android/app/src/main/java/com/uyanik/app/ui/prototype/AcademyScreen.kt`
- `android/app/src/main/java/com/uyanik/app/ui/prototype/FamilyScreen.kt`
- `android/app/src/test/java/com/uyanik/app/Version34IntegrationTest.kt` (new, 8 tests)

## 3. Protected Components Untouched

`clf4`, ONNX assets, `ModelSlot.kt`, `MicRecognizer.kt`, `SpeechTts.kt`, `SmsAnalyzer.kt`, `UrlAnalyzer.kt`, `TrustedContactStore.kt`, `SecurePrefsCipher.kt`, `LocalDataCleaner.kt`, `CallTracker.kt`, `UyanikScreeningService.kt`, `FamilyNotifier.kt`, `AndroidManifest.xml`, and Gradle build scripts were **not** modified in Version 3.4.
