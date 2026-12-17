# Version 4.0 — Privacy Audit

**Date:** 2026-12-18  
**Independent Security/Privacy Specialist (GLM-5.3):** **`APPROVE`**

## 1. Data Minimization & Persistence Map
| Data | Location | Persisted? | Encrypted? |
|---|---|---|---|
| Trusted contact (name, phone) | `uyanik_yakin.xml` | Yes | Yes (Android Keystore AES-256-GCM) |
| Call hashes (SEC-H1) | `uyanik_calls.xml` | Yes | HMAC-SHA256 (Android Keystore) |
| Academy lesson IDs (7 static IDs) | `uyanik_academy_progress.xml` | Yes | No (non-PII static IDs, excluded from backup) |
| Top-level tab / `showSettings` / `AcademyRoute` IDs | `rememberSaveable` | Transient UI bundle | No (non-PII static IDs only) |
| Raw SMS / Raw URL / `recentEvents` / `SafetyContextSnapshot` / Assistant messages / Handoff contexts | Compose `remember` | **No (memory-only)** | N/A |

## 2. Automated Privacy Source Guards
- `SafetyIntelligenceTest`: enforces pure-Kotlin `com.uyanik.app.safety` and `RedactedProtectionSummary` stripping.
- `Version34IntegrationTest`: enforces zero `YEREL ÖNİZLEME`, single `rememberSaveable` (`savedTabName`) in `ProtectPrototypeApp`, redacted `QuestionActivity` `ActivityResult`, and non-echoing `explainIndicatorCodeTr`.
- `Version35FamilyPrivacyTest`: enforces zero `contact.name`/`phone` in `FamilyNotifier` and zero `TrustedContactStore` references in `AssistantScreen`.
- `Version36ExperienceTest` & `ManifestSecurityTest`: enforce zero prohibited permissions and `allowBackup="false"`.
