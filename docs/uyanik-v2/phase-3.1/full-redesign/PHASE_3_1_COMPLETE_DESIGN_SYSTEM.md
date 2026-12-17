# UYANIK V2 — PHASE 3.1: COMPLETE DESIGN SYSTEM

**Location:** `android/app/src/main/java/com/uyanik/app/ui/UyanikTheme.kt` & `UyanikIcons.kt`

---

## 1. Brand & Semantic Color Tokens (`UyanikColors`)

| Token | Hex | Role |
|---|---|---|
| `WarmCream` | `#F4F1EA` | Warm linen canvas background |
| `CardWhite` | `#FCFBF8` | Editorial surface & bottom bar |
| `CardBorder` | `#DDD7CB` | 1dp stone hairline dividers & borders |
| `DeepInk` | `#102027` | Primary charcoal ink (`>15:1` on canvas) |
| `MutedSlate` | `#4B5B63` | Secondary descriptions & metadata (`>6.5:1`) |
| `TrustNavy` / `TrustNavySoft` | `#0D3B46` / `#E4EFF2` | Brand Petroleum-Teal primary & soft tint (`>11:1` with white) |
| `SafeGreen` / `SafeGreenSoft` / `SafeGreenBorder` | `#1D5C3A` / `#E9F3EC` / `#BBD7C4` | Positive / `NO_KNOWN_THREAT` / Help |
| `CautionAmberDark` / `CautionAmberSoft` / `CautionAmberBorder` | `#9A5B0A` / `#FBF2DF` / `#E7CC97` | Controlled warning state |
| `DangerRed` / `DangerRedSoft` / `DangerRedBorder` | `#9E2A2B` / `#FCECEB` / `#E7B8B7` | Muted terracotta high-risk state |
| `NeutralSlateSoft` / `NeutralSlateBorder` | `#EAE5DC` / `#D2CBC0` | `NOT_ANALYZED` & app info surface |

*(All original `UyanikColors` property names preserved 100% for backward compatibility with `AlertScreens.kt` & `QuestionActivity.kt`.)*

---

## 2. Spacing (`UyanikSpacing`), Typography (`UyanikTypography`) & Shapes (`UyanikShapes`)

- **Spacing:** `xs = 4.dp`, `sm = 8.dp`, `md = 12.dp`, `lg = 16.dp`, `xl = 20.dp`, `xxl = 24.dp`, `xxxl = 32.dp`.
- **Typography:** `headlineLarge (31/39sp)`, `headlineMedium (23/31sp)`, `titleLarge (20/28sp)`, `titleMedium (18/25sp)`, `bodyLarge (17/26sp)`, `bodyMedium (15/23sp)`, `labelLarge (15/20sp)` — omits hardcoded colors so `LocalContentColor` works safely inside dark buttons.
- **Shapes:** `small = 8.dp`, `medium = 12.dp`, `large = 16.dp`, `extraLarge = 20.dp`.
- **Edge-to-Edge System Bars:** `enableEdgeToEdge(SystemBarStyle.light(TRANSPARENT, TRANSPARENT))` with `statusBarsPadding()` and `navigationBarsPadding()`.
- **Iconography (`UyanikIcons.kt`):** 18 uniform 24dp `ImageVector`s (zero emojis in the redesigned UI).
