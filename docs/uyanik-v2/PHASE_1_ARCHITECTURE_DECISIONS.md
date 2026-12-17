# Uyanık V2 — Phase 1 Architecture Decisions (ADRs)

**Date:** 2026-12-15

---

## ADR-101: File-Backed Singleton ONNX Runtime (`noBackupFilesDir`) Without DI Framework Bloat
- **Context:** `SignalClassifier.kt` previously read the 118.2 MB `model.onnx` into a JVM `ByteArray` on every `QuestionActivity.start()`, creating massive heap spikes and OOM risk on 3–4 GB RAM handsets.
- **Decision:** Introduce `ClassifierRuntime` (`ClassifierRuntime.shared`) using a coroutine `Mutex` and streaming-extract `assets/classifier/model.onnx` once (64 KB buffer, atomic `.tmp` → rename) into `context.noBackupFilesDir/ml_cache/classifier/`, then load via `OrtEnvironment.createSession(modelFile.absolutePath, opts)`. Avoid adding Hilt/Dagger in Phase 1.
- **Consequences:** Eliminates 118.2 MB JVM heap copies and repeated cold reloads while keeping APK dependencies minimal. Adds ~118 MB one-time internal storage cache (excluded from backups via `noBackupFilesDir` and `data_extraction_rules.xml`).

## ADR-102: Off-Main-Thread ASR Singleton + `VoiceSessionCoordinator` Mutual Exclusion
- **Context:** `MicRecognizer` was constructed on the Main thread (ANR risk), and `onRepeatQuestion` called `tts.say()` while `AudioRecord` was actively recording (self-triggering fraud keywords).
- **Decision:** Add `MicRecognizerRuntime` (`Dispatchers.IO` init + `sessionMutex`) and `QuestionViewModel` wrapping a pure-Kotlin `VoiceSessionCoordinator` (`audioMutex`) that cancels and joins active recording before speaking.
- **Consequences:** Zero Main-thread model loading, configuration-change survival, and mathematically enforced TTS/mic exclusion testable in JVM unit tests.

## ADR-103: Pure-Kotlin Monotonic + Boot-Count `CallStateMachine`
- **Context:** `CallTracker` previously used wall-clock `System.currentTimeMillis()`, inexact `AlarmManager.RTC_WAKEUP`, and a 2-minute pending window that allowed a missed incoming call to bleed into a subsequent outgoing call.
- **Decision:** Extract a pure-Kotlin `CallStateMachine` (`IDLE | RINGING_UNKNOWN | ACTIVE_UNKNOWN`) using monotonic `SystemClock.elapsedRealtime()` + `Settings.Global.BOOT_COUNT`, unconditional `IDLE` reset, and `EXTRA_CALL_ID` verification in `OngoingCallGuardReceiver` (`ELAPSED_REALTIME_WAKEUP`).
- **Consequences:** Deterministic, unit-tested call lifecycle immune to NTP clock jumps, reboots, duplicate broadcasts, and missed-call → outgoing-call races.

## ADR-104: Android Keystore `HmacSHA256` with Fail-Closed Migration (`SEC-H1`)
- **Context:** Co-located plaintext salt (`tuz`) + 64-bit truncated SHA-256 of unnormalized numbers in `SharedPreferences` was trivially brute-forceable.
- **Decision:** Use Android Keystore `HmacSHA256` (`uyanik_caller_hmac_v1`, `setUserAuthenticationRequired(false)` for locked-screen `CallScreeningService`) over E.164-normalized numbers (`SecureCallerHasher`), deleting legacy `tuz` and hashes on schema upgrade (`SCHEMA_VERSION = 2`), and failing closed (`null`) if Keystore fails.
- **Consequences:** Strong hardware-backed protection for whitelisted caller identifiers without breaking background call screening; injectable `CallerHmacKeyProvider` enables non-flaky Robolectric testing.

## ADR-105: Authoritative `TelephonyManager` Cross-Check Instead of `MODIFY_PHONE_STATE` (`SEC-H2`)
- **Context:** `CallStateReceiver` must remain exported for OS `PHONE_STATE` delivery, creating an explicit-intent spoofing surface.
- **Decision:** Following GLM's security review, do not apply `MODIFY_PHONE_STATE` to `<receiver>` (OEM/work-profile breakage risk). Instead, cross-check `EXTRA_STATE` against `TelephonyManager.callState` and restrict state transitions to calls previously verified by `UyanikScreeningService` (`BIND_SCREEN_CALL_SERVICE`).
- **Consequences:** Blocks third-party explicit broadcast spoofing without risking silent telephony breakage on OEM Android builds.

## ADR-106: Canonical 200-Vector Cross-Language Parity Harness
- **Context:** `WordPieceTokenizer.kt`, `SignalClassifier.kt`, and `demo/engine.py` had 3 verified divergences (`Cc`/`Cf` stripping, empty-string guard, 4-decimal pre-threshold rounding).
- **Decision:** Align all 3 behaviors (including `MAX_INPUT_CHARS = 4096`) and gate both Python `pytest` and Android `JUnit` on a shared 200-text + 64-decision golden fixture (`parity_golden_200.json`).
- **Consequences:** Prevents silent tokenizer/decision drift across Python training and Android inference.
