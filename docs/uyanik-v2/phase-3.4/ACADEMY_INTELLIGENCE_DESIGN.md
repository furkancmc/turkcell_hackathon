# Uyanık V2 — Domain B: Academy Intelligence Design

**Date:** 2026-12-17  
**Owning Files:** `AcademyModels.kt`, `AcademyProgressStore.kt`, `AcademyScreen.kt`, plus new `com.uyanik.app.safety.AcademyRecommendationEngine`.

---

## 1. Current Capabilities Reused

- 5 categories (`TELEFON`, `SMS`, `INTERNET`, `BANKA`, `GUNLUK`), 7 offline Turkish lessons (`AcademyCatalog.LESSONS`), quizzes with explanations, segmented TTS playback via existing `SpeechTts`, and `AcademyProgressStore` (`uyanik_academy_progress` storing non-PII lesson IDs).

## 2. Phase 3.4 Enhancements (Offline-First, Zero Telemetry)

1. **Category-Level Progress (`CategoryProgressSummary`):**
   - `data class CategoryProgressSummary(val category: AcademyCategory, val completed: Int, val inProgress: Int, val total: Int)`
   - Displayed cleanly on `AcademyScreen` category rows (replacing inline ad-hoc counting).
2. **Deterministic Next-Lesson Recommendation (`AcademyRecommendationEngine`):**
   - Pure, stateless function: `recommendNext(completedIds, inProgressIds, recentIndicatorCodes, lastSource): AcademyLesson?`
   - Priority order:
     1. First lesson currently in `inProgressIds` (continue where left off).
     2. First incomplete lesson matching any code in transient `recentIndicatorCodes` (via `SafetyGuidanceEngine` code→lesson map).
     3. First incomplete lesson matching transient `lastSource` (`CALL → telefon_polis_savci`, `SMS → sms_kargo`, `URL → internet_site`).
     4. First incomplete lesson in `AcademyCatalog.LESSONS`.
     5. If all 7/7 are completed, return the featured lesson as an optional *"Tekrar Göz At"* review card (never claiming the user is now immune to fraud).
   - **No hidden profiling:** `recentIndicatorCodes` are **never** persisted to `AcademyProgressStore`; once the app closes or user taps `"Temizle"`, recommendations revert purely to `inProgressIds` / catalog order.
3. **Explicit User-Controlled Reset (`resetProgress()`):**
   - `@Synchronized fun resetProgress(): Boolean` in `AcademyProgressStore` using atomic `.edit().clear().commit()`.
   - Exposed behind an explicit confirmation dialog (*"Eğitim İlerlemesini Sıfırla"*) in `AcademyScreen` (so users have full control without deleting their trusted contact in Settings).
4. **Optional Review Reminders:**
   - **Deferred / Out of Scope for Phase 3.4** to avoid adding unsolicited `AlarmManager` or `POST_NOTIFICATIONS` noise for 65+ users without a separate UX review.
