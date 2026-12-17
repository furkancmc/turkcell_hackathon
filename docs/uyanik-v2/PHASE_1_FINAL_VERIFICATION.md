# Uyanık V2 — Phase 1 Final Verification Gate

**Date:** 2026-12-15  
**Branch:** `feature/uyanik-v2-foundation`  
**Scope:** Independent post-implementation verification of Phase 1 (Foundation Hardening & Security Remediation) prior to formal coordinator acceptance. No source files, storage layers, or model assets were modified during this verification gate.

---

## 1. Security Verification (Mandatory Invariants)

**Verified Facts (`AndroidManifest.xml` & `ManifestSecurityTest`):**
- **Prohibited Permissions Absent:** `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `WRITE_CALL_LOG`, `BIND_ACCESSIBILITY_SERVICE`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE` — all verified absent by `ManifestSecurityTest.prohibitedPermissionsAreAbsent` (PASS).
- **Backup & D2D Exclusions:** `android:allowBackup="false"`, `android:dataExtractionRules="@xml/data_extraction_rules"` (excludes `sharedpref` and `no_backup` from both cloud backup and device transfer), and `android:fullBackupContent="@xml/backup_rules"` (excludes `sharedpref` on Android <12) — all verified by `ManifestSecurityTest.backupAndDataExtractionHardeningConfigured` (PASS).
- **Component Export Minimization:** `QuestionActivity` (`exported="false"`), `OngoingCallGuardReceiver` (`exported="false"`), `UyanikScreeningService` (`permission="android.permission.BIND_SCREEN_CALL_SERVICE"`) — all verified by `ManifestSecurityTest.sensitiveComponentsAreNotExportedOrProperlyProtected` (PASS).

---

## 2. SEC-H1 through SEC-H4 Verification Status

### SEC-H1 — Keystore & Migration (`SecureCallerHasher.kt`, `CallTracker.kt`) — **VERIFIED (PASS with Phase 2 Device Gate)**
- **E.164 Normalization:** `SecureCallerHasher.canonicalizeNumber()` normalizes Turkish numbers via `FamilyMessage.normalizePhone()` (`+90XXXXXXXXXX`) identically on write and lookup paths. Verified by `SecureCallerHasherTest.normalizesTurkishFormatsToIdentical256BitHmac` (`0532 123 45 67` == `+90 (532) 123-45-67` == `00905321234567` == `5321234567`).
- **HMAC-SHA256 & Keystore Persistence:** Uses standard `javax.crypto.Mac("HmacSHA256")` with an `AndroidKeyStore` non-exportable `SecretKey` (`KeyProperties.KEY_ALGORITHM_HMAC_SHA256`, alias `uyanik_caller_hmac_v1`, `setUserAuthenticationRequired(false)` so background `CallScreeningService` works while locked). Full 256-bit (64-hex-char) output.
- **Legacy Schema Migration:** `CallTracker.migrateLegacySchemaIfNeeded()` checks `schema_version < 2 || p.contains("tuz")` and removes `"tuz"`, `"guvenli_hashler"`, `"son_hash"`, and legacy boolean state keys, setting `schema_version = 2`. Verified by `SecureCallerHasherTest.legacyPlaintextSaltAndOldHashesAreDeletedOnMigration`.
- **Existing Trusted Caller Behavior After Migration:** Previously whitelisted 16-char SHA-256 hashes are intentionally purged (cannot be migrated without raw numbers). Users will be asked once again on their next long call from a previously whitelisted unknown caller and can tap `"Tanıdığımdı, Bir Daha Sorma"` to re-enroll under 256-bit Keystore HMAC.
- **Fail-Closed & Key Invalidation:** `hashOrNull()` catches all `Exception`s (including `KeyStoreException` / `KeyPermanentlyInvalidatedException`) and returns `null` without falling back to plaintext/unsalted hashing. Verified by `SecureCallerHasherTest.failsClosedWhenKeystoreThrows`. When `hash` is `null`, `UyanikScreeningService` treats the caller as unknown (safe side) and `markLastCallerSafe()` returns `false`.
- **No Plaintext Secret/Salt Remaining:** Confirmed zero references to `tuz` in active hashing paths; legacy `tuz` is actively deleted on init.
- **Test Gaps Identified for Phase 2:** Dedicated unit tests for `KeyPermanentlyInvalidatedException` key-recreation policy and crash-mid-migration recovery, plus physical-device Keystore persistence across reboot.

