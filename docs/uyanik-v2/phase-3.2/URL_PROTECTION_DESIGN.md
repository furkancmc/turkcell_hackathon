# Uyanık V2 — Phase 3.2.2 URL Protection Design

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Package:** `com.uyanik.app.url` & `com.uyanik.app.ui.prototype.UrlProtectionScreen`

---

## 1. Architecture Overview

Phase 3.2.2 introduces an independent, deterministic, offline URL threat-analysis engine with **zero** coupling to `clf4`, `ModelSlot`, `ClassifierRuntime`, or call screening, and **zero** new Android permissions.

```text
User Input (manual / explicit "Panodan Yapıştır") or ExtractedUrl (from SMS)
        │
        ▼
  UrlAnalyzer (facade + analyzeExtracted(ExtractedUrl) SMS bridge)
        │
        ├──▶ 1. UrlNormalizer   : Pre/post-NFKC 2048-char surrogate-safe cap, Cc/Cf & lone-surrogate strip,
        │                         dangerous scheme check (javascript:/data:/vbscript:/file:/blob:/intent:/content:/about:),
        │                         backslash-to-slash (pre-split), linear authority parse, '@' userinfo,
        │                         IPv6 bracket + port (1..65535), trailing dot strip, IDN.toASCII/toUnicode,
        │                         single-pass safe UTF-8 percent-decoding (%25 double-encoding, %ZZ malformed).
        │
        ├──▶ 2. DomainAnalyzer  : IPv4 / IPv6 / decimal / hex / octal / mixed-radix IP detection,
        │                         URL shorteners, Punycode (xn--), non-Latin homograph script check
        │                         (allows Turkish Latin çğıİöşü), official TR/global suffix allowlist,
        │                         brand impersonation, suspicious subdomain, >=3 subdomain depth, risky TLD.
        │
        └──▶ 3. UrlRiskScorer   : Multi-indicator deterministic scoring (0..100 + coarse band label):
                                  - Dangerous scheme -> HIGH_RISK (70)
                                  - Malformed / empty -> UNKNOWN (0)
                                  - score >= 50 AND (indicators >= 2 OR maxSingle >= 50) -> HIGH_RISK
                                  - score >= 25 -> SUSPICIOUS
                                  - score in 0..24 -> SAFE ("Bilinen Bir Tehdit Bulunamadı")
```

---

## 2. Redirect Analysis & Future Opt-In Reputation Design

### Offline Boundary (Phase 3.2.2)
- Uyanık **never** opens analyzed URLs automatically, **never** loads pages in `WebView`, **never** executes JavaScript, and **never** follows HTTP redirect chains.
- Shortened URLs (`bit.ly`, `tinyurl.com`, `t.co`, etc.) are immediately flagged (`URL_SHORTENER`, +25 → `SUSPICIOUS`) with an explanation that offline inspection cannot reveal the final destination.

### Future Opt-In Reputation Lookup Blueprint (Not Implemented)
When a future approved phase introduces live reputation or redirect expansion:
1. Must be **strictly opt-in** per check (or via explicit user setting) with a clear Turkish KVKK disclosure.
2. Never send full URLs with query parameters/tokens in plaintext; use **privacy-preserving hash-prefix lookup** (e.g., 32-bit SHA-256 prefix k-anonymity, similar to Safe Browsing v4/v5) or a user-consented sandboxed headless redirect resolver that strips cookies, auth headers, and query strings.
3. Offline inspection always runs **first** and remains fully functional without connectivity.

---

## 3. SMS Integration Contract

`UrlAnalyzer.analyzeExtracted(extracted: ExtractedUrl): UrlAnalysisResult` provides a clean unidirectional bridge from `com.uyanik.app.sms.ExtractedUrl` to `UrlAnalyzer` without modifying or rewriting `SmsAnalyzer.kt`. Full UI-level chaining is deferred to **Phase 3.2.3 (Unified Protection)**.

---

## 4. UI Design (`UrlProtectionScreen.kt`)

- Built with the **Sakin Güven** design system (`WarmCream`, `CardWhite`, `CardBorder`, `DeepInk`, `MutedSlate`, `TrustNavy`, `SafeGreen`, `CautionAmberDark`, `DangerRed`, `UyanikShapes`, `UyanikSpacing`, `UyanikIcons`).
- Accessible from Protect home screen via `"Bir Bağlantı Kontrol Et"` (below `"Bir Mesaj Geldi"`).
- Persistent HTTPS caveat banner: *"Bağlantının https:// ile başlaması veya kilit simgesi görünmesi, o sitenin güvenli veya resmi olduğu anlamına gelmez."*
- Strictly **non-clickable** monospace display of `originalUrl`, `normalizedHost`, and `unicodeHost` (when different from ASCII).
- Coarse risk band labels (*Düşük belirti*, *Orta belirti*, *Yüksek belirti*, *İncelenemedi*) — avoids misleading decimal precision.
- TalkBack `liveRegion = LiveRegionMode.Polite` + `stateDescription` on the merged verdict card; 200% font-scale resilience (`heightIn(min = 48.dp)`, scrollable).
