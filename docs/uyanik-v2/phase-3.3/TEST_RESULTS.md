# Uyanık V2 — Phase 3.3 Test Results

**Date:** 2026-12-17  

---

## 1. Android Unit Tests & Build

```powershell
Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android
.\gradlew.bat testDebugUnitTest --rerun-tasks
.\gradlew.bat assembleDebug
```

- **Baseline test count:** `112`
- **New tests:** `+4` (`Phase33HardeningTest`)
- **Final test count:** **`116`** (`0` failures, `0` errors, `0` skipped; `TEST_EXIT=0`, 57s)
- **Debug build:** **`BUILD SUCCESSFUL`** (`BUILD_EXIT=0`, 7s)

| New / Key Suite | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| **`com.uyanik.app.Phase33HardeningTest`** | **4** | **0** | **0** | **0** |
| `com.uyanik.app.UnifiedProtectionTest` | 7 | 0 | 0 | 0 |
| `com.uyanik.app.UrlProtectionTest` | 16 | 0 | 0 | 0 |
| `com.uyanik.app.SmsProtectionTest` | 15 | 0 | 0 | 0 |
| `com.uyanik.app.ManifestSecurityTest` | 3 | 0 | 0 | 0 |
| `com.uyanik.app.ParityGoldenTest` | 1 | 0 | 0 | 0 |
| All other 14 suites | 70 | 0 | 0 | 0 |
| **TOTAL** | **116** | **0** | **0** | **0** |

## 2. Pixel 6 Android 15 Emulator E2E (`emulator-5554`, `x86_64`, 16 KB)

*Note: Emulator verification is distinct from Phase 2.1 physical ARM64 validation (`IN PROGRESS — PHYSICAL DEVICE VALIDATION DEFERRED`).*

- APK install: `Success`
- `NOT_ANALYZED` updated copy (`görüşme, mesaj veya bağlantı`): **PASS**
- `BackHandler` `SMS → Home`: **PASS**
- `BackHandler` `Settings → Home`: **PASS**
- `BackHandler` chain `Academy Lesson → Category → Academy Home → Koruma`: **PASS** (all 3 steps verified)
- `TEKNİK BELİRTİ` (dotted `İ`): **PASS**
- `İNTERNET GÜVENLİĞİ • 3 DAKİKA` (dotted `İ`): **PASS**
- `Temizle` touch target: **`168×126 px`** (`48×48 dp` at 420 dpi) — **PASS**
- Settings safe-hash `(0)` button hidden: **PASS**
- Assistant URL guidance (`KORUMA SEKMESİNDEN İNCELEYİN` + `Mesaj Kontrolü` / `Bağlantı Kontrolü`): **PASS**
- Warm start after Home backgrounding: **PASS**
- `200%` font scale (updated Protect home): **PASS** (zero clipping/overflow, adaptive 2×2 nav)
- `FATAL_CRASH_COUNT`: **`0`**; Logcat canary `P33_CANARY_11`: **empty**

## 3. Visually Inspected Screenshots (`docs/uyanik-v2/phase-3.3/screenshots/`)

1. `01_protect_home.png` — Protect home with updated `NOT_ANALYZED` copy
2. `02_sms_turkish_uppercase_tags.png` — `TEKNİK BELİRTİ` (dotted `İ`)
3. `03_protect_recent_temizle_48dp.png` — Recent events with `48×48 dp` `Temizle`
4. `04_settings_kvkk.png` — Settings & KVKK (safe-hash `(0)` hidden)
5. `05_assistant_url_guidance.png` — Assistant URL reply directing to Koruma tab
6. `06_family_tab.png` — Family tab (masked `+90 532 ••• 00 01`, AES-256-GCM)
7. `07_academy_home.png` — Academy home (`%14`, 5 categories, 7 lessons)
8. `08_academy_lesson_turkish_upper.png` — Academy lesson (`İNTERNET GÜVENLİĞİ • 3 DAKİKA`)
9. `09_protect_font_200.png` — Protect home at `200%` font scale