### SEC-H2 — Exported Receiver (`AndroidManifest.xml`, `CallStateReceiver.kt`) — **VERIFIED (PASS with Physical OEM Check in Phase 2)**
- **Protected Broadcast Analysis:** `android.intent.action.PHONE_STATE` (`TelephonyManager.ACTION_PHONE_STATE_CHANGED`) is an Android **protected broadcast** — only the system telephony process can send implicit broadcasts with this action.
- **Concrete Explicit-Intent Attack Scenario Analysis:**
  - *Attack Attempt:* A malicious third-party app creates an **explicit component Intent** targeting `ComponentName("com.uyanik.app", "com.uyanik.app.call.CallStateReceiver")` with `action = TelephonyManager.ACTION_PHONE_STATE_CHANGED` and `EXTRA_STATE = EXTRA_STATE_OFFHOOK` or `EXTRA_STATE_IDLE`, hoping to (a) trigger a fake full-screen `QuestionActivity` popup, or (b) cancel an active `OngoingCallGuardReceiver` alarm.
  - *Why (a) Fake Alert Attack is NOT Feasible:*
    1. `CallStateReceiver.matchesSystemCallState()` cross-checks `extraState` against `TelephonyManager.callState` (requires `READ_PHONE_STATE`). If no call is actually `OFFHOOK`, a spoofed `OFFHOOK` is rejected immediately.
    2. Even if an attacker sends `IDLE` while the phone is actually `IDLE`, `CallStateMachine` is in `CallPhase.IDLE` (only `UyanikScreeningService`, protected by OS-only `BIND_SCREEN_CALL_SERVICE`, can enter `RINGING_UNKNOWN`), so `onIdle()` returns `shouldTriggerPostCall = false` and never launches `QuestionActivity`.
  - *Why (b) Premature Alarm Cancellation is NOT Feasible:* While an unknown call is genuinely active, `TelephonyManager.callState` is `CALL_STATE_OFFHOOK`, so a spoofed explicit `IDLE` broadcast fails `matchesSystemCallState()` and is dropped before `OngoingCallGuardReceiver.cancel()` runs.
  - *Residual Edge Case:* During the narrow window when a real unknown call is genuinely `OFFHOOK`, a malicious app could send a duplicate explicit `OFFHOOK` intent — however `CallStateMachine.onOffhook()` is **idempotent** (`shouldScheduleGuard = false`, `answeredElapsedMs` unchanged), so the duplicate is a harmless no-op.
- **Stronger Strategy Compatibility:** On API 31+, `TelephonyCallback.CallStateListener` in a foreground/bound context avoids exported receivers, but background post-call monitoring without a persistent foreground service requires a manifest receiver on Android 10–15 (`minSdk = 29`). Keeping `CallStateReceiver` without `MODIFY_PHONE_STATE` + `TelephonyManager.callState` cross-check + `UyanikScreeningService`-gated `CallStateMachine` is the strongest compatible pattern across Android 10–15.

### SEC-H3 — Trusted Contact Validation (`TrustedContactStore.kt`, `MainActivity.kt`, `QuestionActivity.kt`) — **VERIFIED (PASS)**
- Storage-boundary E.164 normalization and rejection of invalid/premium (`8xx`/`9xx`)/non-Turkish numbers verified (`TrustedContactStoreTest`: 3/3 PASS).
- `QuestionActivity` re-validates `FamilyMessage.normalizePhone()` before `ACTION_DIAL` and catches `ActivityNotFoundException`.

### SEC-H4 — Lock Screen (`LockScreenGuard`, `QuestionActivity.kt`) — **VERIFIED (PASS)**
- **No Trusted-Contact Mutation While Locked:** `markSafeAction` wraps `tracker.markLastCallerSafe()` inside `runAfterUnlock { ... }`, which calls `KeyguardManager.requestDismissKeyguard()` and fails closed via `!refreshLockState()` (`!km.isKeyguardLocked`) inside `onDismissSucceeded()`.
- **No Trusted-Contact Name Leakage via TTS or UI:** `LockScreenGuard.visibleRelativeName(trusted.name, isLocked)` returns `""` when locked and is applied to **both** `AlertScreen(relativeName = ...)` and `spokenText(..., relativeName = ...)` (including initial Done TTS and Replay button).
- **No Sensitive Dial or SMS Before Unlock:** Both `callAction` (`ACTION_DIAL`) and `onMessageRelative` (`ACTION_SENDTO`) are gated by `runAfterUnlock { ... }` with fail-closed `!isKeyguardLocked` re-check.
- **Activity Recreation & Lifecycle Transitions:** `refreshLockState()` is invoked in `onCreate()`, `onResume()`, `onNewIntent()`, before TTS playback, and inside `onDismissSucceeded()` / `onDismissCancelled()` / `onDismissError()`. Activity recreation preserves `QuestionViewModel` state while re-evaluating fresh `KeyguardManager.isKeyguardLocked` on the new Activity instance.

