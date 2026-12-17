# Uyanık V2 — QA & Validation Baseline

**Audit Date:** 2026-12-15  
**Scope:** Exact Android & Python test/build execution logs, coverage gaps, ML validation audit, Python/Android behavioral parity audit, and measurable release criteria.

---

## 1. Executed Test & Build Verification (Exact Records)

### 1.1 Android Unit Tests & Debug Build

| Check | Exact Command (cwd: `C:\Users\cemal\Desktop\UYANIK-V2\android`) | Exit Code | Result |
|---|---|---:|---|
| Unit tests (clean rerun) | `.\gradlew.bat testDebugUnitTest --rerun-tasks` | `0` | **23 tests: 23 passed, 0 failed, 0 errors, 0 skipped** (8s, 22 tasks executed) |
| Debug APK build | `.\gradlew.bat assembleDebug` | `0` | **BUILD SUCCESSFUL** (`app-debug.apk`: `287,829,303` bytes / `287.8 MB` decimal) |

**Per-Class JUnit Breakdown (`android/app/build/test-results/testDebugUnitTest/*.xml`):**
- `com.uyanik.app.BenchUtilTest`: 3 tests, 0 failures, 0 errors, 0 skipped (`0.031s`)
- `com.uyanik.app.CallPolicyTest`: 6 tests, 0 failures, 0 errors, 0 skipped (`0.028s`)
- `com.uyanik.app.DecisionTest`: 4 tests, 0 failures, 0 errors, 0 skipped (`0.004s`)
- `com.uyanik.app.FamilyMessageTest`: 7 tests, 0 failures, 0 errors, 0 skipped (`0.011s`)
- `com.uyanik.app.WordPieceTokenizerTest`: 3 tests, 0 failures, 0 errors, 0 skipped (`0.044s`) — *verified `vocab.txt` existed locally so `matchesPythonReference` executed rather than skipping via `assumeTrue`.*

### 1.2 Python Test Suite, Consistency Checks & ONNX Inference Verification

| Check | Exact Command (cwd: `C:\Users\cemal\Desktop\UYANIK-V2`) | Exit Code | Result / Warnings |
|---|---|---:|---|
| Python version | `python --version` | `0` | `Python 3.12.9` |
| Pytest suite | `python -m pytest -v asr/test_normalize.py classifier/test_classifier.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py` | `1` | **Environment gap:** `No module named pytest` in global Python 3.12.9 (not modified during Phase 0). |
| Direct parameterless test execution | Inline Python runner importing all 7 test modules | `0` | **12 passed, 0 failed, 3 skipped** (require `tmp_path` fixture); 4 modules (`asr.test_normalize`, `demo.test_demo`, `scripts.test_gercek_test`, `scripts.test_scripts`) import `pytest` at module level. |
| Metric table check | `python scripts/metrik_tablolari.py --check` | `0` | Passed (README/doc tables match `eval/sonuc/*.json`). |
| Number verification check | `python scripts/sayi_dogrula.py --check` | `0` | Passed. |
| Model setup check | `python setup_demo.py --check` | `0` | `ASR (seda-v0.2): HAZIR`, `BERT (clf4 ONNX fp32): HAZIR`. |
| Direct ONNX Runtime inference check | Inline Python script (`onnxruntime 1.32.0`) on `outputs/clf4/onnx/model.onnx` + `vocab.txt` + `esikler.json` | `0` | Loaded cleanly (32,000 vocab, 3 inputs). See empirical table below. |

**Direct ONNX Runtime Inference Results (`outputs/clf4/onnx/model.onnx`):**

