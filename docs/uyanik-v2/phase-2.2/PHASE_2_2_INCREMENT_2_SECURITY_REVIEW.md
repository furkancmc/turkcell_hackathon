# UYANIK V2 — PHASE 2.2 INCREMENT 2: SECURITY REVIEW

**Phase:** Phase 2.2 — Increment 2  
**Branch:** `feature/uyanik-v2-foundation`  
**Security Posture:** Privacy-First, Offline-First, Deny-by-Default  
**Independent GLM Review Status:** `UNAVAILABLE (HTTP 503 model_capacity_exhausted)` — see Section 5 and `PHASE_2_2_INCREMENT_2_EVREN_REVIEW.md`.

---

## 1. Threat Model & Remediated Risk

### Previously Open Finding (from Phase 0 / Phase 1)
- **Risk:** `uyanik_yakin.xml` stored trusted-contact PII (`yakin_ad`, `yakin_tel`) in plaintext XML inside app-private SharedPreferences. Although `allowBackup="false"` and `data_extraction_rules.xml` prevented cloud/ADB backup extraction, rooted devices or forensic filesystem dumps could read plaintext contact names and phone numbers directly.

### Increment 2 Cryptographic Remediation
| Control | Implementation | Verification |
|---|---|---|
| **Algorithm** | AES-256-GCM (`AES/GCM/NoPadding`, 128-bit authentication tag) | `SecurePrefsCipher.kt` |
| **Key Storage** | Native `AndroidKeyStore`, alias `uyanik_contact_aes_v1` (never stored in SharedPreferences, source code, or logs) | `AndroidKeystoreAesProvider` |
| **Nonce Uniqueness** | Fresh 12-byte random IV per encryption (`setRandomizedEncryptionRequired(true)` on Keystore; `SecureRandom` in test provider) | `TrustedContactStoreTest` (re-save produces distinct ciphertexts) |
| **Context Binding (AAD)** | Field-bound AAD (`"uyanik_yakin:yakin_ad"`, `"uyanik_yakin:yakin_tel"`) prevents ciphertext swapping between fields | `tamperedCiphertextAndSwappedAadFailClosed` |
| **Fail-Closed Decryption** | `decrypt()` uses `getExistingKey()` only; never silently generates a replacement key; returns `NEEDS_RECOVERY` on `KeyMissing`, `KeyInvalidated`, `AuthFailed`, `CryptoError` | `keyInvalidationAndMissingKeyFailClosedWithoutSilentKeyReplacement` |
| **Zero PII Logging** | No names, phone numbers, keys, or decrypted strings written to `Log.*` | Static inspection of `SecurePrefsCipher.kt`, `TrustedContactStore.kt`, `LocalDataCleaner.kt`, `MainActivity.kt` |
| **Backup Exclusions** | `android:allowBackup="false"` and `data_extraction_rules.xml` unchanged and intact | `AndroidManifest.xml` |
| **Lock-Screen Privacy** | `LockScreenGuard` in `QuestionActivity.kt` unchanged; trusted-contact mutations and sensitive actions remain blocked while locked | `RuntimeAndFlowTest` (7/7 passed) |
| **Manifest Invariants** | `NO INTERNET`, `NO READ_SMS`, `NO SEND_SMS`, `NO READ_CALL_LOG`, `NO AccessibilityService`, `BIND_SCREENING_SERVICE` intact | `ManifestSecurityTest` (3/3 passed) |

---

## 2. Trusted-Contact Data Access Path Audit

All callers of `TrustedContactStore` across `android/app/src/main/java/com/uyanik/app/` were inspected:
- `MainActivity.kt`: Reads via `loadWithStatus()` to handle `NEEDS_RECOVERY` explicitly; writes via `save()` (validates + encrypts); invokes `recoverAndReset()` on user confirmation; invokes `LocalDataCleaner.deleteAllPersonalData()` on KVKK deletion.
- `QuestionActivity.kt` / `FamilyNotifier.kt`: Calls `load()` / `hasContact()` which fail closed (`TrustedContact("", "")`, `false`) whenever storage is in `NEEDS_RECOVERY`, ensuring no corrupted or unverified phone number can be passed to dial/SMS intents.
- `CallTracker.kt` / `UyanikScreeningService.kt`: Continues to use `SecureCallerHasher` (`uyanik_caller_hmac_v1` in `AndroidKeyStore`) for unknown-caller tracking; cleared cleanly by `LocalDataCleaner.deleteAllPersonalData()`.

---

