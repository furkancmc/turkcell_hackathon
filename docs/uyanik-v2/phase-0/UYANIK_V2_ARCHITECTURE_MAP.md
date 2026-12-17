# Uyanık V2 — Architecture Map

**Audit Date:** 2026-12-15  
**Scope:** Current system component/dependency mapping, architectural weaknesses, evaluation of proposed V2 capabilities, and recommended modular V2 architecture.

---

## 1. Current Architecture Map (Verified)

The Android application is currently a **single-module Gradle monolith** (`android/app`, package `com.uyanik.app`) with no Dependency Injection framework, no `ViewModel` layer, and no database.

```mermaid
flowchart TD
    subgraph AndroidOS["Android OS Events & Permissions"]
        CS["CallScreeningService\n(ROLE_CALL_SCREENING + READ_CONTACTS)"]
        PS["PHONE_STATE Broadcast\n(READ_PHONE_STATE)"]
        AM["AlarmManager\n(RTC_WAKEUP inexact)"]
        MIC["AudioRecord MIC\n(RECORD_AUDIO)"]
    end

    subgraph CallLayer["com.uyanik.app.call"]
        USS["UyanikScreeningService"]
        CSR["CallStateReceiver"]
        OGR["OngoingCallGuardReceiver"]
        CT["CallTracker\n(Plaintext SharedPreferences)"]
        CP["CallPolicy\n(Pure Kotlin)"]
    end

    subgraph UILayer["com.uyanik.app.ui & MainActivity"]
        MA["MainActivity\n(Compose, refresh counter)"]
        QA["QuestionActivity\n(singleTop, showWhenLocked)"]
        AS["AlertScreens + UyanikTheme"]
    end

    subgraph MLLayer["com.uyanik.app.ml & speech"]
        TTS["SpeechTts\n(Android TTS tr-TR)"]
        MR["MicRecognizer\n(sherpa-onnx seda-v0.2 72.8 MB)"]
        SC["SignalClassifier\n(ORT Mobile clf4 118.2 MB)"]
        WPT["WordPieceTokenizer"]
        DEC["Decision"]
    end

    subgraph NotifyLayer["com.uyanik.app.notify"]
        TCS["TrustedContactStore\n(Plaintext SharedPreferences)"]
        FM["FamilyMessage\n(Pure Kotlin)"]
        IFN["IntentFamilyNotifier\n(ACTION_SENDTO smsto:)"]
    end

    CS --> USS --> CT
    CT --> CP
    PS --> CSR --> CT
    CSR --> AM --> OGR --> CT
    OGR --> IFN
    CSR -- "Full-Screen Intent (POST_NOTIFICATIONS)" --> QA
    MA --> CT
    MA --> TCS
    MA -- "Manual Trigger" --> QA
    QA --> AS
    QA --> TTS
    QA -- "Instantiates on Main Thread!" --> MR
    MIC --> MR
    QA -- "Loads 118 MB ByteArray per run!" --> SC
    SC --> WPT
    SC --> DEC
    QA --> TCS
    QA --> IFN
    IFN --> FM
    IFN --> TCS
```

---

## 2. Current Architectural Weaknesses (Verified Facts + GEMMA/DEEPSEEK Consensus)

1. **No ML Lifecycle Management:** Both `MicRecognizer` (~72.8 MB) and `SignalClassifier` (118.2 MB) are instantiated and destroyed on every `QuestionActivity.start()`. `SignalClassifier` reads `model.onnx` into a JVM `ByteArray`, risking OOM on 3–4 GB elderly smartphones, while `MicRecognizer` loads on the Main thread (ANR risk).
2. **State & Lifecycle Fragility:** Neither `MainActivity` nor `QuestionActivity` uses `ViewModel`. Screen rotation or font-size changes destroy active coroutines and reload models. `CallTracker` uses non-atomic plaintext `SharedPreferences` across processes/receivers.
3. **Call State Machine Flaws:** No explicit state machine distinguishing `RINGING -> IDLE` (missed) from `RINGING -> OFFHOOK -> IDLE` (answered) or outgoing calls; relies on a 2-minute wall-clock timeout (`System.currentTimeMillis()`).
4. **OEM & Android 12+ Alarm Fragility:** `AlarmManager.set(RTC_WAKEUP)` is inexact under Doze/OEM battery savers, making the 4-minute and 6-minute ongoing-call guards unreliable on Xiaomi, Samsung, and Huawei devices.
5. **APK Size Bottleneck:** `287.8 MB` debug APK (`clf4` fp32 118.2 MB + `seda-v0.2` 72.8 MB + `sherpa-onnx` AAR 40.0 MB + `onnxruntime-android` dual-ABI, `isMinifyEnabled = false`).
6. **Hardcoded Monolith Coupling:** UI, call tracking, ML inference, and notification logic live in one module (`android/app`), making it difficult to add SMS/URL analysis or educational content without tangling permissions and dependencies.

---

## 3. Proposed Modular V2 Architecture

To preserve strict offline-first privacy boundaries while supporting controlled product expansion, Uyanık V2 should adopt a **multi-module Clean Architecture** with explicit permission and network isolation:

