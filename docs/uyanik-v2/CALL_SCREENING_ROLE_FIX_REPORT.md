# Uyanık — Android 15 CALL_SCREENING Role Fix Report

**Date:** 2026-12-15  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Branch:** `feature/uyanik-v2-foundation`

---

## 1. Root Cause
Android 15 `RoleManager` rejected `com.uyanik.app` for `android.app.role.CALL_SCREENING` (`com.uyanik.app not qualified for android.app.role.CALL_SCREENING`) because `UyanikScreeningService` in `android/app/src/main/AndroidManifest.xml` declared the non-existent binding permission:
- **Incorrect:** `android:permission="android.permission.BIND_SCREEN_CALL_SERVICE"`
- **Official Android Platform Requirement (API 29–35, `Manifest.permission.BIND_SCREENING_SERVICE`):** `android:permission="android.permission.BIND_SCREENING_SERVICE"`

`UyanikScreeningService.kt` itself already properly extended `android.telecom.CallScreeningService`, checked `DIRECTION_INCOMING`, and called `respondToCall(...)` inside `finally`.

---

## 2. Changed Files (Minimal Targeted Change Only)
1. `android/app/src/main/AndroidManifest.xml`
   - Changed `UyanikScreeningService` `android:permission` from `"android.permission.BIND_SCREEN_CALL_SERVICE"` to `"android.permission.BIND_SCREENING_SERVICE"`.
   - Preserved `android:exported="true"` and `<intent-filter><action android:name="android.telecom.CallScreeningService" /></intent-filter>`.
   - Zero prohibited permissions added (`MODIFY_PHONE_STATE`, `READ_CALL_LOG`, `READ_SMS`, `SEND_SMS`, `INTERNET`, `AccessibilityService` remain absent).
2. `android/app/src/test/java/com/uyanik/app/ManifestSecurityTest.kt`
   - Updated `sensitiveComponentsAreNotExportedOrProperlyProtected` to assert:
     - `android:permission == "android.permission.BIND_SCREENING_SERVICE"`
     - `android:exported == "true"`
     - `<action android:name="android.telecom.CallScreeningService" />` present in `UyanikScreeningService` intent filter.

No model assets were modified. No commits, pushes, or deployments were performed.

---

## 3. Android Unit Test & Build Verification
- **Unit Tests:** `cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks`
  - **Exit Code:** `0` (`BUILD SUCCESSFUL in 57s`)
  - **Result:** **43 passed, 0 failed, 0 errors, 0 skipped** across all 11 test classes (including `ManifestSecurityTest` 3/3).
- **Debug Build:** `cd android; .\gradlew.bat assembleDebug`
  - **Exit Code:** `0` (`BUILD SUCCESSFUL in 4s`).

---

## 4. Android 15 Emulator Verification (`emulator-5554`, Android 15 / API 35)
- **Device Confirmed:** `emulator-5554` (`sdk_gphone16k_x86_64`, `ro.build.version.release=15`, `ro.build.version.sdk=35`).
- **APK Reinstall:** `adb -s emulator-5554 install -r android\app\build\outputs\apk\debug\app-debug.apk`
  - **Output:** `Performing Streamed Install` → `Success` (`INSTALL_EXIT=0`).
- **Service Discovery (`pm query-services --brief -a android.telecom.CallScreeningService`):**
  - Lists `com.uyanik.app/.call.UyanikScreeningService`.
- **Package Manifest Inspection (`dumpsys package com.uyanik.app`):**
  - Confirmed `com.uyanik.app/.call.UyanikScreeningService ... permission android.permission.BIND_SCREENING_SERVICE` and `Action: "android.telecom.CallScreeningService"`.
- **Android 15 RoleManager Eligibility & Assignment:**
  - `adb -s emulator-5554 shell cmd role add-role-holder --user 0 android.app.role.CALL_SCREENING com.uyanik.app` → **`ADD_ROLE_EXIT=0`** (RoleManager confirmed qualification and granted the role).
  - `adb -s emulator-5554 shell cmd role get-role-holders --user 0 android.app.role.CALL_SCREENING` → **`com.uyanik.app`**.

---

## 5. EVREN Specialist Reviews (All 4 Completed)

| Specialist | Model | Verdict | Summary |
|---|---|---|---|
| **DeepSeek** | `deepseek-v4.1-flash` | **APPROVE** | Confirmed minimal fix is complete and accurate for API 29–35 (`BIND_SCREEN_CALL_SERVICE` does not exist; `BIND_SCREENING_SERVICE` + `exported="true"` + `CallScreeningService` action are exact requirements). |
| **GLM** | `glm-5.3` | **APPROVE** | Confirmed `BIND_SCREENING_SERVICE` is the official signature-level Telecom permission restricting binding to the system; `exported="true"` is required by Telecom and safe against third-party `bindService()` (`SecurityException`); zero prohibited permissions introduced. |
| **Gemma** | `gemma-4-31b` | **APPROVE** | Confirmed API 29–35 full compatibility (`BIND_SCREENING_SERVICE` introduced in API 29) and clean architectural alignment moving the service from unbindable to OS-bindable with zero stability risk. |
| **Qwen** | `qwen3.8-flash-next` | **APPROVE** | Confirmed 43/43 unit tests, updated `ManifestSecurityTest`, and Android 15 emulator `cmd role` verification prove role eligibility. Minor future note: ensure localized `android:label` on service for Android 14+ role dialog display. |

---

## 6. Status
**VERIFIED & COMPLETE.** Android 15 `RoleManager` now confirms `com.uyanik.app` qualifies for and holds `android.app.role.CALL_SCREENING`. Waiting for central coordinator review.
