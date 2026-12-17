# Version 3.5 — Test & Emulator E2E Report

**Date:** 2026-12-18  
**Device:** Pixel 6 AVD (`emulator-5554`, `sdk_gphone16k_x86_64`, Android 15 / SDK 35).  
> **Note:** Emulator is `x86_64`; Phase 2.1 remains **`IN PROGRESS — PHYSICAL DEVICE VALIDATION DEFERRED`**.

## 1. Gradle Automated Regression
- `.\gradlew.bat testDebugUnitTest --rerun-tasks`: **PASS** (**144 / 144 PASS**, `0` fail, `0` err, `0` skip; +4 new tests in `Version35FamilyPrivacyTest`).
- `.\gradlew.bat assembleDebug`: **PASS** (zero new compiler warnings).
- **Bug caught & fixed during E2E visual inspection:** `familyHelpFaqReply` previously checked substring `"sil"` before `"paylaş"`, causing `"paylasilir"` to match `"payla[sil]ir"`. Fixed by checking `"paylaş"`/`"paylas"` first and matching whole words (`\b(sil|silmek|...)\b`), plus added regression assertion in `Version35FamilyPrivacyTest`.

## 2. Pixel 6 Android 15 Emulator E2E
| Check | Result | Screenshot |
|---|---|---|
| Family empty state | **PASS** | `01_family_empty.png` |
| `NASIL ÇALIŞIR VE GİZLİLİK` & lock-screen privacy note | **PASS** | `02_family_privacy_card.png` |
| Add trusted contact form (`Mehmet Yilmaz`, `05321234567`) | **PASS** | `03_family_add_contact_form.png` |
| Two-step confirmation (`Devam Et` → `Onayla ve Kaydet`) + AES-256-GCM saved banner + masked phone `+90 532 ••• 45 67` | **PASS** | `04_family_contact_saved.png` |
| `Yardım İste` → select contact → `PAYLAŞILACAK ÖZET MESAJ` preview dialog & `"Ham SMS içeriği, bağlantılar ve konum bilgisi paylaşılmaz."` | **PASS** | `05_family_help_confirm_preview.png` |
| Assistant Family FAQ (`AİLE VE GİZLİLİK REHBERİ`, zero contact name/phone leakage) | **PASS** | `06_assistant_family_faq.png` |
| `com.uyanik.app` fatal crashes (`APP_FATAL_COUNT`) | **0** | — |