```mermaid
flowchart LR
    APP[":app\n(Composition Root, Nav, DI/Hilt)"]

    subgraph Features["Feature Modules (UI + ViewModels)"]
        F_CALL[":feature:protect-call\n(Screening, Call Guard, Voice Check)"]
        F_SMS[":feature:protect-sms\n(Sharesheet ACTION_SEND + URL Check)"]
        F_FAM[":feature:family\n(Trusted Contact, Consent, Intent/Opt-in)"]
        F_ACAD[":feature:academy\n(Offline Scam Drills & Guides)"]
    end

    subgraph Core["Core Modules (Zero UI)"]
        C_ML[":core:ml\n(Singleton File-Backed ORT + Sherpa,\nCanonical Tokenizer, Decision Engine)"]
        C_URL[":core:url-inspector\n(Offline PSL, Punycode/IDN,\nHomograph & Heuristic Engine)"]
        C_DATA[":core:data\n(Encrypted Prefs / DataStore,\nCall State Machine)"]
        C_UI[":core:ui\n(WCAG AAA 65+ Design System, TTS)"]
        C_DOM[":core:domain\n(Pure Kotlin Models & Policies)"]
    end

    APP --> F_CALL & F_SMS & F_FAM & F_ACAD
    F_CALL --> C_ML & C_DATA & C_UI & C_DOM
    F_SMS --> C_ML & C_URL & C_UI & C_DOM
    F_FAM --> C_DATA & C_UI & C_DOM
    F_ACAD --> C_UI & C_DOM
    C_ML --> C_DOM
    C_URL --> C_DOM
    C_DATA --> C_DOM
```

### Key Architectural Principles for V2
- **Singleton, File-Backed ML Runtime (`:core:ml`):** Extract or memory-map ONNX models once (never `readBytes()` into JVM heap), lazy-initialize on `Dispatchers.IO`/`Default`, keep sessions warm across requests, and release cleanly under `onTrimMemory`.
- **Single-Source Canonical Preprocessing:** Share a strict specification (and CI golden-vector suite) between Python and `:core:ml` for Turkish lowercasing, Unicode `Cc`/`Cf` stripping, empty-input handling, and decision thresholds.
- **Explicit Call State Machine (`:core:data`):** Replace boolean flags + wall-clock timestamps with a monotonic (`SystemClock.elapsedRealtime()`) state machine persisted atomically via Proto DataStore / encrypted storage.
- **Strict Permission & Zero-Network Boundary:** Keep `INTERNET` absent from the core manifest. Any future opt-in online capability (e.g., Phase 3+ Family push notifications) must require a separate Architectural Decision Record (ADR), explicit user consent, and zero transmission of raw call/SMS content.

---

## 4. Evaluation of Proposed V2 Product Capabilities

| Capability | Offline-First Feasibility | Recommended V2 Scope | Key Risks / Notes |
|---|---|---|---|
| **Uyanık Protect — Call** | **High (Existing)** | Harden existing 3-layer flow (fix lifecycle, RAM, state machine, OEM alarms, `sifre_bilgi_talebi` recall, Apache-2.0 ASR migration). | Must validate on physical devices & real 65+ audio first. |
| **Uyanık Protect — SMS (Android Sharesheet)** | **High (Privacy-Preserving)** | Register `ACTION_SEND` (`text/plain`) receiver activity so users explicitly share suspicious SMS/WhatsApp text into Uyanık. **NO `READ_SMS`, NO `AccessibilityService`.** | **Blocker:** Current `clf4` fails on SMS (`max_p=0.026`). Requires a dedicated Turkish SMS phishing model + deterministic URL/pattern layer. |
| **Uyanık Protect — URL** | **Medium-High (Bounded Offline)** | Offline lexical & structural analyzer: Punycode/IDN homographs, Turkish brand lookalikes (`ptt`, `edevlet`, `ziraat`, `turkcell`), risky TLDs (`.xyz`, `.top`), IP literals, URL shorteners, `@` credential tricks, Public Suffix List (PSL). | Cannot perform live DNS/SafeBrowsing/redirect resolution without `INTERNET`. Must communicate clearly: *"suspicious structure detected"* vs *"verified safe"*. |
| **Uyanık Assistant** | **Low (LLM) / High (Bounded Rules)** | **Do NOT embed an on-device LLM** (2B+ models exceed RAM/storage budgets on 65+ phones alongside ASR + BERT). Build a **bounded, deterministic Turkish safety assistant** (guided Q&A flow + explainable signal breakdown + step-by-step "what to do next" cards). | Avoids hallucination, OOM, and APK bloat while maximizing elderly trust and clarity. |
| **Uyanık Family** | **High (Local) / Deferred (Push)** | Keep local `ACTION_DIAL` + `ACTION_SENDTO` (`smsto:`) with validated contacts & multi-contact support in V2 Phase 1–2. Defer automated background push (FCM/BiP) until a dedicated security/privacy ADR approves `INTERNET`. | Preserves strict zero-internet guarantee during V2 foundation. |
| **Uyanık Academy** | **Very High (100% Offline)** | Bundled static Turkish audio+visual micro-lessons and interactive "Spot the Scam" drills (police/prosecutor, fake bank SMS, fake cargo link) with large WCAG AAA cards and TTS narration. | Zero new permissions, tiny APK footprint, high protective value for 65+ users. |

---

## 5. Distinction of Evidence vs. Recommendations

- **Verified Facts:** All component paths, dependencies, APK size, threading/memory patterns, and manifest declarations in Section 1–2.
- **Model Recommendations:** Multi-module Gradle split, Hilt `@Singleton` ML lifecycle, `EncryptedSharedPreferences`/DataStore migration (GEMMA); file-backed ORT, fp16/distillation, AAB splitting, bounded rule-based URL escalation (DEEPSEEK).
- **Engineering Assumptions:** Target 65+ user devices include 3–4 GB RAM mid/low-end Android handsets where a 118 MB heap copy + 73 MB native ASR risks OOM.
- **Unresolved Questions:** (1) Whether `seda-v0.1` (Apache-2.0) meets Turkish elderly WER targets compared to `seda-v0.2` (CC-BY-SA-4.0); (2) Whether Play Asset Delivery or AAB ABI splits will be used to bring install size under 100 MB.
