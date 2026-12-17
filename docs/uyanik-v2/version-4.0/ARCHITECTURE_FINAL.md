# Version 4.0 — Architecture Final

**Date:** 2026-12-18  
**Platform:** Android (`compileSdk 35`, `minSdk 29`, `targetSdk 35`, Java 17, Kotlin, Jetpack Compose BOM `2024.10.01`, Material 3).  
**Design System:** *Sakin Güven* (Warm Linen `#F4F1EA`, Deep Maritime Petroleum-Teal `#0D3B46`, Deep Charcoal `#102027`, Stone Hairlines `#DDD7CB`).

## 1. Five Integrated Product Areas
1. **Protect (`ProtectPrototypeApp.kt`, `SmsProtectionScreen.kt`, `UrlProtectionScreen.kt`):** Unified entry points for Call, SMS, URL, and Help; four-state honest security status (highest-severity aggregation, no score averaging); `OfflineStatusPill`; contextual `SafetyGuidanceCardView`; transient in-memory recent session events; explicit `ProtectionHandoffBar`.
2. **Assistant (`AssistantScreen.kt`, `QuestionActivity.kt`):** Honest non-generative local assistant backed by `SEDA` ASR and `clf4` ONNX via `LocalAiEngine.shared` (LRU=1 `ModelSlot`). Displays `GuidanceOrigin`/`GuidanceKind`, structured redacted explanations, live model availability, `"Bellekteki Modeli Serbest Bırak"`, and deterministic zero-PII Family FAQ.
3. **Family (`FamilyScreen.kt`, `FamilyNotifier.kt`, `FamilyMessage.kt`, `TrustedContactStore.kt`):** AES-256-GCM encrypted trusted contact storage (Android Keystore + fail-closed recovery), masked phone display, two-step save/delete confirmations, lock-screen-private long-call notifications (`VISIBILITY_PRIVATE`, `publicVersion`, `setAuthenticationRequired(true)` on API 31+), exact pre-send SMS preview, failure retry, and `"NASIL ÇALIŞIR VE GİZLİLİK"` card.
4. **Academy (`AcademyScreen.kt`, `AcademyModels.kt`, `AcademyProgressStore.kt`):** 5 categories, 7 bundled offline lessons, quizzes, `SpeechTts` playback, `CategoryProgressSummary`, deterministic `AcademyRecommendationEngine` integration, saveable static-ID routing (`AcademyRouteCodec` with self-healing fallback), and IO-dispatched user-confirmed atomic progress reset.
5. **Settings & KVKK (`SettingsPrivacyScreen.kt`, `LocalDataCleaner.kt`):** Permission/role setup (`ROLE_CALL_SCREENING`), KVKK privacy notice, and user-initiated local data deletion (preserves ML assets).

## 2. Independent Engine & Domain Boundaries
- **Call Engine (`com.uyanik.app.ml`):** `SignalClassifier` (`clf4` ONNX FP32), `WordPieceTokenizer`, `Decision`, `ModelSlot` (LRU=1). Isolated from SMS and URL.
- **SMS Engine (`com.uyanik.app.sms`):** Deterministic offline `SmsAnalyzer` + `SmsIntentSanitizer`.
- **URL Engine (`com.uyanik.app.url`):** Deterministic offline `UrlAnalyzer`, `UrlNormalizer`, `DomainAnalyzer`, `UrlRiskScorer`.
- **Safety Intelligence Core (`com.uyanik.app.safety`):** 100% pure Kotlin (zero `android.*`/`androidx.*` imports): `SafetyModels`, `SafetyGuidanceEngine`, `AcademyRecommendationEngine`.
- **Cross-Domain Orchestration:** `ProtectPrototypeScreen.handleSafetyHandoff(SafetyHandoffAction)` — closed typed actions only, zero event buses, zero DI frameworks.
