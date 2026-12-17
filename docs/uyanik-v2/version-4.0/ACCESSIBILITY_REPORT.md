# Version 4.0 — Accessibility Report

**Date:** 2026-12-18

- **Target audience:** Adults aged 65+ (Turkish-first, *Sakin Güven*).
- **Typography & contrast:** Deep Charcoal `#102027` on Warm Linen `#F4F1EA` (>15:1 contrast), large editorial scale (`UyanikTypography`).
- **Deterministic Turkish uppercase:** `toTurkishUpper()` (`Locale.forLanguageTag("tr-TR")`) enforced across `ui/prototype/` (zero locale-free `.uppercase()`).
- **Zero emojis / zero color-only indicators:** Enforced by `Phase33HardeningTest`; all risk levels and progress bars pair color with explicit Turkish text labels and icons.
- **Touch targets:** `>= 48×48 dp` across buttons, dialog actions, dismiss/retry actions, and `Temizle`.
- **TalkBack semantics:** `heading()` on section headers, `contentDescription` / `stateDescription` on interactive cards and progress strips, `LiveRegionMode.Polite` on feedback banners and Assistant explanations.
- **Font scaling:** `100%`, `150%`, and `200%` validated on Pixel 6 emulator (adaptive 2×2 bottom navigation grid at high scales).
- **Responsive tablet layout:** `ResponsiveContentContainer` (`widthIn(max = 720.dp).fillMaxSize()`) across all 5 main areas and Settings.
