# UYANIK V2 — PHASE 3.1: FULL UI/UX RESEARCH REPORT

**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2` | **Branch:** `feature/uyanik-v2-foundation`

---

## 1. Pre-Overhaul Audit & Weaknesses Identified

1. **Generic Visual Identity:** Early prototypes leaned on standard Material blue/white cards and emoji glyphs, lacking a distinctive personal-security brand character.
2. **Legacy Settings Disconnect:** `MainActivity.kt` still contained ~500 lines of legacy setup/KVKK UI disconnected from the redesigned 4-tab visual system.
3. **System Bar Mismatch:** Status bar icons appeared faint white-on-cream without explicit `enableEdgeToEdge(SystemBarStyle.light(...))`.
4. **Assistant OOD / Short-Input Exposure:** Text inputs like `"alo"`, `"duyamıyorum"`, or SMS URLs previously reached the phone-call classifier (`LocalAiEngine.shared.runClassifier()`), risking misleading GREEN or RED decisions (documented in Phase 2.2 Increment 4).
5. **Family `notifyRedAlert(emptySet())` Documentation:** `FamilyScreen` invokes `IntentFamilyNotifier.notifyRedAlert(emptySet())`, which opens `ACTION_SENDTO` (`smsto:`) with `"Uyanık: Şüpheli bir arama aldım. Lütfen beni hemen ara."` for the single encrypted contact stored in `TrustedContactStore`. This behavior is preserved without modifying `FamilyNotifier.kt` and documented explicitly for coordinator visibility.

---

## 2. Open-Source Design Research Summary

| Project | Repository | License | Patterns Evaluated & Adapted |
|---|---|---|---|
| **Now in Android** | `github.com/android/nowinandroid` | **Apache-2.0** | Dedicated design-system token separation (`Color`, `Type`, `Theme`), edge-to-edge system bar handling, large-font screenshot validation |
| **Android Compose Samples** | `github.com/android/compose-samples` | **Apache-2.0** | *JetNews* editorial typography & quote blocks; *Jetchat* conversation alignment & bottom input bar; *Reply* adaptive navigation; *Jetsnack* token hierarchy |
| **Material Components Android** | `github.com/material-components/material-components-android` | **Apache-2.0** | Material 3 light color-role contrast, 48dp touch targets, `LinearProgressIndicator`, accessible dialogs |
| **Tamagui** | `github.com/tamagui/tamagui` | **MIT** | Typed spacing scale (`UyanikSpacing`: `xs`–`xxxl`) aligning padding, gaps, and component proportions consistently |
| **Material Design Icons** | `github.com/google/material-design-icons` | **Apache-2.0** | Uniform 24dp `ImageVector` geometry in `UyanikIcons.kt` (zero added Gradle dependencies) |
