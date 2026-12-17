# Uyanık V2 — Phase 0 Technical Audit

**Audit Date:** 2026-12-15  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Git Branch:** `feature/uyanik-v2-foundation` (HEAD `5ee19fb`)  
**Scope:** Read-only discovery, verification, ML pipeline audit, and technical debt inventory. No application source code was modified.

---

## 1. Executive Summary & Repository Baseline

**Verified Facts:**
- **Origin & Mission:** Uyanık (originally built for the Turkcell "Yarının Teknoloji Liderleri" 2026–2027 competition, Apache-2.0 for code/docs) is a privacy-first, 100% offline Turkish telephone fraud protection assistant targeting 65+ elderly users.
- **Current Build Toolchain (verified against workspace files):**
  - Android: Kotlin `2.0.21`, Jetpack Compose BOM `2024.10.01`, AGP `8.7.3`, Gradle `8.9`, `compileSdk = 35`, `targetSdk = 35`, `minSdk = 29`, Java `17`, `onnxruntime-android:1.20.0`, `sherpa-onnx-static-link-onnxruntime-2.0.3.aar` (`39,999,115` bytes).
  - Python: `Python 3.12.9`, `onnxruntime 1.32.0` (verified in local runtime). Note: `pytest` is **not** installed in the current global Python 3.12.9 environment.
  - Debug APK (`android/app/build/outputs/apk/debug/app-debug.apk`): `287,829,303` bytes (`287.8 MB` decimal / `274.5 MiB`), matching `eval/sonuc/android_apk.json` to the exact byte.
- **CI Workflows:** `.github/workflows/android.yml` (runs `setup_demo.py --android`, `testDebugUnitTest`, `assembleDebug`) and `.github/workflows/python.yml` (runs `setup_demo.py --check`, `metrik_tablolari.py --check`, `sayi_dogrula.py --check`, `pytest`).

---

## 2. What the Application Currently Does (Verified Functionality)

Uyanık implements a **3-layer, call-audio-free** protection model on Android (plus an offline Python desktop web demo in `demo/`):

