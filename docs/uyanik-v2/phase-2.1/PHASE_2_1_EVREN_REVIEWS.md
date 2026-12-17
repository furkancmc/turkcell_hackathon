# Uyanık V2 — Phase 2.1 EVREN Specialist Reviews

**Date:** 2026-12-15  
**Status:** **All 4 EVREN specialist models completed cleanly** (no fabricated outputs).

---

## 1. Execution Summary

| Specialist | Model ID | Status | Duration | Verdict / Focus |
|---|---|---|---:|---|
| **Gemma** (Architecture & Measurement) | `gemma-4-31b` | **COMPLETED** | 15s | Confirmed low leakage (+5 MB over 5 runs), flagged **565 MB VmRSS** as LMK risk on 3–4 GB physical devices; recommended Phase 2.2 lifecycle offloading + FP16/INT8 quantization. |
| **DeepSeek** (Benchmark Automation & Tech) | `deepseek-v4.1-flash` | **COMPLETED** | 27s | Validated zero-edit ADB/`uiautomator`/`dumpsys`/`/proc`/batterystats capture protocol under Phase 2.1 freeze; recommended re-running identical protocol on USB-connected physical Samsung/Xiaomi/Pixel to compare thermal, memory, and latency. |
| **Qwen** (Independent QA) | `qwen3.8-flash-next` | **COMPLETED** | — | Verdict: **`PHASE 2.1 — IN PROGRESS` — FAIL (Memory: 565.2 MB VmRSS > 400 MB threshold) / PENDING (Physical Validation: 0 devices connected)**; PASS on emulator unit tests, ANR/OOM=0, ASR RTF (0.056), ONNX P95 (10.47 ms), and Classifier-only PSS (262.1 MB). |
| **GLM** (Security & OEM Behavior) | `glm-5.3` | **COMPLETED** | 12s | Confirmed freeze integrity clean (zero prohibited permissions, zero source edits); flagged top 4 physical OEM security priorities: (1) MIUI/Samsung `requestDismissKeyguard()` quirks, (2) real radio `CallStateReceiver` vs `TelephonyManager` timing, (3) Xiaomi Keystore reboot key survival, (4) 565 MB RSS OEM background kill pressure. |

---

## 2. Consensus & Actionable Takeaways
1. **Unanimous on Memory Risk (Gemma, Qwen, GLM):** The emulator baseline immediately caught a real, actionable memory finding **before** touching physical devices: keeping both `ClassifierRuntime.shared` (`clf4` fp32) and `MicRecognizerRuntime.shared` (`seda-v0.2`) resident simultaneously produces **`565.2 MB` VmRSS** (`431.6 MB` PSS), exceeding the `< 400 MB` ASR RSS threshold and risking LMK eviction on 3–4 GB Samsung/Xiaomi handsets.
2. **Unanimous on Phase 2.1 Status (`IN PROGRESS`):** Physical Samsung, Xiaomi, and Pixel hardware validation cannot be waived by emulator results.
3. **Zero Code Freeze Violations:** All 4 specialists verified that Phase 2.1 measurements were gathered cleanly without modifying application source code, manifests, or models.
