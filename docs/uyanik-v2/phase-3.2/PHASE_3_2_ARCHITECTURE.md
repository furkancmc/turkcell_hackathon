# Uyanık V2 — Phase 3.2 Architecture & ADR
## SMS, URL & Unified Protection

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Implementation Status:** Phase 3.2.1 authorized & implemented; Phase 3.2.2 and 3.2.3 designed as roadmap blueprints only.

---

## 1. Architectural Principles

1. **Strict Engine Isolation:** Call Protection (`clf4` ONNX + Sherpa-ONNX + `ModelSlot`), SMS Protection (`com.uyanik.app.sms`), and future URL Protection (`com.uyanik.app.url`) remain independent engines. No cross-domain reuse of `clf4`.
2. **Offline-First & Zero New Permissions:** Zero network calls, zero SMS/Call Log/Accessibility permissions, zero modification to `ManifestSecurityTest` invariants.
3. **Stateless, Thread-Safe, Pure Analysis:** `SmsAnalyzer.analyze(SmsInput)` performs no I/O, allocates no shared mutable state, and emits zero `Log.*` calls.
4. **Honest Uncertainty:** Four-state risk model (`SAFE`, `SUSPICIOUS`, `HIGH_RISK`, `UNKNOWN`). `UNKNOWN` never silently degrades to `SAFE`. `SAFE` is always presented in Turkish as **"Bilinen Bir Tehdit Bulunamadı"** (never claiming absolute safety).
5. **Transient Privacy:** Raw SMS text lives strictly in transient Jetpack Compose UI memory and is cleared on explicit `"Temizle"` or Activity destruction. Zero disk persistence.

---

## 2. Architecture Decision Record (ADR-3.2-01)

- **Title:** Zero-Permission, Independent Offline SMS Protection Pipeline
- **Status:** Accepted (Phase 3.2.1)
- **Context:** Users 65+ need protection against Turkish smishing SMS without granting `READ_SMS`/`RECEIVE_SMS` (blocked by Google Play policy & Android 13–15 sideloading restrictions) and without overloading the `clf4` call classifier.
- **Decision:**
  - Accept SMS input via (a) manual typing / explicit `"Panodan Yapıştır"` tap, and (b) `ACTION_SEND` (`text/plain`) `<intent-filter>` on `MainActivity` (`launchMode="singleTop"`), which **only pre-fills** the input field after sanitizing/capping.
  - Display a visible `"Başka bir uygulamadan paylaşıldı"` provenance notice when text originates from `ACTION_SEND`.
  - Implement a pure Kotlin deterministic pipeline in `com.uyanik.app.sms`.
- **Consequences:**
  - (+) Zero new Android permissions; works on API 29–35 including sideloaded builds.
  - (+) Sub-millisecond execution; zero native memory overhead (`ModelSlot` unaffected).
  - (+) Full explainability in plain Turkish for 65+ users.
  - (−) Cannot automatically intercept incoming SMS in the background; requires one user action (Share or Copy/Paste).
  - (−) Rule-based scoring may miss novel, zero-indicator social engineering without known cues or links; mitigated by explicit `limitations` messaging in every result.

---

## 3. Phase 3.2.1 — SMS Protection Pipeline

