# UYANIK V2 — PHASE 2.2 INCREMENT 4: IMPLEMENTATION REPORT

**Phase:** Phase 2.2 — Increment 4 (ML Calibration, OOD Detection & FP16 Evaluation)  
**Branch:** `feature/uyanik-v2-foundation`  
**Status:** Read-Only Evaluation & Audit Complete — Awaiting Central Coordinator Review  
**Phase 2.1 Status:** `IN PROGRESS` (Physical device validation remains deferred)

---

## 1. Objective & Boundaries

Increment 4 is a **strictly non-destructive ML evaluation and benchmarking increment**:
- Zero modifications to `outputs/clf4/onnx/model.onnx`, `android/app/src/main/assets/classifier/model.onnx`, `esikler.json`, `vocab.txt`, or any dataset.
- Zero downloads of external models, datasets, or Python packages.
- Zero changes to production thresholds, Android permissions, or offline-first architecture.

---

## 2. Added & Generated Files

| File | Action | Purpose |
|---|---|---|
| `eval/increment4_audit.py` | **Added** | Reproducible offline evaluation harness using `onnxruntime 1.32.0`, `numpy`, `scipy`, `sklearn`, and `classifier/wordpiece_ref.py` (100% parity with Android `WordPieceTokenizer.kt`). Computes raw & 5-fold CV Temperature-Scaled ECE/Brier/NLL, per-class P/R/F1 & confusion matrices, 30-case OOD probe audit, and FP32 live benchmark + FP16 output-precision simulation. |
| `eval/test_increment4_audit.py` | **Added** | 3 deterministic pytest unit tests verifying ECE/Brier boundary math, Temperature Scaling NLL/entropy behavior, and dataset/probe loader integrity. |
| `eval/sonuc/increment4_audit_results.json` | **Generated** | Machine-readable JSON artifact containing every raw metric, per-class confusion count, and all 30 OOD probe probability vectors. |

---

## 3. Dataset Provenance (Verified Against Local Workspace)

| Dataset / Artifact | Type | Samples | Present Locally? |
|---|---|---:|---|
| `data/test_sentetik_anlatim/ham_50.csv` | **SYNTHETIC** (elderly-persona narratives) | 50 (28 `dolandirici`, 22 `normal`) | **YES** (used for live inference) |
| `data/test_sentetik_anlatim/secilen_10.csv` | **SYNTHETIC** (subset of `ham_50.csv`) | 10 | **YES** |
| `data/bolunmus/*.jsonl` (original train/val/test) | **SYNTHETIC** (LLM-generated) | — | **NO** (only historical aggregate JSONs exist in `eval/sonuc/clf4_onnx_fp32_kiyas.json`: `val` n=132, `test` n=167, `test_model` n=82) |
| **Real-world human-labeled call transcripts** | **REAL-WORLD** | **0** | **NO** (unavailable; NOT fabricated) |

> **Governance Statement:** All live metrics in Increment 4 are measured on **synthetic** Turkish narratives (`ham_50.csv`, n=50) and deterministic OOD probes (n=30). They MUST NOT be treated as proof of real-world production accuracy.
