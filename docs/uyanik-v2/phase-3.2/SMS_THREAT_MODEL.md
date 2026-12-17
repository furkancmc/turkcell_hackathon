# Uyanık V2 — Phase 3.2.1 SMS Threat Model

**Date:** 2026-12-17  
**Component:** `com.uyanik.app.sms`, `SmsProtectionScreen`, `MainActivity` `ACTION_SEND` entry point.

---

## 1. Entry Points & Trust Boundaries

1. **Manual Keyboard Input** (Trusted user, potentially pasted/typed untrusted attacker SMS).
2. **`"Panodan Yapıştır"` Button** (Explicit user tap; untrusted clipboard content; Android 10–15 foreground-only).
3. **`ACTION_SEND` (`text/plain`) Intent** (Untrusted calling app on device; crosses OS process boundary into exported `MainActivity`).

**Invariant:** Every entry point treats incoming text as **hostile attacker-controlled data**.

---

## 2. Attack Scenarios & Defenses

| ID | Attack Scenario | Defense |
|---|---|---|
| SMS-T1 | Malicious app sends `ACTION_SEND` with a crafted SMS and extra flags hoping Uyanık auto-opens an embedded URL. | `MainActivity` reads **only** `Intent.EXTRA_TEXT` (when `action == ACTION_SEND` and `type?.startsWith("text/plain") == true`), sanitizes/caps it, and passes it to `SmsProtectionScreen` as pre-filled text only. No `ACTION_VIEW` exists anywhere in SMS Protection. |
| SMS-T2 | Malicious app sends `ACTION_SEND` to impersonate a trustworthy screen (UI redress for 65+ users). | Pre-fill only (no auto-score); displays explicit banner `"Bu metin başka bir uygulamadan paylaşıldı. İncelemeden önce kontrol edin."` (per GLM review). |
| SMS-T3 | Attacker sends 20 MB `EXTRA_TEXT` or 4000 repeated `ﷺ` ligatures (NFKC expands 18× to ~72 KB). | `SmsNormalizer` caps to 4096 UTF-16 code units **both before and after NFKC**, with surrogate-pair-safe truncation. |
| SMS-T4 | Attacker embeds `http://a.a.a.a...` or deeply repeated `@@@@` / `////` to trigger regex ReDoS. | `SmsUrlExtractor` uses linear whitespace tokenization and simple non-nested regex patterns. Verified in `SmsProtectionTest`. |
| SMS-T5 | Attacker inserts zero-width spaces (`\u200B`) or bidi override (`\u202E`) inside `"kargo"` or `"https://edevlet-iade.xyz"`. | `SmsNormalizer` strips all Unicode `Cc` and `Cf` characters before token/keyword/URL scanning. |
| SMS-T6 | Attacker uses fullwidth Latin characters (`ｈｔｔｐｓ://ｅｄｅｖｌｅｔ-ｉａｄｅ.ｘｙｚ`) or Cyrillic/Greek lookalike hosts. | `Normalizer.Form.NFKC` folds fullwidth chars; non-ASCII hosts trigger `IDN_HOMOGRAPH`; `xn--` triggers `PUNYCODE`. |
| SMS-T7 | Attacker crafts `https://turkiye.gov.tr@evil-site.xyz/login` to hide the real domain. | `SmsUrlExtractor` detects `@` inside authority (`AT_USERINFO`, +35) and extracts the real host after `@`. |
| SMS-T8 | Attacker sends a 1-word probe `"merhaba"` or blank message expecting a `SAFE` badge. | `SmsThreatScorer` returns `UNKNOWN` for empty/blank/`< 3` meaningful words with no URL. |
