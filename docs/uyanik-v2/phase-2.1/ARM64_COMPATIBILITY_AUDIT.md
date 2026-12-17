# Uyanık V2 — Phase 2.1 ARM64 Static Compatibility Audit

**Date:** 2026-12-17  
**Artifact Audited:** `android/app/build/outputs/apk/debug/app-debug.apk` (`339,755,048` bytes = `324.0 MiB`)  
**Scope:** Static pre-test audit (no source code, Gradle, dependency, or model modifications performed).

---

## 1. Gradle ABI & Native Packaging (`android/app/build.gradle.kts`)

- `compileSdk = 35`, `minSdk = 29`, `targetSdk = 35`
- **`debug` `ndk.abiFilters`:** `["arm64-v8a", "armeabi-v7a", "x86_64"]` (includes `x86_64` for emulator native execution, avoiding Berberis translation crash).
- **`release` `ndk.abiFilters`:** `["arm64-v8a", "armeabi-v7a"]` (ARM-only for production distribution).
- **`packaging.jniLibs.excludes`:** `["lib/x86/**"]` (removes 32-bit x86 copy of Sherpa's conflicting `libonnxruntime.so`).
- **`androidResources.noCompress`:** `["onnx", "txt", "json"]` (keeps ML assets uncompressed for direct file/mmap access).
- **Native Dependencies:**
  - `com.microsoft.onnxruntime:onnxruntime-android:1.22.0` (Android 15 16 KB ELF aligned).
  - `libs/sherpa-onnx-static-link-onnxruntime-2.0.3.aar` (`39,999,115` bytes; statically links ONNX Runtime on ARM64/ARMv7/x86_64, avoiding duplicate `libonnxruntime.so` conflict).
- **Release Minification Note:** `release.isMinifyEnabled = false`. Not a Phase 2.1 blocker, but should be enabled with verified ProGuard/R8 rules before production release (also strips debug logging in release builds).

## 2. ARM64 ELF64 `PT_LOAD` & ZIP 16 KB Page-Size Alignment

Verified via direct Python `struct` + `zipfile` inspection of the APK local file headers and ELF64 program headers (`zipalign` was not present at `Sdk\build-tools\35.0.0\zipalign.exe`).

| Library (`lib/arm64-v8a/`) | Size (bytes) | `e_machine` | Stored Uncompressed | ZIP Data Offset | 4 KB Aligned | 16 KB Aligned | `PT_LOAD` `p_align` | 16 KB ELF Ready |
|---|---:|---:|---|---:|---|---|---|---:|
| `libandroidx.graphics.path.so` | 10,096 | `183` (`EM_AARCH64`) | `True` | `23,314,432` | `True` | `True` | `[16384]` | **PASS** |
| `libonnxruntime.so` | 18,214,224 | `183` (`EM_AARCH64`) | `True` | `23,330,816` | `True` | `True` | `[16384]` | **PASS** |
| `libonnxruntime4j_jni.so` | 100,600 | `183` (`EM_AARCH64`) | `True` | `41,549,824` | `True` | `True` | `[16384]` | **PASS** |
| `libsherpa-onnx-jni.so` | 24,914,464 | `183` (`EM_AARCH64`) | `True` | `41,664,512` | `True` | `True` | `[16384]` | **PASS** |

*Additional ABIs present in debug APK (all stored uncompressed):* `lib/armeabi-v7a/` (4 `.so` files) and `lib/x86_64/` (4 `.so` files).

## 3. Largest Bundled ML Assets (All Stored Uncompressed)

| Asset | Size (bytes) | Size (MiB) | Stored (`compress_type == 0`) |
|---|---:|---:|---|
| `assets/classifier/model.onnx` | 118,186,569 | 112.7 | `True` |
| `assets/seda/encoder.int8.onnx` | 70,478,003 | 67.2 | `True` |
| `assets/seda/decoder.onnx` | 2,093,081 | 2.0 | `True` |
| `assets/classifier/vocab.txt` | 262,620 | 0.3 | `True` |
| `assets/seda/joiner.int8.onnx` | 259,417 | 0.2 | `True` |
| `assets/seda/tokens.txt` | 5,203 | 0.0 | `True` |
| `assets/classifier/esikler.json` | 252 | 0.0 | `True` |

## 4. Prior Native Crash Review (`SHERPA_NATIVE_CRASH_INVESTIGATION.md`)

- **Root cause (verified Phase 1):** `SIGSEGV` (`SEGV_MAPERR`) inside `libsherpa-onnx-jni.so` C++ static constructors during `dlopen` on `x86_64` emulator when `x86_64` was excluded (forcing Berberis `arm64-v8a` translation), plus `onnxruntime-android:1.20.0` lacking 16 KB ELF alignment.
- **Resolution:** Debug-only `x86_64` ABI inclusion, `lib/x86/**`-only exclude, and upgrade to `onnxruntime-android:1.22.0`.
- **Static Risk Assessment for Physical ARM64:** **LOW** — all 4 `arm64-v8a` `.so` files are genuine `EM_AARCH64`, uncompressed, 16 KB ZIP-offset aligned, and `PT_LOAD p_align = 16384`. However, **real hardware execution of `dlopen` and `OnlineRecognizer` / `OrtSession` remains unverified until a physical ARM64 device is attached.**

## 5. Manifest & Call-Screening Declaration Audit

- Only 5 permissions: `READ_PHONE_STATE`, `READ_CONTACTS`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `USE_FULL_SCREEN_INTENT`.
- `UyanikScreeningService`: `android:exported="true"`, `android:permission="android.permission.BIND_SCREENING_SERVICE"`, `android.telecom.CallScreeningService` intent filter.
- `QuestionActivity`: `android:exported="false"`, `launchMode="singleTop"`, `showWhenLocked="true"`, `turnScreenOn="true"`.
- `MainActivity`: `android:exported="true"`, `launchMode="singleTop"`, `MAIN`/`LAUNCHER` + `ACTION_SEND` (`text/plain`, pre-fill only).
- `allowBackup="false"`, `dataExtractionRules="@xml/data_extraction_rules"`, `fullBackupContent="@xml/backup_rules"`.
