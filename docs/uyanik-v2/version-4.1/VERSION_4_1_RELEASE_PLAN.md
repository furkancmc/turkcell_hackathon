# Version 4.1 — Integrated Release Plan

**Date:** 2026-12-20  
**Status:** **PROPOSED — AWAITING PRODUCT OWNER APPROVAL** (No implementation started.)

---

## 1. Integrated Workstreams (Prioritized)

### WS1 — Local AI Memory Hygiene, Lifecycle & Zero-PII Observability (P1)
- **Scope & Outcome:** Eliminate ~200 MB idle native heap residency after voice/text sessions via bounded idle auto-eviction + modernized `onTrimMemory` (`TRIM_MEMORY_UI_HIDDEN`/`BACKGROUND`), add first-run `ml_cache` preparation feedback in `AssistantScreen`, and add a memory-only zero-PII diagnostic ring buffer (counters/enums only).
- **Dependencies:** Owner approval for touching protected `ModelSlot.kt` (or scope idle-evict trigger in `UyanikApplication.kt` + `QuestionActivity.kt` if owner prefers keeping `ModelSlot.kt` frozen).
- **Files Likely to Change:** `UyanikApplication.kt`, `ml/ModelSlot.kt` *(protected — requires approval)*, `ui/prototype/AssistantScreen.kt`, new `ml/LocalAiMetrics.kt`, `ModelSlotTest.kt`.
- **Security & Privacy:** Reduces in-RAM residency window of native audio/inference arenas; strictly zero PII in metrics (no transcripts, contacts, URLs, or SMS).
- **Tests:** `ModelSlotTest` (idle timer, cancellation on new request, non-interruption of active inference), `LocalAiMetricsTest`, physical `SM-X207` `dumpsys meminfo` before/after idle timeout.
- **Acceptance Criteria:** `0` deprecation warnings in `UyanikApplication.kt`; idle native heap returns to `< 100 MB` after bounded timeout on `SM-X207`; `0` crashes/ANRs; all `147+` unit tests PASS.
- **Rollback:** Revert `UyanikApplication.kt` / `ModelSlot.kt` timer; manual `"Bellekteki Modeli Serbest Bırak"` remains intact.

### WS2 — Release Engineering, R8/ProGuard & APK Optimization (P1)
- **Scope & Outcome:** Author and verify `proguard-rules.pro` for ONNX Runtime `1.22.0` + Sherpa-ONNX `2.0.3` JNI, enable `isMinifyEnabled = true` and `isShrinkResources = true` for `release`, evaluate `bundleRelease` (AAB), and prepare owner-approved `versionCode`/`versionName` bump (e.g. `4.1.0`).
- **Dependencies:** Owner decision on keeping `armeabi-v7a` (recommended via AAB) vs dropping 32-bit ARM (DeepSeek suggestion).
- **Files Likely to Change:** `android/app/build.gradle.kts`, `android/app/proguard-rules.pro`, `.github/workflows/android.yml` (optional `assembleRelease` check).
- **Security & Privacy:** Obfuscates release bytecode and removes unused code; preserves zero signing keys in repo.
- **Tests:** `assembleRelease` (`lintVitalRelease` 0 errors) + **mandatory** physical `SM-X207` release-APK install, launch, Sherpa-ONNX ASR, ONNX `clf4`, and `TrustedContactStore` AES-256-GCM verification.
- **Acceptance Criteria:** Minified release APK builds cleanly, reduces APK size measurably, and passes full ASR + `clf4` + Keystore smoke on physical `SM-X207` with `0` `ClassNotFoundException` / `UnsatisfiedLinkError` / crashes.
- **Rollback:** Set `isMinifyEnabled = false` in `build.gradle.kts` (single-line revert).

### WS3 — Tablet & 65+ UX Polish + Zero-Warning Lint Hygiene (P1/P2)
- **Scope & Outcome:** Auto-scroll to result cards in `SmsProtectionScreen` & `UrlProtectionScreen` (fixes landscape below-the-fold defect), add `imePadding()` + keyboard submit actions, fix all 9 `AutoboxingStateCreation` and 8 `ModifierParameter` lint warnings, and (with owner approval) add a *Sakin Güven* adaptive launcher icon resolving `MissingApplicationIcon`.
- **Dependencies:** Owner approval for `AndroidManifest.xml` `android:icon`/`android:roundIcon` attribute (zero permission changes).
- **Files Likely to Change:** `SmsProtectionScreen.kt`, `UrlProtectionScreen.kt`, `ProtectPrototypeApp.kt`, `AssistantScreen.kt`, `res/mipmap-*/`, `AndroidManifest.xml` *(protected — attribute only, requires approval)*.
- **Security & Privacy:** Zero permission, storage, or network changes; `ManifestSecurityTest` remains 3/3 PASS.
- **Tests:** `lintDebug` (`0` errors, `0` `AutoboxingStateCreation`, `0` `ModifierParameter`, `0` `MissingApplicationIcon`), physical `SM-X207` landscape screenshot verification, `147+` unit tests PASS.
- **Rollback:** Independent UI-only commits; trivially revertible per screen.

