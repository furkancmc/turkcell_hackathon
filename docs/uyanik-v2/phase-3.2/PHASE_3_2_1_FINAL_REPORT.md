# Uyanık V2 — Phase 3.2.1 Final Report
## SMS Protection (Independent, Zero-Permission, Offline-First)

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Status:** **`PHASE 3.2.1 = COMPLETE & VERIFIED`** (no commits, pushes, or deployments; Phase 3.2.2 URL Protection and Phase 3.2.3 Unified Protection have **not** been started; Phase 2.1 Physical Device Validation remains **IN PROGRESS**; Phase 3.1 boundaries preserved).

---

## 1. Executive Summary

Phase 3.2.1 adds independent, offline, zero-permission SMS Protection to Uyanık V2 without modifying `clf4`, ONNX Runtime, Sherpa-ONNX, `ModelSlot`, `TrustedContactStore`, `SecurePrefsCipher`, `LocalDataCleaner`, or any Android permissions.

- **Pre-implementation EVREN gate:** All 4 specialists consulted (**Gemma: APPROVE**, **DeepSeek: CONDITIONAL**, **GLM: APPROVE**, **Qwen: CONDITIONAL**); every condition is implemented and tested.
- **Documentation package:** All 10 research, architecture, and 3.2.1 design documents created under `docs/uyanik-v2/phase-3.2/`.
- **Build & tests:** `89/89` Android unit tests passed (`+15` new `SmsProtectionTest`, `ManifestSecurityTest` `3/3`, `ParityGoldenTest` `1/1`, `0` failures, `0` skipped); `assembleDebug` exited `0` (verified before and after Emulator E2E).
- **Emulator E2E verification:** Completed on `emulator-5554` (`Pixel_6`, Android 15 / SDK 35, `x86_64`, 16 KB page size). `app-debug.apk` installed cleanly (`Success`). All SMS states, `ACTION_SEND` (`onCreate`, `onNewIntent`, `singleTop`, stale replay, empty, `>4096` cap), manual paste, non-clickable URL & HTTPS warning, `100%`/`150%`/`200%` font scales, logcat canary/crash checks, and runtime permissions passed. **12 screenshots** captured and visually inspected under `docs/uyanik-v2/phase-3.2/screenshots/sms-protection/`.

---

## 2. Exact Commands & Verification Results

### Android Unit Tests & Debug Build
```powershell
Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android
.\gradlew.bat testDebugUnitTest --rerun-tasks
.\gradlew.bat assembleDebug
```
- **Run 1 (`testDebugUnitTest --rerun-tasks`):** `TEST_EXIT=1` — `88/89` passed; `SmsProtectionTest > detectsCargoHgsEdevletBankPrizeAndIbanSmishing` failed at line 167 because the cargo-fee + `bit.ly` shortener case scored `40` (`SUSPICIOUS`) instead of `>= 50` (`HIGH_RISK`).
- **Fix applied:** Added a `+15` URL-with-lure synergy bonus in `SmsAnalyzer.analyze` whenever `hasSuspiciousUrl && content.reasons.isNotEmpty()`, keeping benign messages and standalone URLs unaffected.
- **Run 2 (`testDebugUnitTest --rerun-tasks` + `assembleDebug`):**
  - `TEST_EXIT=0` (50s) — **89/89 passed, 0 failures, 0 errors, 0 skipped**
  - `BUILD_EXIT=0` (8s) — `assembleDebug` succeeded.
- **Run 3 — Final Post-E2E Regression (`testDebugUnitTest --rerun-tasks` + `assembleDebug`):**
  - `TEST_EXIT=0` (1m 5s, 26 tasks executed) — **89/89 passed, 0 failures, 0 errors, 0 skipped**
  - `BUILD_EXIT=0` (1s, 35 tasks up-to-date) — `assembleDebug` succeeded.

