# Uyanık V2 — Phase 2.1 Physical ARM64 Device Test Plan

**Date:** 2026-12-17  
**Phase Status:** **IN PROGRESS** — **PHYSICAL DEVICE VALIDATION DEFERRED**  
**Target Devices:** Real physical `arm64-v8a` Android devices (Samsung, Xiaomi, Google Pixel; API 29–35).  
**Planned Next Candidate (Not Connected / Not Validated):** Samsung Galaxy Tab A8 (`SM-X207`, Android 14) — **ABI unverified** (must be checked via ADB before assuming `arm64-v8a` vs. `armeabi-v7a`). Because this candidate is a tablet (the user does not currently have an Android phone), cellular telephony and `ROLE_CALL_SCREENING` support must also be verified via ADB/device capabilities before executing Group C.  
**Test Data Policy:** Use **synthetic inputs and identifiable canaries only** (e.g., `PHY_SMS_CANARY_01`, `PHY_URL_CANARY_01`). Never use real financial credentials or private personal SMS.

---

## Pre-Flight (Replace `<SERIAL>` with Physical Device Serial)

```powershell
adb -s <SERIAL> shell getprop ro.kernel.qemu           # must be empty or 0
adb -s <SERIAL> shell getprop ro.product.cpu.abi       # must be arm64-v8a
adb -s <SERIAL> shell getprop ro.product.model
adb -s <SERIAL> shell getprop ro.build.version.release
adb -s <SERIAL> shell getprop ro.build.version.sdk
adb -s <SERIAL> shell getconf PAGESIZE
adb -s <SERIAL> logcat -c
adb -s <SERIAL> install -r -t android\app\build\outputs\apk\debug\app-debug.apk
```

## Matrix A–H

| Group | Test IDs & Procedures | Acceptance Criteria |
|---|---|---|
| **A. Install & Startup** | `A1` Install debug APK; `A2` Launch `MainActivity`; `A3` Navigate all 4 tabs (Koruma, Asistan, Aile, Akademi) + Settings/KVKK. | `Success`, cold start completes without ANR/crash. |
| **B. Native Runtime** | `B1` Open voice assistant (`Çağrı Koruması`), grant `RECORD_AUDIO`, speak Turkish phrase, trigger classification; `B2` Run 5 consecutive sessions; `B3` Check `dumpsys meminfo com.uyanik.app` & `/proc/<pid>/status` (`VmRSS`). | Zero `UnsatisfiedLinkError`/`SIGSEGV`; `ModelSlot` LRU=1 evicts cleanly; `VmRSS < 400 MB`, ASR RTF `< 0.7`, ONNX P95 `< 150 ms`. |
| **C. Call Protection** | `C1` Grant `ROLE_CALL_SCREENING` in Settings; `C2` Place controlled incoming call from unknown test number; `C3` Place call from trusted/contact number; `C4` Test empty/silent speech → `UNKNOWN` (never `GREEN`); `C5` Verify lock-screen `LockScreenGuard`. | Role held; no background call-audio recording; unknown/trusted handled properly; empty ASR → `"Sesinizi anlayamadım"`. |
| **D. SMS Protection** | `D1` Manual paste (`Panodan Yapıştır`); `D2` Benign OTP (`SAFE`), IBAN+urgency (`SUSPICIOUS`), cargo+link (`HIGH_RISK`), `"alo"` (`UNKNOWN`); `D3` Turkish chars (`çğışöü`); `D4` `>4096` chars; `D5` `ACTION_SEND` share from Messages app; `D6` Verify `dumpsys package` has zero SMS perms. | All 4 states accurate; provenance banner on share; no auto-score; zero SMS perms. |
| **E. URL Protection** | `E1` `https://www.turkiye.gov.tr` (`SAFE`); `E2` `https://bit.ly/3xYzAb` (`SUSPICIOUS`); `E3` `https://edevlet-iade.xyz/odeme` (`HIGH_RISK`); `E4` `not-a-valid-url` (`UNKNOWN`, `Protokol: (belirtilmemiş)`); `E5` Cyrillic homograph + `0177.0.0.1`; `E6` Tap displayed URL. | All states accurate; tapping URL never opens browser. |
| **F. Unified Protection** | `F1` Verify 3 entries (`Çağrı Koruması`, `Mesaj Kontrolü`, `Bağlantı Kontrolü`); `F2` SMS → `"Bağlantıyı Ayrıntılı İncele"` → provenance banner, no auto-score; `F3` Check `IndicatorKindTag` (Turkish `SEZGİSEL UYARI` on `tr-TR` locale); `F4` Verify `SON İŞLEMLER (BU OTURUM)` shows host-only (no canary) and `"Temizle"` resets to `Henüz İncelenmedi`. | Provenance preserved; zero PII leakage; Clear works. |
| **G. Accessibility & Lifecycle** | `G1` `100%`, `150%`, `200%` font scales; `G2` TalkBack spoken traversal & live verdict announcement; `G3` Background/foreground, screen lock/unlock, rotation; `G4` Reboot device and verify `TrustedContactStore` Keystore key survives. | Zero clipping/overflow; TalkBack announces verdicts; Keystore survives reboot. |
| **H. Stability & Resources** | `H1` `adb logcat -d -s AndroidRuntime:E` & `DEBUG:E`; `H2` `adb logcat -d | grep -iE 'PHY_SMS_CANARY_01|PHY_URL_CANARY_01'`; `H3` `dumpsys batterystats` over controlled idle window (record exact duration, screen state, battery %); `H4` `dumpsys deviceidle force-idle` Doze alarm delay test. | `0` fatal crashes, `0` SIGSEGV, `0` ANR, `0` canary leaks, idle battery `< 0.5%/hr`, Doze alarm `< 30s` (light) / `< 60s` (deep). |
