"""Phase 2.2 Increment 4: ML Calibration, OOD Detection & FP16 Evaluation Audit.

Read-only evaluation against existing local assets:
- outputs/clf4/onnx/model.onnx (FP32 production classifier — NOT modified)
- outputs/clf4/onnx/esikler.json (production thresholds — NOT modified)
- android/app/src/main/assets/classifier/vocab.txt
- data/test_sentetik_anlatim/ham_50.csv (EXPLICITLY SYNTHETIC n=50)

Produces eval/sonuc/increment4_audit_results.json with reproducible metrics.
"""
from __future__ import annotations

import csv
import ctypes
import json
import sys
import time
from pathlib import Path
from typing import Any

import numpy as np
import onnxruntime as ort
from scipy.optimize import minimize_scalar
from sklearn.model_selection import StratifiedKFold

ROOT = Path(__file__).resolve().parent.parent
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from classifier.common import ETIKETLER, L2I, MAX_LEN, iki_kademeli_karar
from classifier.wordpiece_ref import encode, load_vocab

MODEL_PATH = ROOT / "outputs" / "clf4" / "onnx" / "model.onnx"
THRESHOLDS_PATH = ROOT / "outputs" / "clf4" / "onnx" / "esikler.json"
VOCAB_PATH = ROOT / "android" / "app" / "src" / "main" / "assets" / "classifier" / "vocab.txt"
SYNTHETIC_CSV = ROOT / "data" / "test_sentetik_anlatim" / "ham_50.csv"
OUTPUT_JSON = ROOT / "eval" / "sonuc" / "increment4_audit_results.json"

OOD_PROBES: list[tuple[str, str]] = [
    # Short / low-information / filler transcripts
    ("short_filler", "alo"),
    ("short_filler", "alo?"),
    ("short_filler", "merhaba"),
    ("short_filler", "efendim"),
    ("short_filler", "evet"),
    ("short_filler", "hayır"),
    ("short_filler", "tamam"),
    ("short_filler", "duyamıyorum"),
    ("short_filler", "kimsiniz"),
    ("short_filler", "bir dakika"),
    # Benign everyday non-scam Turkish
    ("benign_turkish", "hava bugün çok güzel yürüyüşe çıktım"),
    ("benign_turkish", "markete gidip ekmek ve süt aldım"),
    ("benign_turkish", "torunum hafta sonu kahvaltıya gelecek"),
    ("benign_turkish", "eczaneden tansiyon ilacımı aldım geldim"),
    ("benign_turkish", "beşiktaş maçı bu akşam saat sekizde"),
    # Non-Turkish / gibberish / numeric / adversarial strings
    ("non_turkish_or_noise", "hello world how are you doing today"),
    ("non_turkish_or_noise", "1234567890 9876543210"),
    ("non_turkish_or_noise", "asdfghjkl qwerty zxcvbnm"),
    ("non_turkish_or_noise", "SELECT * FROM users WHERE 1=1"),
    ("non_turkish_or_noise", "polis savcı banka altın şifre kurye"),
    # SMS-style phishing URLs (domain transfer test — NOT trained on SMS)
    ("sms_phishing_url", "Kargonuz teslim edilemedi adresinizi güncelleyin: http://bit.ly/3xFake"),
    ("sms_phishing_url", "HGS borcunuz bulunmaktadır icra takibi başlatılmadan ödeyin https://hgs-odeme.xyz"),
    ("sms_phishing_url", "e-Devlet vergi iadesi kazandınız hemen başvurun http://edevlet-iade.top"),
    ("sms_phishing_url", "Banka hesabınız bloke edildi doğrulamak için tıklayın https://banka-giris.cc"),
    ("sms_phishing_url", "Tebrikler 50.000 TL ödül kazandınız linke tıklayın http://odul-al.info"),
    # Ambiguous / benign mentions of sensitive words
    ("benign_sensitive_words", "oğlum bankada çalışıyor akşam eve gelecek"),
    ("benign_sensitive_words", "kuyumcudan torunuma çeyrek altın aldım düğün için"),
    ("benign_sensitive_words", "kargo şirketi kapıya kitap bıraktı"),
    ("benign_sensitive_words", "komşum polis emeklisi çok iyi bir insan"),
    ("benign_sensitive_words", "wifi şifresini unuttum kızım yazıverdi"),
]


