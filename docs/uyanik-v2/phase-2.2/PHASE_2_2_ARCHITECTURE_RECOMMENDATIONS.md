# Uyanık V2 — Phase 2.2 Architecture Recommendations

**Date:** 2026-12-16  
**Scope:** Concrete architectural patterns for Phase 2.2 increments, preserving Uyanık's strict offline-first (`NO INTERNET`, `NO READ_SMS`, `NO AccessibilityService`, `NO READ_CALL_LOG`) and zero-bloat principles.

---

## 1. Non-Simultaneous ML Residency Architecture (`ModelSlot` LRU=1 + `onTrimMemory`)

### Problem
In Phase 2.1, `emulator-5554` measurements proved that holding both `MicRecognizerRuntime.shared` (`seda-v0.2`, ~170 MB PSS) and `ClassifierRuntime.shared` (`clf4` fp32, ~202 MB PSS) resident simultaneously reaches **`431.6 MB` PSS / `565.2 MB` VmRSS** — exceeding the `< 400 MB` ASR RSS threshold and creating LMK eviction risk on 3–4 GB elderly phones.

### Key Architectural Insight
Uyanık's voice pipeline is **strictly sequential** — `seda-v0.2` ASR and `clf4` ONNX **never** execute concurrently and share **zero** weights:
```text
TTS Prompt (SpeechTts)
   └─▶ ASR Capture (MicRecognizerRuntime — seda-v0.2)
          └─▶ [Release ASR native recognizer]
                 └─▶ Classification (ClassifierRuntime — clf4 ONNX)
                        └─▶ AlertScreen + TTS Response
                               └─▶ [onTrimMemory / background -> Release Classifier]
```

### Recommended Design (`ModelSlot` Orchestrator)
1. **Mutual-Exclusion `ModelSlot` (LRU=1):** Before `ClassifierRuntime` initializes its `OrtSession`, it requests `MicRecognizerRuntime.releaseIfIdle()`. Before `MicRecognizerRuntime` initializes `OnlineRecognizer`, it requests `ClassifierRuntime.releaseIfIdle()`. Peak native residency is bounded by `max(seda-v0.2, clf4)` (~262–310 MB PSS / `< 380 MB` VmRSS) instead of `sum(seda-v0.2 + clf4)` (`565.2 MB` VmRSS).
2. **`UyanikApplication` `ComponentCallbacks2.onTrimMemory()`:** On `TRIM_MEMORY_UI_HIDDEN` or `TRIM_MEMORY_RUNNING_LOW`, dispose whichever native runtime is currently idle so background steady-state memory returns to `~60–160 MB`.
3. **Latency Mitigation:** Show a calm, clear elderly-friendly status step (`"Cihaz içinde inceliyorum…"`) during classifier load; in Increment 4, benchmark `fp16` ONNX (~59 MB) which cuts both load time and native RAM roughly in half without accuracy loss.
4. **Cache Integrity:** Store a lightweight asset metadata marker (`asset_size` + `versionCode` / `buildId`) alongside `noBackupFilesDir/ml_cache/classifier/model.onnx` so model updates always refresh the cache.

---

## 2. Native Android Keystore AES-256-GCM Storage (`SEC-M1` Remediation)

### Why NOT `EncryptedSharedPreferences`
Google deprecated `androidx.security:security-crypto`, and it pulls in Tink/Conscrypt dependencies that add APK size and Robolectric complexity.

### Recommended Design (`SecurePrefsCipher`)
- **Key:** Non-exportable `AndroidKeyStore` `AES/GCM/NoPadding` 256-bit key (`uyanik_contact_aes_v1`, `setRandomizedEncryptionRequired(true)`, `setUserAuthenticationRequired(false)` so `OngoingCallGuardReceiver` / `IntentFamilyNotifier` can build safe notifications while locked).
- **Envelope Format:** `v1:<base64(12-byte IV)>:<base64(ciphertext+128-bit GCM tag)>` with Associated Authenticated Data (AAD) bound to the preference key name (`"uyanik_yakin:yakin_ad"`, `"uyanik_yakin:yakin_tel"`) preventing field-swapping attacks.
- **Migration & Fail-Closed:** On first `load()`/`save()`, if legacy plaintext `yakin_ad`/`yakin_tel` exist, migrate to `yakin_ad_enc`/`yakin_tel_enc` and remove plaintext keys immediately. If `AEADBadTagException` or `KeyPermanentlyInvalidatedException` occurs, fail closed (return empty `TrustedContact`, never fall back to plaintext).
- **Testability:** Inject `CipherProvider` interface (mirroring `CallerHmacKeyProvider`) so Robolectric/JVM tests deterministically verify round-trip, tamper detection, key invalidation, and plaintext migration.

---

## 3. Elderly-Safe Voice Flow & Empty-Speech Handling

