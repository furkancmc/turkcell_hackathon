# Uyanık V2 — Phase 1 Implementation Report

**Date:** 2026-12-15  
**Branch:** `feature/uyanik-v2-foundation`  
**Scope:** Foundation hardening & high-severity security remediation (Tasks A–E). No product expansion (no SMS, URL, Family push, Academy, or Assistant features). No model assets modified. No commits or pushes performed.

---

## 1. Summary of Completed Tasks

### Task A — ML Runtime (`ClassifierRuntime.kt`, `SignalClassifier.kt`)
- **Eliminated 118.2 MB JVM `ByteArray` Heap Load:** Replaced `am.open(modelAsset).use { it.readBytes() }` with `ClassifierRuntime.ensureModelFile(context)`, which streams the read-only ONNX asset once through a 64 KB buffer to `noBackupFilesDir/ml_cache/classifier/model.onnx` via an atomic unique `.tmp` → `renameTo` sequence (cleaning orphaned `.tmp` files) and passes the file path directly to `OrtEnvironment.createSession(modelFile.absolutePath, opts)`.
- **Lifecycle-Safe Singleton Runtime:** Added `ClassifierRuntime` (`ClassifierRuntime.shared`) guarded by a coroutine `Mutex` preventing duplicate concurrent initialization, serializing `dispose()` against active inference, rejecting post-dispose calls, and running inference on `Dispatchers.Default`.
- **Empty-String Guard:** Added `WordPieceTokenizer.isEffectivelyBlank(text)` short-circuit in `SignalClassifier.classify()` returning `emptySet() to 0f` (matching `demo/engine.py`).

### Task B — ASR Threading & QuestionActivity (`MicRecognizer.kt`, `QuestionViewModel.kt`, `QuestionActivity.kt`)
- **Off-Main-Thread ASR Initialization:** Added `MicRecognizerRuntime` (`MicRecognizerRuntime.shared`) initializing `OnlineRecognizer` on `Dispatchers.IO` under `initMutex` and serializing microphone capture under `sessionMutex` so concurrent mic sessions cannot overlap.
- **Hardened `AudioRecord` Lifecycle:** Added `AudioRecord.STATE_INITIALIZED` verification and guarded `stop()`/`release()` cleanup in `finally`.
- **ViewModel & `singleTop` Support:** Created `QuestionViewModel` (`AndroidViewModel`) owning `Phase`, `heard`, `isPostCall`, `activeQuestion`, and coroutines across configuration changes. Added `onNewIntent(intent)` (with `setIntent(intent)`) in `QuestionActivity`.
- **Strict TTS / Microphone Mutual Exclusion:** Created `VoiceSessionCoordinator` with an `audioMutex`. `repeatQuestion()` cancels and joins any active recording job *before* speaking via `tts.say()`, eliminating the TTS-to-mic acoustic feedback loop.
- **Safe Error Display (`SEC-L1`):** Replaced raw `${e.message}` in `Phase.Failed` with a calm Turkish message.

### Task C — Deterministic Call State Machine (`CallStateMachine.kt`, `CallTracker.kt`, `CallStateReceiver.kt`, `OngoingCallGuardReceiver.kt`, `UyanikScreeningService.kt`)
- **Pure-Kotlin `CallStateMachine`:** Explicit states `IDLE | RINGING_UNKNOWN | ACTIVE_UNKNOWN` driven by monotonic `SystemClock.elapsedRealtime()` and `Settings.Global.BOOT_COUNT` (invalidating stale state after reboot).
- **Eliminated Missed-Call → Outgoing-Call Race:** `RINGING_UNKNOWN + IDLE` immediately resets to `IDLE` and cancels guards, so an outgoing call placed right after a missed unknown call is never misattributed.
- **Idempotent & Call-Scoped Guards:** Duplicate `OFFHOOK`/`IDLE` broadcasts are idempotent no-ops; a second incoming call does not clobber an active unknown call; `OngoingCallGuardReceiver` uses `AlarmManager.ELAPSED_REALTIME_WAKEUP` and validates `EXTRA_CALL_ID` against `tracker.isCallActive(callId)`.

