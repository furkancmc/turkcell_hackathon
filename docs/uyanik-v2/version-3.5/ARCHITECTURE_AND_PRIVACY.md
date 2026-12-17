# Version 3.5 — Architecture, Implementation & Notification Privacy

**Date:** 2026-12-18  
**Release:** Version 3.5 — Family & Connected Protection  
**Branch:** `feature/uyanik-v2-foundation` (no commits/pushes/deploys).

## 1. Notification Privacy Audit & Remediation (`FamilyNotifier.kt:52`)

### Concrete Finding
Prior to Version 3.5, `IntentFamilyNotifier.notifyLongUnknownCall(minutes)` at line 52 interpolated `contact.name` directly into the notification body (`"... İsterseniz ${contact.name.ifBlank { "yakınınıza" }} tek dokunuşla haber verin."`) without `VISIBILITY_PRIVATE`, without `setPublicVersion(...)`, without setting `channel.lockscreenVisibility`, and without requiring authentication on the quick action. This exposed trusted-contact name PII on the lock screen (inconsistent with SEC-H4 `LockScreenGuard`).

### Minimal Remediation (`FamilyNotifier.kt`)
1. Set `channel.lockscreenVisibility = Notification.VISIBILITY_PRIVATE`.
2. Removed `contact.name` completely from `notifyLongUnknownCall` notification text; uses generic `"yakınınıza"` (protects both lock screens and unlocked notification listeners).
3. Set `.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)` and `.setPublicVersion(publicVersion)` containing strictly generic text (`"Uyanık — Uzun görüşme"`, `"Tanımadığınız bir numarayla $minutes dakikadır konuşuyorsunuz. Ayrıntılar için kilidi açın."`).
4. Wrapped the `"Yakınına haber ver"` action with `NotificationCompat.Action.Builder(...).setAuthenticationRequired(true).build()` so Android 12+ (API 31+) requires device unlock before firing `ACTION_SENDTO` (`smsto:`).
5. **API 29–30 Defense-in-Depth Note:** `setAuthenticationRequired` is enforced by Android starting on API 31. On `minSdk` 29–30 devices, removing `contact.name` from the notification, setting `VISIBILITY_PRIVATE` + `publicVersion`, and using `ACTION_SENDTO` (which still requires the user to unlock/tap Send inside their own SMS app) protects against accidental disclosure or automatic sending.
6. Added `openHelpSms(body: String): Boolean` (reused by `notifyRedAlert`), keeping zero `SEND_SMS`, zero `INTERNET`, and zero automatic sending.

## 2. Other Version 3.5 Changes
- **`FamilyMessage.kt`:** Added `helpRequestBody(sourceLabelTr, categoryTitleTr)` returning strictly generic Turkish help text (zero raw SMS, zero raw URLs, zero phone numbers, zero location).
- **`FamilyScreen.kt`:**
  - Added exact `PAYLAŞILACAK ÖZET MESAJ` preview box inside `Yardım İsteğini Onaylayın` before opening the user's SMS composer, with explicit note that raw SMS, URLs, and location are never shared.
  - Added `"Tekrar Dene"` (`48dp`) retry button on failed SMS composer launch (e.g. tablets without an SMS app) and `"Kapat"` (`48dp`) dismiss button on `statusBanner`.
  - Added `"NASIL ÇALIŞIR VE GİZLİLİK"` editorial card separating local-only AES-256-GCM storage from external user-initiated actions, documenting lock-screen privacy and no-location-tracking.
- **`AssistantScreen.kt`:** Added deterministic `familyHelpFaqReply(cleaned)` answering trusted-contact questions (how to add, edit/delete, what is shared, how it works) with **zero** access to `TrustedContactStore` (source-guarded).
- **`Version35FamilyPrivacyTest.kt`:** Added 4 automated security/privacy tests.
