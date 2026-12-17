# Version 3.4 — Security & Privacy Report

**Date:** 2026-12-18  
**Release:** Version 3.4 — Intelligence & Personal Safety

## 1. Cross-Domain Data Boundaries

| Handoff Path | Allowed Payload | Explicitly Forbidden |
|---|---|---|
| `QuestionActivity` → `MainActivity` | `EXTRA_RESULT_ALERT` (`GREEN`/`YELLOW`/`RED` or omitted), `EXTRA_RESULT_SIGNALS` (`Decision.SIGNALS` subset) via `CallResultSanitizer` | Raw transcript (`vm.heard`), contact names, phone numbers |
| Protect (SMS/URL) → Assistant | `RedactedProtectionSummary` (source, category, provenance, allowlisted indicator codes, `GuidanceKind`, `sanitizeHostOnly` for URLs) | Raw SMS body, sender phone, full URL path/query/userinfo/port |
| Protect / Assistant → Academy | Static `lessonId` validated against `AcademyCatalog.lessonById` + transient allowlisted indicator codes | Raw text, quiz answers, user profiles |
| Protect / Assistant → Family | Closed enums only: `UnifiedRiskCategory`, `ProtectionSource` | Raw SMS, raw URL, contact names, phone numbers |

## 2. State Persistence & Memory Minimization

- `ProtectPrototypeApp.kt`: verified by `Version34IntegrationTest.protectAppSavesOnlyTopLevelTabNameAndKeepsSensitiveStateTransient` that **only** `savedTabName` invokes `rememberSaveable`.
- `AssistantScreen.kt`: private messages, input text, and `contextSummary` remain transient in memory only (never persisted or saved in `rememberSaveable`).
- `SafetyGuidanceEngine.explainIndicatorCodeTr`: never echoes unknown/injected strings.

## 3. Permissions, Network & Automation

- **New Android permissions:** Zero (`ManifestSecurityTest`: PASS).
- **Network calls / cloud AI:** Zero (100% offline).
- **Automatic SMS reading / URL opening / family notifications:** Zero. Every handoff is an explicit user button press.
- **Honest epistemic labeling:** `YEREL ÖNİZLEME` removed; failed inference produces `UNVERIFIED` with retry; `UNKNOWN` stays `UNKNOWN` and never becomes `SAFE`.
