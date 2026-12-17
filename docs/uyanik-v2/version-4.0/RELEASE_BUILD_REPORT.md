# Version 4.0 — Release Build Report

**Date:** 2026-12-18  
**Gradle Commands Executed:**
- `.\gradlew.bat assembleDebug` → **PASS** (`DEBUG_EXIT=0`, 3s)
- `.\gradlew.bat assembleRelease` → **PASS** (`RELEASE_EXIT=0`, 29s, including `:app:lintVitalRelease` — 0 errors)

## 1. APK Artifacts & Sizes
| Variant | File | Size | ABIs | Minification |
|---|---|---:|---|---|
| Debug | `android/app/build/outputs/apk/debug/app-debug.apk` | **324.22 MB** | `arm64-v8a`, `armeabi-v7a`, `x86_64` | `false` |
| Release (unsigned) | `android/app/build/outputs/apk/release/app-release-unsigned.apk` | **271.33 MB** | `arm64-v8a`, `armeabi-v7a` | `false` |

## 2. Release-Engineering Finding Resolved
- Initial `assembleRelease` failed in `:app:lintVitalRelease` with 2 pre-existing fatal errors (`[FullBackupContent]`) in `android/app/src/main/res/xml/data_extraction_rules.xml:5,9` (`domain="no_backup"` is invalid in `<data-extraction-rules>`; Android already excludes `getNoBackupFilesDir()` automatically). Removed the 2 invalid lines while keeping `<exclude domain="sharedpref" path="." />`. Re-run passed cleanly (`RELEASE_EXIT=0`).

## 3. Configuration & Signing Notes
- `compileSdk = 35`, `minSdk = 29`, `targetSdk = 35`, Java 17, `versionCode = 1`, `versionName = "0.1.0"` (left unchanged in `build.gradle.kts` pending owner release tagging).
- `release.isMinifyEnabled = false`: intentionally preserved pending a separate R8/ProGuard keep-rule audit covering ONNX Runtime (`1.22.0`) and Sherpa-ONNX (`2.0.3`) JNI reflection.
- `androidResources.noCompress += listOf("onnx", "txt", "json")` preserved.
- `packaging.jniLibs.excludes += listOf("lib/x86/**")` preserved.
- Release APK is **unsigned**; no signing keys were added or exposed, and no release was published or distributed.