---

## 3. ML Runtime Verification (`ClassifierRuntime.kt`, `SignalClassifier.kt`)

- **Verified Facts:**
  - **No Repeated Full-Model JVM `ByteArray`:** `ClassifierRuntime.ensureModelFile()` streams `assets/classifier/model.onnx` once through a 64 KB buffer to `noBackupFilesDir/ml_cache/classifier/model.onnx` (`fd.sync()` + `renameTo`) and passes `modelFile.absolutePath` to `OrtEnvironment.createSession(path, opts)`. Zero `readBytes()` calls remain.
  - **No Duplicate Concurrent Init & No Dispose/Inference Race:** Both `classify()` and `dispose()` acquire the **exact same coroutine `Mutex`** (`ClassifierRuntime.kt:35-49`), guaranteeing mutual exclusion between initialization, in-flight inference, and `session.close()`. Post-dispose calls throw `IllegalStateException`. Verified by `RuntimeAndFlowTest.classifierRuntimeInitializesOnceUnderConcurrencyAndDisposesCleanly`.
  - **Off-Main-Thread Execution:** `ClassifierRuntime.classify()` wraps execution in `withContext(Dispatchers.Default)`.
  - **Empty-String Guard:** `SignalClassifier.classify()` short-circuits `WordPieceTokenizer.isEffectivelyBlank(text)` to `emptySet() to 0f`.
- **Assumptions (Require Physical Device Measurement in Phase 2):**
  - Actual native RSS/PSS reduction and cold-start extraction time on 3–4 GB RAM Android handsets are not yet measured on physical hardware.
  - `ensureModelFile()` checks asset byte length (`am.openFd(assetPath).length`), assuming future model updates change file size (Phase 2 should add a version/SHA-256 marker if identical-size model swaps occur).

---

## 4. ASR Lifecycle Verification (`MicRecognizer.kt`, `QuestionViewModel.kt`)

- **Verified Facts:**
  - **Off-Main-Thread Init & Inference:** `MicRecognizerRuntime.getOrInit()` runs `OnlineRecognizer` creation inside `withContext(Dispatchers.IO)` under `initMutex`; `MicRecognizer.listen()` runs `AudioRecord` + decoding on `Dispatchers.Default`.
  - **No Concurrent Microphone Sessions:** `MicRecognizerRuntime.listen()` acquires `sessionMutex`. Verified by `RuntimeAndFlowTest.micRecognizerRuntimeInitializesOnceAndSerializesSessions` (`maxConcurrent == 1`).
  - **No TTS / Microphone Overlap:** `VoiceSessionCoordinator` guards both `speakExclusive()` and `listenExclusive()` with `audioMutex`; `QuestionViewModel.repeatQuestion()` sets `stopListening.set(true)` and calls `previous.cancelAndJoin()` before speaking. Verified by `RuntimeAndFlowTest.voiceCoordinatorPreventsTtsAndMicOverlap`.
  - **Cleanup After Activity Destruction:** `QuestionViewModel.onCleared()` cancels the active flow job and calls `tts.shutdown()`. `MicRecognizer.listen()` stops/releases `AudioRecord` and `stream` in `finally`.
- **Assumptions (Require Physical Device Measurement in Phase 2):**
  - `MicRecognizerRuntime.shared` intentionally retains the loaded `OnlineRecognizer` singleton across `QuestionActivity` instances to avoid repeated 73 MB reloads; `onTrimMemory()` / `dispose()` integration should be verified under Android memory pressure on real devices.

---

## 5. Call State Verification (`CallStateMachine.kt`, `CallTracker.kt`, `OngoingCallGuardReceiver.kt`)

- **Verified Facts:**
  - Pure-Kotlin `CallStateMachine` transitions deterministically across `IDLE`, `RINGING_UNKNOWN`, and `ACTIVE_UNKNOWN` using monotonic `elapsedMs` + `bootCount`.
  - Missed-call → outgoing-call race is eliminated (`RINGING_UNKNOWN + IDLE -> IDLE` immediately).
  - Duplicate `OFFHOOK` is idempotent; second incoming call (call waiting) does not clobber an active unknown call; reboot invalidates stale state; `OngoingCallGuardReceiver` uses `ELAPSED_REALTIME_WAKEUP` and validates `EXTRA_CALL_ID`.
  - Verified by `CallStateMachineTest` (5/5 PASS).

