# Uyanık V2 — Phase 3.2 EVREN Specialist Reviews

**Date:** 2026-12-17  
**Gate:** Pre-implementation review gate (Section 13) — all four EVREN specialists were consulted via `evren_chat` before editing any source code. No outputs are fabricated; exact verdicts and error events are recorded below.

---

## 1. Summary Matrix

| Specialist | Model | Attempts | Status | Verdict | Key Conditions / Notes |
|---|---|---|---|---|---|
| **Gemma** (Architecture) | `gemma-4-31b` | 1 (23s) | Completed | **APPROVE** | Endorsed zero-permission `ACTION_SEND` + explicit paste, `clf4` isolation, NFKC, Punycode/`@`, and honest `"Bilinen Bir Tehdit Bulunamadı"` wording. |
| **DeepSeek** (Implementation) | `deepseek-v4.1-flash` | 1 (41s) | Completed | **CONDITIONAL** | Pre-fill only on `ACTION_SEND` + re-validate on `onNewIntent`; cap 4096 pre- & post-NFKC; ReDoS-safe regexes tested at 4096 chars; zero `Log.*`; no FP on plain official TR alphanumeric senders. |
| **GLM** (Security) | `glm-5.3` | 3 (1st timeout; 2nd 16s; 3rd 24s split continuation) | Completed | **APPROVE** | Minimized threat model; flagged exported `MainActivity` `ACTION_SEND` spoofing and recommended a visible *"shared from another app"* indicator; noted clipboard leakage awareness & zero Logcat output. |
| **Qwen** (QA) | `qwen3.8-flash-next` | 2 (split continuation for verdict) | Completed | **CONDITIONAL** | Top 5 edge cases (4096 boundary, ReDoS, zero persistence, Turkish lowercase preserving OTPs, `UNKNOWN` for `<3` words without URL); surrogate-pair-safe truncation & thread-safety specification. |

---

## 2. Detailed Specialist Findings & Resolution

### A. Gemma (`gemma-4-31b`) — `VERDICT: APPROVE`
- Endorsed rejecting `READ_SMS`/`RECEIVE_SMS` in favor of `ACTION_SEND` + explicit manual paste.
- Endorsed strict isolation from `clf4` call-classification model.
- Endorsed NFKC normalization, Punycode & `@`-obfuscation handling, and `"Bilinen Bir Tehdit Bulunamadı"` wording.

### B. DeepSeek (`deepseek-v4.1-flash`) — `VERDICT: CONDITIONAL`
| Condition | How Resolved in Phase 3.2.1 |
|---|---|
| `ACTION_SEND` must treat `EXTRA_TEXT` as untrusted, never auto-score/auto-open, and re-validate on every entry path including `onNewIntent` | `MainActivity` routes both `onCreate` and `onNewIntent` through `SmsIntentSanitizer.extractSharedText(intent)` and only pre-fills `bodyText` in `SmsProtectionScreen` (user must tap `"Mesajı İncele"`). |
| Cap length (4096 chars) both pre- AND post-NFKC normalization | `SmsNormalizer.safeTruncate(raw, 4096)` runs before and after `Normalizer.normalize(..., NFKC)`. |
| Keep regexes ReDoS-safe and test 4096-char adversarial strings | `SmsUrlExtractor` splits on whitespace and uses linear, non-nested checks; `SmsProtectionTest` asserts 4096-char adversarial inputs finish well under 500 ms. |
| Zero `Log.*` of SMS text | Verified: zero `android.util.Log` imports or calls in `com.uyanik.app.sms.*` and `SmsProtectionScreen.kt`. |
| Do not penalize official Turkish alphanumeric senders without suspicious URLs/smishing cues | `SmsSenderAnalyzer` triggers brand-spoof warning **only** when `hasSuspiciousUrl || hasSmishingCue`. |

### C. GLM (`glm-5.3`) — `VERDICT: APPROVE`
- *Call 1:* Timed out (`The operation was aborted due to timeout`).
- *Call 2 (16s, concise prompt):* Confirmed minimized threat model (no SMS permissions, no network, no background receivers). Highlighted residual risk: exported `MainActivity` + `ACTION_SEND` is a spoofable entry point for UI redress against elderly users; recommended ensuring no sensitive state can be set via intent extras and displaying a clear *"shared from another app"* indicator.
- *Call 3 (24s, continuation):* Noted pre-Android 13 clipboard leakage risk (non-blocker) and verifying no phishing decisions/senders/URLs are logged to Logcat. Returned `VERDICT: APPROVE`.
- **Action taken:** Added a clear Turkish provenance banner (`"Bu metin başka bir uygulamadan paylaşıldı. İncelemeden önce kontrol edin."`) whenever `fromExternalShare == true`.

### D. Qwen (`qwen3.8-flash-next`) — `VERDICT: CONDITIONAL`
- *Call 1:* Highlighted Android 13+ clipboard toast (explain to 65+ users that the toast results from their own tap) and careful `ACTION_SEND` `text/plain` handling.
- *Call 2 (continuation):* Listed top 5 test cases (4096 pre/post-NFKC boundary, ReDoS, zero persistence, Turkish lowercase not corrupting OTP digits, `UNKNOWN` for empty/1-2 word no-URL phrases) and 2 acceptance criteria gaps (surrogate-pair/invalid UTF-16 handling on truncation, thread-safety under concurrent paste/analysis calls). Returned `VERDICT: CONDITIONAL`.
- **Action taken:**
  - Implemented surrogate-pair-safe truncation in `SmsNormalizer.safeTruncate` and stripped unpaired surrogates.
  - Kept `SmsAnalyzer` completely stateless & thread-safe; added a multi-threaded concurrency test in `SmsProtectionTest`.
  - Added a calm Turkish helper note below `"Panodan Yapıştır"` explaining the Android paste toast.
