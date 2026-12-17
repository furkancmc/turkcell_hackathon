# Uyanık V2 — Phase 3.4 Privacy & Threat Model

**Date:** 2026-12-17  

---

## 1. Threat Scenarios & Mitigations

| ID | Threat / Abuse Case | Mitigation |
|---|---|---|
| P34-T1 | Raw SMS body or private URL query token leaks into `FamilyScreen` help message or `AssistantScreen` via cross-domain handoff. | `OpenFamilyHelp` accepts **only** `(category, source)` enums; `OpenAssistantWithContext` accepts **only** `RedactedProtectionSummary` (allowlisted codes + `safeHostOnly` for URL). Static + unit canary tests enforce zero raw text. |
| P34-T2 | `SafetyContextSnapshot` builds a hidden behavioral profile of a user's scam exposure over time. | `SafetyContextSnapshot` is strictly transient (`remember`-only in RAM), never written to disk, never sent over network, and immediately cleared on `"Temizle"` or process death. |
| P34-T3 | `QuestionActivity` returns sensitive spoken transcript or phone number in `ActivityResult` Intent. | Result Intent carries **only** `EXTRA_RESULT_ALERT` (`GREEN`/`YELLOW`/`RED`) and `EXTRA_RESULT_SIGNALS` (filtered against `Decision.SIGNALS`). `QuestionActivity` remains `exported="false"`. |
| P34-T4 | Sensitive SMS/URL data serialized to disk by Android SavedState across process death. | `rememberSaveable` is restricted strictly to non-PII `selectedTab` and `AcademyRoute` static IDs. Raw SMS, raw URL, `ProtectionRoute`, `recentEvents`, `SafetyContextSnapshot`, and `AssistantScreen` messages remain `remember`-only. |
| P34-T5 | Malicious or malformed `prefillUrl` triggers auto-navigation or auto-scoring during `OpenUrlCheck`. | `OpenUrlCheck` truncates `prefillUrl` to 2048 chars via `UrlNormalizer.safeTruncate`, uses a one-shot `urlPrefillNonce`, displays an enum-formatted provenance banner, and **never** auto-scores or calls `ACTION_VIEW`. |
| P34-T6 | User misled into thinking `AssistantScreen` is a full generative AI or that an exception means `"safe"`. | Every reply displays a `GuidanceOrigin` tag; `"YEREL ÖNİZLEME"` catch fallback is replaced with an explicit `UNVERIFIED` error + retry state. |
| P34-T7 | `com.uyanik.app.safety` accidentally imports or mutates protected storage (`TrustedContactStore`, `CallTracker`, `LocalDataCleaner`). | Static source-guard unit test (same pattern as `UrlProtectionTest` and `UnifiedProtectionTest`) enforces zero imports of `com.uyanik.app.notify`, `com.uyanik.app.call`, `android.util.Log`, `SharedPreferences`, `ACTION_VIEW`, or `WebView` inside `com.uyanik.app.safety`. |
| P34-T8 | Automatic/accidental SMS sent to a trusted contact via `OpenFamilyHelp`. | `OpenFamilyHelp` only navigates to the `Aile` tab; the user must still explicitly tap `"Yardım İste"` and confirm before `IntentFamilyNotifier` opens `ACTION_SENDTO` (`smsto:`). No `SEND_SMS` permission exists. |
| P34-T9 | Family help-send auditability (DeepSeek note). | `FamilyScreen` may optionally append a non-PII transient `RecentProtectionEvent` (*"Yakından yardım ekranı açıldı"*, no phone number/name) only inside RAM, never logging PII to disk or Logcat. |