1. **Layer 1 — Ongoing Unknown Call "Keep-on-the-Line" Guard:**
   - `UyanikScreeningService` (`CallScreeningService`, never blocks calls) checks if an incoming number is in `ContactsContract.PhoneLookup` (`READ_CONTACTS`) or the local salted-hash whitelist (`CallTracker.isSafeHash`). If neither, it marks `bekleyen_bilinmeyen = true` with a 16-hex-char salted SHA-256 hash.
   - `CallStateReceiver` listens for `PHONE_STATE` `OFFHOOK` and schedules `OngoingCallGuardReceiver` via `AlarmManager.set(RTC_WAKEUP, ...)` at **4 minutes** (calm reminder notification) and **6 minutes** (actionable notification via `IntentFamilyNotifier` that opens the user's SMS app with a prefilled `smsto:` message).
2. **Layer 2 — One-Tap Voice Advisor (`"Biri Aradı / Şüphelendim"`):**
   - `MainActivity` launches `QuestionActivity` (`EXTRA_POST_CALL = false`).
   - `SpeechTts` reads the Turkish prompt aloud -> `MicRecognizer` streams 16 kHz mono PCM in RAM only into `sherpa-onnx` (`seda-v0.2` int8) -> `SignalClassifier` runs `clf4` ONNX `fp32` (`turkish-small-bert-uncased`) -> `Decision.decide()` maps 6 multi-label signals to `GREEN` / `YELLOW` / `RED`.
   - `AlertScreens` displays WCAG AAA high-contrast output with TTS replay, one-tap `ACTION_DIAL` to the trusted contact (`YELLOW`/`RED`), and one-tap `ACTION_SENDTO` `smsto:` (`RED` only).
3. **Layer 3 — Smart Post-Call Check:**
   - On `PHONE_STATE` `IDLE`, `CallStateReceiver` cancels ongoing alarms and calls `CallTracker.onEnded()`. If the call was unknown, not in `guvenli_hashler`, and lasted `>= minSeconds` (default 45s; configurable 30/45/60s), it posts a high-priority full-screen intent notification (`USE_FULL_SCREEN_INTENT`) opening `QuestionActivity` (`EXTRA_POST_CALL = true`) with a `"Tanıdığımdı, Bir Daha Sorma"` whitelist button.

---

## 3. Production-Quality vs. Prototype Classification

| Component / Module | Classification | Evidence |
|---|---|---|
| `CallPolicy.kt`, `Decision.kt`, `FamilyMessage.kt`, `WordPieceTokenizer.kt` | **Near-Production Core** | Pure Kotlin, Android-independent, unit-tested (20/23 tests). Minor parity fix needed in `WordPieceTokenizer.kt` (`Cc`/`Cf` stripping). |
| `UyanikTheme.kt`, `AlertScreens.kt` | **Solid UI Prototype** | Thoughtful 65+ WCAG AAA palette, large typography, honest badges. Lacks Compose UI tests, TalkBack semantics audit, and dynamic font-scaling verification. |
| `MainActivity.kt`, `QuestionActivity.kt` | **Hackathon Prototype** | No `ViewModel`, no DI, `refresh` counter state hack, Main-thread ASR load, per-run 118 MB `ByteArray` classifier load, acoustic feedback bug on `onRepeatQuestion`, missing `onNewIntent`. |
| `CallTracker.kt`, `CallStateReceiver.kt`, `OngoingCallGuardReceiver.kt` | **Fragile Prototype** | Plaintext `SharedPreferences`, wall-clock `System.currentTimeMillis()`, inexact `AlarmManager.set()`, missed-call -> outgoing-call race condition, unnormalized phone hashing. |
| `SignalClassifier.kt`, `MicRecognizer.kt`, `SpeechTts.kt` | **Prototype** | No singleton lifecycle, heap-allocated 118 MB ONNX `ByteArray`, no empty-string guard in classifier, no physical device verification. |
| `TrustedContactStore.kt`, `IntentFamilyNotifier.kt` | **Prototype** | Plaintext storage, zero validation on `save()`, `callAction` bypasses `FamilyMessage.normalizePhone()`. |
| `demo/` (`app.py`, `engine.py`, `index.html`) | **Working Demo** | Clean offline web demo; minor threshold rounding divergence in `engine.py`. |
| `classifier/`, `data/`, `eval/`, `scripts/` | **Strong Research Pipeline** | Reproducible leakage-free splits, multi-seed eval, automated JSON-to-Markdown metric checks (`metrik_tablolari.py`, `sayi_dogrula.py`). 100% synthetic data only. |

---

## 4. Critical Bugs, Incomplete Functionality & Technical Debt

### Verified Code Bugs (Android)
1. **Heap Spike / OOM Risk (`SignalClassifier.kt:21`):** `am.open(modelAsset).use { it.readBytes() }` reads the full 118.2 MB `model.onnx` into a JVM `ByteArray` on every `QuestionActivity.start()`, then closes the session immediately after 1 inference.
2. **Main-Thread Blocking / ANR Risk (`QuestionActivity.kt:139`):** `MicRecognizer(this@QuestionActivity)` loads ~72.8 MB of `seda-v0.2` ONNX files synchronously on the UI thread inside `lifecycleScope.launch`.
3. **Acoustic Feedback Loop (`QuestionActivity.kt:99`):** Clicking `"Soruyu Tekrar Oku"` invokes `tts.say(activeQuestion)` *while* `MicRecognizer.listen()` is actively recording — feeding TTS phrases containing `"polis, savcı, banka, para, altın, şifre"` directly into ASR.
4. **Missed-Call -> Outgoing-Call Race Condition (`CallTracker.kt:70-85`):** If an unknown incoming call rings and is missed (`bekleyen_bilinmeyen = true`, `cevap_zamani = 0`), `clearPending()` only runs after 2 minutes. An outgoing call placed within 2 minutes triggers `OFFHOOK`, setting `cevap_zamani` and misclassifying the user's outgoing call as an unknown incoming call.
5. **Wall-Clock & Inexact Alarm Fragility (`CallTracker.kt:93`, `OngoingCallGuardReceiver.kt:68-69`):** Uses `System.currentTimeMillis()` (susceptible to NTP/clock shifts) and `AlarmManager.set(RTC_WAKEUP, ...)` (inexact on Android 12+ / Doze).
6. **Phone Hash Format Drift (`CallPolicy.kt:35-39`):** `hashWithSalt` only calls `number.trim()`, not E.164 normalization (`0532...` vs `+90532...` yield different hashes, breaking the safe-caller whitelist).
7. **`singleTop` Without `onNewIntent` (`AndroidManifest.xml:27`, `QuestionActivity.kt`):** Re-delivering a full-screen notification intent while `QuestionActivity` is active does not update `isPostCall` or restart the flow.
8. **Unvalidated Dial Intent (`QuestionActivity.kt:66-67`):** `callAction` uses `Uri.parse("tel:" + Uri.encode(trusted.phone))` without `FamilyMessage.normalizePhone()` and without catching `ActivityNotFoundException`.
9. **Release Build Minification Disabled (`android/app/build.gradle.kts:19`):** `release { isMinifyEnabled = false }`.

### Incomplete Functionality & Dead/Duplicate Logic
- **Zero Physical Device Verification:** App has never been validated on real Android hardware (OEM background restrictions on Xiaomi/Samsung/Huawei, `ROLE_CALL_SCREENING`, Turkish TTS voice pack availability, on-device RTF/PSS).
- **Duplicate Logic Across Languages:** `Decision.kt` ↔ `classifier/common.py`, `WordPieceTokenizer.kt` ↔ `classifier/wordpiece_ref.py`, signal descriptions in `Decision.kt` ↔ `demo/engine.py`.
- **Untested / Research-Only Directories:** `teacher/` (`compare_llms.py`, `lora_train.py`) and `tts/synthesize.py` are offline research utilities not wired into the Android runtime.
- **License Debt:** `seda-v0.2` (`atasoglu/seda-v0.2`) is licensed **CC-BY-SA-4.0** (share-alike for model files), which complicates commercial/closed distribution (acknowledged in `ROADMAP.md`).

---

## 5. Machine Learning Pipeline Audit

### 5.1 Model & Asset Inventory (Bit-for-Bit Parity Verified)
All ONNX and vocabulary assets in `android/app/src/main/assets/` match `outputs/clf4/onnx/` and `models/seda-v0.2/` with **identical SHA-256 hashes**:

| Asset | Size (Bytes) | SHA-256 Prefix | Role |
|---|---:|---|---|
| `clf4/onnx/model.onnx` == `assets/classifier/model.onnx` | 118,186,569 | `848EF467CC752ECD` | `turkish-small-bert-uncased` fp32, 6 multi-label logits, `MAX_LEN=192` |
| `clf4/onnx/esikler.json` == `assets/classifier/esikler.json` | 252 | `3DDEABD55383AAC3` | Per-signal sigmoid thresholds |
| `clf4/onnx/tokenizer/vocab.txt` == `assets/classifier/vocab.txt` | 262,620 | `897AC58F86780D3A` | 32,000-entry WordPiece vocab |
| `seda-v0.2/encoder.int8.onnx` == `assets/seda/encoder.int8.onnx` | 70,478,003 | `CAE04EC40A7505A3` | Zipformer int8 ASR encoder |
| `seda-v0.2/decoder.onnx` == `assets/seda/decoder.onnx` | 2,093,081 | `D108635FA0D598DD` | Transducer decoder |
| `seda-v0.2/joiner.int8.onnx` == `assets/seda/joiner.int8.onnx` | 259,417 | `ED933990D058F3D1` | Transducer joiner |
| `seda-v0.2/tokens.txt` == `assets/seda/tokens.txt` | 5,203 | `F6E134FA357558D0` | ASR token table |

### 5.2 Thresholds & Verified Evaluation Metrics (`clf4` ONNX `fp32`, `seed=123`)
- **Thresholds (`esikler.json`):** `resmi_kimlik_iddiasi: 0.30`, `para_altin_talebi: 0.45`, `gizlilik_telkini: 0.75`, `tehdit_aciliyet: 0.40`, `sifre_bilgi_talebi: 0.75`, `kurye_teslim: 0.15`.
- **Synthetic Audio Baseline (`eval/sonuc/ses_ozet.json`):** 1,099 synthetic records (4.58 hours), `seda-v0.2` mean WER **9.71%** (median **7.14%**).
- **Verified Test Splits (`eval/sonuc/clf4_onnx_fp32_kiyas.json`, `clf4_dilim.json`):**
  - `test` (n=167, unseen family `sahte_yatirim` + `sigorta`, ASR): Fraud Recall `0.942`, Red Recall `0.857`, False Alarm `0.063`, Red FA `0.016`, Macro F1 `0.818`. *Warning: `resmi_kimlik_iddiasi` and `kurye_teslim` have `destek = 0` in `test`.*
  - `test_model` (n=82, unseen LLM `gemma-4-31b`, ASR): Fraud Recall `0.961`, Red Recall `0.829`, False Alarm `0.000`, Macro F1 `0.714`. Per-class weaknesses: `kurye_teslim` Precision `0.391` (threshold `0.15`), `sifre_bilgi_talebi` Recall `0.583` (threshold `0.75`).
  - **Evasive Speech (`"yarım ağız"`):** On `test` ASR (n=42), Fraud Recall drops to `0.833`, Red Recall `0.667`, FA `0.111`. On `test_model` clean (n=22), Red Recall drops to **`0.286`**, Macro F1 **`0.356`**.
- **Quantization Decision (`eval/sonuc/clf4_onnx_olcum.json`):** Dynamic `int8` reduced size from `118.2 MB` to `79.8 MB` (65.5 MB embedding table unquantized) but caused max logit drift `0.5105` and dropped clean `test` Macro F1 by **12.9 points** (`0.802 -> 0.673`). Therefore `fp32` was retained (`~3.0 ms/sample` on desktop AMD64 CPU).

### 5.3 Suitability of Current Classifier for SMS Fraud Detection (CRITICAL FINDING)
**Verified Empirical Result:** Running `outputs/clf4/onnx/model.onnx` via `onnxruntime 1.32.0` on a classic Turkish cargo-phishing SMS:
> `"Sn. Musterimiz kargonuz adres eksikligi nedeniyle teslim edilemedi. Guncellemek icin tiklayin: http://ptt-kargo-takip.xyz/tr"`

produced **`karar = yesil`, `sinyaller = []`, `max_p = 0.026`** (`5.27 ms`).

**Conclusion:** The current `clf4` model is **NOT suitable for SMS phishing detection**. It was trained exclusively on first-person elderly spoken call retellings (`"savcıyım dedi..."`, `"bankadan aradılar..."`), not short second-person SMS templates containing URLs, brand spoofing, cargo/debt/e-Devlet links, or obfuscated text. SMS protection in Uyanık V2 requires a **dedicated SMS/URL training corpus, domain-specific labels (e.g., phishing link, brand impersonation, fake debt/cargo), deterministic offline URL heuristics, and separate calibration**.

### 5.4 Unavailable Metrics (Explicitly Reported — Not Fabricated)
The following metrics are **UNAVAILABLE** in the current repository and must be measured before any production/beta release:
- Probability calibration metrics (**ECE**, **Brier score**, reliability diagrams).
- Real 65+ elderly human voice ASR WER and end-to-end classifier F1/recall.
- Physical Android device measurements: ONNX cold-start load time, warm inference P50/P95 latency, `seda-v0.2` real-time factor (RTF), and peak PSS memory.
- SMS phishing / malicious URL benchmark precision, recall, and false-positive rate.
- Adversarial robustness metrics (zero-width characters, homoglyphs, typos, code-switching).

---

## 6. Python / Android Behavioral Parity Summary

| Aspect | Python (`classifier/` & `demo/engine.py`) | Android (`com.uyanik.app.ml`) | Parity Status |
|---|---|---|---|
| Model weights & vocab | `outputs/clf4/onnx/*` | `assets/classifier/*` | **EXACT** (SHA-256 identical) |
| Decision rule | `classifier/common.py:iki_kademeli_karar` | `Decision.kt:decide` | **EXACT** (verified by code + tests) |
| Turkish lowercasing | `I->ı, İ->i`, `.lower()`, whitespace collapse | `I->ı, İ->i`, `lowercase(ROOT)`, whitespace collapse | **EXACT** |
| Unicode `Cc`/`Cf` stripping | **Stripped** in `wordpiece_ref.py:24` | **NOT stripped** in `WordPieceTokenizer.kt:63` | **DIVERGENT** (ZWSP evasion risk on SMS) |
| Empty string `""` | Short-circuited to `0.0 / yesil` in `engine.py:295` | Runs ONNX `[CLS][SEP]` (`max_p=0.427`, currently `yesil`) | **DIVERGENT** |
| Threshold comparison | `engine.py` rounds `probs` & `esikler` to 4 decimals | Raw `Float >= Float` in `SignalClassifier.kt:44` | **MINOR DIVERGENCE** |
| Numerical ONNX output parity | Desktop `onnxruntime 1.32.0` | Mobile `onnxruntime-android 1.20.0` | **UNVERIFIED** (no golden-logit Android test) |
