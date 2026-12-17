# Uyanık V2 — Phase 2.1 Execution Plan (Physical Android Device Validation)

**Date:** 2026-12-15  
**Prerequisite:** Phase 1 formally accepted & closed ([PHASE_1_CLOSURE.md](PHASE_1_CLOSURE.md)).  
**Status:** **PROPOSED PLAN — AWAITING COORDINATOR APPROVAL.** Do not start implementation until approved.

---

## 1. Objective & Strict Boundaries
Validate the Phase 1 hardened offline-first application on **real physical Android hardware** and establish empirical device baselines in `eval/cihaz_olcum/` before any ML retraining, model compression, or V2 feature work begins.

- **No new product features** (no SMS, URL, Academy, Assistant, or Family push).
- **No prohibited permissions** (`INTERNET`, `READ_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `BIND_ACCESSIBILITY_SERVICE` remain absent).
- **No model asset replacements** in Phase 2.1 (measure the exact Phase 1 `seda-v0.2` + `clf4` fp32 baseline first).

---

## 2. Target Physical Device Matrix
Validate on at least **3 physical Android devices** representing the 65+ Turkish user demographic and OEM diversity:
1. **Low/Mid-Range OEM #1 (3–4 GB RAM):** Samsung Galaxy A-series (One UI, Android 12–14, `arm64-v8a`) — tests Samsung battery optimization / Deep Sleeping Apps.
2. **Low/Mid-Range OEM #2 (3–4 GB RAM):** Xiaomi / Redmi (MIUI / HyperOS, Android 11–14, `arm64-v8a`) — tests aggressive OEM autostart, full-screen intent, and background alarm throttling.
3. **Reference Modern Device:** Pixel or Android 14/15 `arm64-v8a` device (including 16 KB page-size if available) — tests modern Android 14/15 `USE_FULL_SCREEN_INTENT` & `ROLE_CALL_SCREENING` behavior.

---

## 3. Measurement Workstreams & Reproducible Harness

Extend the existing debug-only `BenchmarkActivity.kt` (no external SDKs) paired with a lightweight `adb` driver script storing sanitized JSON reports under `eval/cihaz_olcum/<device>_<sdk>.json`:

### 3.1 ONNX Classifier (`clf4` fp32) Latency & Memory
- **Cold Start (Isolated):** `adb shell pm clear com.uyanik.app` between cold runs to measure:
  - One-time asset extraction to `noBackupFilesDir/ml_cache/classifier/model.onnx` (`SystemClock.elapsedRealtimeNanos`).
  - `OrtEnvironment.createSession(path, opts)` cold initialization time.
- **Warm Singleton Inference:** 20 fixed Turkish sentences (`BenchmarkActivity.CUMLELER`) through `ClassifierRuntime.shared`, recording P50, P95, and max latency (ms).
- **Native & Total Memory:** Capture both `Debug.getPss()` AND `adb shell dumpsys meminfo com.uyanik.app` + `/proc/self/status` (`VmRSS`) before load, after `ClassifierRuntime` init, and after 10 consecutive sessions (verifying native C++ ORT buffers, not just JVM heap).

### 3.2 ASR (`seda-v0.2`) Latency, RTF & Memory
- **Cold Init vs. Warm Reuse:** Measure `MicRecognizerRuntime.shared` cold initialization on `Dispatchers.IO` and confirm zero Main-thread frame drops / ANRs.
- **Real-Time Factor (RTF) & E2E Latency:** Run fixed 16 kHz mono WAV reference audio (and live Turkish speech spot-check) through `MicRecognizer.transcribeSamples()` and full E2E `QuestionActivity` flow (Audio In → ASR → `SignalClassifier` → `AlertScreen` + TTS Out).
- **Memory & Stability:** Capture `dumpsys meminfo` + `VmRSS` before/after ASR init and across **10 consecutive voice sessions** (verify zero unbounded PSS/RSS growth).

### 3.3 Battery, Wake-Lock & Background Resource Usage
- **Idle Baseline:** Reset stats (`adb shell dumpsys batterystats --reset`), leave app installed with `ROLE_CALL_SCREENING` active for 2 hours idle (screen off), collect `dumpsys batterystats com.uyanik.app` (battery %/hr, wake-locks, background CPU).
- **Active Session Drain:** Run 5 consecutive voice sessions (15s listen + classify + TTS each) in airplane mode, measure battery delta and CPU time via `dumpsys batterystats`.

### 3.4 Real-World Call-Screening, Alarms & Lock-Screen Verification
Execute structured manual + `adb` scenarios on each physical device using two test SIMs (never real third-party/user numbers):
1. **Role Grant & Screening:** Verify `MainActivity` `ROLE_CALL_SCREENING` prompt succeeds cleanly and `UyanikScreeningService.onScreenCall()` fires on incoming unknown calls without blocking or delaying ring.
2. **`CallStateReceiver` + `TelephonyManager.callState` Timing:** Verify real `RINGING` → `OFFHOOK` → `IDLE` transitions match `TelephonyManager.callState` on every OEM (zero false rejections of legitimate broadcasts).
3. **Missed-Call → Outgoing-Call Race:** Place an unknown incoming call, let it miss, immediately dial out within 15s → confirm `CallStateMachine` stays `IDLE` and no false reminder/post-call screen fires.
4. **Ongoing Call Guard & Doze Drift:** Keep an unknown test call active past 4m and 6m (plus `adb shell dumpsys deviceidle force-idle` test) → record actual vs. scheduled `AlarmManager` fire timestamps and OEM drift.
5. **Lock-Screen (`SEC-H4`) & Keystore Reboot Persistence (`SEC-H1`):**
   - Trigger post-call `QuestionActivity` while device is locked → verify trusted contact name is hidden in both UI and TTS, and `"Tanıdığımdı"`, `"Hemen Ara"`, and `"Mesaj Gönder"` require unlock.
   - Whitelist a test caller (`"Tanıdığımdı, Bir Daha Sorma"`), **reboot the physical device**, call again from the same test number → verify Android Keystore `HmacSHA256` key persists across reboot and suppresses the post-call prompt.

---

## 4. Security & Privacy Guardrails for Phase 2.1
- **Zero PII in Benchmark Outputs:** Benchmark JSONs committed to `eval/cihaz_olcum/` must contain **only** device hardware metadata (`manufacturer`, `model`, `sdk`, `abi`, `cores`) and numeric metrics — never phone numbers, contact names, transcripts, or raw audio.
- **Test-Only SIMs & Synthetic Phrases:** Real-call tests use dedicated developer test phones and synthetic test scripts; no personal contacts or bystander audio.
- **No Network Added:** Benchmark JSON export uses local `adb shell run-as` or manual share only; `ManifestSecurityTest` remains enforced.

---

## 5. EVREN Specialist Inputs (Phase 2.1 Plan)

| Specialist | Model | Status | Key Contributions Adopted |
|---|---|---|---|
| **Gemma** (Architecture) | `gemma-4-31b` | **COMPLETED** | Strict Cold vs. Warm isolation (`pm clear`), `dumpsys meminfo` for native C++ ORT heap (beyond JVM `getPss()`), E2E Audio→Alert latency, `dumpsys deviceidle` Doze & OEM alarm drift logging. |
| **DeepSeek** (Feasibility) | `deepseek-v4.1-flash` | **COMPLETED (34s)** | Zero-SDK `BenchmarkActivity` mode extras (`cold\|warm\|mic\|battery\|guard`), `/proc/self/status` `VmRSS`, `dumpsys batterystats --reset` in airplane mode, `run-as` JSON collection via single `adb` script. |
| **GLM** (Security & Privacy) | `glm-5.3` | **UNAVAILABLE (`HTTP 503 model_capacity_exhausted` ×2)** | Recorded honestly (`request_id: e442c9b1...`, `b7c9614f...`); no output fabricated. Phase 2.1 privacy guardrails incorporate GLM's verified Phase 1 security baseline (zero PII in benchmark logs/JSONs, Keystore reboot check, lockscreen check, `uyanik_yakin.xml` encryption queued in Phase 2.2). |
| **Qwen** (QA & Acceptance) | `qwen3.8-flash-next` | **COMPLETED (21s)** | Defined quantitative Pass/Fail thresholds adopted in Section 6 below. |

---

## 6. Measurable Phase 2.1 Exit / Acceptance Criteria

| Category | PASS Criterion | FAIL / Blocker Trigger |
|---|---|---|
| **ASR (`seda-v0.2`)** | RTF `< 0.7`, peak native RSS `< 400 MB`, zero ANR on cold init | Timeout `> 5s`, OOM crash, or ANR in `logcat` |
| **ONNX (`clf4` fp32)** | Warm P95 `< 150 ms`, peak RSS `< 300 MB` | Warm P95 `> 250 ms` or OOM on 3–4 GB device |
| **Battery & Leaks** | Idle drain `< 0.5%/hr`; active session avg `< 2%/min`; PSS growth `<= 5 MB` over 10 consecutive sessions | Unbounded memory growth `> 5 MB` or runaway wake-lock |
| **Call-Screening & OEM** | 100% `ROLE_CALL_SCREENING` grant; 100% legitimate `CallStateReceiver` transitions; Doze alarm drift `< 30s` (warn) / `< 60s` (hard fail); `requestDismissKeyguard()` verified on Samsung/Xiaomi/Pixel; Keystore HMAC survives reboot | Missed legitimate call transition, Doze alarm delay `> 60s`, lock-screen PII leak, or Keystore key loss on reboot |
| **Evidence Artifacts** | Sanitized JSON measurements for `>= 2` low/mid-range OEM devices + `1` Pixel committed under `eval/cihaz_olcum/` + Phase 2.1 Hardware Validation Report | Missing physical-device JSON or unverified OEM |
