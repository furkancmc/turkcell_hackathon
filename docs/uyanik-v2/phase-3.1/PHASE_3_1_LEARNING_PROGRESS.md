# UYANIK V2 — PHASE 3.1: LOCAL LEARNING PROGRESS

**Location:** `android/app/src/main/java/com/uyanik/app/ui/prototype/AcademyProgressStore.kt`

---

## 1. Storage Design & Privacy Boundaries

| Property | Implementation |
|---|---|
| **Storage Mechanism** | App-private `SharedPreferences("uyanik_academy_progress")` — zero new database, zero cloud accounts, zero network |
| **Data Stored** | Static lesson ID strings only (`completed_lesson_ids`, `in_progress_lesson_ids`) — **zero PII** |
| **Backup Exclusion** | Covered automatically by existing `android:allowBackup="false"` & `data_extraction_rules.xml` |
| **Thread Safety** | `@Synchronized` read/write methods using synchronous `commit()` |
| **State Transitions** | Opening a lesson → `markInProgress(id)` (unless already completed); answering quiz correctly → `markCompleted(id)` (removes from `in_progress_lesson_ids` and adds to `completed_lesson_ids`) |

---

## 2. Verified Live Progress Evidence

- **Initial (`academy_home.png`):** `%0`, `Tamamlanan: 0/7 • Devam eden: 0`, featured badge `"Temel Rehber"`, CTA `"Eğitime Başla"`.
- **Post-Completion (`academy_progress.png`):** `%14`, `Tamamlanan: 1/7 • Devam eden: 0`, featured badge `"Tamamlandı"`, CTA `"Tekrar İncele"`, category row updated to `"2 eğitim • 1 tamamlandı"`.
- **Unit Verified:** `AcademyLogicTest.progressStoreTracksInProgressCompletedAndPercentWithoutPii`.