- **Current Risk:** If an elderly user speaks too quietly or pauses before `AudioRecord` captures words, `heard` is blank → `SignalClassifier` returns `GREEN` (`"SORUN GÖRÜNMÜYOR"`), potentially giving false reassurance after a real scam call.
- **Architectural Fix:** Keep `SignalClassifier.classify("") -> GREEN` intact for pure ML/parity contract, but handle empty/blank ASR transcript at the **orchestration layer (`QuestionViewModel`)** by transitioning to a dedicated gentle retry state (`"Sesinizi duyamadım. Lütfen tekrar anlatın."`) with TTS + large `"Tekrar Dene"` button.

---

## 4. ML Calibration & SMS Separation Architecture

- **Call Classifier (`clf4`):** Add post-hoc **Temperature Scaling** (1 scalar parameter per class learned on `val`, zero extra runtime cost — just divide logit by `T_i` before sigmoid) + ECE/Brier evaluation before touching any production model weights.
- **SMS Protection (Future Phase 3 — Strictly Separate):** Preserve complete architectural separation between call-retelling classification (`clf4`) and future Android Sharesheet SMS + offline URL inspection. Never route SMS text through `clf4`.
- **Zero-Network Invariant:** Reject any "on-demand model download" proposal. All models ship bundled in the APK/AAB (or Play Asset Delivery offline packs if ever approved by a separate ADR) while keeping `android.permission.INTERNET` permanently absent.

---

## 5. Protect-Centered Product & UX Architecture (Product Vision Update)

### 5.1 Information Architecture (Protect Primary + 3 Secondary Areas)
Uyanık V2 uses a **Protect-centered home screen** designed for **65+ elderly users** (large typography, WCAG AAA high contrast, large touch targets >= 56–74 dp, simple Turkish, minimal cognitive load, persistent labeled navigation without hidden drawers):

```mermaid
flowchart TD
    HOME["PROTECT (Primary Home Screen)\n• 4-State Security Status Card\n• One-Tap 'Biri Aradı / Şüphelendim'\n• Call Protection Status\n• Suspicious Message (Sharesheet)\n• URL / Link Inspector (Offline)\n• Recent Local Security Events"]

    HOME --> ASST["ASSISTANT (Secondary)\n• Voice & Text Interaction\n• Fraud Awareness Guidance\n• Reuses LocalAiEngine (seda-v0.2 + clf4 + TTS)"]
    HOME --> FAM["FAMILY (Secondary)\n• Trusted Contacts (Encrypted AES-256-GCM)\n• User-Initiated Help (ACTION_DIAL / ACTION_SENDTO)\n• Permission-Controlled Safety Notifications"]
    HOME --> ACAD["ACADEMY (Secondary)\n• Short Turkish Scam Examples\n• Audio-Supported Lessons (Local SpeechTts)\n• Offline Interactive Drills"]
```

### 5.2 Mandatory 4-State Security Status Model (Never Imply "Completely Safe")
| State | Visual Tone | Honest Turkish Copy Direction | Prohibited Copy |
|---|---|---|---|
| **1. No Known Threat Detected** | Calm Safe Green | *"Bilinen bir tehdit bulunmadı — yine de para veya şifre isteyenlere dikkat edin."* | Never say *"Tamamen güvendesiniz"* ("You are completely safe") |
| **2. Warning Requiring Attention** | High-Contrast Amber | *"Dikkat edilmesi gereken işaretler var."* | Ambiguous jargon |
| **3. High-Risk Finding** | High-Contrast Danger Red | *"Yüksek riskli dolandırıcılık işareti!"* + immediate dial/SMS actions | Silent dismissal |
| **4. Not Yet Analyzed / Status Unavailable** | Calm Neutral Slate/Navy | *"Henüz incelenmedi / Hazırlanıyor"* (clearly distinguishes unanalyzed/loading from "safe" or "error") | Misleading green checkmark |

### 5.3 Shared Local AI Reuse (`LocalAiEngine` Across Protect & Assistant)
Preserve all existing strategic AI components (`seda-v0.2`, `sherpa-onnx`, `clf4` ONNX fp32, `WordPieceTokenizer`, `Decision.kt`, `SpeechTts`) behind a single **`LocalAiEngine`** facade owning `ModelSlot` (LRU=1):
- **Protect** calls `LocalAiEngine.transcribe()` → `LocalAiEngine.classifyCall()` → `Decision.decide()` → `SpeechTts`.
- **Assistant** reuses the **exact same** `LocalAiEngine` for voice/text scam Q&A and bounded Turkish safety guidance — **zero duplicate model instances, zero cloud AI calls for private call/SMS/voice content**.
- **Recent Security Events Privacy Rule:** Store only **minimal, non-PII local event summaries** (timestamp, event type, alert level `GREEN`/`YELLOW`/`RED`, signal categories) — **never** store raw call audio, raw phone numbers, or raw pasted SMS text on disk.
