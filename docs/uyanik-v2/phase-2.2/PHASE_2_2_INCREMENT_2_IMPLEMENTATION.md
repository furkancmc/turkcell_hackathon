# UYANIK V2 — PHASE 2.2 INCREMENT 2: IMPLEMENTATION REPORT

**Phase:** Phase 2.2 — Increment 2 (Native Android Keystore AES-256-GCM, KVKK Privacy Controls & Local Data Deletion)  
**Branch:** `feature/uyanik-v2-foundation`  
**Status:** Implementation & Verification Complete — Pending Central Coordinator Review  
**Phase 2.1 Status:** `IN PROGRESS` (Physical device validation remains deferred to the final validation cycle)

---

## 1. Objective & Scope

Phase 2.2 Increment 2 remediates the remaining plaintext PII risk in `uyanik_yakin.xml` (identified in Phase 0 / Phase 1 security audits) and introduces user-facing KVKK privacy controls without adding external dependencies, deprecated crypto libraries, or network permissions:

1. **Native Android Keystore AES-256-GCM Encryption:** Encrypt trusted-contact name (`yakin_ad`) and E.164 phone number (`yakin_tel`) at rest using `AndroidKeyStore` without `androidx.security:security-crypto` / `EncryptedSharedPreferences`.
2. **Atomic Plaintext → Encrypted Migration:** Seamlessly migrate existing plaintext `uyanik_yakin.xml` records while preserving data on any cryptographic failure.
3. **Fail-Closed Key Invalidation & Recovery UX:** Surface `NEEDS_RECOVERY` on `KeyPermanentlyInvalidatedException`, missing key, or GCM tag failure, with an accessible Turkish `"Yeniden Ekle"` recovery action.
4. **KVKK Privacy Notice & Delete All Local Data:** Provide a plain-Turkish local-processing notice and a confirmed `"Tüm Yerel Verileri Sil"` action that wipes personal data and Keystore keys while preserving ML model assets and `noBackupFilesDir/ml_cache/`.

---

## 2. Changed & Added Files

| File | Action | Purpose |
|---|---|---|
| `android/app/src/main/java/com/uyanik/app/notify/SecurePrefsCipher.kt` | **Added** | Native Android Keystore AES-256-GCM cipher (`uyanik_contact_aes_v1`), injectable `AesKeyProvider`, field-bound AAD, versioned `"v1:<b64_iv>:<b64_ct>"` envelope, and sealed `DecryptResult`. |
| `android/app/src/main/java/com/uyanik/app/notify/TrustedContactStore.kt` | **Modified** | Encrypted storage (`yakin_ad_enc`, `yakin_tel_enc`, `schema_version = 2`), synchronized atomic plaintext migration, `ContactStorageStatus` (`OK` / `NEEDS_RECOVERY`), fail-closed `load()` / `loadWithStatus()`, and `recoverAndReset()`. |
| `android/app/src/main/java/com/uyanik/app/notify/LocalDataCleaner.kt` | **Added** | `deleteAllPersonalData()` clearing `uyanik_yakin` & `uyanik_calls`, deleting Keystore aliases `uyanik_contact_aes_v1` & `uyanik_caller_hmac_v1`, and releasing idle ML models while preserving `assets/` and `noBackupFilesDir/ml_cache/`. |
| `android/app/src/main/java/com/uyanik/app/MainActivity.kt` | **Modified** | High-contrast `NEEDS_RECOVERY` warning + `"Yeniden Ekle"` recovery button on Trusted Contact card; new `"KVKK ve Gizlilik"` card with `"Tüm Yerel Verileri Sil"` button, confirmation `AlertDialog`, and completion banner. |
| `android/app/src/test/java/com/uyanik/app/TrustedContactStoreTest.kt` | **Modified** | Expanded from 3 to 8 Robolectric SDK 34 unit tests covering encryption, unique nonces, invalid/premium phone rejection, atomic migration, failed-migration preservation, ciphertext tampering, AAD swap, key invalidation, missing key, and full local deletion preserving `ml_cache`. |

**Unchanged Invariants:**
- `android/app/src/main/AndroidManifest.xml`: Zero permission changes (`NO INTERNET`, `NO READ_SMS`, `NO SEND_SMS`, `NO READ_CALL_LOG`, `NO AccessibilityService`).
- `android/app/build.gradle.kts`: Zero new dependencies (no `security-crypto`).
- Model assets (`android/app/src/main/assets/`), datasets, Python code, and licenses: **0 files modified**.