### Task D — Security Remediation (`SEC-H1` through `SEC-H4`)
- Full details documented in [PHASE_1_SECURITY_REMEDIATION.md](PHASE_1_SECURITY_REMEDIATION.md).
- Summary: Keystore `HmacSHA256` (`SecureCallerHasher.kt`) replacing plaintext `tuz` + 64-bit SHA-256 (`SEC-H1`); `TelephonyManager` authoritative call-state cross-check in `CallStateReceiver` (`SEC-H2`); E.164 storage-boundary validation in `TrustedContactStore.save()` + `ACTION_DIAL` validation/`ActivityNotFoundException` catch (`SEC-H3`); `KeyguardManager` fail-closed lock-screen gating & UI/TTS PII scrubbing (`SEC-H4`); `data_extraction_rules.xml` & `backup_rules.xml`.

### Task E — Python / Kotlin Behavioral Parity (`WordPieceTokenizer.kt`, `classifier/wordpiece_ref.py`, `demo/engine.py`, `parity_golden_200.json`)
- Added Unicode `Cc`/`Cf` stripping (excluding `\t`, `\n`, `\r`) and `MAX_INPUT_CHARS = 4096` cap to `WordPieceTokenizer.kt` (and matching `4096` cap in `wordpiece_ref.py`).
- Fixed 4-decimal pre-threshold rounding in `demo/engine.py` (now compares raw floats against raw thresholds before display rounding).
- Created 200 deterministic text vectors + 64 (`2^6`) decision vectors in `android/app/src/test/resources/parity_golden_200.json`, verified identically in both Python (`classifier/test_parity_golden.py`) and Android (`ParityGoldenTest.kt`).

---

## 2. Files Created & Modified

### Created Files
- `android/app/src/main/java/com/uyanik/app/ml/ClassifierRuntime.kt`
- `android/app/src/main/java/com/uyanik/app/ui/QuestionViewModel.kt`
- `android/app/src/main/java/com/uyanik/app/call/CallStateMachine.kt`
- `android/app/src/main/java/com/uyanik/app/call/SecureCallerHasher.kt`
- `android/app/src/main/res/xml/data_extraction_rules.xml`
- `android/app/src/main/res/xml/backup_rules.xml`
- `android/app/src/test/resources/parity_golden_200.json`
- `android/app/src/test/java/com/uyanik/app/ManifestSecurityTest.kt`
- `android/app/src/test/java/com/uyanik/app/CallStateMachineTest.kt`
- `android/app/src/test/java/com/uyanik/app/SecureCallerHasherTest.kt`
- `android/app/src/test/java/com/uyanik/app/TrustedContactStoreTest.kt`
- `android/app/src/test/java/com/uyanik/app/ParityGoldenTest.kt`
- `android/app/src/test/java/com/uyanik/app/RuntimeAndFlowTest.kt`
- `classifier/test_parity_golden.py`

### Modified Files
- `android/app/build.gradle.kts` (added `lifecycle-viewmodel-ktx`, Robolectric/Coroutines test deps, English JVM locale for Robolectric Conscrypt compatibility on Turkish Windows)
- `android/app/src/main/AndroidManifest.xml` (added `dataExtractionRules` & `fullBackupContent`; zero new permissions)
- `android/app/src/main/java/com/uyanik/app/ml/SignalClassifier.kt`
- `android/app/src/main/java/com/uyanik/app/ml/WordPieceTokenizer.kt`
- `android/app/src/main/java/com/uyanik/app/speech/MicRecognizer.kt`
- `android/app/src/main/java/com/uyanik/app/ui/QuestionActivity.kt`
- `android/app/src/main/java/com/uyanik/app/MainActivity.kt`
- `android/app/src/main/java/com/uyanik/app/call/CallTracker.kt`
- `android/app/src/main/java/com/uyanik/app/call/CallStateReceiver.kt`
- `android/app/src/main/java/com/uyanik/app/call/OngoingCallGuardReceiver.kt`
- `android/app/src/main/java/com/uyanik/app/call/UyanikScreeningService.kt`
- `android/app/src/main/java/com/uyanik/app/notify/TrustedContactStore.kt`
- `classifier/wordpiece_ref.py`
- `demo/engine.py`
