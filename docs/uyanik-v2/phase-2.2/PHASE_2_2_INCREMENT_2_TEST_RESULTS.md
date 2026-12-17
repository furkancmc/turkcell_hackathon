# UYANIK V2 — PHASE 2.2 INCREMENT 2: TEST RESULTS

**Phase:** Phase 2.2 — Increment 2  
**Branch:** `feature/uyanik-v2-foundation`  
**Environment:** Windows 11, JDK 17, Gradle 8.9, Android Studio SDK 35, Python 3.12.9 (`.venv`), Android 15 `x86_64` Emulator (`emulator-5554`, 16 KB page size)  
**Physical Device Testing:** **NOT PERFORMED** (Deferred to Phase 2.1 final validation cycle)

---

## 1. Summary Matrix

| Suite / Check | Command | Exit Code | Result |
|---|---|---:|---|
| **Android Unit Tests** | `Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android; .\gradlew.bat testDebugUnitTest --rerun-tasks` | `0` | **59 passed, 0 failed, 0 errors, 0 skipped** (29s) |
| **Android Debug APK Build** | `Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android; .\gradlew.bat assembleDebug` | `0` | **BUILD SUCCESSFUL** (6s), `app-debug.apk` = **322.65 MB** |
| **Python Regression & Parity** | `.venv\Scripts\python.exe -m pytest -q asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py` | `0` | **43 passed, 2 skipped, 0 failed** (5.11s) |
| **Emulator Smoke Test** | `adb -s emulator-5554 install -r app-debug.apk` + `am start -W -n com.uyanik.app/.MainActivity` | `0` | **Success**, Cold start `1736 ms`, PID `6215`, **0 runtime errors** |

---

## 2. Android Unit Test Breakdown (59 / 59 Passed)

| Test Class | Tests | Failures | Errors | Skipped | Focus |
|---|---:|---:|---:|---:|---|
| `com.uyanik.app.BenchUtilTest` | 3 | 0 | 0 | 0 | Benchmark helper utilities |
| `com.uyanik.app.CallPolicyTest` | 6 | 0 | 0 | 0 | Call screening & reminder policy |
| `com.uyanik.app.CallStateMachineTest` | 5 | 0 | 0 | 0 | Monotonic call-state transitions |
| `com.uyanik.app.DecisionTest` | 4 | 0 | 0 | 0 | Risk decision logic |
| `com.uyanik.app.FamilyMessageTest` | 7 | 0 | 0 | 0 | Trusted-contact message templates |
| `com.uyanik.app.ManifestSecurityTest` | 3 | 0 | 0 | 0 | Prohibited permissions, `BIND_SCREENING_SERVICE`, exported components |
| `com.uyanik.app.ModelSlotTest` | 6 | 0 | 0 | 0 | LRU=1 model slot, deferred trim, cancellation |
| `com.uyanik.app.ParityGoldenTest` | 1 | 0 | 0 | 0 | 200 text + 64 decision Python/Kotlin golden vectors |
| `com.uyanik.app.RuntimeAndFlowTest` | 7 | 0 | 0 | 0 | ML runtime, ASR/TTS mutual exclusion, lock-screen guard |
| `com.uyanik.app.SecureCallerHasherTest` | 3 | 0 | 0 | 0 | HMAC-SHA256 caller hashing & key invalidation |
| `com.uyanik.app.TrustedContactStoreTest` | **11** | 0 | 0 | 0 | **Increment 2:** AES-256-GCM, migration, interruption, tampering, invalidation, concurrency, KVKK deletion |
| `com.uyanik.app.WordPieceTokenizerTest` | 3 | 0 | 0 | 0 | Turkish WordPiece tokenization |
| **Total** | **59** | **0** | **0** | **0** | **100% Pass** |

---

## 3. Increment 2 Dedicated Test Cases (`TrustedContactStoreTest.kt`, Robolectric SDK 34)

