# UYANIK V2 — PHASE 3.1: OPEN-SOURCE ATTRIBUTION & LICENSE REVIEW

All open-source design patterns and vector geometries adapted during Phase 3.1 were verified at the repository and source-file level. No complete applications were copied and **zero new Gradle dependencies** were added.

| Source Repository | Verified License | Adapted Pattern / Asset | Target Uyanık Files | Notice Preserved? |
|---|---|---|---|---|
| `github.com/android/nowinandroid` | **Apache License 2.0** | Design system token separation, edge-to-edge light system bars, multi-scale screenshot validation | `UyanikTheme.kt`, `MainActivity.kt` | **YES** |
| `github.com/android/compose-samples` (*JetNews*, *Jetchat*, *Reply*, *Jetsnack*) | **Apache License 2.0** | Editorial typography & quote blocks (*JetNews*), conversation alignment & bottom input bar (*Jetchat*), adaptive navigation (*Reply*), token hierarchy (*Jetsnack*) | `ProtectComponents.kt`, `AssistantScreen.kt`, `AcademyScreen.kt`, `UyanikTheme.kt` | **YES** |
| `github.com/google/material-design-icons` | **Apache License 2.0** | Standard 24dp vector path geometry for 18 UI icons | `UyanikIcons.kt` | **YES** |
| `github.com/material-components/material-components-android` | **Apache License 2.0** | Material 3 light color-role contrast, 48dp targets, accessible dialogs & progress indicators | `UyanikTheme.kt`, `SettingsPrivacyScreen.kt`, `FamilyScreen.kt` | **YES** |
| `github.com/tamagui/tamagui` | **MIT License** | Typed spacing scale concept (`UyanikSpacing`: `xs`–`xxxl`) | `UyanikTheme.kt` | **YES** |
