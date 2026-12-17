# Uyanık V2 — Phase 2.1 Device Inventory

**Date:** 2026-12-15  
**Status:** `PHASE 2.1 — IN PROGRESS`  
**Physical Devices Connected:** **0** (Samsung: 0, Xiaomi: 0, Physical Google Pixel: 0)

---

## 1. Currently Connected ADB Devices (`adb devices -l`)

| Serial | Type | Manufacturer / Model | Android / SDK | ABI (`abilist`) | RAM (`MemTotal`) | App Installed ABI | `ROLE_CALL_SCREENING` |
|---|---|---|---|---|---|---|---|
| `emulator-5554` | **Emulator (`ro.kernel.qemu=1`)** | Google / `sdk_gphone16k_x86_64` | Android 15 / API 35 | `x86_64` (`x86_64,arm64-v8a`) | `4,013,932 kB` (~3.83 GiB) | `primaryCpuAbi=x86_64` | `com.uyanik.app` |

> **Strict Attribution Notice:** `emulator-5554` is an x86_64 Android 15 emulator. Its measurements are strictly labeled **Emulator Baseline** and are **never** counted as physical-device validation.

---

## 2. Target Physical Device Matrix vs. Availability

| Target Slot | Required Profile | Connection Status | Required User Action |
|---|---|---|---|
| **Samsung** | Galaxy A-series (3–4 GB RAM, One UI, Android 12–14, `arm64-v8a`) | **NOT CONNECTED** | Connect via USB, enable Developer Options + USB Debugging, authorize ADB RSA prompt, insert test SIM. |
| **Xiaomi** | Redmi / Xiaomi (3–4 GB RAM, MIUI/HyperOS, Android 11–14, `arm64-v8a`) | **NOT CONNECTED** | Connect via USB, enable USB Debugging + "Install via USB" (MIUI), authorize ADB, insert test SIM. |
| **Google Pixel** | Physical Pixel (Android 14/15, `arm64-v8a`) | **NOT CONNECTED** | Connect via USB, enable USB Debugging, authorize ADB, insert test SIM. |

---

## 3. Test Partitioning: Executable Now vs. Blocked Awaiting Physical Devices

### Executable on `emulator-5554` (Completed as Emulator Pre-Hardware Baseline)
- `BenchmarkActivity` cold/warm ONNX latency, tokenizer latency, `seda-v0.2` cold load & RTF.
- `dumpsys meminfo` (Native Heap, Dalvik Heap, Total PSS) and `/proc/<pid>/status` (`VmRSS`) before/after benchmark and across 5 consecutive `QuestionActivity` voice sessions.
- `dumpsys batterystats` harness verification (emulator power estimate only — not valid for physical battery acceptance).
- `ROLE_CALL_SCREENING` eligibility & assignment, `QuestionActivity` TTS → mic → `SignalClassifier` → `AlertScreen` flow, ANR/OOM absence.

### Blocked Awaiting Physical Android Devices (Cannot Be Validated on Emulator)
- Real ARM64 (`arm64-v8a`) physical CPU latency, thermal throttling, and 3–4 GB RAM LMK pressure.
- Real cellular incoming-call `UyanikScreeningService` + `CallStateReceiver` + `TelephonyManager.callState` radio timing.
- Real missed-call → outgoing-call cellular radio transitions.
- Real OEM Doze / battery-saver `OngoingCallGuardReceiver` 4m/6m alarm drift (Samsung One UI, Xiaomi MIUI/HyperOS, Pixel).
- Real OEM lock-screen `KeyguardManager.requestDismissKeyguard()` behavior (`SEC-H4`).
- Real hardware-backed Android Keystore `HmacSHA256` survival across physical device reboot (`SEC-H1`).
- Real physical battery drain (`< 0.5%/hr` idle, `< 2%/min` active sessions).
- Real human Turkish 65+ microphone speech recognition quality.
