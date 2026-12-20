# Version 4.1 — Architecture & UX Review

**Date:** 2026-12-20  
**EVREN Contributors:** Qwen (`qwen3.8-flash-next` — Architecture & Test Strategy), Gemma (`gemma-4-31b` — UI/UX & Tablet Accessibility).

---

## 1. Architecture Debt Findings

### ARCH-41-01 — Monolithic Compose Screen Files
- **Classification:** Improvement Opportunity (Maintainability Debt)
- **Exact File / Component:**
  - `ui/prototype/AcademyScreen.kt` (**1,381 LOC**)
  - `ui/prototype/FamilyScreen.kt` (**1,108 LOC**)
  - `ui/prototype/AssistantScreen.kt` (**976 LOC**)
  - `ui/prototype/ProtectPrototypeApp.kt` (**710 LOC**)
  - `ui/prototype/SmsProtectionScreen.kt` (**662 LOC**)
  - `ui/prototype/UrlProtectionScreen.kt` (**611 LOC**)
- **Observed Evidence:** Screen files combine state holders, pure policy helpers, dialogs, and multiple sub-screens in single files exceeding 600–1,300 lines.
- **Impact:** Slower code review, higher merge-conflict risk, harder isolated unit testing of UI helpers.
- **Severity / Priority:** Medium / P2
- **Proposed Remediation:** Incrementally split the top 3 files (`AcademyScreen`, `FamilyScreen`, `AssistantScreen`) into cohesive file pairs/triplets (`*Home.kt`, `*Dialogs.kt`, `*Policy.kt`) **without** introducing heavy DI frameworks or rewriting working state logic. *(Note on EVREN disagreement: Qwen suggested full ViewModel extraction + migrating `com.uyanik.app.ui.prototype` → `com.uyanik.app.ui.features`. To preserve V4.0 stability and avoid breaking existing imports/tests in one risky sweep, V4.1 recommends incremental file splitting first and deferring package renaming to a dedicated low-risk refactor or owner approval.)*
- **Required Regression Tests:** All 147 existing unit tests (including `Phase33HardeningTest`, `Version34IntegrationTest`, `Version35FamilyPrivacyTest`, `Version36ExperienceTest`) must remain green without weakening source guards.
- **Touches Protected Component?** No.

### ARCH-41-02 — Compose `ModifierParameter` Lint Warnings (8 sites)
- **Classification:** Confirmed Defect (Lint Hygiene)
- **Exact File / Component:** `ui/prototype/*.kt` (8 composable signatures flagged by `lintDebug`)
- **Observed Evidence:** `modifier: Modifier = Modifier` is placed after optional parameters in 8 composables.
- **Impact:** Lint noise; minor Compose API inconsistency.
- **Severity / Priority:** Low / P3
- **Proposed Remediation:** Reorder `modifier: Modifier = Modifier` to be the first optional parameter (preserving all call sites).
- **Required Regression Tests:** `lintDebug` reports `ModifierParameter = 0`; `147/147` tests PASS.
- **Touches Protected Component?** No.

---

## 2. Tablet & 65+ UX Findings (Observed on Physical `SM-X207`, `1920×1200` Landscape)

### UX-41-01 — Landscape Tablet Result Card Below the Fold (No Auto-Scroll)
- **Classification:** Confirmed UX Defect (Observed in `02_smx207_sms_result.png` & `03_smx207_url_result.png`)
- **Exact File / Component:** `ui/prototype/SmsProtectionScreen.kt`, `ui/prototype/UrlProtectionScreen.kt`
- **Observed Evidence:** In `1920×1200` landscape on `SM-X207`, tapping `"Mesajı İncele"` or `"Bağlantıyı İncele"` renders the risk result card below the viewport fold; only the top border of the result card is visible until the user manually scrolls down.
- **Root Cause:** `SmsProtectionScreen` and `UrlProtectionScreen` create an unreferenced `rememberScrollState()` without calling `scrollState.animateScrollTo(...)` when `result` transitions from `null`/previous to a new analysis.
- **Impact:** 65+ users on landscape tablets may think the analyze button did nothing.
- **Severity / Priority:** High / P1
- **Proposed Remediation:** Hoist `val scrollState = rememberScrollState()` and trigger `LaunchedEffect(result)` to smoothly scroll toward the result card when `result != null`, paired with existing `LiveRegionMode.Polite` TalkBack announcement.
- **Required Regression Tests:** Physical `SM-X207` landscape & Pixel 6 portrait screenshot verification confirming result badge is visible above the fold after tapping `"Mesajı İncele"` / `"Bağlantıyı İncele"`.
- **Touches Protected Component?** No.

### UX-41-02 — Landscape Tablet Soft Keyboard Obscuring Submit Controls
- **Classification:** Confirmed UX Defect (Observed in `03_smx207_url_result.png` & `05_smx207_assistant_clf4_inference.png`)
- **Exact File / Component:** `ui/prototype/SmsProtectionScreen.kt`, `ui/prototype/UrlProtectionScreen.kt`, `ui/prototype/AssistantScreen.kt`
- **Observed Evidence:** On `SM-X207` in landscape, the Samsung IME occupies ~50% of screen height, hiding `"Mesajı İncele"` / `"Bağlantıyı İncele"` until the user dismisses the keyboard.
- **Impact:** Extra friction for elderly tablet users.
- **Severity / Priority:** Medium / P2
- **Proposed Remediation:** Add `imePadding()` on scrollable containers and wire `ImeAction.Done` / `ImeAction.Search` keyboard actions on SMS/URL inputs (matching `AssistantScreen`'s `ImeAction.Send`) so users can submit directly from the keyboard or scroll cleanly above IME.
- **Required Regression Tests:** Physical `SM-X207` landscape IME visual check.
- **Touches Protected Component?** No.

### UX-41-03 — Missing Adaptive Launcher Icon (`MissingApplicationIcon`)
- **Classification:** Confirmed Defect (`lintDebug` warning)
- **Exact File / Component:** `android/app/src/main/res/mipmap-*/` + `AndroidManifest.xml` (`android:icon`, `android:roundIcon`)
- **Observed Evidence:** `lintDebug` reports `MissingApplicationIcon`; tablet home screen/recents show the generic Android robot placeholder.
- **Impact:** Reduces product trustworthiness and recognizability for 65+ users locating Uyanık on a crowded home screen.
- **Severity / Priority:** Medium / P2
- **Proposed Remediation:** Add a calm, high-contrast *Sakin Güven* vector adaptive icon (Deep Maritime Petroleum-Teal `#0D3B46` shield on Warm Linen `#F4F1EA` — zero robot/AI imagery) and reference it in `AndroidManifest.xml` (owner-approved manifest attribute).
- **Required Regression Tests:** `lintDebug` confirms `MissingApplicationIcon = 0`; `ManifestSecurityTest` remains 3/3 PASS; visual check on `SM-X207`.
- **Touches Protected Component?** **Yes** (`AndroidManifest.xml` — `android:icon` / `android:roundIcon` only; zero permission changes; requires owner approval).
