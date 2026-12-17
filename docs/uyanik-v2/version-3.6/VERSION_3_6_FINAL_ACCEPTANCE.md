# Version 3.6 — Architecture, Performance & Accessibility Report

**Date:** 2026-12-18  
**Release:** Version 3.6 — Advanced Intelligence & Experience  
**EVREN Verdicts:** Unanimous 4/4 **`APPROVE`** (Gemma, GLM, DeepSeek, Qwen).  
**Acceptance Decision:** **`PASS — COMPLETE & VERIFIED`**

## 1. Key Capabilities Delivered
1. **Responsive Tablet-Ready Layout (`widthIn(max = 720.dp)`):**
   - Added `UyanikMaxContentWidth = 720.dp` and `ResponsiveContentContainer` in `SharedResultComponents.kt` using `Box(fillMaxSize, TopCenter) { Box(widthIn(max = 720.dp).fillMaxSize()) }`.
   - Applied to `ProtectPrototypeScreen` (Protect, SMS, URL, Assistant, Family, Academy) and `SettingsPrivacyScreen` (`MainActivity.kt`). Compact phones remain edge-to-edge; tablets (e.g. Samsung Galaxy Tab A8) and landscape layouts frame cleanly centered on `WarmCream`.
2. **Offline-First Visibility & Low-RAM Memory Hygiene:**
   - Added `OfflineStatusPill` (*"Çevrimdışı cihaz içi koruma • İnternet izni yok"*) on `ProtectHomeContent`.
   - Added `isReleasingModel`-guarded `"Bellekteki Modeli Serbest Bırak"` (`48dp` `TextButton`) in `AssistantScreen` calling `LocalAiEngine.shared.releaseIdle()` (acquires `slotMutex`, never interrupting active inference) when a native model is resident — tailored for 3 GB RAM devices.
3. **Academy Discovery & Continuity:**
   - Added completed category count (`Kategori: X/5`) to `AcademyHomeView`'s `ÖĞRENME İLERLEMENİZ` strip and a calm completion note inside `AcademyCategoryView` when all lessons in a category are completed (zero hidden profiling, zero expertise scores).
4. **Compose Recomposition & Allocation Polish:**
   - Memoized `AcademyRecommendationEngine.lessonIdForIndicators(...)` inside `remember(unified)` in `ProtectionHandoffBar`.
   - Preserved `ModelSlot` LRU=1 residency and zero simultaneous native ASR/classifier loading.
5. **Automated Regression (`Version36ExperienceTest.kt`, +3 tests):**
   - Verifies `UyanikMaxContentWidth == 720.dp` and wrapper usage, `remember(unified)` memoization, `releaseIdle()` button presence, and zero prohibited permissions in `AndroidManifest.xml`.
6. **Future Architecture Note (Generative AI):**
   - Uyanık currently runs only deterministic rules + local `SEDA` ASR + local `clf4` multi-label BERT ONNX. Any future on-device generative LLM capability is deferred as a separate architectural and memory-budget milestone and is **not** simulated or claimed here.

## 2. Release-Build Finding Discovered During V3.6→V4.0 Verification
- Running `assembleRelease` triggered `:app:lintVitalRelease`, which surfaced 2 pre-existing fatal errors in `android/app/src/main/res/xml/data_extraction_rules.xml` (`domain="no_backup"` is not a valid XML enum value; Android already excludes `getNoBackupFilesDir()` automatically). Fixed minimally by removing the two invalid lines while retaining `<exclude domain="sharedpref" path="." />` and `android:allowBackup="false"`.