1. `validTurkishPhoneIsNormalizedAndEncryptedWithZeroPlaintextPersisted` — Verifies E.164 normalization (`+905321234567`), `v1:` encrypted envelope persisted in `yakin_ad_enc`/`yakin_tel_enc`, zero plaintext name/phone in raw `uyanik_yakin` XML/map, and unique nonces (different ciphertexts) on consecutive saves of identical plaintext.
2. `invalidOrPremiumNumbersAreRejectedWithoutOverwriting` — Verifies invalid and premium-rate numbers (`0900...`) are rejected without overwriting an existing valid encrypted contact.
3. `clearRemovesStoredContact` — Verifies `clear()` removes stored contact cleanly and leaves status `OK`.
4. `atomicMigrationPreservesExistingPlaintextContactAndPurgesLegacyKeys` — Seeds legacy `yakin_ad` / `yakin_tel`, invokes `loadWithStatus()`, verifies returned contact matches original data (normalized to E.164), `schema_version == 2`, encrypted keys written, and legacy plaintext keys completely removed.
5. `failedMigrationDoesNotSilentlyDiscardLegacyPlaintextData` — Injects a failing `AesKeyProvider` during migration; verifies legacy plaintext keys remain intact (no silent data loss) and read fails closed.
6. `tamperedCiphertextAndSwappedAadFailClosed` — Flips a bit in `yakin_tel_enc` and separately swaps `yakin_ad_enc` into `yakin_tel_enc` (field-bound AAD mismatch); both return `ContactStorageStatus.NEEDS_RECOVERY` and empty `TrustedContact`.
7. `keyInvalidationAndMissingKeyFailClosedWithoutSilentKeyReplacement` — Simulates `KeyPermanentlyInvalidatedException` and missing key (`getExistingKey() == null`); verifies `NEEDS_RECOVERY`, verifies `getOrCreateKey()` is **never** called during `decrypt()`, and verifies `recoverAndReset()` deletes the key and clears corrupted prefs so a fresh save succeeds.
8. `deleteAllPersonalDataClearsUserPrefsWhilePreservingModelCache` — Populates `uyanik_yakin`, `uyanik_calls`, Keystore test keys, and a sentinel file under `noBackupFilesDir/ml_cache/`; invokes `LocalDataCleaner.deleteAllPersonalData()`; verifies `LocalDataDeletionResult.succeeded == true`, verifies all personal prefs and both keys are wiped while `ml_cache/` remains intact, and verifies old ciphertext replayed after key deletion returns `DecryptResult.KeyMissing` (and `DecryptResult.AuthFailed` even after a new key is generated).
9. `deleteAllPersonalDataReportsFailureWhenKeyDeletionFails` — Injects failure into contact AES key deletion and separately into HMAC key deletion; verifies `LocalDataDeletionResult.succeeded == false` in both cases so `MainActivity` never reports deletion success on partial failure.
10. `concurrentReadsWritesMigrationAndDeletionStayConsistentWithNoStaleReadAfterDelete` — Runs 8 concurrent threads × 40 iterations across separate `TrustedContactStore` instances performing `save()`, `loadWithStatus()`, `clear()`, and `LocalDataCleaner.deleteAllPersonalData()`; asserts 0 uncaught exceptions, 0 corrupt/partial reads (`ContactStorageStatus.OK`), and empty contact (`""`, `""`) with zero stale data after final deletion.
11. `migrationInterruptionBoundariesPreserveLegacyDataAndRecoverCleanly` — Tests (a) interruption after 1st field encrypt succeeds and 2nd field encrypt fails (legacy keys preserved, `NEEDS_RECOVERY("migration_failed")`, clean retry recovery) and (b) simulated crash leaving partial `yakin_ad_enc` alongside legacy `yakin_ad`/`yakin_tel` (fails closed while crypto is broken without discarding legacy keys, and recovers cleanly once crypto is restored).

---

## 4. Emulator Smoke Test Evidence (`emulator-5554`, Android 15 `x86_64`)

- **APK Size:** `322.65 MB` (`android/app/build/outputs/apk/debug/app-debug.apk`)
- **Install:** `Performing Streamed Install -> Success`
- **Launch:** `am start -W -n com.uyanik.app/.MainActivity` → `Status: ok`, `LaunchState: COLD`, `TotalTime: 1736 ms`, `WaitTime: 1737 ms`, `PID: 6215`
- **Logcat (`AndroidRuntime:E Uyanik*:W Uyanik*:E`):** Empty (0 crashes, 0 exceptions, 0 warnings).

---

## 5. Known Test Gaps (Tracked for Phase 2.1 Physical Device Validation)

- **Hardware-backed `AndroidKeyStore` (TEE/StrongBox):** Robolectric unit tests use an injectable in-memory `AesKeyProvider`; emulator uses software-emulated Keystore. Real ARM64 hardware Keystore persistence across reboot and OEM biometric/lock-screen key invalidation must be verified on physical Samsung, Xiaomi, and Pixel devices in Phase 2.1.
- **Process-Wide Concurrency Verification:** Multi-threaded stress testing (8 threads × 40 iterations) now passes on Robolectric; real multi-process / OEM binder timing remains part of Phase 2.1 physical device validation.
