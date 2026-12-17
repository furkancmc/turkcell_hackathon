# Uyanık V2 — Phase 3.2.1 SMS Privacy & KVKK Review

**Date:** 2026-12-17  
**Regulation Context:** Turkish Personal Data Protection Law (KVKK — 6698 sayılı Kanun), privacy-by-design & data minimization principles.

---

## 1. Data Inventory (Phase 3.2.1)

| Data Element | Source | Processing Location | Persistence | Logging | Retention |
|---|---|---|---|---|---|
| SMS body text | User typing, explicit paste, or `ACTION_SEND` | On-device RAM only (JVM) | **None** (not even `rememberSaveable`) | **None** (0 `Log.*` calls) | Cleared on `"Temizle"`, leaving screen, or process death |
| Optional sender string | User typing | On-device RAM only (JVM) | **None** | **None** | Cleared on `"Temizle"`, leaving screen, or process death |
| `SmsAnalysisResult` | Computed locally by `SmsAnalyzer` | On-device RAM only (JVM) | **None** | **None** | Cleared on `"Temizle"`, leaving screen, or process death |
| Clipboard contents | `ClipboardManager.getPrimaryClip()` | Read **only** on explicit tap of `"Panodan Yapıştır"` | **None** | **None** | Copied into transient input field only |

---

## 2. KVKK Compliance Checks

- **Explicit User Action (Açık İrade / Veri Minimizasyonu):** Unlike background SMS readers, Uyanık never inspects the user's inbox. Only the single message explicitly chosen by the user is evaluated.
- **Purpose Limitation (Amaçla Sınırlılık):** The text is used solely to compute an immediate, explainable fraud-risk assessment.
- **Zero External Transfer (Yurt İçi / Yurt Dışı Aktarım Yok):** `INTERNET` permission is absent; zero SDKs or APIs receive SMS data.
- **Backup & Recovery Safety:** `allowBackup="false"`, and no files or `SharedPreferences` are written by `com.uyanik.app.sms`. Existing `LocalDataCleaner` continues to cover all persisted personal data (trusted contacts, call hashes) without needing a new SMS storage cleanup path.
- **No Unwanted `rememberSaveable` Serialization:** Because Android can write `rememberSaveable` bundles to disk during process death / state restoration, `SmsProtectionScreen` intentionally uses `remember` (in-memory only) for raw SMS text and sender fields.
