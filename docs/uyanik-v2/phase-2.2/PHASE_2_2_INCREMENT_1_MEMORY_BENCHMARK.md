# Uyanık V2 — Phase 2.2 Increment 1 Memory Benchmark

**Date:** 2026-12-16  
**Device:** `emulator-5554` (`Google sdk_gphone16k_x86_64`, Android 15 / API 35, `x86_64`, 3.83 GiB RAM) — **Emulator Baseline (NOT physical ARM64 device validation)**.

---

## 1. Before vs. After Increment 1 (5 Consecutive `QuestionActivity` Voice Sessions)

**Protocol:** Fresh process (`am force-stop com.uyanik.app`) → `MainActivity` → 5 consecutive voice sessions (`"Biri Aradı / Şüphelendim"` → TTS → `"2. Dinliyor"` → `"Cevabımı Bitirdim"` → `AlertScreen` → `"Tamam, Kapat"`) → `KEYCODE_HOME` backgrounding (`onTrimMemory(TRIM_MEMORY_UI_HIDDEN)`). Single PID `5400` throughout.

| Snapshot | Native Heap PSS | Dalvik Heap PSS | Total PSS | Total RSS | `/proc/<pid>/status` VmRSS | ANR / OOM |
|---|---:|---:|---:|---:|---:|---|
| Before Session 1 (`MainActivity` idle) | `10.5 MB` | `4.4 MB` | `62.0 MB` | `185.1 MB` | `185.9 MB` | 0 / 0 |
| After Session 1 | `150.8 MB` | `3.9 MB` | `227.5 MB` | `358.1 MB` | `358.8 MB` | 0 / 0 |
| After Session 3 | `160.4 MB` | `6.3 MB` | `240.1 MB` | `371.7 MB` | `370.0 MB` | 0 / 0 |
| **After Session 5 (Peak)** | **`160.5 MB`** | **`9.0 MB`** | **`243.6 MB`** | **`375.6 MB`** | **`371.8 MB`** | **0 / 0** |
| **After `KEYCODE_HOME` (`onTrimMemory`)** | **`58.3 MB`** | **`3.7 MB`** | **`136.2 MB`** | **`268.3 MB`** | **`259.1 MB`** | **0 / 0** |

---

## 2. Comparison Against Phase 2.1 Pre-Fix Baseline

| Metric | Phase 2.1 (Before Inc 1) | Phase 2.2 Inc 1 (After) | Improvement | Acceptance Criterion |
|---|---:|---:|---:|---|
| Native Heap (After S5) | `334.1 MB` | **`160.5 MB`** | **`-173.6 MB` (-52%)** | Lower is better |
| Total PSS (After S5) | `431.6 MB` | **`243.6 MB`** | **`-188.0 MB` (-44%)** | Lower is better |
| **Peak `VmRSS` (5 Sessions)** | `565.2 MB` (**FAIL**) | **`371.8 MB`** | **`-193.4 MB` (-34%)** | **`< 400 MB` — PASS** |
| Background `VmRSS` (`onTrimMemory`) | `565.2 MB` (unreleased) | **`259.1 MB`** (`58.3 MB` Native) | **`-306.1 MB` (-54%)** | Background hygiene |
| ANR / OOM / Crashes | `0 / 0 / 0` | **`0 / 0 / 0`** | Preserved | **`0` — PASS** |

---

## 3. Live Non-Empty Turkish Speech `ASR → Classifier → ASR → Trim` Verification (`emulator-5554`, PID `6066`)

**Command:** `adb -s emulator-5554 shell am start -W -n com.uyanik.app/.bench.BenchmarkActivity --ez verify_slot true`  
**Fixture:** Deterministic 5.44s Turkish fraud sentence synthesized locally via Android offline `TextToSpeech` (zero network, temp file deleted in `finally`): *"savcıyım dedi parayı güvenli hesaba aktarmamı istedi kimseye söyleme dedi"*.

| Step | Active Model | Transition Verified in `logcat` | PSS | `VmRSS` | Native Heap | Result / Latency |
|---|---|---|---:|---:|---:|---|
| `BEFORE_ALL` | `NONE` | `trim_idle_complete` | `65.7 MB` | `190.1 MB` | `17.4 MB` | Clean baseline |
| `AFTER_ASR_1` | `ASR` | `load_asr` | `234.5 MB` | `359.9 MB` | `164.4 MB` | Exact Turkish text recognized (`4,730.3 ms` incl. cold load) |
| `AFTER_CLF_1` | `CLASSIFIER` | `evict_asr` → `load_classifier` | `243.0 MB` | `369.3 MB` | `147.7 MB` | **`RED`** (`gizlilik_telkini`, `para_altin_talebi`, `resmi_kimlik_iddiasi`, `tehdit_aciliyet`; `2,119.2 ms` incl. cold load) |
| `AFTER_ASR_2` | `ASR` | `evict_classifier` → `load_asr` | `254.5 MB` | **`381.1 MB`** | `170.7 MB` | Exact Turkish text recognized #2 (`5,483.4 ms` incl. reload) |
| `AFTER_TRIM` | `NONE` | `evict_asr` → `trim_idle_complete` | `158.6 MB` | `285.3 MB` | `30.3 MB` | Native heap dropped `-140.4 MB` cleanly |

**Verified Outcome:** Even under full non-empty Turkish speech `ASR → evict_asr → Classifier (RED) → evict_classifier → ASR #2 → trim`, **peak `VmRSS` was `381.1 MB` (`< 400 MB` PASS)** — down `-184.1 MB` from Phase 2.1's `565.2 MB` — with zero crashes, zero ANRs, and zero OOMs.

### Remaining Limitations
- All measurements above are **Android 15 `x86_64` emulator baselines**; physical ARM64 Samsung/Xiaomi/Pixel hardware validation remains deferred in **Phase 2.1 (`IN PROGRESS`)**.
- Switching from ASR to Classifier incurs ~2.1s cold classifier load and switching back to ASR incurs ~4.7–5.5s cold ASR load on emulator (to be measured on physical ARM64 and reduced further via `fp16` ONNX evaluation in Increment 4).
