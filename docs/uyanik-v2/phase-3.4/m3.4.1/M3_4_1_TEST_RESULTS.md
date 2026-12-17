# Uyanık V2 — M3.4.1 Test Results

**Date:** 2026-12-17  

---

## Commands Executed

```powershell
Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android
.\gradlew.bat testDebugUnitTest --rerun-tasks
.\gradlew.bat assembleDebug
```

## Summary
- **Baseline test count:** `116`
- **New tests added:** `+9` (`SafetyIntelligenceTest`)
- **Final total test count:** **`125`** (`0` failures, `0` errors, `0` skipped; `TEST_EXIT=0`, 56s)
- **Debug build:** **`BUILD SUCCESSFUL`** (`BUILD_EXIT=0`, 5s; zero new Kotlin warnings after adding `@ConsistentCopyVisibility`)
- **Static source guard:** `SafetyIntelligenceTest.safetyPackageIsPureKotlinWithNoAndroidOrProtectedImports` **PASS** (3 files, 22 forbidden tokens checked, 0 violations).

## `SafetyIntelligenceTest` Cases (9/9 PASS)
1. `safetyContextSnapshotFiltersUnknownCodesAndCapsAt16`
2. `sanitizeHostOnlyRejectsPathsQueriesUserinfoPortsAndWhitespace`
3. `redactedProtectionSummaryStripsRawSmsAndUrlQueryTokens`
4. `callResultSanitizerFiltersOnlyValidAlertsAndDecisionSignals`
5. `guidanceEngineIsDeterministicAndPreservesUnknown`
6. `guidanceEngineDistinguishesClassifierRuleAndEducationalAndAvoidsDuplicates`
7. `academyKnownLessonsStayInSyncWithAcademyCatalog`
8. `academyRecommendationPriorityAndEdgeCases`
9. `safetyPackageIsPureKotlinWithNoAndroidOrProtectedImports`
