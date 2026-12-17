# Uyanık V2 — Phase 3.2.1 SMS Test Plan

**Date:** 2026-12-17  
**Test File:** `android/app/src/test/java/com/uyanik/app/SmsProtectionTest.kt`  
**Regression Suites:** `ManifestSecurityTest.kt`, all existing 74 Android unit tests, `assembleDebug`.

---

## 1. Test Categories

1. **Normalization (`SmsNormalizer`)**
   - NFKC folding of fullwidth ASCII/URLs.
   - Stripping of Unicode `Cc` (e.g. `\u0000`, `\u0007`) and `Cf` (e.g. `\u200B`, `\u202E`).
   - Turkish lowercase (`I → ı`, `İ → i`) deterministic under `en-US` JVM locale.
   - Preservation of numeric OTP digits (`123456`).
   - Pre-NFKC 4096-char cap and post-NFKC 4096-char cap (NFKC expansion bomb `ﷺ` repeated).
   - Surrogate-pair-safe truncation (emoji `🔒` straddling index 4095/4096 never leaves a dangling high surrogate).

2. **URL Extraction & Indicators (`SmsUrlExtractor`)**
   - With scheme (`https://`, `http://`), `www.`, and bare domains.
   - IPv4 literal (`http://185.10.20.30/giris`).
   - URL shorteners (`bit.ly/abc`, `tinyurl.com/xyz`).
   - Risky TLDs (`.xyz`, `.top`, `.click`).
   - Punycode (`xn--edevlet-iade.com`).
   - `@` userinfo obfuscation (`https://turkiye.gov.tr@evil.xyz/login`).
   - Non-ASCII IDN homograph (`https://pаypal.com` with Cyrillic `а`).
   - Turkish brand lookalike (`https://edevlet-destek-iade.xyz`) vs. official allowlisted domain (`https://www.turkiye.gov.tr`).
   - `isHttps` flag accurately set and limitations caveat always present.

3. **Sender Analysis (`SmsSenderAnalyzer`)**
   - Foreign prefix (`+44...`, `001...`) flagged; Turkish `+90...` not flagged as foreign.
   - Premium line (`09001234567`, `08881234567`) flagged.
   - Plain official Turkish alphanumeric sender (`ZIRAAT`, `PTT`, `TURKCELL`) with benign message → **no** penalty / `SAFE`.
   - Brand sender (`PTT`) paired with suspicious URL / smishing cue → `SENDER_BRAND_MISMATCH` flagged.

4. **Turkish Smishing Patterns & Scoring**
   - Cargo fee smishing (`PTT` + fake link + adres/ücret) → `HIGH_RISK`.
   - HGS / icra smishing → `HIGH_RISK`.
   - e-Devlet aid/refund smishing → `HIGH_RISK`.
   - Bank card block + link → `HIGH_RISK`.
   - Prize/giveaway scam → `SUSPICIOUS` or `HIGH_RISK`.
   - IBAN + transfer urgency → `SUSPICIOUS` or `HIGH_RISK`.
   - Password/OTP theft attempt with link → `HIGH_RISK`.

5. **False-Positive Suppression & `UNKNOWN` Guard**
   - Empty string, whitespace-only, 1-word (`"alo"`), 2-word (`"merhaba nasılsın"`) with no URL → `UNKNOWN`.
   - Short 1-word string that **is** a suspicious URL (`"http://bit.ly/xyz"`) → analyzed (not `UNKNOWN`).
   - Benign OTP (`"Doğrulama kodunuz: 123456. Bu kodu kimseyle paylaşmayın."`) → `SAFE`.
   - Benign family message (`"Akşam saat yedide yemeğe geleceğim anne."`) → `SAFE`.

6. **Security, Performance & Concurrency**
   - ReDoS adversarial 4096-char strings (repeated `a.`, `@`, `/`, `http://`) finish in `< 500 ms`.
   - Concurrent multi-threaded execution (8 threads × 50 iterations) produces identical deterministic outputs with zero exceptions.
   - `SmsIntentSanitizer` handles null, wrong action, wrong MIME type, oversized `EXTRA_TEXT`, and valid `text/plain` share.
