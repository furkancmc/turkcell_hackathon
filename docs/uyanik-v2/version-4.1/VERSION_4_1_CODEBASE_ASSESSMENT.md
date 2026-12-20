# Version 4.1 — Codebase Assessment

**Date:** 2026-12-20  
**Branch:** `feature/uyanik-v2-foundation` (HEAD `dd0b394`: `fix(ci): resolve Robolectric SDK JAR via Gradle offline cache`)  
**Scope:** Read-only engineering baseline and codebase inventory (zero source modifications).

---

## 1. Verified Build, Test, Lint & CI Baseline

| Check | Command / Source | Exit / Status | Exact Result |
|---|---|---|---|
| Unit Tests | `.\gradlew.bat testDebugUnitTest` | `0` (**PASS**) | **147 / 147 PASS** (`fail=0`, `err=0`, `skip=0`, `robolectric.offline=true` via `robolectricRuntime`) |
| Debug Build | `.\gradlew.bat assembleDebug` | `0` (**PASS**) | `app-debug.apk`: **324.22 MB** (`arm64-v8a`, `armeabi-v7a`, `x86_64`) |
| Release Build | `.\gradlew.bat assembleRelease` | `0` (**PASS**) | `app-release-unsigned.apk`: **271.33 MB** (`arm64-v8a`, `armeabi-v7a`; `isMinifyEnabled = false`, `:app:lintVitalRelease` 0 errors) |
| Static Lint | `.\gradlew.bat lintDebug` | `0` (**PASS**) | **0 errors**, **19 warnings** (`AutoboxingStateCreation`: 9, `ModifierParameter`: 8, `GradleDependency`: 5, `ApplySharedPref`: 4, `MissingApplicationIcon`: 1, `ChromeOsAbiSupport`: 1) |
| Kotlin Compiler | `compileDebugKotlin` / `compileReleaseKotlin` | `0` (**PASS**) | 2 pre-existing deprecation warnings (`UyanikApplication.kt:16-17`: `TRIM_MEMORY_RUNNING_LOW`, `TRIM_MEMORY_RUNNING_CRITICAL`) |
| GitHub Actions CI | Run `50259435519` (`Android`, `dd0b394`) & `50164731606` (`Python`, `8af090a`) | `success` | All steps green |
| Physical ARM64 (`SM-X207`) | Phase 2.1 (`R9PW408N3MZ`, Android 14, `arm64-v8a`, `PAGE_SIZE=4096`) | `PASS WITH HARDWARE LIMITATIONS` | Sherpa-ONNX ASR, ONNX `clf4`, `ModelSlot` LRU=1, all 5 UI areas + TTS + 150% font scale, 4 permissions **PASS** (`0` fatals/ANRs/linker errors). Cellular `CALL_SCREENING` (`TELEPHONY=false`, `SIM_STATE=ABSENT`) and physical 16 KB kernel execution **NOT TESTED / BLOCKED**. |

---

## 2. Native Library & Dependency Inventory

- **SDK / Toolchain:** `compileSdk = 35`, `minSdk = 29`, `targetSdk = 35`, Java 17, AGP `8.7.3`, Kotlin `2.0.21`, Compose BOM `2024.10.01`, `versionCode = 1`, `versionName = "0.1.0"`.
- **Native Runtime Dependencies:**
  - `com.microsoft.onnxruntime:onnxruntime-android:1.22.0` (`libonnxruntime.so` 18.21 MB, `libonnxruntime4j_jni.so` 100.6 KB).
  - `libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar` (`libsherpa-onnx-jni.so` 24.91 MB).
  - `libandroidx.graphics.path.so` (10.1 KB).
  - All 4 `lib/arm64-v8a/*.so` verified uncompressed AArch64 (`e_machine=183`), `PT_LOAD p_align=16384`, 16 KB ZIP-aligned.
- **Bundled ML Assets (7 files, all `compress=0`):** `classifier/model.onnx` (118.19 MB), `vocab.txt`, `esikler.json`; `seda/encoder.int8.onnx` (70.48 MB), `decoder.onnx` (2.09 MB), `joiner.int8.onnx`, `tokens.txt`.

---

## 3. Codebase Findings Summary

| ID | Category | Classification | Exact File / Component | Evidence | Severity / Priority | Touches Protected? |
|---|---|---|---|---|---|---|
| **CB-01** | Lint / UX | **Confirmed Defect** | `AndroidManifest.xml` / `res/` (`MissingApplicationIcon`) | `lintDebug` reports 1 `MissingApplicationIcon` warning; app lacks a custom adaptive launcher icon on home screens. | Medium / P2 | Yes (`AndroidManifest.xml` `android:icon` attribute — requires owner approval) |
| **CB-02** | Lint / Perf | **Confirmed Defect** | `ui/prototype/*.kt` (`AutoboxingStateCreation` ×9, `ModifierParameter` ×8) | `lintDebug` reports 9 `mutableStateOf<Int/Long>` boxing warnings and 8 non-idiomatic `Modifier` parameter orderings. | Low / P3 | No |
| **CB-03** | Compiler | **Confirmed Defect** | `UyanikApplication.kt:16-17` | Deprecated `TRIM_MEMORY_RUNNING_LOW` and `TRIM_MEMORY_RUNNING_CRITICAL` warnings on every debug/release compile. | Low / P3 | No |
| **CB-04** | Release Eng | **Improvement Opportunity** | `android/app/build.gradle.kts` | `release.isMinifyEnabled = false` (`271.33 MB` APK); `versionCode = 1`, `versionName = "0.1.0"`. | High / P1 | No (requires R8/JNI keep-rule audit & physical ARM64 release APK test) |
| **CB-05** | Architecture | **Improvement Opportunity** | `ui/prototype/AcademyScreen.kt` (1381 LOC), `FamilyScreen.kt` (1108), `AssistantScreen.kt` (976), `ProtectPrototypeApp.kt` (710) | Monolithic screen files + legacy `ui.prototype` package name for production UI. | Medium / P2 | No |
| **CB-06** | Hardware Gap | **Unverified Hypothesis / Prerequisite** | `UyanikScreeningService.kt` / 16 KB kernel | Live cellular `onScreenCall` and physical 16 KB page-size kernel execution not yet exercised on real hardware (`SM-X207` is Wi-Fi-only 4 KB). | High / P1 | No (validation only) |