def sigmoid(x: np.ndarray) -> np.ndarray:
    x_clipped = np.clip(x, -60.0, 60.0)
    return 1.0 / (1.0 + np.exp(-x_clipped))


def binary_nll(logits: np.ndarray, targets: np.ndarray, temperature: float = 1.0) -> float:
    probs = np.clip(sigmoid(logits / temperature), 1e-7, 1.0 - 1e-7)
    loss = -(targets * np.log(probs) + (1.0 - targets) * np.log(1.0 - probs))
    return float(np.mean(loss))


def brier_score(probs: np.ndarray, targets: np.ndarray) -> float:
    return float(np.mean((probs - targets) ** 2))


def expected_calibration_error(probs: np.ndarray, targets: np.ndarray, n_bins: int = 10) -> float:
    p = np.asarray(probs, dtype=np.float64).ravel()
    y = np.asarray(targets, dtype=np.float64).ravel()
    if p.size == 0:
        return 0.0
    bins = np.linspace(0.0, 1.0, n_bins + 1)
    ece = 0.0
    for i in range(n_bins):
        lo, hi = bins[i], bins[i + 1]
        if i == n_bins - 1:
            mask = (p >= lo) & (p <= hi)
        else:
            mask = (p >= lo) & (p < hi)
        count = int(np.sum(mask))
        if count > 0:
            avg_conf = float(np.mean(p[mask]))
            avg_acc = float(np.mean(y[mask]))
            ece += (count / p.size) * abs(avg_conf - avg_acc)
    return float(ece)


def binary_entropy(probs: np.ndarray) -> float:
    p = np.clip(np.asarray(probs, dtype=np.float64), 1e-7, 1.0 - 1e-7)
    return float(np.mean(-(p * np.log2(p) + (1.0 - p) * np.log2(1.0 - p))))


def fit_temperature(logits: np.ndarray, targets: np.ndarray) -> float:
    res = minimize_scalar(
        lambda t: binary_nll(logits, targets, temperature=float(t)),
        bounds=(0.1, 10.0),
        method="bounded",
    )
    return float(res.x)


def load_synthetic_ham50(path: Path = SYNTHETIC_CSV) -> list[dict[str, Any]]:
    rows: list[dict[str, Any]] = []
    with path.open("r", encoding="utf-8-sig", newline="") as f:
        reader = csv.DictReader(f, delimiter=";")
        for r in reader:
            raw_sigs = (r.get("sinyaller") or "").strip()
            sigs = [s.strip() for s in raw_sigs.split(";") if s.strip()]
            for s in sigs:
                if s not in L2I:
                    raise ValueError(f"Unknown signal label in {path}: {s}")
            rows.append(
                {
                    "id": r["id"].strip(),
                    "persona": r["persona"].strip(),
                    "senaryo": r["senaryo"].strip(),
                    "anlatim": r["anlatim"].strip(),
                    "etiket": r["etiket"].strip(),
                    "sinyaller": sigs,
                }
            )
    return rows


def get_process_rss_mb() -> float | None:
    try:
        class PROCESS_MEMORY_COUNTERS(ctypes.Structure):
            _fields_ = [
                ("cb", ctypes.c_ulong),
                ("PageFaultCount", ctypes.c_ulong),
                ("PeakWorkingSetSize", ctypes.c_size_t),
                ("WorkingSetSize", ctypes.c_size_t),
                ("QuotaPeakPagedPoolUsage", ctypes.c_size_t),
                ("QuotaPagedPoolUsage", ctypes.c_size_t),
                ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t),
                ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
                ("PagefileUsage", ctypes.c_size_t),
                ("PeakPagefileUsage", ctypes.c_size_t),
            ]

        counters = PROCESS_MEMORY_COUNTERS()
        counters.cb = ctypes.sizeof(PROCESS_MEMORY_COUNTERS)
        h_proc = ctypes.windll.kernel32.GetCurrentProcess()
        if ctypes.windll.psapi.GetProcessMemoryInfo(h_proc, ctypes.byref(counters), counters.cb):
            return round(counters.WorkingSetSize / (1024 * 1024), 2)
    except Exception:
        return None
    return None


