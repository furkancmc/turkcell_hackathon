# Uyanık V2 — Current Architecture Discovery (Phase 3.4 Baseline)

**Date:** 2026-12-17  
**Baseline:** `116/116` Android unit tests PASS, `assembleDebug` PASS, Phase 3.3 `COMPLETE & VERIFIED` on `emulator-5554` (`Pixel_6`, Android 15 / SDK 35, `x86_64`, 16 KB).

---

## 1. Source Tree & Package Inventory (`com.uyanik.app`, 47 `.kt` files)

| Package | Files | Key Interfaces / Ownership | Protected? |
|---|---|---|---|
| Root | `MainActivity.kt`, `UyanikApplication.kt` | Single-activity (`singleTop`), `showSettings`, `sharedSmsText`/`sharedSmsNonce`, `BackHandler`, `onTrimMemory` → `LocalAiEngine.shared.releaseIdleAsync()` | `UyanikApplication` untouched |
| `call/` | `CallPolicy`, `CallStateMachine`, `CallStateReceiver`, `CallTracker`, `OngoingCallGuardReceiver`, `SecureCallerHasher`, `UyanikScreeningService` | `BIND_SCREENING_SERVICE`, HMAC-SHA256 caller hashing (`uyanik_calls` prefs + Keystore `uyanik_caller_hmac_v1`), monotonic timers | **YES** |
| `ml/` | `ModelSlot` (`LocalAiEngine`), `ClassifierRuntime`, `SignalClassifier`, `WordPieceTokenizer`, `Decision` | LRU=1 `ModelSlot` between `seda-v0.2` ASR and `clf4` ONNX FP32 (6-signal multi-label BERT). **NOT a generative LLM.** `runClassifier` returns `Pair<Set<String>, Map<String, Float>>`. | **YES** |
| `speech/` | `MicRecognizer`, `SpeechTts` | Sherpa-ONNX streaming ASR + Android TTS singleton | **YES** |
| `notify/` | `FamilyMessage`, `FamilyNotifier` (`IntentFamilyNotifier`), `LocalDataCleaner`, `SecurePrefsCipher`, `TrustedContactStore` | AES-256-GCM encrypted trusted contact (`uyanik_yakin` prefs + Keystore `uyanik_contact_aes_v1`), `ACTION_SENDTO` + `smsto:` (zero `SEND_SMS`), `LocalDataCleaner.deleteAllPersonalData` | **YES** |
| `sms/` | `SmsModels`, `SmsAnalyzer` | Zero-permission offline Turkish smishing pipeline (isolated from `clf4`), pre/post-NFKC 4096-char cap, GSM-7 folding | Independent engine |
| `url/` | `UrlModels`, `UrlNormalizer`, `DomainAnalyzer`, `UrlRiskScorer`, `UrlAnalyzer` | Zero-permission offline URL engine (2048-char cap, IDN/Punycode, homograph, octal/hex/dec/IPv4/IPv6, `analyzeExtracted(ExtractedUrl)` bridge) | Independent engine |
| `protection/` | `UnifiedProtectionModels`, `UnifiedProtectionMapper` | Orchestration layer: `UnifiedProtectionResult`, `IndicatorKind`, `ProtectionProvenance`, `RecentProtectionEvent` (max 10, transient), `ProtectionRoute`, highest-severity `aggregateStatus` | Orchestration |
| `ui/` | `UyanikTheme`, `AlertScreens`, `QuestionActivity`, `QuestionViewModel` | Sakin Güven tokens; `QuestionActivity` (`exported=false`, `showWhenLocked=true`) | `QuestionActivity` (minimal `ActivityResult` candidate) |
| `ui/prototype/` | `ProtectPrototypeApp`, `ProtectComponents`, `ProtectPrototypeModels`, `SharedResultComponents`, `SmsProtectionScreen`, `UrlProtectionScreen`, `AssistantScreen`, `FamilyScreen`, `AcademyScreen`, `AcademyModels`, `AcademyProgressStore`, `SettingsPrivacyScreen`, `UyanikIcons` | All 5 product areas, 4-tab `Crossfade` scaffold, `BackHandler` hierarchy, `toTurkishUpper()` | Active UI layer |

## 2. Actual Interfaces & Data-Flow Gaps Discovered

1. **`LocalAiEngine` is a classifier, not a generative LLM:** `AssistantScreen.kt:209` calls `LocalAiEngine.shared.runClassifier(context, cleaned)` → `Decision.decide(signals)`. In its `catch (_: Exception)` block (lines 212–219), it currently emits a **misleading `"YEREL ÖNİZLEME"`** tag instead of an honest error/retry state.
2. **`QuestionActivity` → Protect return gap:** `MainActivity.kt` launches `QuestionActivity` with `startActivity(...)` and no `ActivityResult` contract, so completed voice-call alerts never appear in `ProtectPrototypeScreen`'s transient `SON İŞLEMLER (BU OTURUM)` list (even though `UnifiedProtectionMapper.fromCallAlert` already exists).
3. **`AcademyProgressStore` (`uyanik_academy_progress`):** Stores only non-PII `completed_lesson_ids` and `in_progress_lesson_ids` for 7 lessons (`telefon_polis_savci`, `telefon_banka`, `sms_kargo`, `sms_odul`, `banka_iban`, `internet_site`, `gunluk_sifre`) across 5 categories (`TELEFON`, `SMS`, `INTERNET`, `BANKA`, `GUNLUK`). Lacks per-category summary helper and explicit user-triggered `resetProgress()`.
4. **No cross-domain guidance / recommendation layer:** Protect, Assistant, Family, and Academy currently communicate only via raw callbacks (SMS → URL prefill, and `onOpenSettings`). There is no deterministic indicator-to-lesson mapper or reusable `GuidanceOrigin` tag.
5. **Protected component lock-screen observation (read-only note):** `FamilyNotifier.kt:52` displays `contact.name` in `notifyLongUnknownCall` without `VISIBILITY_PRIVATE`. Logged here as a future separate-approval hardening candidate — **do not modify** in Phase 3.4 without explicit approval.
