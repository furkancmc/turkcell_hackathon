# Uyanık V2 — Technical Roadmap

**Audit Date:** 2026-12-15  
**Principle:** Reliability, privacy, and elderly-user safety take strict priority over feature count. No new product features should be shipped until Phase 1 hardening and real-device validation pass.

---

## Phased Development Plan

### Phase 1: Foundation Hardening, Security Fixes & Parity (Prerequisite to All V2 Features)
**Goal:** Convert the working hackathon prototype into a crash-safe, memory-safe, privacy-hardened, modular Android codebase with verified Python/Android parity.

- **Workstreams:**
  1. **ML Lifecycle & Performance:**
     - Replace `SignalClassifier.kt` `readBytes()` with file-backed / memory-mapped `OrtSession` extracted once to `filesDir` (or uncompressed asset FD).
     - Move `MicRecognizer` and `SignalClassifier` behind a `@Singleton` lazy-loaded `:core:ml` provider initialized off the Main thread (`Dispatchers.IO`/`Default`).
     - Fix `QuestionActivity` acoustic feedback loop (`onRepeatQuestion` must pause/restart mic), add `ViewModel` + `onNewIntent()`, remove raw `${e.message}` from UI.
  2. **Call State Machine & Reliability:**
     - Rewrite `CallTracker` as an explicit state machine (`IDLE / RINGING_UNKNOWN / ACTIVE_UNKNOWN`) using monotonic `SystemClock.elapsedRealtime()` to eliminate the missed-call -> outgoing-call race condition.
     - Normalize phone numbers to E.164 *before* hashing; replace plaintext salt + 64-bit SHA-256 with Android Keystore **HMAC-SHA256**.
     - Audit `OngoingCallGuardReceiver` alarm reliability on Android 12–15 / OEM battery savers.
  3. **Security & Privacy Hardening:**
     - Migrate `TrustedContactStore` and `CallTracker` to Keystore-backed encrypted storage + add `android:dataExtractionRules` for Android 12+.
     - Validate & E.164-normalize trusted contact phone numbers on save and enforce `FamilyMessage.normalizePhone()` + `try/catch (ActivityNotFoundException)` on `ACTION_DIAL`.
     - Protect `markLastCallerSafe` and external intents behind keyguard dismissal on locked screens; harden `CallStateReceiver` against spoofed explicit intents; enable `isMinifyEnabled = true` for release.
     - Add automated CI **Manifest Privacy Gate** test (forbidding `INTERNET`, `READ_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `BIND_ACCESSIBILITY_SERVICE`).
  4. **Python/Android Parity & QA Infrastructure:**
     - Port Unicode `Cc`/`Cf` stripping + input length cap to `WordPieceTokenizer.kt`; add empty-string short-circuit to `SignalClassifier.kt`; remove pre-threshold rounding in `demo/engine.py`.
     - Add 200-sample golden parity test suite (token IDs + ONNX output tolerance) and Robolectric tests for call receivers/state machine.
     - Set up reproducible local `.venv` with `pytest`.
- **Dependencies:** Phase 0 acceptance by central coordinator.
- **Acceptance Criteria:**
  - 0 ANRs, 0 OOMs on physical device; `SignalClassifier` peak heap spike eliminated.
  - 100% pass on Android JVM + Robolectric + Python `pytest` + 200-sample golden parity suite (`< 0.005` prob diff).
  - All HIGH security findings (`SEC-H1` through `SEC-H4`) remediated and verified.
  - Physical device benchmark JSONs (`eval/cihaz_olcum/`) recorded on >=2 real Android devices.

---

### Phase 2: Real-User Validation, ML Calibration & APK Size Optimization
**Goal:** Validate the core call-protection product with real 65+ Turkish speakers, calibrate ML thresholds, resolve ASR licensing, and shrink app size for elderly installs.

- **Workstreams:**
  1. **Real 65+ Voice & Device Validation:** Run consented pilot using `docs/kullanici_dogrulama/` kit; measure real WER, evasive-speech recall, and usability on Xiaomi/Samsung/Android 14–15 devices.
  2. **ML Calibration & Weak-Signal Improvement:** Expand `sifre_bilgi_talebi` and evasive ("yarım ağız") training data; compute **ECE & Brier scores**; recalibrate thresholds (fix `kurye_teslim=0.15` false positives and `sifre_bilgi_talebi=0.75` false negatives).
  3. **Model & APK Size Reduction:** Benchmark ONNX `fp16` (~59 MB) and static calibrated `int8` on clean + ASR + real-voice sets; switch to Android App Bundle (AAB) per-ABI splits + R8.
  4. **ASR License Migration:** Benchmark `seda-v0.1` (Apache-2.0) vs. `seda-v0.2` (CC-BY-SA-4.0) on real 65+ recordings and plan commercial-safe ASR transition.
  5. **Compliance:** Implement in-app KVKK "Aydınlatma Metni", onboarding consent, and Google Play `USE_FULL_SCREEN_INTENT` / `ROLE_CALL_SCREENING` declarations.
- **Dependencies:** Phase 1 complete.
- **Acceptance Criteria:**
  - Real 65+ voice pilot completed and documented; `sifre_bilgi_talebi` recall `>= 0.85`; ECE `< 0.05`.
  - AAB per-ABI install size `< 100 MB`; on-device classifier P95 `< 100 ms`.
  - Commercial license path for ASR decided.

---

### Phase 3: Modular V2 Product Expansion — Uyanık Protect (Sharesheet SMS + Offline URL) & Uyanık Academy
**Goal:** Expand protection beyond phone calls to SMS phishing and malicious URLs **without** adding `READ_SMS`, `AccessibilityService`, or `INTERNET`, and ship offline fraud-awareness micro-lessons.

- **Workstreams:**
  1. **Modularize Gradle Structure:** Split `:core:ml`, `:core:domain`, `:core:data`, `:core:ui`, `:core:url-inspector`, `:feature:protect-call`, `:feature:protect-sms`, `:feature:academy`.
  2. **Offline URL Inspector (`:core:url-inspector`):** Deterministic offline lexical/structural checks (PSL, Punycode/IDN homographs, Turkish brand lookalikes like `ptt`/`edevlet`/`ziraat`, risky TLDs, `@` spoofing, IP URLs, shorteners). Zero network requests.
  3. **Dedicated Turkish SMS Phishing Dataset & Model:** Collect/curate Turkish SMS phishing corpus (cargo, e-Devlet, bank, tax/icra, fake prize/link) + hard benign SMS; train, calibrate, and export a dedicated compact ONNX model (or multi-domain classifier) paired with deterministic URL escalation rules.
  4. **Android Sharesheet Integration (`:feature:protect-sms`):** Register `ACTION_SEND` (`text/plain`) with strict length caps, `Cc`/`Cf` stripping, disabled link clicking, RAM-only processing, and explainable WCAG AAA verdict cards.
  5. **Uyanık Academy (`:feature:academy`):** 100% offline Turkish audio+visual scam drills and "What to do if you shared a code/money" emergency guides (bounded, deterministic safety assistant).
- **Dependencies:** Phase 2 complete + dedicated SMS/URL dataset & benchmark validated.
- **Acceptance Criteria:**
  - SMS phishing benchmark F1 `>= 0.90`, known Turkish phishing recall `>= 0.95`, false alarm `<= 0.03` (including `ptt-kargo-takip.xyz` class).
  - Zero forbidden permissions added (`INTERNET`, `READ_SMS`, `AccessibilityService` remain absent).
  - Adversarial Unicode/homoglyph/oversized-payload test suite passes 100%.

---

### Phase 4: Uyanık Family (Evaluated Opt-In Expansion — Requires Separate Security ADR)
**Goal:** Evaluate whether automated trusted-contact alerts (FCM / BiP / push) are needed beyond local `ACTION_DIAL` + `ACTION_SENDTO`.

- **Gate:** Requires a **separately approved Architectural Decision Record (ADR)**, threat model, explicit user opt-in consent, and strict guarantee that **only minimal alert metadata** (never call audio, never SMS content, never raw phone numbers) leaves the device if `INTERNET` is ever introduced.
- **Alternative (Zero-Internet):** Keep Uyanık Family 100% local (multi-contact trusted list, one-tap dial, one-tap prefilled SMS/WhatsApp share).

---

## Phase 1 Preparation Proposal (Ready After Phase 0 Acceptance)
Once Phase 0 is accepted by the central coordinator, Phase 1 should start with:
1. Creating a dedicated Python `.venv` (`requirements-demo.txt` + `pytest`) so both Python and Android tests run cleanly locally.
2. Opening a Phase 1 engineering checklist covering `SEC-H1..H4`, `SignalClassifier` file-backed ORT + singleton, `MicRecognizer` background init, `CallTracker` state machine, and `WordPieceTokenizer.kt` `Cc`/`Cf` parity.
3. Preparing a physical Android test device to run `BenchmarkActivity` and establish the real-hardware baseline before refactoring.
