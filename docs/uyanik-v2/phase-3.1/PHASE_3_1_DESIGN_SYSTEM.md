# UYANIK V2 — PHASE 3.1: DESIGN SYSTEM (MODERN PERSONAL SECURITY)

**Files:** `UyanikTheme.kt`, `UyanikIcons.kt`, `ProtectComponents.kt`  
**Attribution:** Patterns adapted from Android Compose Samples (`Jetsnack`, `JetNews`, `Reply`, `Jetchat` — Apache-2.0) and Google Material Design Icons (Apache-2.0). Zero extra Gradle dependencies added.

---

## 1. Color System (`UyanikColors`)

| Token | Hex | Role | Contrast vs. Canvas |
|---|---|---|---:|
| `WarmCream` | `#F7F5F0` | Warm alabaster background canvas | — |
| `CardWhite` | `#FFFFFF` | Unified editorial containers & bottom bar | — |
| `CardBorder` | `#E5E1D8` | 1dp hairline dividers & borders | Subtle structural cue |
| `DeepInk` | `#122338` | Primary navy text & headings | **> 14:1 (WCAG AAA)** |
| `MutedSlate` | `#526071` | Secondary descriptions & metadata | **> 5.8:1 (WCAG AA+)** |
| `TrustNavy` / `TrustNavySoft` | `#143A5C` / `#EBF1F6` | Brand accent, primary CTA, active nav | **> 10.5:1 (White on Navy)** |
| `SafeGreen` / `SafeGreenSoft` / `SafeGreenBorder` | `#1E5631` / `#EDF5EF` / `#C6DEC9` | Positive / `NO_KNOWN_THREAT` state | **> 7.5:1** |
| `CautionAmberDark` / `CautionAmberSoft` / `CautionAmberBorder` | `#8C5308` / `#FBF4E4` / `#EBD2A0` | Controlled warning state | **> 5.5:1** |
| `DangerRed` / `DangerRedSoft` / `DangerRedBorder` | `#9B2C2C` / `#FCEEEE` / `#EBC3C3` | Muted high-risk state | **> 6.5:1** |
| `NeutralSlateSoft` / `NeutralSlateBorder` | `#EFECE6` / `#D6D1C7` | `NOT_ANALYZED` neutral stone state | — |

---

## 2. Typography (`UyanikTypography`) & Shapes (`UyanikShapes`)

- Typography styles omit hardcoded colors so `LocalContentColor` propagates cleanly into dark-filled buttons (preventing dark-on-dark contrast defects).
- Scale: `headlineLarge` (`30/38.sp`), `headlineMedium` (`23/30.sp`), `titleLarge` (`20/28.sp`), `titleMedium` (`18/25.sp`), `bodyLarge` (`17/25.sp`), `bodyMedium` (`15/22.sp`), `labelLarge` (`15/20.sp`).
- Shapes: `small = 10.dp`, `medium = 14.dp`, `large = 18.dp`, `extraLarge = 22.dp` (restrained architectural corners).

---

## 3. Uniform Vector Iconography (`UyanikIcons.kt`)

12 crisp 24dp `ImageVector`s: `Shield`, `ShieldCheck`, `Phone`, `Message`, `HelpHeart`, `Mic`, `Send`, `Settings`, `Family`, `Academy`, `ChevronRight`, `Warning`, `Info`.
