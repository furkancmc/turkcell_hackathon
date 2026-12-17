# Uyanık V2 — Phase 3.2 System Threat Model
## SMS, URL & Unified Protection

**Date:** 2026-12-17  
**Scope:** Threat modeling across Phase 3.2.1 (SMS), 3.2.2 (URL, preview), and 3.2.3 (Unified, preview). See also `SMS_THREAT_MODEL.md` for Phase 3.2.1-specific deep dive.

---

## 1. Assets to Protect

1. **User SMS Content:** Personal conversations, OTP codes, banking alerts, health/family details.
2. **User Decision Integrity (65+ audience):** Preventing false reassurance (*false-GREEN*) and panic-inducing false alarms (*alert fatigue*).
3. **Device / App Availability:** Preventing ANRs, OOMs, or UI freezes via maliciously crafted long strings or regex backtracking (ReDoS).
4. **Navigation / Browser Safety:** Preventing accidental taps on phishing links inside the analyzer.
5. **Existing Security Boundaries:** `TrustedContactStore` (AES-256-GCM), `SecureCallerHasher` (HMAC-SHA256), `ModelSlot`, `clf4` isolation, and zero-network guarantee.

---

## 2. STRIDE Matrix (Phase 3.2)

| Threat | Category | Target | Likelihood | Impact | Mitigation |
|---|---|---|---|---|---|
| Malicious app fires forged `ACTION_SEND` `text/plain` intent to `MainActivity` | Spoofing / Tampering | `MainActivity`, `SmsProtectionScreen` | Medium | Medium | Pre-fill **only** (never auto-score or auto-open); display visible `"Başka bir uygulamadan paylaşıldı"` indicator; ignore non-`text/plain` and unknown extras; sanitize & cap to 4096 chars in `onCreate` and `onNewIntent`. |
| Oversized payload (e.g., 10 MB `EXTRA_TEXT` or clipboard) or NFKC expansion bomb (e.g., `ﷺ` expanding 18×) | Denial of Service | `SmsNormalizer` | Medium | High | Cap length to **4096 UTF-16 code units both pre-NFKC and post-NFKC**, with surrogate-pair-safe truncation. |
| Catastrophic regex backtracking (ReDoS) on crafted URL strings | Denial of Service | `SmsUrlExtractor` | Medium | High | Use linear, non-nested, backtracking-free token scanning and simple character-class regexes; verified with 4096-char adversarial benchmark in `SmsProtectionTest`. |
| Zero-width / bidi / control-character smuggling (e.g., `k\u200Bargo`, `\u202E`) or fullwidth homoglyphs | Tampering / Evasion | `SmsNormalizer`, `SmsContentAnalyzer` | High | Medium | Apply NFKC normalization and strip Unicode `Cc`, `Cf`, and unpaired surrogates before matching. |
| User accidentally taps extracted phishing URL | Elevation / Social Eng. | `SmsProtectionScreen` | High | High | Render all extracted URLs as **strictly non-clickable** plain text (no `Linkify`, no `ClickableText`, no `ACTION_VIEW` intent). |
| Raw SMS content leaked to Logcat, disk, backup, or cloud | Information Disclosure | `com.uyanik.app.sms`, UI | Low | High | Zero `Log.*` calls in `com.uyanik.app.sms` and `SmsProtectionScreen`; zero `SharedPreferences`/file/DB writes; `allowBackup="false"`; zero `INTERNET` permission; avoid `rememberSaveable` for raw SMS text. |
| Empty/short message silently classified as `SAFE` | Tampering / Misdirection | `SmsThreatScorer` | High | High | Explicit `UNKNOWN` guard for empty, blank, or `< 3` meaningful words with no URL. `SAFE` never displayed as `"Güvenli"` — always `"Bilinen Bir Tehdit Bulunamadı"`. |
| Legitimate OTP or bank message falsely flagged as `HIGH_RISK` | Repudiation / Trust Loss | `SmsThreatScorer` | Medium | Medium | Do not penalize alphanumeric senders alone; suppress false positives on plain OTPs containing no URL and no urgency/impersonation/payment pressure. |
| User trusts `https://` phishing link | Social Engineering | `SmsProtectionScreen` | High | High | Explicit Turkish caveat: *"Bağlantının https:// ile başlaması güvenli olduğu anlamına gelmez."* |

---

## 3. Residual Risks (Accepted & Documented)

1. **Pre-Android 13 Clipboard Exposure (GLM finding):** While a user holds a copied SMS in the system clipboard on Android 10–12, the foreground app the user switches to could read it. Android's platform model governs this; Uyanık offers a clear `"Temizle"` action and advises users not to leave OTPs on the clipboard.
2. **Novel / Zero-Cue Smishing:** Purely conversational phishing with no URL, no urgency, no financial cue, and no impersonation cannot be caught by offline rules alone. Communicated honestly via the `limitations` note on every result.
3. **Spoofed `ACTION_SEND` UI Redress:** Any installed app can send `ACTION_SEND` to `MainActivity`. Mitigated by pre-fill-only behavior and the `"Başka bir uygulamadan paylaşıldı"` banner.