### Per-Suite JUnit Results
| Test Suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| `com.uyanik.app.AcademyLogicTest` | 2 | 0 | 0 | 0 |
| `com.uyanik.app.AssistantInputPolicyTest` | 4 | 0 | 0 | 0 |
| `com.uyanik.app.BenchUtilTest` | 3 | 0 | 0 | 0 |
| `com.uyanik.app.CallPolicyTest` | 6 | 0 | 0 | 0 |
| `com.uyanik.app.CallStateMachineTest` | 5 | 0 | 0 | 0 |
| `com.uyanik.app.DecisionTest` | 4 | 0 | 0 | 0 |
| `com.uyanik.app.FamilyMessageTest` | 7 | 0 | 0 | 0 |
| `com.uyanik.app.FamilyScreenLogicTest` | 4 | 0 | 0 | 0 |
| `com.uyanik.app.ManifestSecurityTest` | 3 | 0 | 0 | 0 |
| `com.uyanik.app.ModelSlotTest` | 6 | 0 | 0 | 0 |
| `com.uyanik.app.ParityGoldenTest` | 1 | 0 | 0 | 0 |
| `com.uyanik.app.RuntimeAndFlowTest` | 7 | 0 | 0 | 0 |
| `com.uyanik.app.SecureCallerHasherTest` | 3 | 0 | 0 | 0 |
| **`com.uyanik.app.SmsProtectionTest`** | **15** | **0** | **0** | **0** |
| `com.uyanik.app.TrustedContactStoreTest` | 11 | 0 | 0 | 0 |
| `com.uyanik.app.VoiceUxAndAccessibilityTest` | 5 | 0 | 0 | 0 |
| `com.uyanik.app.WordPieceTokenizerTest` | 3 | 0 | 0 | 0 |
| **TOTAL** | **89** | **0** | **0** | **0** |

### Protected Asset & Static Security Verification
- `git diff --stat -- android/app/src/main/assets outputs models data eval/sonuc/increment4_audit_results.json` → **empty** (0 changes).
- `Select-String` across `com.uyanik.app.sms/*.kt` and `SmsProtectionScreen.kt` for `android.util.Log`, `ClassifierRuntime`, `ModelSlot`, `SignalClassifier`, `SharedPreferences`, `openFileOutput`, `ACTION_VIEW` → **0 code matches** (doc comments only).
- `adb devices -l` → `emulator-5554 device product:sdk_gphone16k_x86_64 model:sdk_gphone16k_x86_64 device:emu64xa16k`.

---

## 2B. Emulator E2E Acceptance Evidence

### Environment & Installation
- **AVD / Serial:** `Pixel_6` (`emulator-5554`)
- **Model:** `sdk_gphone16k_x86_64`
- **Android Version / API:** Android `15` (SDK `35`)
- **Build ID:** `sdk_gphone16k_x86_64-userdebug 15 AE3A.240806.043 12960925 dev-keys`
- **ABI / Page Size:** `x86_64` / `16384` bytes (16 KB)
- **Boot Status:** `sys.boot_completed=1`
- **APK Install:** `adb -s emulator-5554 install -r -t ...\app-debug.apk` → `Performing Streamed Install` / `Success` (`INSTALL_EXIT=0`)
- **Note:** This is **emulator** verification, distinct from Phase 2.1 physical ARM64 device validation (which remains `IN PROGRESS`).

### SMS Screen & UI Validation
| Check | Result | Evidence |
|---|---|---|
| Protect screen opens | **PASS** | `01_protect_home.png` (`Merhaba!`, 4-tab bar) |
| `"Bir Mesaj Geldi"` opens SMS Protection | **PASS** | `02_sms_empty.png` (`UYANIK · MESAJ KORUMASI`) |
| Empty input state | **PASS** | `02_sms_empty.png` (sender/body inputs, paste & analyze buttons, paste-toast note) |
| Manual paste interaction | **PASS** | `07_sms_manual_paste.png` (`Pano testi: Tebrikler çekiliş kazandınız!`, `"Panodaki metin kutuya aktarıldı."`, Android 15 `"Uyanık pasted from your clipboard"` toast, no external-share banner) |
| `SAFE` result | **PASS** | `03_sms_safe.png` (`BİLİNEN TEHDİT YOK`, `Bilinen Bir Tehdit Bulunamadı`, benign OTP reason) |
| `SUSPICIOUS` result | **PASS** | `04_sms_suspicious.png` (`DİKKAT`, `Dikkat Gerektiren İşaretler`, urgency + IBAN) |
| `HIGH_RISK` result | **PASS** | `05_sms_high_risk.png` (`YÜKSEK RİSK`, `Yüksek Riskli Mesaj`, brand lookalike + cargo + urgency) |
| `UNKNOWN` result | **PASS** | `06_sms_unknown.png` (`DEĞERLENDİRİLEMEDİ`, `Değerlendirilemedi`) |
| Extracted URLs non-clickable | **PASS** | `uiautomator dump` showed `clickable=false`; tapping `https://ptt-kargo-ucret.xyz/...` kept `com.uyanik.app/.MainActivity` as top activity (no browser opened) |
| HTTPS warning visible | **PASS** | `05b_sms_high_risk_urls.png` (*"Bağlantının https:// ile başlaması güvenli olduğu anlamına gelmez."*) |
| Turkish text & special characters (`çğışöüÇĞİŞÖÜ`) | **PASS** | Verified in `02`–`11` screenshots and UTF-8 `uiautomator` dumps |
| External-share provenance banner | **PASS** | `08_sms_external_share_banner.png` (*"Bu metin başka bir uygulamadan paylaşıldı. İncelemeden önce kontrol edin."*) |

