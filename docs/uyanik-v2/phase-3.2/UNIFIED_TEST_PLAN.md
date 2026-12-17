# Uyanık V2 — Phase 3.2.3 Unified Test Plan

**Date:** 2026-12-17  
**Test Files:** `UnifiedProtectionTest.kt` (7 tests) + `UrlProtectionTest.kt` (16 tests, including `phase322ClosureEdgeCases`)  
**Emulator E2E:** `Pixel_6` Android 15 (SDK 35, `x86_64`, 16 KB)

---

## 1. Unit Tests (`UnifiedProtectionTest.kt`)

1. Call mapping (`Alert.RED`/`YELLOW`/`GREEN`/`null → UNKNOWN`) and signal preservation.
2. SMS mapping: raw body redaction (`SECRET_OTP_CANARY_8842` absent from `inputReference`), `IndicatorKind` classification (`TECHNICAL`/`HEURISTIC`/`UNVERIFIED`), `UNKNOWN` preservation.
3. URL mapping: query token redaction (`SECRET_TOKEN_773` absent), `UNKNOWN` preservation.
4. SMS-to-URL cross-engine `inspectSmsExtractedUrl` provenance & `sourceOriginNote` preservation.
5. Recent events cap (`10`), non-PII labels, highest-severity aggregation (`1 HIGH_RISK + 9 SAFE → HIGH_RISK`, no score averaging), empty & all-`UNKNOWN` → `NOT_ANALYZED`.
6. `ProtectionRoute` models, Turkish labels (`Çağrı Koruması`, `Mesaj Kontrolü`, `Bağlantı Kontrolü`, `Teknik belirti`, `Sezgisel uyarı`, `Doğrulanamadı`), and accessibility state descriptions.
7. Static source guard: zero `Log`, `ACTION_VIEW`, `WebView`, `ClassifierRuntime`, `ModelSlot`, `SignalClassifier`, `SharedPreferences`, `openFileOutput`, `HttpURLConnection`, `OkHttpClient`, `READ_SMS`.

## 2. Phase 3.2.2 Closure Test (`UrlProtectionTest.phase322ClosureEdgeCases`)

- Malformed URL `scheme == "(belirtilmemiş)"`
- `JaVaScRiPt:alert(1)` → `HIGH_RISK`
- `//evil.xyz/login` → `UNKNOWN`
- `https://example.org/#login/odeme` → `CREDENTIAL_LURE` + `BANKING_PAYMENT_LURE`
- `https://example.org/\u0000login` → `CONTROL_CHARS` + `CREDENTIAL_LURE`
- `https://xn---invalid.com` → handled safely without `HOMOGRAPH_SCRIPT`

## 3. Emulator E2E

- Unified Protect home (`NOT_ANALYZED`, 3 entries `Çağrı Koruması` / `Mesaj Kontrolü` / `Bağlantı Kontrolü`, empty `SON İŞLEMLER (BU OTURUM)`).
- SMS analysis (`ACTION_SEND`) → `IndicatorKindTag` visible → `"Bağlantıyı Ayrıntılı İncele"` → `UrlProtectionScreen` pre-filled with provenance banner (not auto-scored) → `"Bağlantıyı İncele"` → `HIGH_RISK` with `IndicatorKindTag`.
- Return to Protect home → `SecurityStatusCard` updated to `Yüksek Risk Tespit Edildi`, both SMS and URL events appear in `SON İŞLEMLER (BU OTURUM)` (host-only, no query token).
- `"Temizle"` clears session recent events back to `Henüz İncelenmedi`.
- Malformed URL `"not-a-valid-url"` displays `"Protokol: (belirtilmemiş)"`.
- `150%` and `200%` font scales on unified Protect home (zero clipping/overflow).
- Zero `AndroidRuntime:E` fatal crashes; zero logcat canary leakage.
