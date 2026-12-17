# Uyanık V2 — Domain D: Protection Intelligence Design

**Date:** 2026-12-17  
**Owning Files:** `UnifiedProtectionModels.kt`, `UnifiedProtectionMapper.kt`, `SmsProtectionScreen.kt`, `UrlProtectionScreen.kt`, `ProtectPrototypeApp.kt`, `MainActivity.kt`, `QuestionActivity.kt`.  
**Engines Preserved Untouched:** `SmsAnalyzer.kt`, `UrlAnalyzer.kt`, `UrlNormalizer.kt`, `DomainAnalyzer.kt`, `UrlRiskScorer.kt`, `clf4` ONNX, `Decision.kt`.

---

## 1. Targeted Improvements

1. **Redacted Call-Session Return Contract (`QuestionActivity → MainActivity → Protect`):**
   - Currently `MainActivity` launches `QuestionActivity` via `startActivity(...)` with no result callback.
   - Add two explicit non-PII result extras on `QuestionActivity` when a voice classification completes:
     - `EXTRA_RESULT_ALERT: String` (`"GREEN"`, `"YELLOW"`, `"RED"`, or absent → `UNKNOWN`).
     - `EXTRA_RESULT_SIGNALS: ArrayList<String>` (subset of `Decision.SIGNALS` static codes only).
     - **Explicitly forbidden in result Intent:** transcript text, audio bytes, phone number, caller name.
   - `MainActivity` launches `QuestionActivity` via `ActivityResultContracts.StartActivityForResult()`, passes the redacted `Alert?` + `Set<String>` to `ProtectPrototypeScreen` via a single-consumption nonce, which calls the existing `UnifiedProtectionMapper.fromCallAlert(...)` → `appendRecentEvent(...)`.
2. **Contextual Next-Step Guidance & Lesson Link on Result Cards:**
   - On `SmsProtectionScreen` and `UrlProtectionScreen`, after showing the 4-state verdict and indicators, optionally display a single calm `"İlgili Dersi Öğren"` button (from `SafetyGuidanceEngine.recommendedLessonFor(indicatorCodes)`) and `"Ailemden Yardım İste"` button (for `SUSPICIOUS` / `HIGH_RISK` only, navigating to `Aile` with redacted category/source — zero auto-send, zero raw text!).
3. **Preserve Highest-Severity Aggregation & Non-Averaging:**
   - `UnifiedProtectionMapper.aggregateStatus` (`HIGH_RISK > WARNING > NO_KNOWN_THREAT > NOT_ANALYZED`) remains untouched. Incompatible numeric scores are **never** averaged.
4. **No Persistent Sensitive History:**
   - `SON İŞLEMLER (BU OTURUM)` stays strictly transient (`remember`-only, max 10 events, host-only for URL, generic for SMS/Call, clearable via `"Temizle"`).
