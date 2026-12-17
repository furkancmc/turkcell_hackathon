# Uyanık V2 — Phase 3.4 EVREN Independent Architecture Reviews

**Date:** 2026-12-17  
**Protocol:** All four EVREN specialists were sent the **exact same** Phase 3.4 architecture proposal independently. No model's output was shared with another. Unavailable responses are recorded honestly and never fabricated.

---

## 1. Summary Matrix

| Specialist | Model | Status | Verdict | Key Independent Findings |
|---|---|---|---|---|
| **Gemma** | `gemma-4-31b` | Completed | **APPROVE** | Endorsed privacy integrity (non-PII snapshots, redacted handoffs), stateless `com.uyanik.app.safety`, and UX transparency (`GuidanceOrigin` + replacing misleading fallback). |
| **DeepSeek** | `deepseek-v4.1-flash` | Completed | **CONDITIONAL** | (1) Define exact field allowlists & redaction rules for `prefillUrl`/provenance and `redactedUnifiedResult`. (2) Verify transient lifetime of `SafetyContextSnapshot` and no `rememberSaveable` beyond tab. (3) Add auditability for family sends and enforce `UyanikScreeningService`/`TrustedContactStore` isolation beyond convention. |
| **GLM** | `glm-5.3` | **UNAVAILABLE** | **UNAVAILABLE** | `HTTP 503` — `model_capacity_exhausted` (`request_id: 65826940-3c7c-42e4-88ab-57531a81bf2e`, `resets_at: 2026-12-17T19:30:03.018778Z`). Must be re-consulted when capacity recovers before accepting implementation. |
| **Qwen** | `qwen3.8-flash-next` | Completed | **CONDITIONAL** | (1) Verify transient state behavior across process death/activity recreation so safety-critical UI doesn't silently break. (2) Confirm redaction prevents PII leakage in `ActivityResult` payloads across lifecycle edge cases. (3) Add integration tests for `GuidanceOrigin` mapping accuracy and `resetProgress()` atomicity. |

---

## 2. Explicit Disagreement Resolution (DeepSeek vs. Qwen)

- **Disagreement:** DeepSeek required strictly transient storage (no `rememberSaveable` beyond `selectedTab`, clearing `SafetyContextSnapshot` so PII never persists), whereas Qwen asked to verify transient state survives process death for safety-critical UI flows.
- **Resolution:** **Privacy takes precedence for raw content.** Raw SMS body, raw URLs, `ProtectionRoute`, `recentEvents`, `SafetyContextSnapshot`, and `AssistantScreen` messages stay **strictly `remember`-only** (zero SavedState disk serialization). Non-PII navigation (`selectedTab`, `AcademyRoute` static IDs) uses `rememberSaveable`, and `AcademyProgressStore` persists only non-PII static lesson IDs via atomic `.commit()`.
- **DeepSeek's other conditions:**
  - Exact field allowlists → documented in `CROSS_DOMAIN_DATA_CONTRACTS.md` (`SafetyContextSnapshot`, `RedactedProtectionSummary`, `SafetyHandoffAction`, `ActivityResult`).
  - Module isolation → enforced via automated static source-guard unit tests in `SafetyIntelligenceTest.kt` (no imports of `notify`/`call`/`Log`/`SharedPreferences` inside `com.uyanik.app.safety`); multi-module Gradle splitting is deferred as unnecessary churn for the current app size.
  - Family-send auditability → transient non-PII event note added to `PRIVACY_THREAT_MODEL.md` (`P34-T9`).
