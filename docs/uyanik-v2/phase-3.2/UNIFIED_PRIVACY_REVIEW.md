# Uyanık V2 — Phase 3.2.3 Unified Privacy & Security Review

**Date:** 2026-12-17  

---

## 1. Privacy Invariants

- **Zero persistence of analysis data:** `RecentProtectionEvent` list, `ProtectionRoute`, and `UnifiedProtectionResult` exist strictly in transient Compose `remember` memory (capped at 10 events, clearable via `"Temizle"` on Protect home, discarded on process death).
- **Zero PII in `RecentProtectionEvent` and `UnifiedProtectionResult.inputReference`:**
  - SMS events store only `"Mesaj incelendi"` + verdict + provenance (never raw SMS body or sender).
  - URL events store only `"Bağlantı incelendi: <normalizedHost>"` (never path/query tokens or userinfo).
  - Call events store only `"Çağrı incelendi"` (never transcript or phone number).
- **Banner-injection prevention:** Cross-engine `originNote` strings are formatted strictly from `ProtectionProvenance` enum labels, never interpolated from untrusted user/SMS/URL text.
- **No implicit trust transfer:** Navigating from `SmsProtectionScreen` to `UrlProtectionScreen` pre-fills the input only; it does not auto-score, does not carry over an SMS verdict as a URL verdict, and never opens a browser.
- **Zero new permissions, zero logging, zero network:** Enforced by `ManifestSecurityTest` (3/3) and `UnifiedProtectionTest.protectionPackageHasNoLoggingPersistenceNetworkOrClf4RuntimeCoupling`.
