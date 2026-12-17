# Uyanık V2 — Phase 2.1 Privacy & Security Validation

**Date:** 2026-12-17  
**Static / Automated Status:** **PASS**  
**Physical OEM Runtime Status:** **BLOCKED — PHYSICAL DEVICE REQUIRED**

---

## 1. Verified Static & Automated Invariants

- **Permissions (`AndroidManifest.xml` & `ManifestSecurityTest` 3/3):** Only 5 declared permissions: `READ_PHONE_STATE`, `READ_CONTACTS`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`. Zero `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `WRITE_CALL_LOG`, `BIND_ACCESSIBILITY_SERVICE`, `INTERNET`, `ACCESS_NETWORK_STATE`, or external storage permissions.
- **Backup Hardening:** `android:allowBackup="false"`, `dataExtractionRules="@xml/data_extraction_rules"`, `fullBackupContent="@xml/backup_rules"`.
- **Component Exposure:** `QuestionActivity` `exported="false"`; `OngoingCallGuardReceiver` `exported="false"`; `UyanikScreeningService` `exported="true"` guarded by `android.permission.BIND_SCREENING_SERVICE`; `MainActivity` `exported="true"` (`singleTop`, `ACTION_SEND` `text/plain` pre-fill only).
- **Zero Logging / Zero Auto-Open / Zero `clf4` Coupling in SMS, URL & Unified:** Verified by automated static source guards in `UrlProtectionTest` and `UnifiedProtectionTest`, plus prior emulator logcat canary checks.
- **No Source-Code Weakening:** Zero files edited in `android/` during Phase 2.1 audit.
- **Note for Release Hardening:** `release.isMinifyEnabled = false` in `android/app/build.gradle.kts` (enable R8 + verified rules before production launch).

## 2. Physical OEM Security Checks (Blocked)

| Check | Status |
|---|---|
| Real `ROLE_CALL_SCREENING` grant/revocation on Samsung / Xiaomi / Pixel | **NOT TESTED (BLOCKED)** |
| Physical Android Keystore AES-256-GCM / HMAC-SHA256 survival across reboot | **NOT TESTED (BLOCKED)** |
| Physical lock-screen `LockScreenGuard` behavior on incoming call | **NOT TESTED (BLOCKED)** |
| OEM battery optimization / Doze alarm delay (`< 30s` / `< 60s`) | **NOT TESTED (BLOCKED)** |
| Sideloaded APK behavior on physical Android 13–15 restricted settings | **NOT TESTED (BLOCKED)** |
