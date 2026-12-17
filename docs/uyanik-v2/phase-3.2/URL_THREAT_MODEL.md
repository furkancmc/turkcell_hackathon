# Uyanık V2 — Phase 3.2.2 URL Threat Model

**Date:** 2026-12-17  
**Component:** `com.uyanik.app.url.*` & `UrlProtectionScreen.kt`

---

## 1. Threat Matrix

| ID | Threat / Attack Vector | Likelihood | Impact | Mitigation |
|---|---|---|---|---|
| URL-T1 | User pastes a `javascript:`, `data:`, `vbscript:`, `file:`, or `intent:` URI | Medium | High | Explicitly classified as `HIGH_RISK` (`DANGEROUS_SCHEME`, 70); never opened or passed to `WebView` or `ACTION_VIEW`. |
| URL-T2 | Backslash authority smuggling (`http://evil.com\@turkiye.gov.tr`) | Medium | High | `UrlNormalizer` replaces `\` with `/` on the remainder **before** splitting authority from path/query. |
| URL-T3 | `@` userinfo obfuscation (`https://turkiye.gov.tr@evil.xyz/giris`) | High | High | Extracts host strictly after the last `@` (`evil.xyz`) and flags `AT_USERINFO` (+35). |
| URL-T4 | IDN / Punycode Cyrillic/Greek homograph (`https://pаypal.com`) | High | High | Converts via `IDN.toASCII` and `IDN.toUnicode`; flags both `PUNYCODE_IDN` (+20) and `HOMOGRAPH_SCRIPT` (+40) → `HIGH_RISK`. Preserves legitimate Turkish Latin letters (`çğıİöşü`) from non-Latin homograph penalty. |
| URL-T5 | Obfuscated IP hosts (decimal `2130706433`, hex `0x7f000001`, octal `0177.0.0.1`, mixed `0x7f.1`, IPv6) | Medium | High | `DomainAnalyzer.isObfuscatedIp` detects all 1–4 part decimal/hex/octal dot-separated forms alongside standard IPv4 and bracketed IPv6 (`IP_HOST`, +35). |
| URL-T6 | Double percent-encoding (`%252e%252e`) or malformed encoding (`%ZZ`) | Medium | Medium | Single-pass `safePercentDecode` never throws; flags `DOUBLE_ENCODING` (+20) and `MALFORMED_ENCODING` (+10). |
| URL-T7 | Zero-width / bidi / control-char smuggling (`\u200B`, `\u202E`, `\u0000`) | High | Medium | Stripped in `UrlNormalizer`; flagged as `CONTROL_CHARS` (+20). |
| URL-T8 | Oversized URL / NFKC expansion bomb / surrogate-pair split | Medium | High | Pre- and post-NFKC 2048-code-unit surrogate-safe truncation; `EXCESSIVE_LENGTH` flagged above 200 chars. |
| URL-T9 | Accidental tap on displayed phishing URL | High | High | Displayed as strictly non-clickable plain `Text`; static unit test asserts zero `ACTION_VIEW` / `WebView` tokens in source. |
| URL-T10 | Malformed/empty URL silently classified as `SAFE` | High | High | Explicit `UNKNOWN` state; `isMalformed = true` never returns `SAFE`. |
| URL-T11 | False reassurance from `https://` | High | High | Persistent HTTPS caveat banner and protocol note on every result. |
| URL-T12 | False positives on unfamiliar legitimate sites or official bank login pages | Medium | Medium | Unfamiliar clean domains score `0` (`SAFE`); standalone `.xyz` scores `15` (`SAFE`); official TR/global bank/gov allowlist prevents path-lure penalties on real login/payment pages. |