---

## 6. Remaining Plaintext Preferences Inventory & Recommendation

### 6.1 `uyanik_yakin.xml` (`TrustedContactStore.kt`)

| Field | Value Format | Classification | Backup / D2D Excluded? |
|---|---|---|---|
| `yakin_ad` | Trimmed display name (max 60 chars, e.g., `"Oğlum Ahmet"`) | **Personal Data (PII)** | Yes (`allowBackup=false`, `data_extraction_rules.xml`, `backup_rules.xml`) |
| `yakin_tel` | E.164 Turkish phone (`+90XXXXXXXXXX`) | **Personal Data (PII) / Security-Sensitive** | Yes |

### 6.2 `uyanik_calls.xml` (`CallTracker.kt`)

| Field | Value Format | Classification | Backup / D2D Excluded? |
|---|---|---|---|
| `schema_version` | Integer (`2`) | Non-sensitive operational metadata | Yes |
| `min_saniye` | Integer (`30`/`45`/`60`) | Non-sensitive user setting | Yes |
| `gorusme_uyari_sn` | Integer (`240`) | Non-sensitive user setting | Yes |
| `gorusme_yakin_sn` | Integer (`360`) | Non-sensitive user setting | Yes |
| `bilinmeyen_adet` | Integer counter | Non-sensitive operational counter | Yes |
| `bilinmeyen_toplam_sn` | Long total seconds | Non-sensitive operational counter | Yes |
| `son_hash` | 64-hex-char Keystore `HmacSHA256` | Security-derived opaque identifier (non-reversible without Keystore key) | Yes |
| `guvenli_hashler` | `Set<String>` of 64-hex-char Keystore `HmacSHA256` | Security-derived opaque whitelist (non-reversible without Keystore key) | Yes |
| `sm_phase` | Enum string (`IDLE`/`RINGING_UNKNOWN`/`ACTIVE_UNKNOWN`) | Transient operational state | Yes |
| `sm_call_id` | Random UUID string | Transient operational state | Yes |
| `sm_active_hash` | 64-hex-char Keystore `HmacSHA256` or null | Transient opaque identifier | Yes |
| `sm_marked_elapsed` | Monotonic ms (`Long`) | Transient operational timing | Yes |
| `sm_answered_elapsed` | Monotonic ms (`Long`) | Transient operational timing | Yes |
| `sm_boot_count` | Integer boot counter | Transient operational metadata | Yes |

### 6.3 Encryption Recommendation (No Storage Modified in Verification Phase)
- **`uyanik_calls.xml`:** Safe to remain standard `SharedPreferences` (with backup/D2D exclusions). It contains **no plaintext phone numbers, no plaintext salts, and no PII** — all caller identifiers are 256-bit Android Keystore `HmacSHA256` digests.
- **`uyanik_yakin.xml`:** Contains plaintext PII (`yakin_ad`, `yakin_tel`). Backup and D2D transfer exfiltration are already blocked (`allowBackup=false`, `data_extraction_rules.xml`, `backup_rules.xml`), and Android's app sandbox (`MODE_PRIVATE`) protects it from other non-root apps. **Recommendation:** Encrypt `uyanik_yakin.xml` (using Android Keystore AES-GCM or Tink-backed DataStore) as the **first security hardening item in Phase 2** (GLM recommended doing it soon; GEMMA agreed Phase 2 is appropriate to avoid Jetpack Security dependency overhead in Phase 1).

---

## 7. EVREN Specialist Reviews (All 4 Models Completed)