### `ACTION_SEND` Share Intent Validation
| Check | Result | Evidence |
|---|---|---|
| `text/plain` intent accepted | **PASS** | `am start -a android.intent.action.SEND -c android.intent.category.DEFAULT -t text/plain -n com.uyanik.app/.MainActivity` |
| Cold-start `onCreate` handling | **PASS** | `banner=True`, `auto_scored=False`, `turkish_rendered=True` (`08_sms_external_share_banner.png`) |
| Warm-start `onNewIntent` handling | **PASS** | `warm banner=True`, `warm new text=True`, `warm old result cleared=True` (`09_sms_share_onnewintent.png`) |
| `singleTop` behavior | **PASS** | `dumpsys activity activities` reported `MainActivity` count = `1` (`* Hist #0: ActivityRecord{7b299d0 u0 com.uyanik.app/.MainActivity t53}`) |
| Consumed only once / no stale replay | **PASS** | Returning to Koruma and tapping `"Bir Mesaj Geldi"` manually: `stale_replayed=False`, `banner_replayed=False` |
| Empty shared content handled safely | **PASS** | `empty_share_banner=False`, no crash |
| Long content (`>4096` chars) capped | **PASS** | `5000+` char share with trailing marker: `tail_marker_present=False` |

### Accessibility & Font Scaling
- **`100%` font scale:** Verified across `01`–`09`; zero clipping or horizontal overflow.
- **`150%` font scale:** `10_sms_font_150.png` — zero clipping, zero horizontal overflow, adaptive 2×2 bottom navigation, buttons remain `>= 48dp` tall and reachable.
- **`200%` font scale:** `11_sms_font_200.png` — zero clipping, zero horizontal overflow, provenance banner wraps cleanly, adaptive 2×2 bottom navigation. Restored to `font_scale=1.0` after testing.
- **TalkBack labels & live region:** Verified `content-desc` on navigation controls (`Koruma ekranına dön`, `Koruma ana ekranı`, `Uyanık Asistan ekranı`, `Aile ekranı`, `Akademi ekranı`) and non-clickable verdict `TextView` nodes in `uiautomator dump`. Note: Android's `uiautomator dump` does not emit Compose's `LiveRegionMode.Polite` attribute on child XML nodes; `SmsResultCard`'s merged verdict `Surface` in `SmsProtectionScreen.kt` explicitly configures `semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite; stateDescription = analysis.risk.accessibleStateTr }`.
- **Configuration-change observation:** Changing system `font_scale` while on `SmsProtectionScreen` recreates `MainActivity` and returns to Protect because `showSmsProtection` and raw SMS text intentionally use in-memory `remember` (not `rememberSaveable`) to avoid serializing raw SMS text to disk.

### On-Device Security Verification
- **Zero crashes:** `logcat -d -s AndroidRuntime:E` → `FATAL_CRASH_COUNT=0`.
- **Zero SMS log leakage:** Shared canary token `CANARY_SMS_991` searched via `logcat -d | grep -i CANARY_SMS_991` → empty.
- **Runtime permissions (`dumpsys package com.uyanik.app`):** Only the 5 pre-existing permissions (`POST_NOTIFICATIONS`, `READ_PHONE_STATE`, `USE_FULL_SCREEN_INTENT`, `RECORD_AUDIO`, `READ_CONTACTS`). Zero `SMS`, `INTERNET`, `CALL_LOG`, or `ACCESSIBILITY` permissions.
- **No automatic URL opening:** Verified by tapping the extracted URL and confirming `MainActivity` remained top activity.

