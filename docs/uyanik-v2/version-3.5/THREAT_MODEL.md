# Version 3.5 — Family & Notification Threat Model

**Date:** 2026-12-18

| Threat | Mitigation | Status |
|---|---|---|
| **T1: Lock-screen contact-name leakage** via `notifyLongUnknownCall` | `contact.name` removed from notification body; `VISIBILITY_PRIVATE` on channel + builder; generic `publicVersion` set. | **Mitigated** (Robolectric verified) |
| **T2: Lock-screen quick-action SMS launch** | `setAuthenticationRequired(true)` on `"Yakınına haber ver"` action (API 31+); `ACTION_SENDTO` never auto-sends. | **Mitigated** (API 29–30 note documented) |
| **T3: Silent or automatic family notification** | No `SEND_SMS`, no `INTERNET`, no background escalation; every SMS requires two-step user confirmation + SMS app Send tap. | **Mitigated** |
| **T4: Raw SMS/URL/location leakage in help message** | `FamilyMessage.helpRequestBody` accepts only closed `sourceLabelTr`/`categoryTitleTr` labels; exact preview shown before opening SMS app; zero location permissions. | **Mitigated** |
| **T5: Assistant exposing stored trusted contacts** | `AssistantScreen` never imports or references `TrustedContactStore` (enforced by `Version35FamilyPrivacyTest`). | **Mitigated** |
| **T6: Weakened contact storage encryption** | `TrustedContactStore` (AES-256-GCM + Android Keystore + fail-closed recovery) untouched. | **Preserved** |
