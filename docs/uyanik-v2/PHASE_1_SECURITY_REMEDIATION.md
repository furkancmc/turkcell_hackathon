# Uyanık V2 — Phase 1 Security Remediation Report

**Date:** 2026-12-15  
**Scope:** Remediation of Phase 0 high-severity findings `SEC-H1` through `SEC-H4` plus manifest regression guards and `SEC-M2`/`SEC-M3`/`SEC-L1`/`SEC-L2`.

---

## Mandatory Privacy Invariants (Verified by `ManifestSecurityTest`)
- `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `WRITE_CALL_LOG`, `BIND_ACCESSIBILITY_SERVICE`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`: **ALL ABSENT** from `AndroidManifest.xml`.
- `android:allowBackup="false"`, `android:dataExtractionRules="@xml/data_extraction_rules"`, `android:fullBackupContent="@xml/backup_rules"`: **ALL PRESENT**.

---

## Finding-by-Finding Remediation Record

### SEC-H1 — Weak Phone Number Hashing & Co-Located Plaintext Salt
- **Original Issue:** `CallTracker.kt` stored a plaintext UUID salt (`tuz`) in `uyanik_calls.xml` alongside 16-hex-char (64-bit) SHA-256 hashes of unnormalized phone numbers (`number.trim()`). Turkish mobile keyspace (~10^8–10^9) could be brute-forced in seconds on local access.
- **Root Cause:** Local `SharedPreferences` salt co-location + truncated unsalted-keyspace SHA-256 + missing E.164 normalization.
- **Remediation:**
  - Created `SecureCallerHasher.kt` backed by **Android Keystore** non-exportable `HmacSHA256` key (`uyanik_caller_hmac_v1`, `setUserAuthenticationRequired(false)` so background `CallScreeningService` works while locked).
  - Canonicalizes Turkish numbers to E.164 (`+90XXXXXXXXXX`) via `FamilyMessage.normalizePhone()` before computing full 256-bit (64-hex-char) `HmacSHA256`.
  - Schema migration (`SCHEMA_VERSION = 2`) deletes legacy plaintext `tuz` and legacy 16-char `guvenli_hashler`/`son_hash`.
  - **Fail-closed:** If Android Keystore throws or key is invalidated, `hashOrNull()` returns `null` and never falls back to plaintext salt. Never logs phone numbers or keys.
  - Added `data_extraction_rules.xml` and `backup_rules.xml` excluding `sharedpref` and `no_backup`.
- **Relevant Files:** `SecureCallerHasher.kt`, `CallTracker.kt`, `UyanikScreeningService.kt`, `data_extraction_rules.xml`, `backup_rules.xml`, `AndroidManifest.xml`.
- **Tests:** `SecureCallerHasherTest` (3/3 passed: E.164 normalization equivalence, 64-hex-char HMAC, fail-closed on `KeyStoreException`, legacy `tuz` deletion).
- **Residual Risk:** `uyanik_calls.xml` still stores non-sensitive call counters/state in standard `SharedPreferences` (not `EncryptedSharedPreferences`), and if the Keystore key is ever permanently invalidated on a device, previously whitelisted HMACs will no longer match (requiring the user to re-mark safe callers).

### SEC-H2 — Exported `CallStateReceiver` Spoofing Exposure
- **Original Issue:** `CallStateReceiver` is `exported="true"` to receive OS `PHONE_STATE` broadcasts, allowing third-party apps to send spoofed explicit `Intent`s with `EXTRA_STATE = OFFHOOK/IDLE`.
- **Root Cause:** Receiver trusted `intent.getStringExtra(EXTRA_STATE)` without cross-checking authoritative OS telephony state.
- **Remediation:**
  - Per GLM's independent security review, avoided adding `MODIFY_PHONE_STATE` (which risks silent breakage across OEMs/work profiles) and instead added **authoritative state verification**: `CallStateReceiver.matchesSystemCallState(context, extraState)` verifies `READ_PHONE_STATE` is granted and cross-checks `extraState` against `TelephonyManager.callState`.
  - Combined with `CallStateMachine`, `CallStateReceiver` can only transition calls previously marked by `UyanikScreeningService` (which is OS-protected by `android.permission.BIND_SCREEN_CALL_SERVICE`).