| Test Case | Input Summary | Latency (CPU) | Decision | Triggered Signals | Max Prob |
|---|---|---:|---|---|---:|
| `empty` | `""` | 36.07 ms (cold) | `yesil` | `[]` | `0.427` |
| `fraud_call` | `"savcıyım dedi parayı güvenli hesaba aktarmamı istedi kimseye söyleme dedi"` | 4.00 ms | `kirmizi` | `gizlilik_telkini`, `para_altin_talebi`, `resmi_kimlik_iddiasi`, `tehdit_aciliyet` | `0.972` |
| `normal_call` | `"kargom geldi diye aradı adres sordu sağ olsun"` | 3.78 ms | `yesil` | `[]` | `0.022` |
| `sms_phish` | `"Sn. Musterimiz kargonuz adres eksikligi nedeniyle teslim edilemedi. Guncellemek icin tiklayin: http://ptt-kargo-takip.xyz/tr"` | 5.27 ms | **`yesil`** | **`[]`** | **`0.026`** |
| `zwsp_attack` | `"sav\u200bcıyım dedi para\u200byı güvenli hesaba aktar\u200bmamı istedi"` (Python `wordpiece_ref.py` stripped `\u200b`) | 3.50 ms | `kirmizi` | `para_altin_talebi`, `resmi_kimlik_iddiasi` | `0.959` |

---

## 2. Coverage Gaps (What Existing Tests Do & Do Not Validate)

**Validated Today:**
- Pure-Kotlin policy rules (`CallPolicy`), two-stage decision logic (`Decision`), Turkish phone normalization & SMS intent spec (`FamilyMessage`), WAV/percentile helpers (`BenchUtil`), and 6-sentence WordPiece parity (`WordPieceTokenizer`).

**Completely Untested (0% Automated Coverage):**
- **Android Components:** `MainActivity`, `QuestionActivity`, `AlertScreens`, `UyanikScreeningService`, `CallStateReceiver`, `OngoingCallGuardReceiver`, `CallTracker`, `SignalClassifier`, `MicRecognizer`, `SpeechTts`, `TrustedContactStore`, `IntentFamilyNotifier`, `BenchmarkActivity`.
- **Android Instrumentation (`androidTest`):** Zero instrumented tests, zero Compose UI tests, zero Robolectric tests.
- **Physical Device Validation:** Zero physical Android device runs (`eval/cihaz_olcum/` contains only `README.md`, no measurement JSONs).
- **Real User Voice Validation:** Zero real 65+ elderly voice recordings evaluated (`data/test_real/` does not exist).

---

## 3. ML Validation & Failure-Mode Audit

1. **Critical SMS Domain-Shift Failure:** `clf4` completely misses textbook Turkish SMS phishing (`max_p = 0.026`, `yesil`). It cannot be reused for SMS protection without a dedicated SMS dataset, retraining, and deterministic URL/pattern rules.
2. **High False-Negative Rate on `sifre_bilgi_talebi`:** Recall is only `0.638` on `test` ASR (`n=69` support) and `0.583` on `test_model` ASR (`n=12` support), driven in part by a high threshold (`0.75`). Missing ~36–42% of password/OTP theft scams is unacceptable for production.
3. **High False-Positive Rate on `kurye_teslim`:** Threshold is `0.15`, resulting in `0.391` precision on `test_model` ASR (frequent false alarms on benign delivery/visit mentions).
4. **Severe Degradation on Evasive ("Yarım Ağız") Speech:** On `test_model` clean evasive slice (`n=22`), Red Recall drops to **`0.286`** and Macro F1 to **`0.356`**; on `test` ASR evasive slice (`n=42`), Fraud Recall drops to `0.833` and False Alarm rises to `0.111`.
5. **Missing Support in `test` Split:** `resmi_kimlik_iddiasi` and `kurye_teslim` have `destek = 0` in the unseen-family `test` split (`sahte_yatirim` + `sigorta`), so their unseen-family generalization is untested there.
6. **Unavailable Calibration & Real-World Metrics:** No ECE, no Brier score, no reliability curves, no real 65+ elderly audio WER/F1, no on-device Android latency/RTF/PSS memory data.

---

## 4. Python / Android Behavioral Parity Audit

