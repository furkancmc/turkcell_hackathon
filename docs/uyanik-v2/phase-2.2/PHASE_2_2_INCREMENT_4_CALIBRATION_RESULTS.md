# UYANIK V2 — PHASE 2.2 INCREMENT 4: CALIBRATION & CLASS-LEVEL RESULTS

**Model Evaluated:** `outputs/clf4/onnx/model.onnx` (FP32, untouched)  
**Thresholds:** `outputs/clf4/onnx/esikler.json` (production thresholds, untouched)  
**Evaluation Dataset:** `data/test_sentetik_anlatim/ham_50.csv` (**EXPLICITLY SYNTHETIC**, n=50: 28 `dolandirici`, 22 `normal`)  
**Real-World Validation Data:** **0 samples available**

---

## 1. Overall Calibration & 5-Fold CV Temperature Scaling (`ham_50.csv`, Synthetic n=50)

To avoid in-sample overfitting on `n=50`, Temperature Scaling (`T*`) was evaluated via **5-fold stratified cross-validation** (`StratifiedKFold(n_splits=5, shuffle=True, random_state=42)`), minimizing binary cross-entropy on 4 folds and scoring held-out folds:

| Configuration | 10-Bin ECE | Brier Score | Binary NLL | Notes |
|---|---:|---:|---:|---|
| **Raw FP32 (`T = 1.0`)** | **0.0671** | **0.1039** | **0.3471** | Mild overconfidence |
| **5-Fold CV Temp Scaling (`mean T* = 1.1867`)** | **0.0456** (`-0.0216` / `-32.2%`) | **0.1037** (`-0.0002`) | **0.3453** (`-0.0018`) | Fold `T*`: `[1.2681, 1.1120, 1.1511, 1.2272, 1.1750]` |

**Recommendation (Consensus with Gemma & DeepSeek):** Do **NOT** deploy `T* = 1.1867` or alter `esikler.json` based on `n=50` synthetic narratives. Re-fit calibration only after collecting a statistically sufficient real-world / held-out validation dataset (`>= 500` samples).

---

## 2. Per-Class Calibration, Precision, Recall, F1 & Confusion Counts (`ham_50.csv`, Synthetic n=50)

| Signal Class | Threshold | Support (+) | TP | FP | FN | TN | Precision | Recall | F1 | Raw ECE | Raw Brier |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `resmi_kimlik_iddiasi` | 0.30 | 13 | 3 | 0 | 10 | 37 | 1.0000 | **0.2308** | 0.3750 | 0.1686 | 0.1802 |
| `para_altin_talebi` | 0.45 | 14 | 9 | 2 | 5 | 34 | 0.8182 | 0.6429 | 0.7200 | 0.1428 | 0.1154 |
| `gizlilik_telkini` | 0.75 | 6 | 1 | 0 | 5 | 44 | 1.0000 | **0.1667** | 0.2857 | 0.0515 | 0.0786 |
| `tehdit_aciliyet` | 0.40 | 7 | 4 | 4 | 3 | 39 | 0.5000 | 0.5714 | 0.5333 | 0.1000 | 0.0809 |
| `sifre_bilgi_talebi` | 0.75 | 8 | 2 | 0 | 6 | 42 | 1.0000 | **0.2500** | 0.4000 | 0.0801 | 0.0850 |
| `kurye_teslim` | 0.15 | 7 | 7 | 13 | 0 | 30 | **0.3500** | 1.0000 | 0.5185 | 0.1438 | 0.0836 |
| **Macro Average** | — | — | — | — | — | — | **0.7780** | **0.4770** | **0.4721** | **0.0671** *(pooled)* | **0.1039** *(pooled)* |

**Historical Comparison (`eval/sonuc/clf4_onnx_fp32_kiyas.json`, clean text):**
- `val` (n=132): Macro F1 = `0.7777`, `recall_dolandirici` = `0.9615`, `yanlis_alarm_kirmizi` = `0.0000`.
- `test` (n=167): Macro F1 = `0.8020`, `recall_dolandirici` = `0.9327`, `yanlis_alarm_kirmizi` = `0.0317`.
- `test_model` (n=82): Macro F1 = `0.6972`, `recall_dolandirici` = `0.9216`, `yanlis_alarm_kirmizi` = `0.0000`.
- **`ham_50.csv` (n=50, longer natural elderly narratives):** Macro F1 drops sharply to **`0.4721`** because high-threshold classes (`gizlilik_telkini` 0.75, `sifre_bilgi_talebi` 0.75) and subtle narratives (`resmi_kimlik_iddiasi`) suffer heavy false negatives, while `kurye_teslim` (`0.15`) fires 13 false positives.

---

## 3. Decision-Tier Confusion Matrices (`ham_50.csv`, Synthetic n=50)

### 3.1 Ground-Truth Label (`etiket`) vs. Predicted Decision
| True `etiket` | Pred `yesil` (GREEN) | Pred `sari` (YELLOW) | Pred `kirmizi` (RED) | Total |
|---|---:|---:|---:|---:|
| **`dolandirici`** | **9** *(32.1% missed!)* | 10 | 9 | 28 |
| **`normal`** | 17 | 5 | **0** *(0% RED FP)* | 22 |

### 3.2 Ground-Truth 3-Tier Decision vs. Predicted 3-Tier Decision
| True Tier (`iki_kademeli_karar(true_signals)`) | Pred `yesil` | Pred `sari` | Pred `kirmizi` |
|---|---:|---:|---:|
| **`yesil`** | 16 | 2 | 0 |
| **`sari`** | 5 | 10 | 2 |
| **`kirmizi`** | 5 | 3 | 7 |