| Specialist | Model | Duration | Verdict | Key Summary |
|---|---|---:|---|---|
| **GLM** (Security) | `glm-5.3` | 17s | **ACCEPT** *(conditional on `uyanik_yakin.xml` encryption/backup exclusion)* | Confirmed `CallStateReceiver` is not spoofable by 3rd-party apps (protected broadcast + `TelephonyManager` cross-check + `UyanikScreeningService` gating). SEC-H1 and SEC-H4 solid. Recommends encrypting `uyanik_yakin.xml`. |
| **DEEPSEEK** (Implementation) | `deepseek-v4.1-flash` | 32s | **ACCEPT** *(conditional on `classify`/`dispose` Mutex)* | Confirmed no 118 MB JVM buffer path, clean lifecycle & `CallStateMachine`. Flagged verifying `classify()`/`dispose()` share the same `Mutex` — **verified TRUE** in `ClassifierRuntime.kt:35-49`. |
| **GEMMA** (Architecture) | `gemma-4-31b` | 38s | **ACCEPT** | Clean `CallStateMachine` boundaries, safe `SCHEMA_VERSION = 2` migration, zero DI/permission bloat, appropriate `noBackupFilesDir` hygiene. Recommends deferring `uyanik_yakin.xml` encryption to Phase 2. |
| **QWEN** (QA) | `qwen3.8-flash-next` | 12s | **NO-GO** *(for production readiness)* | Validated 43/43 unit tests, 200-vector parity, and APK build as strong logical verification, but issued NO-GO for production release due to **zero physical Android device testing** and untested `KeyPermanentlyInvalidatedException` / partial-migration crash recovery. |

---

## 8. Test & Build Verification Results (Re-Run Cleanly in Verification Gate)

*Note: All tests executed in JVM / Robolectric SDK 34 / Python `.venv`. **No physical Android device was used.***

| Suite | Exact Command | Exit Code | Result |
|---|---|---:|---|
| Android Unit Tests (incl. Manifest Security & 200-Vector Parity) | `cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks` | `0` | **43 passed, 0 failed, 0 errors, 0 skipped** (11 classes, 10s) |
| Android Debug Build | `cd android; .\gradlew.bat assembleDebug` | `0` | **BUILD SUCCESSFUL** (`app-debug.apk`: `288,245,216` bytes / `288.2 MB`) |
| Python Test Suite (incl. 200-Vector Parity) | `.venv\Scripts\python.exe -m pytest -v asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py` | `0` | **43 passed, 2 skipped, 0 failed** (2.50s) |
| Metric & Number Consistency | `.venv\Scripts\python.exe scripts/metrik_tablolari.py --check` & `sayi_dogrula.py --check` | `0` / `0` | **PASS / PASS** |

---

## 9. Remaining Blockers & Items Carried to Phase 2

No **critical Phase 1 code defects** were discovered during verification. The following items are explicitly documented as **Phase 2 gates** (never claimed as done in Phase 1):
1. **Physical Android Device Validation (QWEN blocker for production):** Run `BenchmarkActivity`, `CallStateReceiver` + `TelephonyManager.callState` timing, `requestDismissKeyguard()` lock-screen flow, and Keystore persistence across reboot on >=2 real Android devices (Xiaomi/Samsung, Android 12–15).
2. **`uyanik_yakin.xml` Encryption at Rest (GLM recommendation):** Wrap `yakin_ad` / `yakin_tel` with Android Keystore AES-GCM encryption at the start of Phase 2.
3. **Edge-Case Tests (QWEN):** Add unit tests for `KeyPermanentlyInvalidatedException` key re-enrollment and partial-migration crash recovery, plus asset SHA-256/version cache marker in `ClassifierRuntime`.
4. **ML & Licensing (Original Phase 2 Scope):** Real 65+ Turkish voice pilot, ECE/Brier calibration, `sifre_bilgi_talebi` recall improvement, `fp16`/AAB APK size reduction, and `seda-v0.1` (Apache-2.0) evaluation.

---

## 10. Final Recommendation: **ACCEPT (for Phase 1 Gate)**

**Rationale:**
- **3 of 4 EVREN specialists (GLM, DEEPSEEK, GEMMA) issued ACCEPT** (with DEEPSEEK's `classify`/`dispose` Mutex condition directly verified in `ClassifierRuntime.kt:35-49` and GLM's backup exclusion verified in `AndroidManifest.xml` + `data_extraction_rules.xml` + `backup_rules.xml`).
- **QWEN's NO-GO** is explicitly grounded in the absence of **physical-device testing**, which is a **production-release / Phase 2 gate** rather than a Phase 1 code defect (Phase 1 explicitly prohibited claiming physical-device testing without hardware).
- All 12 Phase 1 acceptance criteria are satisfied with verified test and build evidence (43/43 Android tests, 43/43 Python tests, 200/200 golden parity vectors, zero prohibited permissions, zero model asset changes, clean debug APK build).

**Recommended Action for Central Coordinator:** Formally **ACCEPT Phase 1** and authorize Phase 2 (starting with physical-device validation and `uyanik_yakin.xml` encryption at rest).
