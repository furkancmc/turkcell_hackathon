# Uyanık V2 — Phase 3.2.2 URL Test Plan

**Date:** 2026-12-17  
**Test File:** `android/app/src/test/java/com/uyanik/app/UrlProtectionTest.kt`  
**Emulator E2E:** `Pixel_6` Android 15 (SDK 35, `x86_64`, 16 KB)

---

## 1. Unit Test Matrix (`UrlProtectionTest.kt`)

1. Valid HTTP and HTTPS URLs (scheme, `isHttps`, `normalizedHost`, `SAFE` title).
2. Malformed & empty URLs (16 cases: `null`, blank, missing host/scheme `//`, spaces in host, invalid ports, unclosed IPv6, leading `-`, `..`, ambiguous bare email, `mailto:`, `ftp:`) → `UNKNOWN`.
3. Dangerous schemes (`javascript:`, `data:`, `file:`, `intent:`) → `HIGH_RISK`.
4. Unicode Turkish domain vs. Cyrillic homograph & Punycode (`xn--`).
5. IP-based hosts: IPv4, IPv6, decimal (`2130706433`), hex (`0x7f000001`), octal (`0177.0.0.1`), mixed-radix (`0x7f.1`).
6. URL shorteners (`bit.ly`) → `SUSPICIOUS`.
7. Suspicious subdomains (`ziraat.com.tr.evil-domain.com`) & excessive depth (`a.b.c.d.example.org`).
8. Banking, payment, credential lures, misleading brand-in-path, suspicious file extensions (`.apk`).
9. Obfuscation: `@` userinfo, non-standard vs. standard ports, trailing dot, control/zero-width chars, percent-encoded lures, double encoding (`%25`), malformed encoding (`%ZZ`).
10. Excessive length (`>200`), truncation (`>2048`), and surrogate-pair-safe truncation.
11. False-positive avoidance: unfamiliar clean domain (`SAFE`), standalone `.xyz` (`SAFE`), official bank login/payment page (`SAFE`).
12. Risk-score boundaries and multi-indicator rule.
13. Thread safety: 8 threads × 200 deterministic invocations.
14. SMS integration compatibility: `SmsUrlExtractor` → `UrlAnalyzer.analyzeExtracted`.
15. Static source guard: zero `android.util.Log`, `ACTION_VIEW`, `WebView`, `ClassifierRuntime`, `ModelSlot`, `SignalClassifier`, `HttpURLConnection`, `OkHttpClient`, `URLConnection`.

## 2. Emulator E2E Checklist

- Entry via Protect → `"Bir Bağlantı Kontrol Et"`.
- Empty state + persistent HTTPS caveat.
- `SAFE`, `SUSPICIOUS`, `HIGH_RISK`, `UNKNOWN` results.
- Turkish explanations & non-clickable displayed URL (tap keeps `MainActivity` on top).
- `150%` and `200%` font scale (zero clipping, zero horizontal overflow).
- Zero `AndroidRuntime:E` crashes; zero logcat URL canary leakage; zero new permissions.
