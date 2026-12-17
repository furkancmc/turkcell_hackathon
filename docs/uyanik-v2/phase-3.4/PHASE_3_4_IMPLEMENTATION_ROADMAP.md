# Uyanık V2 — Phase 3.4 Implementation Roadmap

**Date:** 2026-12-17  
**Note:** Implementation is **NOT** started in this task. Each milestone executes incrementally only after Coordinator authorization.

---

## Milestones & Priority

| Milestone | Priority | Workstream | Dependencies | Expected Files Affected | New Interfaces / Classes | Required Tests | Acceptance Criteria |
|---|---|---|---|---|---|---|---|
| **M3.4.1** *(Recommended First)* | **P0** | Core Safety Contract & Guidance Engine (`com.uyanik.app.safety`) | None (pure Kotlin) | New: `safety/SafetyModels.kt`, `safety/SafetyGuidanceEngine.kt`, `safety/AcademyRecommendationEngine.kt` | `SafetyContextSnapshot`, `GuidanceOrigin`, `SafetyGuidanceCard`, `RedactedProtectionSummary`, `SafetyHandoffAction`, `SafetyGuidanceEngine`, `AcademyRecommendationEngine` | `SafetyIntelligenceTest.kt` (redaction allowlists, code→lesson map, recommendation priority, static import guard) | 100% pure Kotlin; zero PII leakage; zero protected-package imports; all unit tests pass. |
| **M3.4.2** | **P1** | Academy Intelligence & Reset | M3.4.1 | `AcademyProgressStore.kt`, `AcademyScreen.kt` | `CategoryProgressSummary`, `AcademyProgressStore.resetProgress()` | `AcademyLogicTest.kt` (per-category summary, `resetProgress()` atomicity) | Category progress accurate; next-lesson card deterministic; explicit confirmation dialog resets progress atomically. |
| **M3.4.3** | **P1** | Assistant Evolution & Honest Error State | M3.4.1 | `AssistantScreen.kt`, `SharedResultComponents.kt` | `AssistantMessage.origin`, `GuidanceOriginTag` | `AssistantInputPolicyTest.kt` / `SafetyIntelligenceTest.kt` (origin mapping) | `"YEREL ÖNİZLEME"` catch replaced with honest `UNVERIFIED` error + retry; `GuidanceOriginTag` visible on every reply; `AssistantInputPolicy` untouched. |
| **M3.4.4** | **P2** | Protection Cross-Domain Handoffs & Call `ActivityResult` | M3.4.1–M3.4.3 | `MainActivity.kt`, `QuestionActivity.kt`, `ProtectPrototypeApp.kt`, `SmsProtectionScreen.kt`, `UrlProtectionScreen.kt` | `QuestionActivity.EXTRA_RESULT_ALERT`, `EXTRA_RESULT_SIGNALS` | `UnifiedProtectionTest.kt` / `SafetyIntelligenceTest.kt` (`ActivityResult` redaction & filtering) | Voice call alert appears in transient `SON İŞLEMLER` (zero transcript); SMS/URL result cards link to relevant lesson & redacted Family help; `selectedTab` uses `rememberSaveable`; `150%`/`200%` E2E pass. |

## Technical Risks
- `QuestionActivity` `ActivityResult` must remain strictly filtered against `Decision.SIGNALS` and never include transcripts.
- `AcademyScreen` `rememberSaveable` must store only static enum/ID strings (never `AcademyLesson` objects).
- GLM (`glm-5.3`) security review must be re-run before finalizing M3.4.1–M3.4.4 acceptance.

## Explicit Out-of-Scope Items
- Cloud AI / generative LLM integration.
- Persistent storage of SMS/URL analysis history or user behavioral profiling.
- Academy scheduled review notifications (`AlarmManager`).
- Multi-module Gradle refactoring.
- Modifying `FamilyNotifier.kt` lock-screen notification visibility (separate approval task).
- Enabling `release.isMinifyEnabled = true` (separate R8 hardening task).
- Physical ARM64 / `SM-X207` validation (remains in Phase 2.1).