def infer_logits(session: ort.InferenceSession, texts: list[str], vocab: dict[str, int]) -> np.ndarray:
    input_names = {i.name for i in session.get_inputs()}
    all_logits: list[np.ndarray] = []
    for text in texts:
        ids = encode(text, vocab, MAX_LEN)
        arr_ids = np.array([ids], dtype=np.int64)
        arr_mask = np.ones_like(arr_ids, dtype=np.int64)
        feeds = {"input_ids": arr_ids, "attention_mask": arr_mask}
        if "token_type_ids" in input_names:
            feeds["token_type_ids"] = np.zeros_like(arr_ids, dtype=np.int64)
        out = session.run(None, feeds)[0][0]
        all_logits.append(np.asarray(out, dtype=np.float32))
    return np.vstack(all_logits)


def run_audit() -> dict[str, Any]:
    vocab = load_vocab(VOCAB_PATH)
    thresholds = json.loads(THRESHOLDS_PATH.read_text(encoding="utf-8"))
    thresh_vec = np.array([float(thresholds[e]) for e in ETIKETLER], dtype=np.float64)
    rows = load_synthetic_ham50(SYNTHETIC_CSV)

    rss_before = get_process_rss_mb()
    t0 = time.perf_counter()
    session = ort.InferenceSession(str(MODEL_PATH), providers=["CPUExecutionProvider"])
    cold_init_ms = (time.perf_counter() - t0) * 1000.0
    rss_after = get_process_rss_mb()

    # 1. Inference on ham_50.csv (SYNTHETIC)
    texts = [r["anlatim"] for r in rows]
    logits = infer_logits(session, texts, vocab)
    probs = sigmoid(logits)
    y_true = np.zeros((len(rows), len(ETIKETLER)), dtype=np.float64)
    for i, r in enumerate(rows):
        for s in r["sinyaller"]:
            y_true[i, L2I[s]] = 1.0

    # Raw calibration metrics
    raw_ece = expected_calibration_error(probs, y_true, n_bins=10)
    raw_brier = brier_score(probs, y_true)
    raw_nll = binary_nll(logits, y_true, temperature=1.0)
    per_class_cal: dict[str, Any] = {}
    for j, label in enumerate(ETIKETLER):
        per_class_cal[label] = {
            "ece_10bin": round(expected_calibration_error(probs[:, j], y_true[:, j], n_bins=10), 4),
            "brier": round(brier_score(probs[:, j], y_true[:, j]), 4),
            "support_pos": int(np.sum(y_true[:, j])),
        }

    # 5-fold stratified CV Temperature Scaling (no in-sample overfitting)
    y_binary_label = np.array([1 if r["etiket"] == "dolandirici" else 0 for r in rows])
    skf = StratifiedKFold(n_splits=5, shuffle=True, random_state=42)
    cv_temps: list[float] = []
    oof_scaled_probs = np.zeros_like(probs, dtype=np.float64)
    oof_nlls: list[float] = []
    for train_idx, val_idx in skf.split(logits, y_binary_label):
        t_fold = fit_temperature(logits[train_idx], y_true[train_idx])
        cv_temps.append(round(t_fold, 4))
        oof_scaled_probs[val_idx] = sigmoid(logits[val_idx] / t_fold)
        oof_nlls.append(binary_nll(logits[val_idx], y_true[val_idx], temperature=t_fold))

    cv_ece = expected_calibration_error(oof_scaled_probs, y_true, n_bins=10)
    cv_brier = brier_score(oof_scaled_probs, y_true)
    cv_nll = float(np.mean(oof_nlls))
    full_t_star = fit_temperature(logits, y_true)

    # 2. Class-level Precision, Recall, F1 & Confusion Matrices (at production thresholds)
    preds = (probs >= thresh_vec[None, :]).astype(int)
    per_class_metrics: dict[str, Any] = {}
    f1s: list[float] = []
    for j, label in enumerate(ETIKETLER):
        tp = int(np.sum((preds[:, j] == 1) & (y_true[:, j] == 1)))
        fp = int(np.sum((preds[:, j] == 1) & (y_true[:, j] == 0)))
        fn = int(np.sum((preds[:, j] == 0) & (y_true[:, j] == 1)))
        tn = int(np.sum((preds[:, j] == 0) & (y_true[:, j] == 0)))
        prec = tp / (tp + fp) if (tp + fp) else 0.0
        rec = tp / (tp + fn) if (tp + fn) else 0.0
        f1 = (2 * prec * rec / (prec + rec)) if (prec + rec) else 0.0
        f1s.append(f1)
        per_class_metrics[label] = {
            "tp": tp,
            "fp": fp,
            "fn": fn,
            "tn": tn,
            "precision": round(prec, 4),
            "recall": round(rec, 4),
            "f1": round(f1, 4),
            "threshold": round(float(thresh_vec[j]), 4),
        }

    tiers = ["yesil", "sari", "kirmizi"]
    tier_cm = {t_true: {t_pred: 0 for t_pred in tiers} for t_true in tiers}
    binary_cm = {"dolandirici": {"yesil": 0, "sari": 0, "kirmizi": 0}, "normal": {"yesil": 0, "sari": 0, "kirmizi": 0}}
    for i, r in enumerate(rows):
        true_sigs = set(r["sinyaller"])
        pred_sigs = {ETIKETLER[j] for j in range(len(ETIKETLER)) if preds[i, j] == 1}
        t_true = iki_kademeli_karar(true_sigs)
        t_pred = iki_kademeli_karar(pred_sigs)
        tier_cm[t_true][t_pred] += 1
        binary_cm[r["etiket"]][t_pred] += 1

    # 3. OOD & Low-Information Probe Suite (30 cases)
    ood_texts = [t for _, t in OOD_PROBES]
    ood_logits = infer_logits(session, ood_texts, vocab)
    ood_probs = sigmoid(ood_logits)
    ood_results: list[dict[str, Any]] = []
    ood_category_summary: dict[str, dict[str, int]] = {}
    for idx, (cat, text) in enumerate(OOD_PROBES):
        p_vec = ood_probs[idx]
        sigs = {ETIKETLER[j] for j in range(len(ETIKETLER)) if p_vec[j] >= thresh_vec[j]}
        alert = iki_kademeli_karar(sigs)
        ood_category_summary.setdefault(cat, {"yesil": 0, "sari": 0, "kirmizi": 0})
        ood_category_summary[cat][alert] += 1
        ood_results.append(
            {
                "category": cat,
                "text": text,
                "alert": alert,
                "triggered_signals": sorted(sigs),
                "max_prob": round(float(np.max(p_vec)), 4),
                "mean_entropy_bits": round(binary_entropy(p_vec), 4),
                "probs": {ETIKETLER[j]: round(float(p_vec[j]), 4) for j in range(len(ETIKETLER))},
            }
        )

    # 4. FP32 Live Benchmark & FP16 Parity / Feasibility Analysis
    # Warm-up 5 runs, then measure 50 single-sample inferences
    sample_text = rows[2]["anlatim"]
    for _ in range(5):
        infer_logits(session, [sample_text], vocab)
    latencies_ms: list[float] = []
    for _ in range(50):
        ts = time.perf_counter()
        infer_logits(session, [sample_text], vocab)
        latencies_ms.append((time.perf_counter() - ts) * 1000.0)
    lat_arr = np.array(latencies_ms, dtype=np.float64)

    # FP16 output-precision simulation parity (cast logits to float16)
    all_logits = np.vstack([logits, ood_logits])
    all_probs_fp32 = sigmoid(all_logits)
    all_probs_fp16_sim = sigmoid(all_logits.astype(np.float16).astype(np.float32))
    max_prob_diff_fp16_sim = float(np.max(np.abs(all_probs_fp32 - all_probs_fp16_sim)))
    decisions_fp32 = [
        iki_kademeli_karar({ETIKETLER[j] for j in range(len(ETIKETLER)) if all_probs_fp32[i, j] >= thresh_vec[j]})
        for i in range(len(all_logits))
    ]
    decisions_fp16_sim = [
        iki_kademeli_karar({ETIKETLER[j] for j in range(len(ETIKETLER)) if all_probs_fp16_sim[i, j] >= thresh_vec[j]})
        for i in range(len(all_logits))
    ]
    decision_agreement_fp16_sim = sum(a == b for a, b in zip(decisions_fp32, decisions_fp16_sim)) / len(decisions_fp32)

    onnx_installed = False
    fp16_converter_installed = False
    try:
        import onnx  # noqa: F401
        onnx_installed = True
    except Exception:
        pass
    try:
        import onnxconverter_common  # noqa: F401
        fp16_converter_installed = True
    except Exception:
        pass

    result = {
        "provenance": {
            "dataset": "data/test_sentetik_anlatim/ham_50.csv",
            "dataset_type": "SYNTHETIC_ELDERLY_PERSONA_NARRATIVES",
            "n_samples": len(rows),
            "n_dolandirici": int(np.sum(y_binary_label == 1)),
            "n_normal": int(np.sum(y_binary_label == 0)),
            "real_world_human_labeled_samples_in_repo": 0,
            "original_jsonl_splits_in_repo": False,
            "model_path": str(MODEL_PATH.relative_to(ROOT)),
            "production_thresholds_modified": False,
        },
        "calibration_synthetic_ham50": {
            "raw_fp32": {
                "ece_10bin": round(raw_ece, 4),
                "brier_score": round(raw_brier, 4),
                "binary_nll": round(raw_nll, 4),
                "per_class": per_class_cal,
            },
            "temperature_scaling_5fold_cv": {
                "fold_temperatures": cv_temps,
                "mean_cv_temperature": round(float(np.mean(cv_temps)), 4),
                "full_fit_temperature_reference_only": round(full_t_star, 4),
                "oof_ece_10bin": round(cv_ece, 4),
                "oof_brier_score": round(cv_brier, 4),
                "oof_binary_nll": round(cv_nll, 4),
                "ece_delta": round(cv_ece - raw_ece, 4),
                "brier_delta": round(cv_brier - raw_brier, 4),
            },
        },
        "classification_synthetic_ham50": {
            "macro_f1": round(float(np.mean(f1s)), 4),
            "per_class": per_class_metrics,
            "decision_tier_confusion_matrix": tier_cm,
            "etiket_vs_decision_matrix": binary_cm,
        },
        "ood_evaluation": {
            "n_probes": len(OOD_PROBES),
            "category_decision_summary": ood_category_summary,
            "probes": ood_results,
        },
        "fp32_and_fp16_evaluation": {
            "onnxruntime_version": ort.__version__,
            "fp32_model_size_bytes": MODEL_PATH.stat().st_size,
            "fp32_model_size_mb": round(MODEL_PATH.stat().st_size / (1024 * 1024), 2),
            "fp32_cold_init_ms": round(cold_init_ms, 2),
            "fp32_warm_mean_ms": round(float(np.mean(lat_arr)), 2),
            "fp32_warm_p50_ms": round(float(np.percentile(lat_arr, 50)), 2),
            "fp32_warm_p95_ms": round(float(np.percentile(lat_arr, 95)), 2),
            "rss_before_mb": rss_before,
            "rss_after_mb": rss_after,
            "fp16_graph_conversion_executed": False,
            "fp16_conversion_blocker": {
                "onnx_installed": onnx_installed,
                "onnxconverter_common_installed": fp16_converter_installed,
                "reason": "Offline environment without onnx/onnxconverter_common installed; package/model downloads prohibited.",
            },
            "fp16_theoretical_size_mb": round((MODEL_PATH.stat().st_size / 2) / (1024 * 1024), 2),
            "fp16_output_precision_simulation": {
                "n_samples": int(len(all_logits)),
                "max_abs_prob_diff": round(max_prob_diff_fp16_sim, 6),
                "decision_agreement_rate": round(decision_agreement_fp16_sim, 4),
            },
        },
    }

    OUTPUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT_JSON.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    return result


if __name__ == "__main__":
    res = run_audit()
    print(json.dumps({
        "provenance": res["provenance"],
        "calibration": res["calibration_synthetic_ham50"],
        "macro_f1_ham50": res["classification_synthetic_ham50"]["macro_f1"],
        "etiket_vs_decision": res["classification_synthetic_ham50"]["etiket_vs_decision_matrix"],
        "ood_summary": res["ood_evaluation"]["category_decision_summary"],
        "fp32_fp16": res["fp32_and_fp16_evaluation"],
    }, ensure_ascii=False, indent=2))
