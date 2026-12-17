# Uyanık V2 — Phase 3.4 Cross-Domain Data Contracts

**Date:** 2026-12-17  
**Design Choice:** **No event bus, no DI framework, no central PII store.** Use explicit, typed, immutable Kotlin `data class` / `sealed interface` contracts in `com.uyanik.app.safety`, passed top-down via `ProtectPrototypeScreen` (the existing single-activity Compose host).

---

## 1. Strict Field Allowlists (Addressing DeepSeek Condition)

### `SafetyContextSnapshot` (Read-Only, Transient, Non-PII)
```kotlin
data class SafetyContextSnapshot(
    val highestCategory: UnifiedRiskCategory?,
    val eventCount: Int,
    val lastSource: ProtectionSource?,
    val lastIndicatorCodes: Set<String>, // allowlisted static indicator/signal codes ONLY (max 16)
)
```
*Forbidden:* raw text, URLs, hostnames, phone numbers, sender names, transcripts, timestamps.

### `RedactedProtectionSummary` (For `OpenAssistantWithContext`)
```kotlin
data class RedactedProtectionSummary(
    val source: ProtectionSource,
    val category: UnifiedRiskCategory,
    val provenance: ProtectionProvenance,
    val indicatorCodes: List<String>,    // static codes only
    val origin: GuidanceOrigin,
    val safeHostOnly: String?,           // URL normalizedHost ONLY (never path/query/userinfo); null for CALL/SMS
)
```
*Note:* Constructed via a single pure function `RedactedProtectionSummary.from(unified: UnifiedProtectionResult)` that strips all free-form text and validates `safeHostOnly` is host-only.

### `SafetyHandoffAction`
```kotlin
sealed interface SafetyHandoffAction {
    data object OpenSmsCheck : SafetyHandoffAction
    data class OpenUrlCheck(
        val prefillUrl: String, // truncated to 2048 chars via UrlNormalizer.safeTruncate; pre-fill only, NEVER auto-opened/auto-scored
        val provenance: ProtectionProvenance,
    ) : SafetyHandoffAction
    data class OpenAcademyLesson(val lessonId: String) : SafetyHandoffAction
    data class OpenFamilyHelp(
        val category: UnifiedRiskCategory,
        val source: ProtectionSource,
        // STRICTLY NO raw SMS, NO URL, NO hostname, NO phone number!
    ) : SafetyHandoffAction
    data class OpenAssistantWithContext(val summary: RedactedProtectionSummary) : SafetyHandoffAction
}
```

### `QuestionActivity` → `MainActivity` `ActivityResult` Contract
- `const val EXTRA_RESULT_ALERT = "com.uyanik.app.extra.RESULT_ALERT"` (`"GREEN"` | `"YELLOW"` | `"RED"` only; any other value or missing → `null` / `UNKNOWN`).
- `const val EXTRA_RESULT_SIGNALS = "com.uyanik.app.extra.RESULT_SIGNALS"` (`ArrayList<String>` filtered strictly through `it in Decision.SIGNALS`).
- `MainActivity` ignores any extra outside those two keys and rejects non-`RESULT_OK` results.

---

## 2. Data Ownership, Trust Boundaries & Retention

| Data | Owner | Retention | Crosses Boundary? |
|---|---|---|---|
| Encrypted trusted contact | `TrustedContactStore` *(protected)* | Disk (AES-256-GCM) | Never exported to `com.uyanik.app.safety` |
| Caller HMAC hashes & counters | `CallTracker` *(protected)* | Disk (`uyanik_calls`) | Never exported to `com.uyanik.app.safety` |
| Raw SMS body / sender | `SmsProtectionScreen` | RAM (`remember`) | Never (only `ExtractedUrl.raw` via explicit `OpenUrlCheck` tap) |
| Raw URL string | `UrlProtectionScreen` | RAM (`remember`) | Never (only `normalizedHost` to `UnifiedProtectionMapper` / `safeHostOnly`) |
| Voice transcript | `QuestionActivity` / `QuestionViewModel` | RAM (single session) | Never (only `Alert` + `Decision.SIGNALS` codes via `ActivityResult`) |
| Academy lesson progress | `AcademyProgressStore` | Disk (`uyanik_academy_progress`, non-PII IDs) | Read-only `completedIds`/`inProgressIds` sets; user-resettable |
| `SafetyContextSnapshot` | `ProtectPrototypeScreen` | RAM (`remember`) | Read-only non-PII snapshot |
