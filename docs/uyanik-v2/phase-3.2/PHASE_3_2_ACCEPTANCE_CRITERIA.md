# Uyanık V2 — Phase 3.2 Acceptance Criteria

**Date:** 2026-12-17  
**Scope:** Acceptance gates for Phase 3.2.1 (active), with summary placeholders for 3.2.2 and 3.2.3.

---

## 1. Phase 3.2.1 — SMS Protection Acceptance Criteria

| ID | Criterion | Verification Method |
|---|---|---|
| AC-3.2.1-01 | Zero new Android permissions (`READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `AccessibilityService`, `INTERNET`, `ACCESS_NETWORK_STATE` absent). | `ManifestSecurityTest` (3/3) |
| AC-3.2.1-02 | `clf4` call-classification model, `ClassifierRuntime`, `ModelSlot`, and `esikler.json` are completely untouched and not imported by `com.uyanik.app.sms`. | Source inspection & `git diff --stat` |
| AC-3.2.1-03 | `SmsNormalizer` caps input at 4096 UTF-16 code units **both pre- and post-NFKC**, with surrogate-pair-safe truncation, strips `Cc`/`Cf`/unpaired surrogates, applies Turkish lowercase (`I→ı`, `İ→i`), preserves OTP digits, and collapses whitespace. | `SmsProtectionTest` |
| AC-3.2.1-04 | `SmsUrlExtractor` extracts URLs with/without scheme using linear, ReDoS-safe logic and flags IPv4 literals, shorteners, risky TLDs, `xn--` punycode, `@` userinfo, non-ASCII IDN homographs, and Turkish brand lookalikes. | `SmsProtectionTest` |
| AC-3.2.1-05 | Extracted URLs are displayed as **non-clickable** text with an explicit `"HTTPS güvenli olduğu anlamına gelmez"` caveat. | `SmsProtectionScreen.kt` inspection & UI check |
| AC-3.2.1-06 | `SmsSenderAnalyzer` flags foreign (non-`+90`) prefixes and premium lines (`0900`/`0888`), and **never** penalizes plain official Turkish alphanumeric senders without suspicious URLs or smishing cues. | `SmsProtectionTest` |
| AC-3.2.1-07 | Turkish smishing patterns (cargo, HGS/icra, e-Devlet, bank/card, prize, OTP/password, urgency, IBAN) produce `SUSPICIOUS` or `HIGH_RISK` with clear Turkish reasons. | `SmsProtectionTest` |
| AC-3.2.1-08 | False-positive suppression: benign informational OTP messages (no URL, no urgency/impersonation/payment pressure) return `SAFE` (*"Bilinen Bir Tehdit Bulunamadı"*). | `SmsProtectionTest` |
| AC-3.2.1-09 | `UNKNOWN` guard: empty, blank, or `< 3` meaningful words with no URL return `UNKNOWN` (never silently `SAFE`). | `SmsProtectionTest` |
| AC-3.2.1-10 | `ACTION_SEND` (`text/plain`) on `MainActivity` (`singleTop`) handles both `onCreate` and `onNewIntent`, sanitizes/caps `EXTRA_TEXT`, **only pre-fills** the input (never auto-scores or auto-opens), and displays a `"Başka bir uygulamadan paylaşıldı"` banner. | `MainActivity.kt`, `SmsProtectionScreen.kt`, `SmsProtectionTest` |
| AC-3.2.1-11 | Clipboard is read **only** when the user explicitly taps `"Panodan Yapıştır"` (never on launch), with a calm Turkish note explaining Android's paste toast. | `SmsProtectionScreen.kt` inspection |
| AC-3.2.1-12 | Zero persistence and zero `Log.*` of raw SMS content, senders, or extracted URLs. | Static code check (`android.util.Log`, `SharedPreferences`, `File`) |
| AC-3.2.1-13 | ReDoS resistance: 4096-char adversarial URL/punctuation inputs complete in `< 500 ms`. | `SmsProtectionTest` |
| AC-3.2.1-14 | Thread safety: `SmsAnalyzer` is stateless and produces identical deterministic results under concurrent multi-threaded execution. | `SmsProtectionTest` |
| AC-3.2.1-15 | `.\gradlew.bat testDebugUnitTest --rerun-tasks` and `.\gradlew.bat assembleDebug` both exit `0`. | Gradle execution logs |
| AC-3.2.1-16 | Sakin Güven design system preserved; icon + text risk communication (never color alone); TalkBack semantics; 200% font-scale resilience (`heightIn(min = 48.dp)`, scrollable). | Code inspection |
| AC-3.2.1-17 | No commits, pushes, deployments, or modifications to model assets / `eval/sonuc/increment4_audit_results.json`. | `git status` & `git diff --stat` |