### WS4 — Incremental UI Modularization (P2)
- **Scope & Outcome:** Split monolithic `AcademyScreen.kt` (1,381 LOC), `FamilyScreen.kt` (1,108 LOC), and `AssistantScreen.kt` (976 LOC) into focused files (`*Screen.kt`, `*Dialogs.kt`, `*Policy.kt`) while keeping the existing package name (`com.uyanik.app.ui.prototype`) initially to avoid risky wide import churn; add a CI/test file-size guardrail (optional).
- **Dependencies:** Complete after WS3 to avoid merge conflicts.
- **Files Likely to Change:** `ui/prototype/Academy*.kt`, `ui/prototype/Family*.kt`, `ui/prototype/Assistant*.kt`.
- **Security & Privacy:** Pure structural refactor; zero behavioral or data-boundary changes.
- **Tests:** Full `147+` unit test suite (including `Phase33HardeningTest`, `Version34IntegrationTest`, `Version35FamilyPrivacyTest`) + emulator/tablet smoke.
- **Rollback:** Pure file-split refactor; single git revert.

### WS5 — Physical Cellular `CALL_SCREENING` & 16 KB Kernel Closure (P1 — Hardware-Dependent)
- **Scope & Outcome:** Close the two remaining Phase 2.1 hardware gaps when devices are available: (a) live incoming unknown-caller `UyanikScreeningService.onScreenCall` on a physical Android 14+ ARM64 phone with active SIM, and (b) runtime execution on a physical 16 KB page-size Android 15+ ARM64 device.
- **Dependencies:** Physical cellular Android phone + SIM; physical 16 KB ARM64 device.
- **Files Likely to Change:** Documentation only (`docs/uyanik-v2/phase-2.1/`) unless a real hardware defect is discovered.
- **Security & Privacy:** Validates `LockScreenGuard`, `FamilyNotifier` `VISIBILITY_PRIVATE`, and `CallTracker` HMAC-SHA256 on real telephony hardware.
- **Tests:** Controlled coordinated test call (known contact vs unknown caller); `getconf PAGE_SIZE` = `16384` + ASR/`clf4` smoke.
- **Acceptance Criteria:** `0` crashes/linker errors; Phase 2.1 formally upgraded from `PASS WITH HARDWARE LIMITATIONS` to `COMPLETE & VERIFIED`.

---

## 2. Recommended Implementation Order
1. **WS3 (Tablet Auto-Scroll/IME + Lint Zero + Adaptive Icon)** — lowest risk, immediate 65+ UX impact on `SM-X207`.
2. **WS1 (Idle Auto-Eviction + First-Run Model Prep UX + Zero-PII Diagnostics)** — highest physical-device memory & perceived-performance impact.
3. **WS2 (R8/ProGuard + Resource Shrinking + Release APK Verification on `SM-X207`)** — high release-engineering value, directly testable on `SM-X207`.
4. **WS4 (Incremental UI Modularization)** — clean maintainability refactor after functional changes settle.
5. **WS5 (Cellular & 16 KB Physical Hardware Closure)** — execute asynchronously as soon as a cellular phone / 16 KB device is connected.

---

## 3. Items Requiring Explicit Owner Approval Before Implementation
1. **Protected `ModelSlot.kt` edit (WS1):** Adding a bounded idle auto-eviction timer (e.g. 60s) vs keeping `ModelSlot.kt` untouched and triggering eviction only from `UyanikApplication.onTrimMemory`.
2. **Protected `AndroidManifest.xml` edit (WS3):** Adding `android:icon` / `android:roundIcon` for the new *Sakin Güven* adaptive launcher icon (zero permission changes).
3. **32-bit ARM (`armeabi-v7a`) Policy (WS2):** Keep `armeabi-v7a` via Android App Bundle (`bundleRelease`) for older elderly phones, OR drop `armeabi-v7a` to shrink standalone APKs (DeepSeek suggestion).
4. **Package Rename Scope (WS4):** Keep `com.uyanik.app.ui.prototype` during V4.1 file splitting (recommended, lower risk) OR rename to `com.uyanik.app.ui.features` (Qwen suggestion).
5. **Version Metadata (WS2):** Target `versionCode` / `versionName` for Version 4.1 release tagging.

---

## 4. Explicit Version 4.1 Release Acceptance Criteria
Version 4.1 will be accepted only when:
1. All `147+` existing Android unit tests + all new V4.1 regression tests PASS (`0` fail/err/skip, `robolectric.offline=true`).
2. `assembleDebug`, `assembleRelease` (with R8 enabled if WS2 approved), and `lintDebug` PASS with `0` errors and `0` `AutoboxingStateCreation` / `ModifierParameter` / `MissingApplicationIcon` warnings.
3. GitHub Actions CI passes on the updated commit.
4. Physical `SM-X207` (`arm64-v8a`) verifies the **minified release APK** (or debug + release), Sherpa-ONNX ASR, ONNX `clf4`, `ModelSlot` idle auto-eviction, landscape tablet auto-scroll/IME UX, and `0` crashes/ANRs/linker errors.
5. Zero new permissions, zero model-asset mutations, zero PII in logs/diagnostics, and zero weakened security boundaries.
6. EVREN multi-model review completed and recorded honestly.
7. Any remaining hardware prerequisites (cellular phone / 16 KB kernel if still unavailable) are documented transparently without claiming full physical validation.
