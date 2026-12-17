# UYANIK V2 — PHASE 2.2 INCREMENT 3: TEST RESULTS

**Phase:** Phase 2.2 — Increment 3  
**Branch:** `feature/uyanik-v2-foundation`  
**Environment:** Windows 11, JDK 17, Gradle 8.9, Android SDK 35, Python 3.12.9 (`.venv`), Android 15 `x86_64` Emulator (`emulator-5554`, 16 KB page size)  
**Physical Device Testing:** **NOT PERFORMED** (Deferred to Phase 2.1 final validation cycle)

---

## 1. Summary Matrix

| Suite / Check | Exact Command | Exit Code | Result |
|---|---|---:|---|
| **Android Unit Tests** | `Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android; .\gradlew.bat testDebugUnitTest --rerun-tasks` | `0` | **64 passed, 0 failed, 0 errors, 0 skipped** (36s; re-verified after 200% header fix: Exit `0`) |
| **Android Debug APK Build** | `Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android; .\gradlew.bat assembleDebug` | `0` | **BUILD SUCCESSFUL**, `app-debug.apk` = **322.77 MB** |
| **Python Regression Suite** | `.venv\Scripts\python.exe -m pytest -q asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py` | `0` | **43 passed, 2 skipped, 0 failed** (4.50s) |
| **Emulator UI Smoke (100% & 200%)** | `adb -s emulator-5554 install -r app-debug.apk` + `font_scale 1.0` & `font_scale 2.0` + `am start -W -n com.uyanik.app/.MainActivity` + `screencap` | `0` | **Success** (`MainActivity` cold start `2084 ms` / `2741 ms`, 0 runtime errors; caught & fixed 200% `"ÇEVRİMDIŞI"` wrap bug; verified `QuestionActivity` `exported=false` via `SecurityException`) |

---

## 2. Android Unit Test Breakdown (64 / 64 Passed)

| Test Class | Tests | Failures | Errors | Skipped | Focus |
|---|---:|---:|---:|---:|---|
| `com.uyanik.app.BenchUtilTest` | 3 | 0 | 0 | 0 | Benchmark helper utilities |
| `com.uyanik.app.CallPolicyTest` | 6 | 0 | 0 | 0 | Call screening & reminder policy |
| `com.uyanik.app.CallStateMachineTest` | 5 | 0 | 0 | 0 | Monotonic call-state transitions |
| `com.uyanik.app.DecisionTest` | 4 | 0 | 0 | 0 | Risk decision logic |
| `com.uyanik.app.FamilyMessageTest` | 7 | 0 | 0 | 0 | Trusted-contact message templates |
| `com.uyanik.app.ManifestSecurityTest` | 3 | 0 | 0 | 0 | Prohibited permissions, `BIND_SCREENING_SERVICE`, exported components |
| `com.uyanik.app.ModelSlotTest` | 6 | 0 | 0 | 0 | LRU=1 model slot, deferred trim, cancellation |
| `com.uyanik.app.ParityGoldenTest` | 1 | 0 | 0 | 0 | 200 text + 64 decision Python/Kotlin golden vectors |
| `com.uyanik.app.RuntimeAndFlowTest` | 7 | 0 | 0 | 0 | ML runtime, ASR/TTS mutual exclusion, cancellation, lock-screen guard |
| `com.uyanik.app.SecureCallerHasherTest` | 3 | 0 | 0 | 0 | HMAC-SHA256 caller hashing & key invalidation |
| `com.uyanik.app.TrustedContactStoreTest` | 11 | 0 | 0 | 0 | AES-256-GCM, migration, interruption, tampering, concurrency, KVKK deletion |
| `com.uyanik.app.VoiceUxAndAccessibilityTest` | **5** | 0 | 0 | 0 | **Increment 3:** False-GREEN guard, ASR failure/cancel/retry, valid 3-tier classification, Turkish copy |
| `com.uyanik.app.WordPieceTokenizerTest` | 3 | 0 | 0 | 0 | Turkish WordPiece tokenization |
| **Total** | **64** | **0** | **0** | **0** | **100% Pass** |

---

## 3. Emulator Visual & Accessibility Verification Evidence

Screenshots captured from `emulator-5554` (Android 15 `x86_64`) and visually inspected:
- `scratch/inc3_main_100.png` (100% font scale): Protect shield (`Koruma Açık`), Trusted Contact card, `"Biri Aradı / Şüphelendim"` primary button, and persistent labeled bottom navigation (`Koruma`, `Asistan`, `Aile`) render with high contrast and zero overlap.
- `scratch/inc3_main_200.png` (initial 200% font scale): Caught a real layout regression where the `"ÇEVRİMDIŞI"` pill wrapped vertically one character per line.
- `scratch/inc3_main_200_fixed.png` (post-fix 200% font scale): Verified `"ÇEVRİMDIŞI"` renders cleanly on a single line, `"Uyanık / Telefon Koruma Asistanı"` wraps gracefully on the left, `"Koruma Açık"` card has zero clipping, and bottom navigation labels remain readable.
