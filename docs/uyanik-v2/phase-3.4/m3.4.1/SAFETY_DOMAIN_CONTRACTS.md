# Uyanık V2 — M3.4.1 Safety Domain Contracts

**Date:** 2026-12-17  
**Source:** `android/app/src/main/java/com/uyanik/app/safety/SafetyModels.kt`  
**Purity:** 100% pure Kotlin — zero `android.*`, `androidx.*`, Compose, logging, network, or persistence imports.

---

## Implemented Types

| Type | Kind | Purpose & Privacy Guard |
|---|---|---|
| `GuidanceOrigin` | `enum class` | Closed domain origins: `CALL_PROTECTION`, `SMS_PROTECTION`, `URL_PROTECTION`, `ACADEMY`, `GENERAL_ASSISTANCE`. |
| `GuidanceKind` | `enum class` | Epistemic distinction: `MODEL_CLASSIFIER`, `DETERMINISTIC_RULE`, `EDUCATIONAL_GUIDE`, `UNVERIFIED`. |
| `SafetyCodeAllowlist` | `object` | Static `ALLOWED_CODES` (union of `Decision.SIGNALS`, SMS codes, URL codes); `filterCodes()` sorts & caps at `MAX_CODES = 16`; `sanitizeHostOnly()` requires lowercase hostname with a dot, `<= 253` chars, and rejects `/ \ ? # @ :`, whitespace, control chars, `..`, leading `.`/`-`. |
| `SafetyContextSnapshot` | `@ConsistentCopyVisibility data class` *(private ctor)* | Transient, non-PII snapshot (`highestCategory`, `eventCount >= 0`, `lastSource`, `lastProvenance`, `lastIndicatorCodes`). Constructed only via `EMPTY` or `.of(...)`. `@ConsistentCopyVisibility` prevents bypassing allowlists via `copy()`. |
| `RedactedProtectionSummary` | `@ConsistentCopyVisibility data class` *(private ctor)* | Strictly redacted summary for Assistant handoff (`source`, `category`, `provenance`, `indicatorCodes`, `kind`, `safeHostOnly` for URL only). Constructed only via `.from(UnifiedProtectionResult)`. |
| `RedactedCallResult` / `CallResultSanitizer` | `data class` / `object` | Sanitizes `QuestionActivity` `ActivityResult` extras (`GREEN`/`YELLOW`/`RED` → `Alert?`; signals filtered strictly against `Decision.SIGNALS`). |
| `SafetyHandoffAction` | `sealed interface` | `OpenSmsCheck`, `OpenUrlCheck` *(no raw URL!)*, `OpenAcademyLesson(lessonId)`, `OpenAssistantWithContext(RedactedProtectionSummary)`, `OpenFamilyHelp(category, source)` *(enums only!)*. |
| `SafetyGuidanceCard` | `data class` | Immutable presentation model (`id`, `titleTr`, `explanationTr`, `origin`, `kind`, `stepsTr`, `provenance`, `recommendedLessonId`, `handoffAction`). |
