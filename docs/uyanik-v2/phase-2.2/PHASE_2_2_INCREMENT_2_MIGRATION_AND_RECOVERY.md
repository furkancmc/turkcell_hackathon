# UYANIK V2 — PHASE 2.2 INCREMENT 2: MIGRATION & RECOVERY SPECIFICATION

**Phase:** Phase 2.2 — Increment 2  
**Target Store:** `uyanik_yakin.xml` (`TrustedContactStore.kt`) & `uyanik_contact_aes_v1` (`SecurePrefsCipher.kt`)

---

## 1. Schema Evolution (`uyanik_yakin.xml`)

| Field | Schema v1 (Legacy Plaintext) | Schema v2 (Increment 2 Encrypted) |
|---|---|---|
| `yakin_ad` | Plaintext contact name | **Removed** after successful migration |
| `yakin_tel` | Plaintext phone number | **Removed** after successful migration |
| `yakin_ad_enc` | *(absent)* | `v1:<b64_12B_iv>:<b64_ct_and_128b_tag>` (AAD: `"uyanik_yakin:yakin_ad"`) |
| `yakin_tel_enc` | *(absent)* | `v1:<b64_12B_iv>:<b64_ct_and_128b_tag>` (AAD: `"uyanik_yakin:yakin_tel"`) |
| `schema_version` | *(absent / 1)* | `2` (Int) |

---

## 2. Atomic Plaintext → Encrypted Migration Flow

Triggered automatically and idempotently under `@Synchronized` on first `loadWithStatus()` / `load()` when legacy `yakin_ad` or `yakin_tel` keys exist:

1. **Read Legacy Fields:** Read trimmed `yakin_ad` and `yakin_tel`.
2. **Validate & Normalize:**
   - If both are blank, remove empty legacy keys and set `schema_version = 2`.
   - Normalize `yakin_tel` via `PhoneNumberValidator.normalizeToE164()`. If invalid, fail closed (`NEEDS_RECOVERY`) without silently fabricating a number.
3. **Encrypt Both Fields:** Encrypt name with AAD `"uyanik_yakin:yakin_ad"` and normalized phone with AAD `"uyanik_yakin:yakin_tel"` using `uyanik_contact_aes_v1`.
4. **Failure Safety (Zero Silent Data Loss):** If either encryption call returns `null` or throws, **abort immediately** without modifying or removing legacy `yakin_ad` / `yakin_tel`, and return `NEEDS_RECOVERY` (fail closed).
5. **Single Atomic Commit:** Write `yakin_ad_enc`, `yakin_tel_enc`, `schema_version = 2`, and `remove("yakin_ad")`, `remove("yakin_tel")` in a single `SharedPreferences.Editor.commit()`.

**Verified by:**
- `TrustedContactStoreTest.atomicMigrationPreservesExistingPlaintextContactAndPurgesLegacyKeys`
- `TrustedContactStoreTest.failedMigrationDoesNotSilentlyDiscardLegacyPlaintextData`
- `TrustedContactStoreTest.migrationInterruptionBoundariesPreserveLegacyDataAndRecoverCleanly` (covers 2nd-field encryption failure AND simulated crash leaving partial `yakin_ad_enc` alongside legacy plaintext keys)

---

## 3. Failure Modes & Fail-Closed Behavior

| Failure Condition | `DecryptResult` | `TrustedContactStore` Behavior | Silent Key Replacement? |
|---|---|---|---|
| Keystore alias missing while ciphertext exists | `KeyMissing` | Returns `ContactLoadResult(empty, NEEDS_RECOVERY, ...)` | **NO** (`getExistingKey()` only) |
| `KeyPermanentlyInvalidatedException` (e.g., lock-screen/biometric reset) | `KeyInvalidated` | Returns `ContactLoadResult(empty, NEEDS_RECOVERY, ...)` | **NO** |
| Corrupted ciphertext, modified IV, or swapped AAD (`AEADBadTagException`) | `AuthFailed` | Returns `ContactLoadResult(empty, NEEDS_RECOVERY, ...)` | **NO** |
| Malformed envelope or general KeyStore error | `CryptoError` | Returns `ContactLoadResult(empty, NEEDS_RECOVERY, ...)` | **NO** |

In **all** failure cases:
- Existing encrypted entries are **not** silently overwritten or deleted during `loadWithStatus()`.
- `load()` returns `TrustedContact("", "")` and `hasContact()` returns `false`, so call-screening and notification flows fail closed and never dial or message corrupted data.

**Verified by:**
- `TrustedContactStoreTest.tamperedCiphertextAndSwappedAadFailClosed`
- `TrustedContactStoreTest.keyInvalidationAndMissingKeyFailClosedWithoutSilentKeyReplacement`

---

## 4. User-Visible Recovery Flow (65+ Accessible UX)

When `MainActivity` receives `ContactStorageStatus.NEEDS_RECOVERY`:
1. The Trusted Contact card displays a high-contrast Turkish warning explaining that the saved trusted-contact record can no longer be safely unlocked on this device and must be re-entered.
2. The user taps the large **`"Yeniden Ekle"`** button.
3. `contactStore.recoverAndReset()` executes:
   - Deletes the invalidated/orphaned Keystore alias `uyanik_contact_aes_v1`.
   - Clears `uyanik_yakin.xml` (`commit()`).
4. `TrustedContactDialog` opens so the user can enter and save their trusted contact with a freshly generated Android Keystore AES-256-GCM key.

---

## 5. KVKK `"Tüm Yerel Verileri Sil"` Flow

1. User taps **`"Tüm Yerel Verileri Sil"`** in the `"KVKK ve Gizlilik"` card on `MainActivity`.
2. A confirmation `AlertDialog` explains in plain Turkish that saved trusted-contact info and local call-protection records will be permanently deleted, while the offline protection models remain intact.
3. Upon confirmation, `LocalDataCleaner.deleteAllPersonalData(context, contactStore)` runs synchronously and returns `LocalDataDeletionResult`:
   - Atomically clears `uyanik_yakin` and deletes `uyanik_contact_aes_v1` via `KeyStore.deleteEntry()` under `TrustedContactStore.LOCK`.
   - Clears `uyanik_calls` (`commit()`) and deletes `uyanik_caller_hmac_v1` via `KeyStore.deleteEntry()` verifying `!ks.containsAlias()`.
   - Requests `LocalAiEngine.shared.releaseIdleAsync()`.
   - Leaves `assets/` and `noBackupFilesDir/ml_cache/` completely untouched.
4. UI reloads `contactLoad` after deletion finishes and displays `"✓ Tüm yerel kişisel verileriniz silindi."` **only** if `result.succeeded == true` (otherwise shows a red error message and never claims deletion succeeded).

**Verified by:**
- `TrustedContactStoreTest.deleteAllPersonalDataClearsUserPrefsWhilePreservingModelCache`
- `TrustedContactStoreTest.deleteAllPersonalDataReportsFailureWhenKeyDeletionFails`
- `TrustedContactStoreTest.concurrentReadsWritesMigrationAndDeletionStayConsistentWithNoStaleReadAfterDelete`
