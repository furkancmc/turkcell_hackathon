# UYANIK V2 — PHASE 2.2 INCREMENT 4: TEST RESULTS

**Phase:** Phase 2.2 — Increment 4  
**Branch:** `feature/uyanik-v2-foundation`  
**Environment:** Windows 11, Python 3.12.9 (`.venv`, `onnxruntime 1.32.0`, `numpy 2.5.5`, `scipy 1.18.1`, `scikit-learn 1.10.0`), JDK 17, Gradle 8.9

---

## 1. Exact Commands & Results

| Suite / Check | Exact Command | Exit Code | Result |
|---|---|---:|---|
| **Increment 4 ML Audit Script** | `Set-Location C:\Users\cemal\Desktop\UYANIK-V2; .venv\Scripts\python.exe eval/increment4_audit.py` | `0` | **Completed** (`eval/sonuc/increment4_audit_results.json` generated, 50 synthetic + 30 OOD + 50 latency runs) |
| **Python Regression & Audit Suite** | `Set-Location C:\Users\cemal\Desktop\UYANIK-V2; .venv\Scripts\python.exe -m pytest -q asr/test_normalize.py classifier/test_classifier.py classifier/test_parity_golden.py data/test_data.py demo/test_demo.py scripts/test_belgeler.py scripts/test_gercek_test.py scripts/test_scripts.py eval/test_increment4_audit.py` | `0` | **46 passed, 2 skipped, 0 failed** (`1.91s`; includes 3 new tests in `eval/test_increment4_audit.py`) |
| **Android Unit Test Regression** | `Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android; .\gradlew.bat testDebugUnitTest` | `0` | **64 passed, 0 failed, 0 errors, 0 skipped** (0 regressions) |
| **Asset / Model / Threshold Immutability** | `git diff --stat -- android/app/src/main/assets outputs models data` | `0` | **EMPTY** (0 files modified) |

---

## 2. New Unit Tests (`eval/test_increment4_audit.py`)

1. `test_ece_and_brier_exact_boundaries` — Verifies `expected_calibration_error` and `brier_score` return exact `0.0` on perfect predictions and `1.0` on completely miscalibrated predictions.
2. `test_temperature_scaling_reduces_nll_on_overconfident_logits` — Verifies `fit_temperature` finds `T* > 1.0` on overconfident noisy logits, strictly reduces binary NLL, and strictly increases predictive entropy.
3. `test_synthetic_ham50_and_ood_probes_load_cleanly` — Verifies all 50 labeled rows of `ham_50.csv` and all 30 OOD probes (including `"alo"`) load cleanly with valid signal labels.
