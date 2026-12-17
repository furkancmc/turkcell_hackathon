# M3.4.2 — Academy Recommendation Integration

**Date:** 2026-12-17  
**Milestone:** Phase 3.4.2 — Academy Intelligence  

## 1. Integration Overview

`AcademyHomeView` in `AcademyScreen.kt` now consumes `com.uyanik.app.safety.AcademyRecommendationEngine.recommendNext(completedIds, inProgressIds)` directly, replacing the previously hardcoded `AcademyCatalog.FEATURED_LESSON` card.

The recommended `AcademyLessonMeta.id` is resolved back to the bundled `AcademyLesson` via `AcademyCatalog.lessonById(...)`, with a defensive fallback to `AcademyCatalog.FEATURED_LESSON` (cross-checked by `AcademyLogicTest.catalogLookupMatchesRecommendationEngineMetadata` and `SafetyIntelligenceTest` so drift is impossible).

## 2. Deterministic Priority Rules

`AcademyRecommendationEngine.recommendNext` runs 100% offline with zero profiling, network calls, or randomness:

1. **Continue In-Progress (`CONTINUE_IN_PROGRESS`):** First in-progress (and not completed) lesson in catalog order.
2. **Match Recent Indicator (`MATCHES_RECENT_INDICATOR`):** Optional transient indicator codes from an active session (not yet wired in M3.4.2; reserved for M3.4.3).
3. **Match Recent Channel (`MATCHES_RECENT_CHANNEL`):** Optional last protection source (not yet wired in M3.4.2; reserved for M3.4.3).
4. **Next in Catalog (`NEXT_IN_CATALOG`):** First incomplete lesson in catalog order. For new users with empty progress, this deterministically recommends `telefon_polis_savci` (*"Telefonla Aradılar, Ne Yapmalıyım?"*). After completing it, it advances to `telefon_banka` (*"Banka Görevlisi Taklidi"*).
5. **All Complete (`OPTIONAL_REVIEW`):** When all 7 bundled lessons are completed, returns the featured lesson with `isOptionalReview = true` and heading `"TEKRAR GÖZ ATIN"`.

## 3. Honesty & Non-Absolute Safety Guarantee

- The UI displays `recommendation.reason.labelTr` so elderly users understand *why* a lesson is suggested.
- The recommendation card includes the bundled static caption:  
  *"Eğitimleri tamamlamak her riski ortadan kaldırmaz; şüpheli durumlarda her zaman doğrulayın."*
- Completing a lesson or finishing all 7 lessons never claims user expertise or guaranteed immunity against fraud.
- Unknown lesson IDs supplied in `completedIds` or `inProgressIds` are ignored and never recommended.

## 4. State Refresh Behavior

- Opening a recommended lesson calls `progressStore.markInProgress(lesson.id)` and increments `progressRefresh++`.
- Completing a lesson's quiz calls `progressStore.markCompleted(lesson.id)` and increments `progressRefresh++`.
- Confirming progress reset increments `progressRefresh++` only when `progressStore.resetProgress()` returns `true`.
- `recommendation` and `categorySummaries` are cached via `remember(completedIds, inProgressIds)` over 5 categories and 7 lessons.
