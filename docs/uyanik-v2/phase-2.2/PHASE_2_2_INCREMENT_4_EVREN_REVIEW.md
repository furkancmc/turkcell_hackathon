# UYANIK V2 — PHASE 2.2 INCREMENT 4: EVREN SPECIALIST REVIEWS

**Phase:** Phase 2.2 — Increment 4  
**Execution Method:** Sequential `evren_chat` calls via existing Antigravity EVREN MCP configuration (`evren-worker`)  
**Policy:** All actual model outputs and failures are recorded honestly. No review is fabricated.

---

## 1. Specialist Verdict Summary

| Role | Model | Status | Duration | Verdict |
|---|---|---|---:|---|
| **Calibration & Eval Architecture** | `gemma-4-31b` | **COMPLETED** | 18s | **VERDICT: CONDITIONAL** |
| **Implementation & Technical Analysis** | `deepseek-v4.1-flash` | **COMPLETED** | 41s | **VERDICT: CONDITIONAL** |
| **Security & Model-Quality** | `glm-5.3` | **UNAVAILABLE** | — | **HTTP 503 `model_capacity_exhausted`** (`request_id: 70290f71-8792-41a9-b58b-42d12e878938`) |
| **Independent Statistical QA** | `qwen3.8-flash-next` | **COMPLETED** | — | **VERDICT: CONDITIONAL** |

---

## 2. Gemma (`gemma-4-31b`) — Calibration & Evaluation Architecture

**Status:** Completed (18s) | **Verdict:** **CONDITIONAL**

- **Calibration:** Do NOT deploy temperature scaling fitted on `n=50` synthetic data; statistically insufficient to prevent overfitting. Retain baseline until calibrated on `>= 500` diverse real-world samples.
- **OOD / Stability:** RED false alarms on `"duyamıyorum"` reveal instability in low-confidence/OOD regions. Recommends an **Entropy Threshold Guardrail** routing ambiguous inputs to an explicit `"UNCERTAIN"` state.
- **SMS Separation:** Confirmed URL-based SMS phishing requires a dedicated regex/heuristic pre-filter or specialized SMS classifier rather than reusing the call model.
- **FP16:** Simulated precision is acceptable for this audit; physical FP16 graph conversion can be deferred to an authorized conversion environment.

---

## 3. DeepSeek (`deepseek-v4.1-flash`) — Implementation & Technical Analysis

**Status:** Completed (41s) | **Verdict:** **CONDITIONAL**

- **Methodology:** Sound read-only audit script, OOF 5-fold CV temperature scaling, invariant unit tests, and zero production drift.
- **Key Bottlenecks:** Calibration improvement (`ECE 0.067 → 0.046`) does not fix the underlying **class-recall collapse** (`Macro F1 = 0.4721`, per-class recall `0.167–0.250` on high-threshold classes). OOD separation is weak (`"alo"` → GREEN, 2/5 SMS phishing URLs → GREEN, benign entropy `0.43` vs OOD `0.70+` bits).
- **FP16:** Output simulation (`9.1e-5` max diff) is reassuring but not equivalent to real FP16 graph conversion; physical FP16 conversion must be completed once dependencies are authorized.

---

## 4. GLM (`glm-5.3`) — Security & Model-Quality Review

**Status:** **FAILED / UNAVAILABLE**  
**Exact Error:**
```text
Evren API HTTP 503: {"error":{"message":"Model şu anda dolu, lütfen kısa bir süre sonra tekrar deneyin.","type":"api_error","param":null,"code":"model_capacity_exhausted","evren":{"resets_at":"2026-12-16T12:21:23.809627Z"},"request_id":"70290f71-8792-41a9-b58b-42d12e878938"}}
```
**Action Taken:** Stopped after single attempt without retry spam or fabrication.

---

## 5. Qwen (`qwen3.8-flash-next`) — Independent Statistical QA & Regression

**Status:** Completed | **Verdict:** **CONDITIONAL**

- **Automated Verification:** 100% pass rate across Python (`46 passed, 2 skipped, 0 failed`; note Qwen's prose rounded to "50 Python") and Android (`64/64 passed`), with zero regressions or asset modifications.
- **Statistical Assessment:** 5-fold CV Temperature Scaling methodology is valid (`-32.2%` ECE reduction), but `Macro F1 = 0.4721`, SMS phishing false negatives, OOD false alarms, and the synthetic-only (`n=50`) dataset limit external validity. Real-world validation and OOD/recall remediation are required before production model/threshold changes.