```text
[Manual Input] / ["Panodan Yapıştır" (explicit tap)] / [ACTION_SEND text/plain (pre-fill only)]
                                      │
                                      ▼
                     SmsInput(sender, body, fromExternalShare)
                                      │
                                      ▼
  1. SmsNormalizer       : Pre-cap 4096 (surrogate-safe) → NFKC → strip Cc/Cf/unpaired surrogates
                           → Post-cap 4096 (surrogate-safe) → Turkish lowercase (I→ı, İ→i)
                           → collapse whitespace
                                      │
                                      ▼
  2. SmsUrlExtractor     : Linear ReDoS-safe scan → ExtractedUrl list
                           (IPv4, shorteners, risky TLDs, xn-- punycode, @ userinfo,
                            non-ASCII IDN homographs, TR brand lookalikes, HTTPS caveat)
                                      │
                                      ▼
  3. SmsSenderAnalyzer   : Foreign prefix (non-+90), premium lines (0900/0888),
                           brand-spoof check (ONLY triggered when paired with suspicious URL/cue)
                                      │
                                      ▼
  4. SmsContentAnalyzer  : Turkish smishing cue categories (cargo, HGS/icra, e-Devlet,
                           bank/card, prize, OTP/password, urgency, IBAN/payment)
                           + benign informational/OTP self-protection marker
                                      │
                                      ▼
  5. SmsThreatScorer     : UNKNOWN guard (empty/blank/<3 meaningful words & no URL)
                           → weighted deterministic score (0..100)
                           → FP suppression for plain benign OTPs (no URL, no pressure)
                           → SmsRiskLevel + confidenceLabel + reasons + recommendedActions + limitations
                                      │
                                      ▼
  6. SmsProtectionScreen : Sakin Güven UI — non-clickable URLs, icon+text status (never color alone),
                           TalkBack live regions, 200% font-scale resilience
```

---

## 4. Module Boundaries & Changed Files (Phase 3.2.1)

| Component | Path | Responsibility |
|---|---|---|
| Domain Models | `android/app/src/main/java/com/uyanik/app/sms/SmsModels.kt` | `SmsInput`, `SmsRiskLevel`, `SmsReason`, `ExtractedUrl`, `SmsAnalysisResult` |
| Analysis Engine | `android/app/src/main/java/com/uyanik/app/sms/SmsAnalyzer.kt` | `SmsNormalizer`, `SmsUrlExtractor`, `SmsSenderAnalyzer`, `SmsContentAnalyzer`, `SmsThreatScorer`, `SmsAnalyzer`, `SmsIntentSanitizer` |
| UI Screen | `android/app/src/main/java/com/uyanik/app/ui/prototype/SmsProtectionScreen.kt` | Sakin Güven SMS inspection screen |
| Manifest | `android/app/src/main/AndroidManifest.xml` | `launchMode="singleTop"` + `ACTION_SEND` (`text/plain`) filter on `MainActivity` |
| Host Activity | `android/app/src/main/java/com/uyanik/app/MainActivity.kt` | Extract & sanitize shared `EXTRA_TEXT` in `onCreate` and `onNewIntent` |
| Navigation Shell | `android/app/src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt` | Route `"Bir Mesaj Geldi"` & incoming shared text to `SmsProtectionScreen` |
| Unit Tests | `android/app/src/test/java/com/uyanik/app/SmsProtectionTest.kt` | Comprehensive pipeline, boundary, ReDoS, concurrency, and sanitizer tests |

---

## 5. Deferred Blueprint: Phase 3.2.2 (URL Protection) & 3.2.3 (Unified Protection)

### Phase 3.2.2 — URL Protection (Not Yet Implemented)
- Package: `com.uyanik.app.url`
- Standalone `"Bir Bağlantı Kontrol Et"` entry point.
- Reuse and deepen offline URL normalization, Punycode decoding, Levenshtein/homoglyph brand-distance scoring, redirect-chain warning, and optional explicit-consent browser handoff dialog.

### Phase 3.2.3 — Unified Protection Contract (Not Yet Implemented)
- Common read-only domain contract:
  ```kotlin
  enum class ProtectionChannel { CALL, SMS, URL }
  enum class UnifiedRiskLevel { SAFE, SUSPICIOUS, HIGH_RISK, UNKNOWN }
  data class UnifiedProtectionResult(
      val channel: ProtectionChannel,
      val risk: UnifiedRiskLevel,
      val summaryTitle: String,
      val confidenceLabel: String,
      val reasons: List<String>,
      val recommendedActions: List<String>,
      val limitations: String,
      val evaluatedAtEpochMs: Long, // optional local display; no raw PII stored
  )
  ```
- Aggregates Call, SMS, and URL summaries onto the Protect home screen while preserving strict separation of the underlying analysis engines.