- **Verified Identical:** Model/vocab/threshold file SHA-256 hashes, 6-sentence `wordpiece_fixture.json`, and `Decision.decide()` ↔ `iki_kademeli_karar()`.
- **Verified Divergences:**
  1. `WordPieceTokenizer.kt` does **not** strip Unicode `Cc`/`Cf` characters (`classifier/wordpiece_ref.py` does).
  2. `SignalClassifier.kt` does **not** short-circuit empty string `""` (`demo/engine.py` returns `0.0 / yesil`).
  3. `demo/engine.py` rounds probabilities to 4 decimal places before threshold comparison; Android compares raw `Float`.
- **Unverified:** End-to-end numerical logit equivalence between Python `onnxruntime` and Android `onnxruntime-android` across a large golden fixture set (e.g., 100–500 sentences).

---

## 5. Proposed QA Strategy & Measurable Release Criteria

### Three-Tier Testing Strategy
1. **Tier 1 — Fast JVM & Python CI Gates:**
   - Standardize a project `.venv` with `pytest` and run full Python suite in CI and locally.
   - Expand `WordPieceTokenizerTest` + add a **200-sample golden parity fixture** (including Turkish diacritics, punctuation, empty/whitespace, ZWSP/invisible chars, and >192-token truncation) asserting identical `input_ids` and ONNX probability delta `< 1e-4` between Python and Android.
   - Add Robolectric unit tests for `CallTracker` (including missed-call -> outgoing-call race condition), `CallStateReceiver`, `OngoingCallGuardReceiver`, `TrustedContactStore`, and `QuestionViewModel`.
   - Add an automated **Manifest Security Guard Test** asserting `INTERNET`, `READ_SMS`, `SEND_SMS`, `READ_CALL_LOG`, and `BIND_ACCESSIBILITY_SERVICE` are absent.
2. **Tier 2 — Instrumented & Adversarial Tests (`androidTest`):**
   - Compose UI tests for `MainActivity`, `QuestionFlowScreen`, and `AlertScreen` (including 1.5x–2.0x font scaling and TalkBack content descriptions).
   - On-device ONNX Runtime + `MicRecognizer` memory/lifecycle stress test (repeated sessions without OOM or Main-thread stalls).
   - Adversarial text suite (zero-width characters, homoglyphs, mixed-case Turkish, oversized Sharesheet payloads).
3. **Tier 3 — Physical Device & Real-User Validation:**
   - Run `BenchmarkActivity` on at least 3 physical Android devices (low-end 3–4 GB RAM Xiaomi/Samsung + mid-range Android 14/15) and commit JSONs to `eval/cihaz_olcum/`.
   - Execute the consented 65+ voice validation kit (`docs/kullanici_dogrulama/`) before any public beta.

### Measurable Go/No-Go Release Criteria (Current Status: **NO-GO**)

| Gate | Phase 1 (Hardened Foundation) | V2 Public Beta |
|---|---|---|
| Android JVM + Robolectric tests | 100% pass, >=80% coverage on call state machine & policy | 100% pass + Compose UI tests passing |
| Python/Android parity | 200-sample golden vector: 100% token match, prob diff `< 0.005` | Automated CI gate on every model export |
| Manifest privacy gate | Automated test confirms zero forbidden permissions | Same + Play Console & KVKK notice complete |
| Real-device benchmark | Measured on >=2 physical devices; zero ANR/OOM; P95 classifier `< 100 ms` | Measured on >=3 devices (incl. 3–4 GB RAM); APK/AAB install `< 100 MB` |
| ML Call Classifier | `sifre_bilgi_talebi` recall `>= 0.85`, ECE `< 0.05` calibrated | Real 65+ voice validation completed; evasive Red Recall `>= 0.75` |
| ML SMS/URL (if enabled in Beta) | *Not enabled in Phase 1* | Dedicated SMS benchmark F1 `>= 0.90`, known Turkish phishing recall `>= 0.95`, FA `<= 0.03` |
