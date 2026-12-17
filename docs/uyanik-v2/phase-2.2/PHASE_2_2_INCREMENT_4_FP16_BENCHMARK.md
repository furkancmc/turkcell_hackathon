# UYANIK V2 — PHASE 2.2 INCREMENT 4: FP16 vs. FP32 BENCHMARK & FEASIBILITY

**Production Model:** `outputs/clf4/onnx/model.onnx` (FP32 — **NOT modified or replaced**)  
**Runtime:** `onnxruntime 1.32.0` (`CPUExecutionProvider`, Windows 11 desktop CPU)  
**Physical ARM64 Benchmarking:** **DEFERRED to Phase 2.1**

---

## 1. Live FP32 ONNX Runtime Benchmark (`eval/increment4_audit.py`)

| Metric | Measured Value (FP32) | Notes |
|---|---:|---|
| **Exact File Size** | `118,186,569` bytes (`112.71 MiB` / `118.19 MB`) | Identical to `android/app/src/main/assets/classifier/model.onnx` |
| **Cold-Start Session Init** | `344.54 ms` | Single-threaded CPU load |
| **Warm Mean Latency (n=50)** | `7.70 ms` | After 5 warm-up inferences, `MAX_LEN = 192` |
| **Warm P50 Latency (n=50)** | `7.27 ms` | Well below `< 150 ms` budget |
| **Warm P95 Latency (n=50)** | `9.97 ms` | Desktop CPU (ARM64 mobile latency to be measured in Phase 2.1) |

---

## 2. FP16 ONNX Graph Conversion Status (Honest Blocker Report)

| Check | Status | Evidence |
|---|---|---|
| **`onnx` Python package** | **NOT INSTALLED** | `.venv` check: `onnx MISSING` |
| **`onnxconverter_common` package** | **NOT INSTALLED** | `.venv` check: `onnxconverter_common MISSING` |
| **Physical FP16 `.onnx` graph conversion** | **BLOCKED / NOT EXECUTED** | Offline-only constraint prohibits downloading/installing packages or models without explicit coordinator authorization. |
| **Theoretical FP16 Weight Size** | `~56.36 MiB` (`~59.1 MB`) | ~50% reduction from `112.71 MiB` FP32 (keeping LayerNorm/Softmax/I-O in FP32 typically lands ~58–62 MiB) |
| **FP16 Output-Precision Simulation (n=80)** | **EXECUTED** | Casting output logits to `np.float16` across 50 `ham_50.csv` + 30 OOD samples: `max_abs_prob_diff = 0.000091`, **80/80 (100.0%) decision agreement** *(NOTE: output simulation only — NOT a substitute for full layer-by-layer FP16 graph conversion parity!)* |

---

## 3. Historical Reference: Existing INT8 vs. FP32 Measurements (`eval/sonuc/clf4_onnx_olcum.json` & `clf4_onnx_int8_kiyas.json`)

For architectural comparison, the repository already contains historical desktop measurements from the original training environment:
- **FP32 (`model.onnx`):** `118.2 MB`, `3.0 ms/sample` (batch=3), `val` Macro F1 = `0.7777`, `recall_dolandirici` = `0.9615`, `max_logit_diff_vs_torch` = `0.0`.
- **INT8 (`model.int8.onnx`, not committed to repo):** `79.8 MB` (`-32.5%`), `2.1 ms/sample`, `max_logit_diff_vs_torch` = `0.5105`, `val` Macro F1 dropped from `0.7777` → **`0.7327`** (`-0.0450`) and `recall_dolandirici` dropped from `0.9615` → **`0.9231`**.

---

## 4. Recommendation

1. **Keep FP32 (`model.onnx`) as the production model** for now (do not replace with INT8 or unverified FP16).
2. **When coordinator approves an offline wheel / build-environment update** (`onnx` + `onnxconverter_common`), execute real FP16 graph conversion (`keep_io_types=True`, keeping `LayerNormalization` and `Softmax` in FP32 to prevent overflow) and re-run:
   - Full 200-vector Python/Kotlin parity test,
   - `ham_50.csv` + real-world validation parity (requiring `>= 99%` decision agreement and `< 0.01` Macro F1 delta),
   - Physical ARM64 Android CPU/NNAPI latency & VmRSS benchmark (note: older ARMv8.0 CPUs without FP16 SIMD may run FP16 slower on CPU if ONNX Runtime upcasts to FP32 at runtime, so physical ARM64 benchmarking is mandatory before adoption).
