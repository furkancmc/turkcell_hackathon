# Uyanık V2 — Phase 3.2.3 Unified Protection Architecture

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Package:** `com.uyanik.app.protection` & `com.uyanik.app.ui.prototype.SharedResultComponents`

---

## 1. Architectural Principle: Orchestration Without Merging

Phase 3.2.3 unifies **Call Protection**, **SMS Protection**, and **URL Protection** into a single Protect-centered experience while keeping all three analysis engines **strictly independent**:

```text
Protect Home (ProtectPrototypeApp.kt)
  ├── ProtectionRoute.Home  ──▶ SecurityStatusCard (highest-severity session aggregation, NO score averaging)
  │                             3 Entry Points: Çağrı Koruması · Mesaj Kontrolü · Bağlantı Kontrolü (+ Yardım İstiyorum)
  │                             SON İŞLEMLER (BU OTURUM) — transient in-memory non-PII RecentProtectionEvent list (max 10)
  │
  ├── Çağrı Koruması        ──▶ QuestionActivity (existing clf4 ONNX + Sherpa-ONNX + ModelSlot; UNTOUCHED)
  │                             └── UnifiedProtectionMapper.fromCallAlert(Alert?, signals)
  │
  ├── ProtectionRoute.Sms   ──▶ SmsProtectionScreen (com.uyanik.app.sms; UNTOUCHED analyzer)
  │                             ├── IndicatorKindTag (Teknik belirti / Sezgisel uyarı / Doğrulanamadı)
  │                             ├── "Bağlantıyı Ayrıntılı İncele" ──▶ ProtectionRoute.Url(prefillUrl, nonce++, SMS_EXTRACTED_URL)
  │                             └── onAnalysisComplete ──▶ UnifiedProtectionMapper.fromSms ──▶ appendRecentEvent
  │
  └── ProtectionRoute.Url   ──▶ UrlProtectionScreen (com.uyanik.app.url; UNTOUCHED normalizer/domain)
                                ├── Provenance banner (strictly formatted from ProtectionProvenance enum; pre-fill only, never auto-scores/auto-opens)
                                ├── IndicatorKindTag
                                └── onAnalysisComplete ──▶ UnifiedProtectionMapper.fromUrl ──▶ appendRecentEvent
```

## 2. Routing & Lifecycle

- `ProtectionRoute` (`Home`, `Sms`, `Url(...)`) is stored in transient Compose `remember` state inside `ProtectPrototypeScreen`.
- Switching any bottom-navigation tab resets `protectRoute = ProtectionRoute.Home` and clears any pending shared SMS text.
- `urlPrefillNonce` increments **only** when the user explicitly taps `"Bağlantıyı Ayrıntılı İncele"` inside `SmsProtectionScreen`. `UrlProtectionScreen` consumes it inside `LaunchedEffect(prefillNonce)` with 2048-char surrogate-safe truncation and never auto-scores or auto-opens the URL.
- No `rememberSaveable` is used for `ProtectionRoute`, `recentEvents`, raw SMS text, or entered URLs, avoiding SavedState disk serialization.
