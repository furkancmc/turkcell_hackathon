# Uyanık V2 — Phase 2.1 Performance Results

**Date:** 2026-12-15  
**Status:** `PHASE 2.1 — IN PROGRESS` (Emulator Baseline Collected; Physical Devices Pending)

---

## 1. `emulator-5554` Baseline (`Google sdk_gphone16k_x86_64`, Android 15 / API 35, 4 cores, `x86_64`, 3.83 GiB RAM)

> **Attribution:** Emulator baseline only (`ro.kernel.qemu=1`, host x86_64 CPU). Does **not** satisfy physical ARM64 device acceptance.

**Source:** Live execution of debug `com.uyanik.app/.bench.BenchmarkActivity` (PID `8381`, fresh process after `am force-stop`).

| Metric | Measured Value (Emulator) | Phase 2.1 Threshold | Emulator Status | Physical Status |
|---|---:|---:|---|---|
| Classifier (`clf4` fp32) Cold Load | `3,112.5 ms` | Informative (`< 5s` timeout) | **PASS (Emulator)** | **PENDING** |
| Tokenizer Median / P95 (20 sentences) | `0.253 ms` / `0.663 ms` | Informative | **PASS (Emulator)** | **PENDING** |
| ONNX (`clf4` fp32) Median (20 sentences) | `5.71 ms` | Informative | **PASS (Emulator)** | **PENDING** |
| **ONNX (`clf4` fp32) P95 Latency** | **`10.47 ms`** | **`< 150 ms`** | **PASS (Emulator)** | **PENDING** |
| ASR (`seda-v0.2` int8) Cold Load | `4,246.3 ms` | Informative (`< 5s` timeout) | **PASS (Emulator)** | **PENDING** |
| ASR 8s Audio Decode Time | `448.7 ms` | Informative | **PASS (Emulator)** | **PENDING** |
| **ASR Real-Time Factor (RTF)** | **`0.056`** | **`< 0.7`** | **PASS (Emulator)** | **PENDING** |
| PSS Start (`pss_kb_baslangic`) | `60,371 kB` (`60.4 MB`) | Informative | — | **PENDING** |
| **PSS After Classifier Only** | **`262,095 kB` (`262.1 MB`)** | **`< 300 MB` (ONNX RSS)** | **PASS (Emulator)** | **PENDING** |
| **PSS After Classifier + ASR Together** | **`432,318 kB` (`432.3 MB`)** | **`< 400 MB` (ASR RSS)** | **EXCEEDS BUDGET** | **PENDING** |

### Raw `BenchmarkActivity` JSON Output (`emulator-5554`)
```json
{
  "cihaz": {
    "uretici": "Google",
    "model": "sdk_gphone16k_x86_64",
    "android_sdk": 35,
    "abi": "x86_64",
    "cekirdek": 4
  },
  "zaman": 1797343927511,
  "pss_kb_baslangic": 60371,
  "siniflandirici_yukleme_ms": 3112.5,
  "siniflandirici": {
    "cumle_sayisi": 20,
    "token_sayilari": [14, 12, 14, 13, 13, 14, 16, 17, 12, 12, 11, 11, 16, 10, 9, 10, 10, 10, 10, 11],
    "tokenizer_ms_medyan": 0.253,
    "tokenizer_ms_p95": 0.663,
    "tokenizer_onnx_ms_medyan": 5.71,
    "tokenizer_onnx_ms_p95": 10.47
  },
  "pss_kb_siniflandirici_sonrasi": 262095,
  "pss_kb_asr_sonrasi": 432318,
  "asr": {
    "ses_kaynagi": "mikrofon 8 sn (yalnizca RAM)",
    "yukleme_ms": 4246.3,
    "ses_sn": 8,
    "cozme_ms": 448.7,
    "rtf": 0.056,
    "cikti_karakter": 0
  }
}
```

---

## 2. Physical Device Performance Matrix (Pending Hardware)

| Device | ONNX Cold (ms) | ONNX P95 (ms) | ASR Cold (ms) | ASR RTF | Status |
|---|---|---|---|---|---|
| Samsung (3–4 GB RAM) | — | — | — | — | **PENDING DEVICE** |
| Xiaomi (3–4 GB RAM) | — | — | — | — | **PENDING DEVICE** |
| Google Pixel (Android 14/15) | — | — | — | — | **PENDING DEVICE** |
