# Uyanık V2 — Phase 2.2 Comprehensive Development Gap Analysis

**Date:** 2026-12-16  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Branch:** `feature/uyanik-v2-foundation`  
**Phase Statuses:**
- **Phase 1:** `ACCEPTED & CLOSED`
- **Phase 2.1 (Physical Device Validation):** `IN PROGRESS` *(deferred to final validation cycle — 0 physical devices tested yet)*
- **Phase 2.2:** `IN PROGRESS — ANALYSIS & PLANNING COMPLETE` *(awaiting coordinator review before code edits)*
- **Production Readiness:** **NOT PRODUCTION-READY**

---

## 1. Verified Document Paths & Live Baseline
All Phase 0, Phase 1, and Phase 2.1 reports were verified against the live working tree:
- Phase 0: `docs/uyanik-v2/phase-0/UYANIK_V2_{PHASE_0_TECHNICAL_AUDIT,ARCHITECTURE_MAP,SECURITY_ASSESSMENT,QA_BASELINE,EVREN_MODEL_REVIEWS,TECHNICAL_ROADMAP}.md`
- Phase 1: `docs/uyanik-v2/PHASE_1_{IMPLEMENTATION_REPORT,SECURITY_REMEDIATION,TEST_RESULTS,EVREN_REVIEWS,ARCHITECTURE_DECISIONS,FINAL_VERIFICATION,CLOSURE}.md`, `CALL_SCREENING_ROLE_FIX_REPORT.md`, `SHERPA_NATIVE_CRASH_INVESTIGATION.md`
- Phase 2.1: `docs/uyanik-v2/phase-2.1/PHASE_2_1_{BASELINE_VERIFICATION,DEVICE_INVENTORY,PERFORMANCE_RESULTS,BATTERY_AND_MEMORY_RESULTS,FUNCTIONAL_VALIDATION,EVREN_REVIEWS,BLOCKERS_AND_RECOMMENDATIONS}.md`
- Live Automated Tests: Android `45/45` passed (`testDebugUnitTest`); Python `43 passed, 2 skipped, 0 failed` (`.venv` `pytest`), including 200 text + 64 decision parity vectors. Zero prohibited permissions.

---

## 2. Ten-Point Gap Inventory (Verified Against Source Code)

### 2.1 Completed Capabilities (Verified)
- 3-layer offline call-protection core (`UyanikScreeningService` with `BIND_SCREENING_SERVICE`, `CallStateMachine` + `CallTracker` + `CallStateReceiver` + `OngoingCallGuardReceiver`, `QuestionActivity` + `QuestionViewModel` + `VoiceSessionCoordinator`, `AlertScreens` WCAG AAA palette).
- File-backed singleton `ClassifierRuntime` (no 118 MB JVM `ByteArray`), off-Main-Thread `MicRecognizerRuntime`, strict TTS/mic mutual exclusion, `SEC-H1..H4` high-severity remediations, Android 15 `CALL_SCREENING` role eligibility, native `x86_64` debug ABI + `onnxruntime-android:1.22.0` 16 KB ELF alignment, and 200-vector Python/Kotlin parity.

### 2.2 Incomplete Capabilities
- **No in-app KVKK Privacy Notice ("Aydınlatma Metni") or "Delete All Local Data" control** (`MainActivity.kt` has only "Güvenli numara listesini sıfırla", not full local-data erasure or privacy onboarding).
- **No release-build R8 minification or App Bundle (AAB) per-ABI packaging** (`release { isMinifyEnabled = false }` in `android/app/build.gradle.kts:24`).
- **No `onTrimMemory()` / non-simultaneous ML residency management** (`ClassifierRuntime.shared` and `MicRecognizerRuntime.shared` both stay resident indefinitely after a voice session).
- **No ML probability calibration (ECE / Brier / Temperature Scaling)** or OOD rejection evaluation in `eval/`.
- **No physical Android device validation** (Phase 2.1 `IN PROGRESS`: 0 physical Samsung/Xiaomi/Pixel phones tested).
- **No real 65+ elderly Turkish voice dataset** (100% synthetic audio/text evaluation).
- **SMS & URL protection:** Intentionally separate capability — current `clf4` call classifier fails on Turkish SMS phishing (`max_p = 0.026`, `yesil`) and must NOT be reused for SMS without its own dataset & model.

### 2.3 Known Bugs & Edge-Case Defects
- **Combined Singleton Residency Memory Breach (`[BLK-P21-2]`):** Verified on `emulator-5554` — after 1 voice session, `MicRecognizerRuntime.shared` (~170 MB) + `ClassifierRuntime.shared` (~202 MB) sit resident together at **Total PSS `431.6 MB`, VmRSS `565.2 MB`** (exceeding `< 400 MB` ASR RSS target and risking LMK eviction on 3–4 GB phones).
- **Asset Cache Staleness Edge Case (`ClassifierRuntime.kt:85`):** `ensureModelFile()` checks only file byte length (`target.length() == expectedLen`); a future model update of identical byte length would reuse a stale cached file.
- **No `MainActivity` ViewModel:** `MainActivity.kt:58` still uses `var refresh by mutableIntStateOf(0)` recreating `CallTracker(this)` on recomposition.