### Screenshots Captured (`docs/uyanik-v2/phase-3.2/screenshots/sms-protection/`)
| File | Bytes | Scenario |
|---|---:|---|
| `01_protect_home.png` | 185,573 | Protect home screen (`100%`) |
| `02_sms_empty.png` | 151,424 | SMS Protection empty state |
| `03_sms_safe.png` | 205,642 | `SAFE` verdict (*Bilinen Bir Tehdit Bulunamadı*) |
| `04_sms_suspicious.png` | 206,263 | `SUSPICIOUS` verdict (*Dikkat Gerektiren İşaretler*) |
| `05_sms_high_risk.png` | 229,199 | `HIGH_RISK` verdict (*Yüksek Riskli Mesaj*) |
| `05b_sms_high_risk_urls.png` | 240,609 | Non-clickable extracted URL, Turkish flags & HTTPS warning |
| `06_sms_unknown.png` | 205,863 | `UNKNOWN` verdict (*Değerlendirilemedi*) |
| `07_sms_manual_paste.png` | 158,834 | Manual paste via `"Panodan Yapıştır"` + Android 15 toast |
| `08_sms_external_share_banner.png` | 193,554 | Cold-start `ACTION_SEND` (`onCreate`) + provenance banner |
| `09_sms_share_onnewintent.png` | 163,511 | Warm-start `ACTION_SEND` (`onNewIntent`, `singleTop`) |
| `10_sms_font_150.png` | 157,431 | SMS Protection at `150%` font scale |
| `11_sms_font_200.png` | 204,025 | SMS Protection at `200%` font scale |

---

## 3. Changed & Added File Inventory (Phase 3.2.1)

### Source Code (3 New, 3 Modified)
- **New:** `android/app/src/main/java/com/uyanik/app/sms/SmsModels.kt` — Domain models (`SmsInput`, `SmsRiskLevel`, `SmsReason`, `ExtractedUrl`, `SmsAnalysisResult`).
- **New:** `android/app/src/main/java/com/uyanik/app/sms/SmsAnalyzer.kt` — Pure, stateless, thread-safe pipeline (`SmsNormalizer`, `SmsIntentSanitizer`, `SmsUrlExtractor`, `SmsSenderAnalyzer`, `SmsContentAnalyzer` with GSM-7 Turkish diacritic folding, `SmsAnalyzer`).
- **New:** `android/app/src/main/java/com/uyanik/app/ui/prototype/SmsProtectionScreen.kt` — "Sakin Güven" editorial SMS inspection UI (explicit `"Panodan Yapıştır"` tap, external share provenance banner, `remember`-only transient state, non-clickable URLs with Turkish flag labels & HTTPS caveat, TalkBack semantics, 200% font-scale resilience).
- **Modified:** `android/app/src/main/AndroidManifest.xml` — Added `android:launchMode="singleTop"` and `ACTION_SEND` (`text/plain`) `<intent-filter>` on `MainActivity` (0 new permissions).
- **Modified:** `android/app/src/main/java/com/uyanik/app/MainActivity.kt` — Extracts & sanitizes `EXTRA_TEXT` in both `onCreate` and `onNewIntent`, clears consumed extra, dismisses `SettingsPrivacyScreen` when a new share arrives, passes `sharedSmsText` + `sharedSmsNonce`.
- **Modified:** `android/app/src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt` — Routes `"Bir Mesaj Geldi"` and new shared SMS nonces to `SmsProtectionScreen`; tracks `lastHandledNonce` so returning to Koruma and reopening manually never replays stale shared text.

