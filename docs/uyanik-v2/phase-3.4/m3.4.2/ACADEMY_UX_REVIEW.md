# M3.4.2 — Academy UX & Accessibility Review

**Date:** 2026-12-17  
**Milestone:** Phase 3.4.2 — Academy Intelligence  
**Target Audience:** Adults aged 65+ (Turkish-first, *Sakin Güven* design system)  
**Independent Architecture/UX Specialist (EVREN Gemma-4-31b):** `APPROVE`

## 1. Visual Hierarchy & Design Continuity

- Preserves the *Sakin Güven* palette (`WarmCream` `#F4F1EA`, `CardWhite` `#FCFBF8`, `TrustNavy` `#0D3B46`, `SafeGreen` `#1D5C3A`, `DeepInk` `#102027`, `MutedSlate` `#4B5B63`, `DangerRed` `#9E2A2B` for destructive confirmation only).
- Zero AI gradients, zero decorative emojis (`Phase33HardeningTest` verified), zero locale-free `.uppercase()` calls (`toTurkishUpper()` preserved).
- Calm, editorial cadence:
  1. Header (*"Uyanık Akademi"*)
  2. Overall Learning Progress Strip (`%`, `LinearProgressIndicator`, `Tamamlanan: X/7 • Devam eden: Y`)
  3. Optional Reset Feedback Banner (only visible after a reset attempt)
  4. Dynamic Recommended Lesson Card (`SİZİN İÇİN ÖNERİLEN EĞİTİM` / `TEKRAR GÖZ ATIN`)
  5. Five Category Rows with inline progress bars and text statuses
  6. Optional `"Eğitim İlerlemesini Sıfırla"` `OutlinedButton` (hidden when `completedCount == 0 && inProgressCount == 0`)

## 2. Elderly-First Accessibility Checks

| Requirement | Implementation |
|---|---|
| Minimum touch targets (`>= 48×48 dp`) | Primary CTA `56 dp`, category rows `>= 84 dp`, `"Eğitim İlerlemesini Sıfırla"` `48 dp`, dialog `"Evet, Sıfırla"` & `"İptal"` `48 dp`, banner `"Kapat"` `48 dp`, TTS `"Dinle"`/`"Duraklat"` `48 dp`. |
| Not relying on color alone | Category rows display `LinearProgressIndicator` **plus** numeric counts (`1/2 tamamlandı`), percentage (`%50`), and explicit status text (`Başlanmadı` / `Devam ediyor` / `Tamamlandı`). |
| TalkBack headings & descriptions | Section titles annotated with `semantics { heading() }`. Category rows announce title, description, completed/total, percentage, and status via `contentDescription`. Overall progress strip uses `mergeDescendants = true` + `stateDescription`. |
| Live-region announcements | Reset feedback banner uses `LiveRegionMode.Polite` with an explicit `"Kapat"` dismiss button (no rushed auto-dismiss that could race TalkBack or elderly reading speed). |
| Non-alarmist language | Uses calm, supportive Turkish; explicitly reminds users that finishing lessons does not remove every risk. |
| Back navigation | Layered `BackHandler` preserved (`Lesson → returnCategory ?: Home → Koruma`). |
| Font scaling (`100%`, `150%`, `200%`) | Verified on Pixel 6 Android 15 emulator via screenshots (no clipping or horizontal overflow). |
| TTS lifecycle | Existing `SpeechTts` playback bar and coroutine cancellation on Back/dispose remain untouched. |
