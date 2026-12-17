# Version 3.4 — Test & Emulator E2E Report

**Date:** 2026-12-18  
**Device:** Pixel 6 AVD (`emulator-5554`, `sdk_gphone16k_x86_64`, Android 15 / SDK 35, 16 KB page-size).  
> **Note:** Emulator is `x86_64`; Phase 2.1 remains **`IN PROGRESS — PHYSICAL DEVICE VALIDATION DEFERRED`**.

## 1. Gradle Automated Regression
- `.\gradlew.bat testDebugUnitTest --rerun-tasks`: **PASS** (`TEST_EXIT=0`, 1m 0s, **140 / 140 PASS**, `0` fail, `0` err, `0` skip; up from `132 / 132` baseline, +8 new tests in `Version34IntegrationTest`).
- `.\gradlew.bat assembleDebug`: **PASS** (`BUILD_EXIT=0`, 14s, zero new compiler warnings).

## 2. Pixel 6 Android 15 Emulator E2E
| Check | Result | Screenshot |
|---|---|---|
| Clean install & launch | **PASS** | — |
| Protect home initial guidance (`GÜVENLİK REHBERLİĞİ`, `GENEL EĞİTİM REHBERİ`) | **PASS** | `01_protect_home_guidance_empty.png` |
| `ACTION_SEND` SMS share (`V34_CANARY_9988`, `?tok=4455`) → `Mesajı İncele` → `SONRAKİ ADIMLAR (GİZLİLİK KORUMALI)` | **PASS** | `02_sms_result_with_handoff_bar.png` |
| Handoff SMS → Assistant (`KORUMA SONUCU AÇIKLAMASI`, non-generative disclosure, **zero** canary & query token in UI) | **PASS** | `03_assistant_structured_explanation.png` |
| Handoff Assistant → Academy (`Sahte Kargo Mesajları`) | **PASS** | `04_academy_lesson_from_handoff.png` |
| `font_scale` `1.5` Activity recreation: tab & lesson (`Sahte Kargo Mesajları`) persisted; transient session events intentionally cleared | **PASS** | `05_academy_persisted_after_font_scale_150.png` |
| Protect home updated guidance (`DETERMİNİSTİK KURAL SONUCU`) | **PASS** | `06_protect_home_guidance_updated.png` |
| Handoff Protect → Family (`Yönlendirme: Mesaj Kontrolü`, `CANARY_IN_FAMILY=False`) | **PASS** | `07_family_screen_handoff_banner.png` |
| `com.uyanik.app` fatal crashes (`APP_FATAL_COUNT`) | **0** | — |
| Canary in `logcat` (`CANARY_IN_LOGCAT`) | **False** | — |

All 7 screenshots under `docs/uyanik-v2/version-3.4/screenshots/` were visually inspected.
