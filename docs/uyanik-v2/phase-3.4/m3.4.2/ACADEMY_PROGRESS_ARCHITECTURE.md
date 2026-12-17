# M3.4.2 — Academy Progress Architecture

**Date:** 2026-12-17  
**Milestone:** Phase 3.4.2 — Academy Intelligence  
**Scope:** Extension of existing offline Uyanık Akademi module (5 categories, 7 lessons).

## 1. Design Summary

Instead of creating duplicate data models or replacing the existing Academy module, M3.4.2 extends the established contracts in place:

1. **Pure-Kotlin Domain Contract (`com.uyanik.app.safety.AcademyRecommendationEngine.kt`):**
   - Extended existing `CategoryProgressSummary(categoryId, completedCount, inProgressCount, totalCount)` with computed, non-persisted properties:
     - `fraction: Float` — returns `0f` when `totalCount <= 0` (division-by-zero guard); otherwise `(completedCount.coerceAtLeast(0).toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)`.
     - `percent: Int` — `(fraction * 100f).toInt().coerceIn(0, 100)`.
     - `completionPercentage: Int` — alias returning `percent`.
     - `isStarted: Boolean` — `completedCount > 0 || inProgressCount > 0`.
     - `isComplete: Boolean` — `totalCount > 0 && completedCount >= totalCount`.
   - Zero `android.*` or `androidx.*` imports are introduced; `SafetyIntelligenceTest` enforces strict pure-Kotlin boundary compliance.
   - `AcademyRecommendationEngine.categoryProgress(completedIds, inProgressIds)` intersects inputs against `KNOWN_LESSON_IDS` and subtracts completed lessons from `inProgressIds`, guaranteeing deterministic, deduplicated counts and safe ignoring of unknown IDs.
   - `AcademyRecommendationEngine.categoryProgressFor(categoryId, ...)` returns `null` for unknown category IDs.

2. **Catalog Lookup Helpers (`com.uyanik.app.ui.prototype.AcademyModels.kt`):**
   - Added `AcademyCatalog.lessonById(id: String): AcademyLesson?`
   - Added `AcademyCatalog.categoryById(id: String): AcademyCategory?`
   - Keeps `AcademyCatalog` as the single source of truth for lesson titles, summaries, quizzes, and audio segments.

3. **Local Persistence & Atomic Reset (`com.uyanik.app.ui.prototype.AcademyProgressStore.kt`):**
   - Preserves `SharedPreferences("uyanik_academy_progress", Context.MODE_PRIVATE)` with only two string sets (`completed_lesson_ids`, `in_progress_lesson_ids`).
   - Added `@Synchronized fun resetProgress(): Boolean = prefs.edit().clear().commit()`.
   - Synchronously commits the clear to disk and returns the actual boolean result so the UI never reports false success.
   - Strictly isolated from `uyanik_yakin`, `uyanik_calls`, `LocalDataCleaner`, `TrustedContactStore`, `SecurePrefsCipher`, Android Keystore, and `ml_cache`.
   - In `AcademyScreen.kt`, confirmation invokes `progressStore.resetProgress()` inside `withContext(Dispatchers.IO)` guarded by `isResetting` (disabling confirm/dismiss actions during the write) to keep synchronous disk I/O off the Main thread.

4. **Saveable Non-PII Route State (`com.uyanik.app.ui.prototype.AcademyScreen.kt`):**
   - Replaced ephemeral `remember { mutableStateOf<AcademyRoute> }` with four `rememberSaveable` primitive strings (`savedRouteKind`, `savedCategoryId`, `savedLessonId`, `savedReturnCategoryId`).
   - Encoded/decoded via `internal object AcademyRouteCodec` into `AcademyRoute` (`Home`, `Category`, `Lesson`).
   - Any unknown, null, or malformed identifier safely decodes to `AcademyRoute.Home`.
   - A `LaunchedEffect` self-heals the saved route strings back to `KIND_HOME` / `null` whenever a fallback to `Home` occurs.

## 2. Boundary & Untouched Components

The following subsystems were **not** modified:
- `clf4` call classifier, ONNX Runtime, `ModelSlot`, `MicRecognizerRuntime`, model assets.
- `SmsAnalyzer`, `SmsProtectionScreen`, `UrlAnalyzer`, `UrlProtectionScreen`.
- `TrustedContactStore`, `SecurePrefsCipher`, `LocalDataCleaner`, `CallTracker`, `UyanikScreeningService`, `FamilyNotifier`.
- `SpeechTts`, `AndroidManifest.xml`, Gradle build scripts, permissions, and network configuration.
