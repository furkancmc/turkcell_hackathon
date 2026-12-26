# UYANIK V2 — Version 4.1 Release Readiness Report

**Date:** 2026-12-20  
**Overall Readiness Status:** **`CONDITIONAL READY (INTERNAL / ENGINEERING)`**  
**Phase 2.1 Status:** **`PASS WITH HARDWARE LIMITATIONS`**

---

## 1. Verified Release Artifacts (NEW V4.1 BUILD)

| Artifact | Path | Size | Delta vs V4.0 | SHA-256 (prefix) | Status |
|---|---|---|---|---|---|
| Debug APK | `android/app/build/outputs/apk/debug/app-debug.apk` | **323.82 MB** | -0.40 MB | `13fae1751f63c775` | `PASS` (verified on `SM-X207`) |
| Release APK (unsigned, R8) | `android/app/build/outputs/apk/release/app-release-unsigned.apk` | **255.24 MB** | **-16.09 MB** | `e4fa77c11a462ee6` | `PASS` (build-time; device smoke `BLOCKED` on signing) |
| Release AAB (unsigned, R8) | `android/app/build/outputs/bundle/release/app-release.aab` | **193.82 MB** | New in V4.1 | `cf86ac51f3b4dcce` | `PASS` (build-time) |

- **App Version:** `versionName = "0.1.0"`, `versionCode = 1` (intentionally preserved per owner policy).
- **ABI Support:** `arm64-v8a` and `armeabi-v7a` preserved in release.

---

## 2. Quality Gates Summary

| Gate | Status | Evidence |
|---|---|---|
| Unit Tests (`testDebugUnitTest`) | **PASS** | `149 / 149` PASS (offline Robolectric) |
| Android Lint (`lintDebug`) | **PASS** | `0` errors, `19` warnings (`MissingApplicationIcon` `1→0`, `AutoboxingStateCreation` `9→1`) |
| R8 Minification & Resource Shrinking | **PASS (Build)** | `minifyReleaseWithR8`, `shrinkReleaseRes`, `bundleRelease` exit 0 |
| Physical ARM64 Smoke (`SM-X207`) | **PASS (Debug)** | Cold launch `4123 ms`, landscape SMS auto-scroll verified, `APP_FATAL_COUNT=0` |
| Security & Privacy Regression | **PASS (Local)** | 0 permission changes, 0 protected components modified, 0 PII in diagnostics |
| EVREN Specialist Reviews | **3/4 Complete** | Qwen `APPROVE`, DeepSeek `CONDITIONAL`, Gemma `APPROVE`, GLM `UNAVAILABLE` (timeout) |

---

## 3. Open Blockers Before Play Store / Production Distribution
1. **Owner-Signed Minified Release APK Device Smoke (`BLOCKED`):** Sign `app-release-unsigned.apk` locally with the owner's release keystore (outside the repo), install on `SM-X207`, and execute one full voice ASR (`Sherpa-ONNX 2.0.3`) + classifier (`ONNX Runtime 1.22.0`) transition to verify R8/JNI runtime compatibility end-to-end.
2. **Real Cellular `CALL_SCREENING` Validation (`BLOCKED`):** Requires a physical Android phone with an active SIM (`SM-X207` has `TELEPHONY=false`). See [HARDWARE_VALIDATION_CHECKLIST.md](HARDWARE_VALIDATION_CHECKLIST.md).
3. **Physical 16 KB Page-Size Kernel Execution (`BLOCKED`):** Requires an Android 15+ 16 KB physical device (`SM-X207` uses a 4 KB kernel; static ELF/ZIP 16 KB alignment is already verified).
4. **Release Versioning Approval:** Bump `versionCode` and `versionName` only after owner approval for store submission.
