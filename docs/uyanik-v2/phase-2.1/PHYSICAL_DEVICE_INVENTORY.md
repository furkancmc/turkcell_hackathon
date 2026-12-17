# Uyanık V2 — Phase 2.1 Physical Device Inventory

**Date:** 2026-12-17  
**Phase Status:** **IN PROGRESS** — **PHYSICAL DEVICE VALIDATION DEFERRED**  
**Status:** **0 Physical Devices Connected** (`BLOCKED — PHYSICAL DEVICE REQUIRED`)

---

## 1. Commands Executed

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
& $adb -s emulator-5554 shell getprop ro.kernel.qemu
& $adb -s emulator-5554 shell getprop ro.product.model
& $adb -s emulator-5554 shell getprop ro.product.manufacturer
& $adb -s emulator-5554 shell getprop ro.product.cpu.abi
& $adb -s emulator-5554 shell getprop ro.product.cpu.abilist
& $adb -s emulator-5554 shell getprop ro.build.version.sdk
& $adb -s emulator-5554 shell getprop ro.build.version.release
& $adb -s emulator-5554 shell getconf PAGESIZE
```

## 2. Raw ADB Discovery Output

```text
List of devices attached
emulator-5554          device product:sdk_gphone16k_x86_64 model:sdk_gphone16k_x86_64 device:emu64xa16k transport_id:2
```

## 3. Connected Devices (Physical vs. Emulator)

### Physical Devices Currently Connected
*None connected.*

### Planned Future Physical Test Device (Not Connected / Not Validated)
| Device | Model | Reported OS | ABI | Connection Status | Validation Status |
|---|---|---|---|---|---|
| Samsung Galaxy Tab A8 | `SM-X207` | Android 14 | **UNVERIFIED — must check via ADB (`ro.product.cpu.abi` / `abilist`)** | Not connected | **NOT TESTED (Planned)** |

> **Deferral Note:** **PHYSICAL DEVICE VALIDATION DEFERRED.** The user does not currently have access to an Android phone; the Samsung Galaxy Tab A8 (`SM-X207`, Android 14) is available for future physical-device testing. Its ABI is **not** assumed here and must be verified via ADB once connected (note also that cellular telephony / `ROLE_CALL_SCREENING` availability on the tablet must be verified before live call tests).

### Emulators (Excluded from Physical ARM64 Acceptance)
| Serial | Type | `ro.kernel.qemu` | Manufacturer / Model | Primary ABI | ABI List | Android / SDK | Page Size |
|---|---|---:|---|---|---|---|---:|
| `emulator-5554` | Emulator (`Pixel_6` AVD) | `1` | Google `sdk_gphone16k_x86_64` | `x86_64` | `x86_64,arm64-v8a` *(Berberis translation)* | Android `15` / SDK `35` | `16384` bytes (16 KB) |

> **Important:** `emulator-5554` lists `arm64-v8a` only via Google's Berberis binary translator on an `x86_64` host kernel. It is **not** a physical ARM64 device and is **not** used as a substitute for Phase 2.1 physical-device acceptance.

## 4. Target Phase 2.1 Device Matrix

| Target OEM | Required Architecture | Current Availability | Status |
|---|---|---|---|
| Samsung | `arm64-v8a` (physical) | Not connected | **PENDING / BLOCKED** |
| Xiaomi | `arm64-v8a` (physical) | Not connected | **PENDING / BLOCKED** |
| Google Pixel | `arm64-v8a` (physical) | Not connected | **PENDING / BLOCKED** |