---

## 3. Technical Design Summary

### 3.1 `SecurePrefsCipher.kt`
- **Key Provider:** `AndroidKeystoreAesProvider` generates a 256-bit AES key in `AndroidKeyStore` under alias `uyanik_contact_aes_v1` (`PURPOSE_ENCRYPT | PURPOSE_DECRYPT`, `BLOCK_MODE_GCM`, `ENCRYPTION_PADDING_NONE`, `setRandomizedEncryptionRequired(true)`, `setUserAuthenticationRequired(false)` so background call-screening / post-call flows continue to work while the device is unlocked).
- **Nonce & AAD:** Every `encrypt()` call uses a fresh 12-byte IV (Keystore-generated `cipher.iv` on AndroidKeyStore, or explicit 12-byte `SecureRandom` IV for non-Keystore unit-test providers) and binds a 128-bit GCM authentication tag over field-specific AAD (`"uyanik_yakin:yakin_ad"` or `"uyanik_yakin:yakin_tel"`).
- **Envelope Format:** `v1:<Base64-NO_WRAP(iv)>:<Base64-NO_WRAP(ciphertext+tag)>`.
- **No Silent Key Replacement:** `decrypt()` calls `keyProvider.getExistingKey()` **only**. If the key is absent, it returns `DecryptResult.KeyMissing` instead of creating a new key.
- **Zero PII Logging:** No plaintext names, phone numbers, keys, IVs, or decrypted values are logged anywhere.

### 3.2 `TrustedContactStore.kt`
- **Atomic Migration:** `migrateLegacyPlaintextIfPresent()` runs under `@Synchronized` before reading. If legacy `yakin_ad` or `yakin_tel` exist:
  1. Validates and normalizes the phone number to E.164 via `PhoneNumberValidator.normalizeToE164()`.
  2. Encrypts both fields with their respective AADs.
  3. Writes `yakin_ad_enc`, `yakin_tel_enc`, `schema_version = 2` and removes `yakin_ad`, `yakin_tel` in a single `SharedPreferences.Editor.commit()`.
  4. If encryption fails, aborts immediately without modifying or deleting legacy keys.
- **Fail-Closed Reads:** `loadWithStatus()` returns `ContactLoadResult(TrustedContact("", ""), ContactStorageStatus.NEEDS_RECOVERY, failureReason)` on `KeyMissing`, `KeyInvalidated`, `AuthFailed`, or `CryptoError`, without overwriting stored data. `load()` returns `TrustedContact("", "")` when `status != OK`, preventing `FamilyNotifier` or `QuestionActivity` from acting on corrupted data.
- **Explicit Recovery:** `recoverAndReset()` deletes `uyanik_contact_aes_v1` from Keystore and clears `uyanik_yakin` preferences so the user can re-enter their trusted contact cleanly.

### 3.3 `LocalDataCleaner.kt`
- Clears `uyanik_yakin` SharedPreferences (`commit()`) and deletes Keystore alias `uyanik_contact_aes_v1`.
- Clears `uyanik_calls` SharedPreferences (`commit()`) and deletes Keystore alias `uyanik_caller_hmac_v1`.
- Triggers `LocalAiEngine.shared.releaseIdleAsync()` to release resident native ML sessions if idle.
- Strictly does **not** touch `assets/` or `context.noBackupFilesDir/ml_cache/` (verified by unit test).

### 3.4 `MainActivity.kt` (Elderly-Accessible UX)
- **Recovery Banner:** When `loadWithStatus().status == NEEDS_RECOVERY`, the Trusted Contact card displays a high-contrast Turkish explanation and a large `"Yeniden Ekle"` button that invokes `contactStore.recoverAndReset()` before opening `TrustedContactDialog`.
- **KVKK Card & Local Deletion:** Displays a concise Turkish privacy notice explaining 100% on-device offline storage and processing, paired with a `"Tüm Yerel Verileri Sil"` button, a two-step confirmation `AlertDialog`, and a green completion banner (`"✓ Tüm yerel kişisel verileriniz silindi."`).

---

## 4. Constraints & Governance Compliance

- Offline-first preserved: **YES**
- No prohibited permissions added: **YES** (`ManifestSecurityTest` 3/3 passed)
- No deprecated `EncryptedSharedPreferences` / `security-crypto`: **YES**
- No model/dataset/license changes: **YES**
- No Git commits, pushes, or deployments: **YES**
- Increment 3 not started: **YES**
