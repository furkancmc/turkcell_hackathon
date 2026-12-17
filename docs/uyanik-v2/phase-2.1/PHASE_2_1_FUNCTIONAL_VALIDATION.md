# Uyanık V2 — Phase 2.1 Functional Validation

**Date:** 2026-12-15  
**Status:** `PHASE 2.1 — IN PROGRESS` (Emulator Checks Complete; Physical Cellular/OEM Checks Pending)

---

## 1. Functional Checks Verified on `emulator-5554` (Android 15 x86_64)

| Scenario | Verified Evidence | Status |
|---|---|---|
| `ROLE_CALL_SCREENING` eligibility & holder | `cmd role get-role-holders --user 0 android.app.role.CALL_SCREENING` → `com.uyanik.app` | **PASS (Emulator)** |
| `QuestionActivity` Voice Flow (5 consecutive runs) | TTS prompt → `"2. Dinliyor"` → `"Cevabımı Bitirdim"` → `SignalClassifier` → `AlertScreen` (`"SORUN GÖRÜNMÜYOR"`) + TTS → `"Tamam, Kapat"` on single PID `8531` | **PASS (Emulator)** |
| `BenchmarkActivity` End-to-End | 20 Turkish sentences + 8s RAM-only microphone capture + `seda-v0.2` decode completed with 0 crashes | **PASS (Emulator)** |
| ANR / OOM / Native Crash | `logcat` verified `0` ANRs, `0` `OutOfMemoryError`, `0` `SIGSEGV`, `0` `FATAL EXCEPTION` across all runs | **PASS (Emulator)** |

---

## 2. Functional Checks Blocked Awaiting Physical Devices (Samsung / Xiaomi / Pixel)

> **Rule Enforced:** Real cellular call tests are executed **only** on physical phones with cellular voice support — never claimed from emulator runs.

| Scenario | Required Hardware | User / Test Procedure Needed | Status |
|---|---|---|---|
| Real incoming cellular `CALL_SCREENING` | Physical Samsung, Xiaomi, Pixel + 2 test SIMs | Call test phone from unknown test SIM; confirm `UyanikScreeningService.onScreenCall()` fires without delaying/blocking ring. | **PENDING** |
| Real unknown-number call lifecycle (`CallStateReceiver` + `TelephonyManager.callState`) | Physical Samsung, Xiaomi, Pixel | Answer >45s unknown call & hang up; confirm post-call full-screen `QuestionActivity` triggers cleanly. | **PENDING** |
| Missed-call → outgoing-call race on real radio | Physical Samsung, Xiaomi, Pixel | Let unknown call ring & miss; place outgoing call within 15s; confirm `CallStateMachine` stays `IDLE`. | **PENDING** |
| Trusted contact (`ACTION_DIAL` & `ACTION_SENDTO`) | Physical Samsung, Xiaomi, Pixel | Configure test number in `MainActivity`; verify E.164 storage, one-tap dial, and prefilled `smsto:` SMS screen. | **PENDING** |
| Lock-screen behavior (`SEC-H4`) | Physical Samsung, Xiaomi, Pixel | Trigger `QuestionActivity` while locked; verify contact name hidden in UI & TTS, and `requestDismissKeyguard()` gates dial/SMS/whitelist. | **PENDING** |
| Doze alarm drift (4m / 6m `OngoingCallGuardReceiver`) | Physical Samsung, Xiaomi, Pixel | Hold unknown test call >6m + `dumpsys deviceidle force-idle`; measure actual vs scheduled fire drift (`< 30s` warn / `< 60s` hard fail). | **PENDING** |
| Keystore `HmacSHA256` survival across physical reboot (`SEC-H1`) | Physical Samsung, Xiaomi, Pixel | Whitelist unknown test caller → reboot phone → call again → confirm post-call prompt remains suppressed. | **PENDING** |
| Live Turkish human speech ASR & TTS transition | Physical Samsung, Xiaomi, Pixel | Speak Turkish scam & normal phrases aloud into physical mic; verify transcript, `Decision` (`RED`/`YELLOW`/`GREEN`), and zero TTS/mic overlap. | **PENDING** |
