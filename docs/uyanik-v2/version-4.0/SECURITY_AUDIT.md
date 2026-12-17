# Version 4.0 — Security Audit

**Date:** 2026-12-18  
**Independent Security Specialist (GLM-5.3):** **`APPROVE`**

## 1. AndroidManifest.xml & Permissions
- `android:allowBackup="false"`, `android:supportsRtl="false"`.
- `data_extraction_rules.xml`: `<exclude domain="sharedpref" path="." />` for both `<cloud-backup>` and `<device-transfer>` (invalid `domain="no_backup"` entries removed in V4.0 prep after `:app:lintVitalRelease` caught them; Android excludes `noBackupFilesDir` automatically).
- **Declared permissions (5 total):** `READ_PHONE_STATE`, `READ_CONTACTS`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`.
- **Prohibited permissions (0 declared):** No `INTERNET`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `MODIFY_PHONE_STATE`, or `BIND_ACCESSIBILITY_SERVICE`.

## 2. Exported Components
- `MainActivity` (`exported="true"`, `singleTop`): `MAIN/LAUNCHER` + `text/plain` `ACTION_SEND` (sanitized by `SmsIntentSanitizer`, consumed once, `Intent.EXTRA_TEXT` stripped immediately).
- `UyanikScreeningService` (`exported="true"`): protected by `android.permission.BIND_SCREENING_SERVICE`.
- `CallStateReceiver` (`exported="true"`): `PHONE_STATE` broadcast (protected system action; state machine hardened in Phase 1).
- `QuestionActivity` (`exported="false"`, `showWhenLocked="true"`): protected by SEC-H4 `LockScreenGuard`; returns strictly redacted `ActivityResult` via `CallResultSanitizer`.
- `OngoingCallGuardReceiver` (`exported="false"`): internal only.

## 3. Cryptography, Storage & Notifications
- `TrustedContactStore`: Android Keystore AES-256-GCM + field-bound AAD + fail-closed recovery (untouched).
- `FamilyNotifier`: `contact.name` removed from `notifyLongUnknownCall`, `VISIBILITY_PRIVATE` on channel & builder, generic `publicVersion`, `setAuthenticationRequired(true)` on API 31+ (API 29–30 defense-in-depth documented).
- Zero `android.util.Log` imports in `ui/prototype/`, `protection/`, `safety/`.
- No signing keys, API keys, or secrets in repository.
