# Uyanık V2 — Phase 3.3 Initial Application Audit

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Emulator Verified Online:** `emulator-5554` (`Pixel_6` AVD, Android 15, SDK 35, `x86_64`, 16 KB page size).  
**Phase 2.1 Status:** `IN PROGRESS — PHYSICAL DEVICE VALIDATION DEFERRED` *(emulator results are never presented as physical ARM64 validation)*.  
**Baseline:** `112/112` Android unit tests PASS, `assembleDebug` PASS.

---

## 1. Component & Navigation Inventory

| Area | Primary Files | State / Store | Routing |
|---|---|---|---|
| **Host** | `MainActivity.kt` | `showSettings`, `sharedSmsText`, `sharedSmsNonce`, `refresh` | Single-activity (`singleTop`), toggles `ProtectPrototypeScreen` vs. `SettingsPrivacyScreen` |
| **Protect** | `ProtectPrototypeApp.kt`, `ProtectComponents.kt`, `ProtectPrototypeModels.kt`, `SharedResultComponents.kt`, `SmsProtectionScreen.kt`, `UrlProtectionScreen.kt` | `ProtectionRoute` (`Home`, `Sms`, `Url`), transient `recentEvents` (max 10) | 4-tab `Scaffold` (`Koruma`, `Asistan`, `Aile`, `Akademi`); 3 entry points (`Çağrı Koruması`, `Mesaj Kontrolü`, `Bağlantı Kontrolü`) + `Yardım İstiyorum`; SMS→URL handoff |
| **Assistant** | `AssistantScreen.kt`, `QuestionActivity.kt` | `AssistantInputPolicy`, transient `messages`, `LocalAiEngine.shared` | Voice button launches `QuestionActivity`; text mode runs local `clf4` with `VoiceInputGuard` |
| **Family** | `FamilyScreen.kt`, `TrustedContactStore.kt` *(protected)*, `IntentFamilyNotifier` *(protected)* | AES-256-GCM encrypted `TrustedContactStore`, dialogs for add/edit/delete/help | `Aile` tab; `ACTION_SENDTO` + `smsto:` on explicit confirmation |
| **Academy** | `AcademyScreen.kt`, `AcademyModels.kt`, `AcademyProgressStore.kt`, `SpeechTts` *(protected)* | `AcademyRoute` (`Home`, `Category`, `Lesson`), local non-PII `AcademyProgressStore` | `Akademi` tab; 5 categories, 7 offline lessons, segmented TTS playback, quizzes |
| **Settings & KVKK** | `SettingsPrivacyScreen.kt`, `CallTracker` *(protected)*, `LocalDataCleaner` *(protected)* | `contactLoad`, `deleteDialog`, `privacyBanner`, `localRefresh` | Opened via `Ayarlar` on Protect/Family; permissions, `ROLE_CALL_SCREENING`, Keystore recovery, KVKK deletion |

---

## 2. Prioritized Evidence-Based Defects Found

| ID | Severity | Area | File & Line | Defect Description |
|---|---|---|---|---|
| **DEF-3.3-01** | **High** | Navigation (All 5 areas) | `MainActivity.kt`, `ProtectPrototypeApp.kt`, `AcademyScreen.kt` | **Zero `BackHandler` calls in the entire app.** Pressing the Android system Back button/gesture on `SmsProtectionScreen`, `UrlProtectionScreen`, `SettingsPrivacyScreen`, `AcademyScreen` (`Category`/`Lesson`), or non-`Koruma` tabs exits the app abruptly instead of navigating up/back. |
| **DEF-3.3-02** | **Medium** | Protect & Academy (TR Localization) | `SharedResultComponents.kt:50`, `AcademyScreen.kt:602` | `uppercase()` called without Turkish locale (`tr-TR`), rendering dotted `i` as dotless `I` (`SEZGISEL UYARI`, `TEKNIK BELIRTI`, `INTERNET GÜVENLIĞI`) on `en-US` system locales. |
| **DEF-3.3-03** | **Medium** | Protect (Accessibility) | `ProtectPrototypeApp.kt:416` | `"Temizle"` action in `SON İŞLEMLER (BU OTURUM)` is a bare `Text` with `6.dp × 4.dp` padding, below the mandatory `48 × 48 dp` minimum touch target for 65+ users. |
| **DEF-3.3-04** | **Medium** | Settings & KVKK | `SettingsPrivacyScreen.kt:201, 403` | Safe-hash reset button uses `if (tracker.safeHashCount > 0 || localRefresh > 0)`, keeping `"Güvenli numara listesini sıfırla (0)"` permanently visible after clearing; also `localRefresh` is not incremented after `LocalDataCleaner.deleteAllPersonalData`. |
| **DEF-3.3-05** | **Low-Med** | Assistant (UX Copy) | `AssistantScreen.kt:180-182` | `UnsupportedUrlOrSms` reply still says URL/SMS inspection is unsupported in this version instead of directing the user to **Koruma → Mesaj Kontrolü / Bağlantı Kontrolü**. |
| **DEF-3.3-06** | **Low** | Protect (UX Copy) | `ProtectPrototypeModels.kt:38` | `NOT_ANALYZED.supportingText` says *"Henüz incelenmiş bir görüşme veya mesaj bulunmuyor."* and omits *"bağlantı"*. |

### Security & Static Audit Check
- Zero `android.util.Log` calls in `ui/prototype/*.kt` (only doc comments in `SmsProtectionScreen.kt` / `UrlProtectionScreen.kt`).
- Zero emoji icons, AI sparkles, robot imagery, or unnecessary gradients in `ui/prototype/*.kt`.
- All protected components (`TrustedContactStore`, `SecurePrefsCipher`, `LocalDataCleaner`, `CallTracker`, `UyanikScreeningService`, `FamilyNotifier`, `SpeechTts`, ONNX models, `clf4`) remain completely intact and unmodified.