### Tests (1 New)
- **New:** `android/app/src/test/java/com/uyanik/app/SmsProtectionTest.kt` — 15 unit tests covering NFKC, `Cc`/`Cf`, Turkish lowercase, pre/post-4096 caps, NFKC expansion bomb (`ﷺ`), surrogate-pair-safe truncation, URL indicators, brand lookalike vs. official allowlist, plain email/decimal exclusion, sender analysis, Turkish smishing patterns, `UNKNOWN` guard, benign OTP FP suppression, `ACTION_SEND` sanitizer, 4096-char ReDoS resistance, and 8-thread concurrent determinism.

### Documentation (11 New under `docs/uyanik-v2/phase-3.2/`)
1. `PHASE_3_2_RESEARCH.md`
2. `PHASE_3_2_ARCHITECTURE.md`
3. `PHASE_3_2_ANDROID_COMPATIBILITY.md`
4. `PHASE_3_2_THREAT_MODEL.md`
5. `PHASE_3_2_EVREN_REVIEW.md`
6. `PHASE_3_2_ACCEPTANCE_CRITERIA.md`
7. `SMS_PROTECTION_DESIGN.md`
8. `SMS_THREAT_MODEL.md`
9. `SMS_PRIVACY_REVIEW.md`
10. `SMS_TEST_PLAN.md`
11. `PHASE_3_2_1_FINAL_REPORT.md` (this file)

---

## 4. EVREN Specialist Verdict Summary

| Specialist | Model | Verdict | Key Conditions Addressed |
|---|---|---|---|
| Gemma | `gemma-4-31b` | **APPROVE** | Zero-permission input, `clf4` isolation, NFKC, Punycode/`@`, honest `"Bilinen Bir Tehdit Bulunamadı"` wording. |
| DeepSeek | `deepseek-v4.1-flash` | **CONDITIONAL** | Pre-fill only on `ACTION_SEND` + `onNewIntent`, pre/post-NFKC 4096 cap, ReDoS-safe scanner + tests, zero `Log.*`, no FP on plain official TR alphanumeric senders. |
| GLM | `glm-5.3` | **APPROVE** | Initial call timed out; concise split retries succeeded. Added `"Bu metin başka bir uygulamadan paylaşıldı"` provenance banner. |
| Qwen | `qwen3.8-flash-next` | **CONDITIONAL** | Surrogate-pair-safe truncation, stateless thread-safe analyzer + concurrency test, Turkish paste-toast note, top 5 edge cases covered. |

---

## 5. Remaining Limitations & Open Risks

1. **Phase 2.1 Remains `IN PROGRESS`:** Physical ARM64 device validation (Samsung/Xiaomi/Pixel) is still deferred to the final validation cycle. Emulator E2E completion does not replace physical-device testing.
3. **Rule-Based Coverage Limit:** Offline deterministic rules cannot catch novel, zero-indicator conversational smishing without known cues or links. Communicated transparently via the `limitations` note on every result.
4. **Deferred Scope:** Standalone URL Protection (Phase 3.2.2) and Unified Protection contract/aggregation (Phase 3.2.3) are documented in `PHASE_3_2_ARCHITECTURE.md` and intentionally not yet implemented.
5. **Pre-existing Warnings:** `UyanikApplication.kt:16-17` logs 2 pre-existing `TRIM_MEMORY_RUNNING_LOW`/`CRITICAL` deprecation warnings (outside Phase 3.2.1 scope; untouched).

---

## 6. Learning Summary (Phase 3.2.1)

- **GSM-7 Turkish SMS diacritic stripping:** Real Turkish SMS messages frequently drop `ç/ğ/ı/ö/ş/ü`. Folding Turkish diacritics to ASCII inside `SmsContentAnalyzer` (after deterministic Turkish `I→ı`, `İ→i` lowercasing) avoids fragile duplicate keyword lists and keeps detection uniform across UTF-8 and GSM-7 messages.
- **Surrogate-pair & NFKC expansion safety:** Applying `safeTruncate(4096)` both before and after `Normalizer.Form.NFKC` blocks ligature expansion bombs (e.g., `ﷺ`), and checking `Character.isHighSurrogate` prevents slicing a UTF-16 surrogate pair in half.
- **Single-consumption share nonces:** Tracking `lastHandledNonce` in `ProtectPrototypeScreen` alongside clearing `Intent.EXTRA_TEXT` in `MainActivity` prevents previously shared SMS text from reappearing when the user later navigates back and reopens SMS Protection manually.
