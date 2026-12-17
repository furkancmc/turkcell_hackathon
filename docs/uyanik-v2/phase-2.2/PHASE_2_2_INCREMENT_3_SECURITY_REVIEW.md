# UYANIK V2 — PHASE 2.2 INCREMENT 3: SECURITY REVIEW

**Phase:** Phase 2.2 — Increment 3  
**Branch:** `feature/uyanik-v2-foundation`  
**Independent GLM Review Status:** `UNAVAILABLE — HTTP 503 model_capacity_exhausted` (`request_id: 01402928-3eaa-4cbb-8bcf-d0ff5774dddd`) — honestly documented without fabrication.

---

## 1. False-GREEN Threat Remediation

### Threat Identified
In an anti-fraud application for elderly users, a **False-GREEN** (reporting "no problem detected" when speech was never actually captured or understood) is a high-impact safety failure: an elderly user experiencing a scam call with a muted/noisy mic or cancelled ASR session could be falsely reassured.

### Remediated Controls
| Failure / Adversarial Input | Previous Behavior | Increment 3 Behavior | Verification |
|---|---|---|---|
| Empty ASR output (`""`) | Classified as `Alert.GREEN` | Short-circuited by `VoiceInputGuard` → `VoiceAnalysisOutcome.UnrecognizedSpeech` → `Phase.Unrecognized` (`"Sesinizi anlayamadım. Lütfen tekrar deneyin."`) | `VoiceUxAndAccessibilityTest` |
| Whitespace-only (`"   \t\n "`) or punctuation-only (`"... !?"`) | Classified as `Alert.GREEN` | Short-circuited before `SignalClassifier` (`0` classifier calls) → `Phase.Unrecognized` | `VoiceUxAndAccessibilityTest` |
| ASR runtime exception (`AudioRecord` / Sherpa failure) | `Phase.Failed` | `Phase.Failed("Sesli inceleme başlatılamadı. Lütfen tekrar deneyin.")`, releases mic lock, never `Alert.GREEN` | `VoiceUxAndAccessibilityTest` |
| Coroutine cancellation (`CancellationException`) | Propagated | Propagated cleanly, releases mic lock, never transitions to `Alert.GREEN` | `VoiceUxAndAccessibilityTest`, `RuntimeAndFlowTest` |
| Valid non-empty speech with 0 fraud signals | `"SORUN GÖRÜNMÜYOR"` | `"BİLİNEN TEHDİT BULUNAMADI"` + cautionary reminder (`"Yine de para, altın ya da şifre isteyenlere dikkat edin."`) | `VoiceUxAndAccessibilityTest`, `AlertScreens.kt` |

---

## 2. Preserved Security Invariants

- **Component Exposure (`QuestionActivity`):** Remains `android:exported="false"` — independently re-verified during emulator testing (`adb shell am start -n com.uyanik.app/.ui.QuestionActivity` was rejected by Android `ActivityTaskSupervisor` with `SecurityException: not exported`).
- **Lock-Screen Privacy (`SEC-H4`):** `LockScreenGuard.visibleRelativeName()` continues to scrub trusted-contact names from UI and TTS when the device is locked; `runAfterUnlock()` continues to gate dial/SMS/whitelist actions.
- **Manifest Permissions:** `ManifestSecurityTest` (3/3 passed) confirms zero prohibited permissions (`NO INTERNET`, `NO READ_SMS`, `NO SEND_SMS`, `NO READ_CALL_LOG`, `NO AccessibilityService`) and `BIND_SCREENING_SERVICE` intact.
- **Increment 2 Encryption & KVKK Controls:** `TrustedContactStore` AES-256-GCM encryption, fail-closed `NEEDS_RECOVERY`, and `LocalDataCleaner` remain intact (11/11 tests passed).
- **Offline-First & Zero Data Retention:** No audio recorded to disk, no network calls, no cloud AI.

---

## 3. Residual Risks

1. **Independent GLM (`glm-5.3`) Security Review:** Unavailable during this cycle due to `HTTP 503 model_capacity_exhausted` (`request_id: 01402928-3eaa-4cbb-8bcf-d0ff5774dddd`).
2. **Short Low-Information Transcripts:** A single recognized filler word (e.g. `"alo"`) still passes `VoiceInputGuard.isUsableTranscript()` and reaches the classifier; evaluating minimum semantic content / ML confidence calibration belongs to the dedicated ML quality & calibration workstream.
3. **Physical-Device TalkBack & Audio-Focus Edge Cases:** Remains open under Phase 2.1 physical device validation.