- **Relevant Files:** `CallStateReceiver.kt`, `CallStateMachine.kt`.
- **Tests:** `RuntimeAndFlowTest.callStateReceiverRejectsSpoofedBroadcastMismatchedWithSystemState`, `CallStateMachineTest` (5/5 passed).
- **Residual Risk:** Physical-device validation across Xiaomi/Samsung/Android 14–15 OEMs is still required in Phase 2 to confirm `TelephonyManager.callState` timing vs `PHONE_STATE` broadcast delivery.

### SEC-H3 — Unvalidated Trusted Contact Storage & `ACTION_DIAL` Destination
- **Original Issue:** `TrustedContactStore.save()` accepted any string; `QuestionActivity` passed raw `trusted.phone` to `Uri.parse("tel:...")` without `FamilyMessage.normalizePhone()` or `try/catch (ActivityNotFoundException)`.
- **Root Cause:** Validation existed in `FamilyMessage.normalizePhone()` for SMS only, not at the storage boundary or dial intent site.
- **Remediation:**
  - `TrustedContactStore.save(name, phone): Boolean` now trims `name` (capped at 60 chars), validates and E.164-normalizes `phone` via `FamilyMessage.normalizePhone()` (rejecting invalid, non-Turkish, and premium `8xx`/`9xx` numbers), and fails closed (`false`, storage unchanged) on invalid input. Added `clear()`.
  - `TrustedContactDialog` displays a clear Turkish error message on invalid input.
  - `QuestionActivity` re-validates `FamilyMessage.normalizePhone()` before `ACTION_DIAL` and catches `ActivityNotFoundException` cleanly.
- **Relevant Files:** `TrustedContactStore.kt`, `MainActivity.kt`, `QuestionActivity.kt`.
- **Tests:** `TrustedContactStoreTest` (3/3 passed), `FamilyMessageTest` (7/7 passed).
- **Residual Risk:** `uyanik_yakin.xml` remains in standard `SharedPreferences` (excluded from backups/D2D transfer) and `save()`/`clear()` do not yet require a secondary family PIN (candidate for Phase 2/3).

### SEC-H4 — Lock-Screen PII Exposure & Unauthenticated Whitelist Mutation
- **Original Issue:** `QuestionActivity` sets `showWhenLocked="true"` and `turnScreenOn="true"`, exposing trusted contact name, `markLastCallerSafe()`, `ACTION_DIAL`, and `ACTION_SENDTO` on a locked screen.
- **Root Cause:** No `KeyguardManager` lock-state check before rendering PII or executing sensitive actions.
- **Remediation:**
  - Added `LockScreenGuard.visibleRelativeName()` and `QuestionActivity.refreshLockState()`: when `KeyguardManager.isKeyguardLocked` is true, trusted contact's personal name is scrubbed from **both UI and TTS `spokenText()`**.
  - Added fail-closed `runAfterUnlock()` gating `markLastCallerSafe()`, `ACTION_DIAL`, and `ACTION_SENDTO` behind `KeyguardManager.requestDismissKeyguard()` with a mandatory `!km.isKeyguardLocked` re-check inside `onDismissSucceeded()` (cancels/errors do nothing).
  - High-contrast warnings and TTS alerts remain accessible immediately for elderly safety.
- **Relevant Files:** `QuestionActivity.kt`, `QuestionViewModel.kt`.
- **Tests:** `RuntimeAndFlowTest.lockScreenGuardScrubsPiiAndBlocksSensitiveActionsWhenLocked`.
- **Residual Risk:** `showWhenLocked="true"` still reveals that Uyanık is installed when a post-call alert arrives; physical-device testing of `requestDismissKeyguard()` across OEM lockscreens is needed in Phase 2.
