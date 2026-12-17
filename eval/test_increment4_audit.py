"""Unit tests for Phase 2.2 Increment 4 calibration, OOD, and FP32/FP16 audit utilities."""
import numpy as np

from eval.increment4_audit import (
    OOD_PROBES,
    binary_entropy,
    binary_nll,
    brier_score,
    expected_calibration_error,
    fit_temperature,
    load_synthetic_ham50,
    sigmoid,
)


def test_ece_and_brier_exact_boundaries():
    # Perfect calibration & predictions
    probs_perfect = np.array([0.0, 0.0, 1.0, 1.0])
    targets = np.array([0.0, 0.0, 1.0, 1.0])
    assert expected_calibration_error(probs_perfect, targets) == 0.0
    assert brier_score(probs_perfect, targets) == 0.0

    # Worst-case completely miscalibrated predictions
    probs_worst = np.array([1.0, 1.0, 0.0, 0.0])
    assert np.isclose(expected_calibration_error(probs_worst, targets), 1.0)
    assert np.isclose(brier_score(probs_worst, targets), 1.0)


def test_temperature_scaling_reduces_nll_on_overconfident_logits():
    # Overconfident logits (scale=6.0) with 20% label noise
    logits = np.array([[6.0], [6.0], [6.0], [6.0], [-6.0], [-6.0], [-6.0], [-6.0], [6.0], [-6.0]])
    targets = np.array([[1.0], [1.0], [1.0], [1.0], [0.0], [0.0], [0.0], [0.0], [0.0], [1.0]])
    nll_raw = binary_nll(logits, targets, temperature=1.0)
    t_star = fit_temperature(logits, targets)
    nll_cal = binary_nll(logits, targets, temperature=t_star)
    assert t_star > 1.0
    assert nll_cal < nll_raw
    # Higher temperature increases uncertainty (entropy)
    assert binary_entropy(sigmoid(logits / t_star)) > binary_entropy(sigmoid(logits))


def test_synthetic_ham50_and_ood_probes_load_cleanly():
    rows = load_synthetic_ham50()
    assert len(rows) == 50
    assert any(text == "alo" for _, text in OOD_PROBES)
    assert len(OOD_PROBES) == 30
