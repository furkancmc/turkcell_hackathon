# M3.4.2 — Academy Privacy & Security Review

**Date:** 2026-12-17  
**Milestone:** Phase 3.4.2 — Academy Intelligence  
**Independent Security Specialist (EVREN GLM-5.3):** `APPROVE`

## 1. Data Inventory (Zero PII)

| Storage Mechanism | Name / Keys | Data Stored | Contains PII? | Backup Policy |
|---|---|---|---|---|
| `SharedPreferences` (`MODE_PRIVATE`) | `uyanik_academy_progress` (`completed_lesson_ids`, `in_progress_lesson_ids`) | Static IDs from the 7 bundled offline lessons | **No** | Excluded (`allowBackup=false`) |
| `rememberSaveable` (Android `SavedStateRegistry`) | `savedRouteKind`, `savedCategoryId`, `savedLessonId`, `savedReturnCategoryId` | 4 static catalog identifiers (`HOME`/`CATEGORY`/`LESSON`, enum name, lesson ID) | **No** | Transient UI state only |

**Not stored anywhere:** user names, phone numbers, quiz answers, timestamps, scores, behavioral profiles, free-text inputs, or call/SMS/URL content.

## 2. State-Injection & Corruption Defense

- `AcademyRouteCodec.decode(...)` validates `categoryId`, `lessonId`, and `returnCategoryId` strictly against `AcademyCatalog.categoryById` and `AcademyCatalog.lessonById`.
- Unknown, empty, or malformed values never throw exceptions and always fall back to `AcademyRoute.Home`.
- `LaunchedEffect` in `AcademyScreen` immediately clears corrupted saved route strings back to `KIND_HOME` / `null` (self-healing).

## 3. Reset Isolation & Confirmation

- Reset is gated behind an explicit `AlertDialog` stating clearly that only Uyanık Akademi completion records are cleared and that trusted contacts, security settings, and on-device models remain untouched.
- `AcademyProgressStore.resetProgress()` calls `prefs.edit().clear().commit()` inside `@Synchronized` on `uyanik_academy_progress` only.
- Dispatched on `Dispatchers.IO` with an `isResetting` guard preventing double-submission or premature dialog dismissal.
- `LocalDataCleaner`, `TrustedContactStore` (`uyanik_yakin`), `SecurePrefsCipher`, Android Keystore aliases, `CallTracker`, and `noBackupFilesDir/ml_cache/` are completely untouched.
- Verified by unit test `AcademyLogicTest.resetProgressAtomicallyClearsAcademyPrefsOnly`.

## 4. Network, Permissions & Logging

- **Network calls:** Zero (100% offline).
- **Android permissions added:** Zero (`ManifestSecurityTest`: 3/3 PASS).
- **Logging:** Zero `android.util.Log` imports added (`Phase33HardeningTest`: 4/4 PASS).
- **Cross-engine coupling:** Zero coupling to `clf4`, `SmsAnalyzer`, or `UrlAnalyzer`.
- **Safety copy:** Non-absolute safety disclaimer is bundled in static app code (not remotely fetched).