### 2.4 Open Security & Privacy Weaknesses
- **`SEC-M1` (Open):** `uyanik_yakin.xml` (`TrustedContactStore.kt`) stores trusted contact PII (`yakin_ad`, `yakin_tel`) in plaintext `SharedPreferences`. While cloud backup & D2D transfer are excluded (`allowBackup=false`, `data_extraction_rules.xml`, `backup_rules.xml`), encrypting at rest with native `AndroidKeyStore` AES-256-GCM remains open.
- **`SEC-M4` (Open):** `release { isMinifyEnabled = false }` exposes unobfuscated symbols in release builds.
- **`SEC-KEY-INV` (Open Test Gap):** `SecureCallerHasher` fails closed (`null`) on Keystore error, but lacks explicit `KeyPermanentlyInvalidatedException` key-recovery policy and unit tests for key invalidation & mid-migration crash recovery.
- **No automated logcat PII-leakage guard** in debug tests (flagged by Qwen).
- **Commercial License Risk (`seda-v0.2`):** `seda-v0.2` (`atasoglu/seda-v0.2`) is **CC-BY-SA-4.0** (share-alike). Commercial distribution requires either compliance with CC-BY-SA-4.0 for model files or validated migration to an Apache-2.0 ASR model (`seda-v0.1` or custom fine-tune) — requires coordinator approval before any model swap.

### 2.5 ML Model Limitations (Workstream B)
- **100% Synthetic Data:** Zero real 65+ Turkish speech or real fraud call transcripts evaluated.
- **Weak Signal Recall (`sifre_bilgi_talebi`):** Recall `0.583` (`test_model` ASR) and `0.638` (`test` ASR) at threshold `0.75` — misses ~36–42% of password/OTP scams.
- **Low Precision (`kurye_teslim`):** Precision `0.391` on `test_model` ASR at threshold `0.15` — excessive false alarms.
- **Evasive Speech (`"yarım ağız"`) Collapse:** Red Recall drops to `0.286` (`test_model` clean, `n=22`) and `0.667` (`test` ASR, `n=42`).
- **Missing Calibration & OOD Metrics:** No ECE, no Brier score, no reliability curves, no OOD non-Turkish/gibberish rejection tests.
- **Model Size:** `clf4` fp32 is `118.2 MB` (dynamic `int8` failed with `-12.9` F1; `fp16` ~59 MB not yet benchmarked).

### 2.6 Turkish ASR & Voice Assistant Limitations (Workstream C)
- Low emulator RTF (`0.056`) proves CPU speed on host x86_64, **not** Turkish speech recognition accuracy for 65+ elderly voices (slow speech, hesitations, dialects, dentures/tremor, TV/street noise).
- Endpointing thresholds (`MicRecognizer.kt:38-42`: `rule1=3.0s`, `rule2=2.0s`, `rule3=25.0s`) are untested with real elderly pauses; if an elderly user pauses >2.0s mid-sentence, ASR may cut off prematurely.
- Silence/empty transcript currently returns `Alert.GREEN` (`"Şüpheli bir işaret görmedim"`) — potentially misleading if the microphone failed to hear the user at all instead of saying *"Sizi duyamadım, tekrar anlatır mısınız?"*.

### 2.7 Memory & Lifecycle Issues (Workstream A)
- Simultaneous residency of `MicRecognizerRuntime` + `ClassifierRuntime` (`565.2 MB` VmRSS) without `ModelSlot` (LRU=1) or `onTrimMemory()` eviction.
- No `Application` class implementing `onTrimMemory(level)` to release idle native ML sessions when backgrounded.

### 2.8 UX & Accessibility Deficiencies (Workstream F)
- Empty/inaudible ASR result (`heard.isBlank()`) goes to `GREEN` (`"SORUN GÖRÜNMÜYOR"`) instead of a gentle `"Sizi duyamadım — Tekrar Dene"` prompt! (High elderly-safety UX gap!)
- No Compose UI / TalkBack semantics audit (`contentDescription` on emoji icons `"🎤"`, `"🔊"`, `"✓"`, `"!"`) or 1.5x–2.0x system font-scale overflow tests.
- No onboarding KVKK privacy summary or one-tap "Tüm Yerel Verileri Sil" button in Settings.
- `UyanikScreeningService` lacks a localized `android:label` for Android 14/15 `RoleManager` consent dialog (flagged by Qwen in Phase 1).

### 2.9 Missing Automated Tests
- No `KeyPermanentlyInvalidatedException` / mid-migration crash-recovery tests for `SecureCallerHasher` / `CallTracker`.
- No `TrustedContactStore` AES-256-GCM encryption + plaintext-to-encrypted migration tests.
- No `ModelSlot` / `onTrimMemory()` memory-lifecycle eviction tests.
- No Compose UI tests (font scaling, empty-speech recovery, lock-screen UI state).
- No Python ML calibration (`ECE`, `Brier`) or OOD evaluation scripts/tests.

### 2.10 Production Readiness Blockers (Summary)
1. **[P0 — Deferred Phase 2.1]** Zero physical Android device validation (Samsung, Xiaomi, Pixel).
2. **[P0 — Phase 2.2 Inc 1]** Combined `565.2 MB` VmRSS exceeds `< 400 MB` budget on 3–4 GB devices.
3. **[P0 — Phase 2.2 Inc 2]** Plaintext `uyanik_yakin.xml` PII storage (`SEC-M1`) & Keystore invalidation recovery tests.
4. **[P1 — Phase 2.2 Inc 3]** Empty/inaudible speech returning `GREEN` ("no problem") instead of "couldn't hear you" + TalkBack/font-scale accessibility gaps.
5. **[P1 — Phase 2.2 Inc 4]** Uncalibrated ML thresholds (missing ECE/Brier, weak `sifre_bilgi_talebi` recall, low `kurye_teslim` precision) & zero real 65+ voice data.
6. **[P1 — Phase 2.2 Inc 5]** Release APK size (`288 MB`, `isMinifyEnabled=false`, no `fp16`/AAB split) & `seda-v0.2` (`CC-BY-SA-4.0`) commercial license decision.
