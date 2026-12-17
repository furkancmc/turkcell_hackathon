# Uyanık V2 — M3.4.1 Safety Guidance Engine

**Date:** 2026-12-17  
**Source:** `android/app/src/main/java/com/uyanik/app/safety/SafetyGuidanceEngine.kt`

---

## Behavior & Invariants

- **Pure, stateless, deterministic:** `generate(snapshot: SafetyContextSnapshot): List<SafetyGuidanceCard>` and `explainResult(unified: UnifiedProtectionResult): List<SafetyGuidanceCard>` always produce identical outputs for identical inputs.
- **Deduplication:** Cards are deduplicated by `id` via `seenIds`.
- **Empty & `UNKNOWN` handling:**
  - `eventCount == 0 || highestCategory == null` → `guidance_empty_welcome` (`GENERAL_ASSISTANCE`, `EDUCATIONAL_GUIDE`).
  - `highestCategory == UNKNOWN` → `guidance_unknown` (`originFor(lastSource)`, `GuidanceKind.UNVERIFIED`) — **never** converted into `SAFE`.
- **Risk-aligned primary card:** `HIGH_RISK` / `SUSPICIOUS` attach `OpenFamilyHelp(category, source)` (when `lastSource != null`). `SAFE` explicitly states *"Bu sonuç kesin güvenlik garantisi değildir."*
- **Epistemic tagging:** `CALL` → `MODEL_CLASSIFIER`; `SMS`/`URL` → `DETERMINISTIC_RULE`; `UNKNOWN` → `UNVERIFIED`.
- **Separate educational card:** If `snapshot.lastIndicatorCodes` maps to a verified `AcademyCatalog` lesson via `AcademyRecommendationEngine.lessonIdForIndicators`, appends a second card tagged `GuidanceOrigin.ACADEMY` + `GuidanceKind.EDUCATIONAL_GUIDE` stating it is a general educational guide, not a new threat assessment.
