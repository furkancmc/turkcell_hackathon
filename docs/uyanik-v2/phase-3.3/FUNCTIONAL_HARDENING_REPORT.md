# Uyanık V2 — Phase 3.3 Functional Hardening Report

**Date:** 2026-12-17  

---

## Defects Resolved (7/7)

| ID | File(s) Modified | Change Summary | Verification |
|---|---|---|---|
| **DEF-3.3-01** | `MainActivity.kt`, `ProtectPrototypeApp.kt`, `AcademyScreen.kt` | Added layered `androidx.activity.compose.BackHandler` across Settings, SMS/URL sub-screens (clearing `activeSharedSms`), secondary tabs (`→ Koruma`), Academy Category/Lesson, and `AcademyLessonView` (`speakJob?.cancel()`). | Unit static guard + Emulator E2E (`Settings→Home`, `SMS→Home`, `Lesson→Category→Academy Home→Koruma` all `True`). |
| **DEF-3.3-02** | `SharedResultComponents.kt`, `AcademyScreen.kt` | Added deterministic `String.toTurkishUpper()` (`Locale.forLanguageTag("tr-TR")`) and replaced both locale-free `.uppercase()` calls. | `Phase33HardeningTest.turkishUppercaseIsDeterministicUnderEnUsLocale` + E2E (`TEKNİK BELİRTİ`, `İNTERNET GÜVENLİĞİ`). |
| **DEF-3.3-03** | `ProtectPrototypeApp.kt` | Wrapped `"Temizle"` in `Box` with `defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)`. | `Phase33HardeningTest` + E2E bounds (`w=168px, h=126px` at 420 dpi = `48 dp`). |
| **DEF-3.3-04** | `SettingsPrivacyScreen.kt` | Replaced `if (tracker.safeHashCount > 0 \|\| localRefresh > 0)` with `val safeHashCount = remember(localRefresh) { tracker.safeHashCount }; if (safeHashCount > 0)` and added `localRefresh++` after `LocalDataCleaner.deleteAllPersonalData`. | `Phase33HardeningTest` + E2E (`Safe-hash (0) hidden: True`). |
| **DEF-3.3-05** | `AssistantScreen.kt` | Updated `UnsupportedUrlOrSms` guidance to point users to **Koruma → Mesaj Kontrolü / Bağlantı Kontrolü** (`KORUMA SEKMESİNDEN İNCELEYİN`). `AssistantInputPolicy` untouched. | `Phase33HardeningTest` + E2E (`05_assistant_url_guidance.png`). |
| **DEF-3.3-06** | `ProtectPrototypeModels.kt` | Updated `NOT_ANALYZED.supportingText` to *"Henüz incelenmiş bir görüşme, mesaj veya bağlantı bulunmuyor."* | `Phase33HardeningTest.notAnalyzedCopyMentionsAllThreeChannels` + E2E (`01_protect_home.png`). |
| **DEF-3.3-07** | `AssistantScreen.kt` | Capped text input to `2048` UTF-16 code units via `UrlNormalizer.safeTruncate(it, 2048)`. | Compiled cleanly; 116/116 unit tests PASS. |