## 3. KVKK Local Data Deletion Audit (`LocalDataCleaner.kt`)

| Data Store / Asset | Action on `"Tüm Yerel Verileri Sil"` | Rationale |
|---|---|---|
| `uyanik_yakin.xml` (encrypted trusted contact) | **Cleared (`commit()`)** | Personal data (PII) |
| Keystore alias `uyanik_contact_aes_v1` | **Deleted** | Cryptographic erasure of contact key |
| `uyanik_calls.xml` (HMAC caller history & timestamps) | **Cleared (`commit()`)** | Call-event operational metadata |
| Keystore alias `uyanik_caller_hmac_v1` | **Deleted** | Cryptographic erasure of caller-hash key |
| Resident ML sessions in RAM (`ModelSlot`) | **Idle release requested (`releaseIdleAsync()`)** | Clears transient runtime memory |
| `assets/` & `noBackupFilesDir/ml_cache/` | **Preserved (untouched)** | Read-only application ML models (non-PII) |

---

### Conditional-Acceptance Hardening Verification (Follow-Up)
- **Keystore Deletion (`KeyStore.deleteEntry()`):** Both `AndroidKeystoreAesProvider.deleteKey()` (`uyanik_contact_aes_v1`) and `LocalDataCleaner.deleteHmacKeyFromAndroidKeystore()` (`uyanik_caller_hmac_v1`) explicitly call `KeyStore.deleteEntry(...)`, verify `!ks.containsAlias(...)` inside `try/catch`, and return `Boolean`.
- **Fail-Closed Deletion Reporting:** `LocalDataCleaner.deleteAllPersonalData()` returns `LocalDataDeletionResult(succeeded, contactKeyDeleted, contactPrefsCleared, hmacKeyDeleted, callPrefsCleared)` where `succeeded` is the strict conjunction of all four booleans. `MainActivity.kt` reloads `contactLoad` synchronously after deletion finishes and displays `"✓ Tüm yerel kişisel verileriniz silindi."` **only** when `result.succeeded == true` (otherwise shows a red Turkish failure banner).
- **Atomic Purge & Concurrency:** `TrustedContactStore` serializes `loadWithStatus()`, `save()`, `recoverAndReset()`, `clear()`, and `purgeAllForDeletion()` under a process-wide companion `LOCK`. `purgeAllForDeletion()` clears `uyanik_yakin` preferences before deleting `uyanik_contact_aes_v1` inside the same critical section. Neither `TrustedContactStore` nor `CallTracker` retains an in-memory PII cache.
- **Old-Ciphertext Replay Protection:** Verified in `TrustedContactStoreTest` that ciphertext captured prior to deletion returns `DecryptResult.KeyMissing` immediately after deletion and `DecryptResult.AuthFailed` even after a new key is created.

---

## 4. Residual Security & Privacy Risks

1. **Unauthenticated Key Usage (`setUserAuthenticationRequired(false)`):** Required so background call screening and post-call protection can check trusted-contact status without prompting biometrics on every call. Mitigated by `LockScreenGuard` blocking sensitive UI actions while the device is locked, and Android's app sandbox + Keystore isolation.
2. **`SharedPreferences` Multi-Key Crash Window:** As noted by Gemma's review, `SharedPreferences.commit()` rewrites the XML file atomically via temp-file rename on Android, but an OS-level power loss mid-write could theoretically leave legacy keys present; in that case, the next read re-runs migration idempotently without losing data.
3. **Hardware Keystore Unverified on Physical ARM64 Devices:** Emulator Keystore is software-backed; real TEE/StrongBox behavior and OEM-specific key invalidation remain open under Phase 2.1.
4. **In-Memory Plaintext Lifetime:** Decrypted `String` values live in JVM heap until GC; acceptable for low-frequency trusted-contact access in an offline-first app.
5. **No Key Rotation Path Yet:** `uyanik_contact_aes_v1` is single-versioned; future increments can introduce `v2` envelope prefixes if key rotation is required.

---

## 5. Independent GLM Security Verification Status

- **Attempted Model:** `glm-5.3` via `evren_chat`
- **Outcome:** `FAILED — HTTP 503 model_capacity_exhausted` (`request_id: f6c43d02-a551-4a41-a1bd-fc85e17e65bf`)
- **Governance Note:** Per Phase 2.2 rules, no security sign-off from GLM is claimed or fabricated. Independent GLM security re-verification should be re-run when `glm-5.3` capacity recovers or during the Phase 2.1 final validation gate.
