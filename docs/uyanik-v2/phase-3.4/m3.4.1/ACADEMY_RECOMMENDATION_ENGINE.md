# Uyanık V2 — M3.4.1 Academy Recommendation Engine

**Date:** 2026-12-17  
**Source:** `android/app/src/main/java/com/uyanik/app/safety/AcademyRecommendationEngine.kt`

---

## Design & Drift Protection

- **Zero Compose/Android imports:** Mirrors the exact 5 categories (`TELEFON`, `SMS`, `INTERNET`, `BANKA`, `GUNLUK`) and 7 offline lessons (`telefon_polis_savci`, `telefon_banka`, `sms_kargo`, `sms_odul`, `banka_iban`, `internet_site`, `gunluk_sifre`) in pure Kotlin `KNOWN_LESSONS`.
- **Automated drift guard:** `SafetyIntelligenceTest.academyKnownLessonsStayInSyncWithAcademyCatalog` asserts exact equality against `AcademyCatalog.LESSONS` IDs and categories.
- **Deterministic 5-tier recommendation priority (`recommendNext`):**
  1. First valid lesson in `inProgressIds` (catalog order) → `CONTINUE_IN_PROGRESS`.
  2. First incomplete lesson matching `recentIndicatorCodes` → `MATCHES_RECENT_INDICATOR`.
  3. First incomplete starter lesson matching `lastSource` (`CALL → telefon_polis_savci`, `SMS → sms_kargo`, `URL → internet_site`) → `MATCHES_RECENT_CHANNEL`.
  4. First incomplete lesson in catalog order (defaults to featured `telefon_polis_savci` on empty progress) → `NEXT_IN_CATALOG`.
  5. All 7/7 completed → optional review of featured lesson (`isOptionalReview = true`, `OPTIONAL_REVIEW`).
- **Unknown ID resilience:** `completedIds` and `inProgressIds` are intersected with `KNOWN_LESSON_IDS`; completed IDs are subtracted from in-progress; `categoryProgressFor` returns `null` for unknown categories.
