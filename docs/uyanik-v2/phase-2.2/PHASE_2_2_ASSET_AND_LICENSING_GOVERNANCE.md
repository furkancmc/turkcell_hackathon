# Uyanık V2 — Strategic Repository Asset Inventory & Licensing Governance

**Date:** 2026-12-16  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Governance Rule:** Zero model files downloaded, duplicated, modified, or replaced. No licenses or dependencies altered.

---

## 1. Verified Local Workspace Strategic Asset Inventory (Disk Facts Only)

| Directory | Local File Count | Local Size | Verified Contents Present Locally | Notable Assets **NOT** Present Locally |
|---|---:|---:|---|---|
| `android/app/src/main/assets/` | 7 | `182.4 MiB` | `classifier/{model.onnx (118.2 MB), vocab.txt (262.6 KB), esikler.json (252 B)}` + `seda/{encoder.int8.onnx (70.5 MB), decoder.onnx (2.1 MB), joiner.int8.onnx (259.4 KB), tokens.txt (5.2 KB)}` | No `model.int8.onnx`, no `benchmark/ornek.wav`, no `seda-v0.1` |
| `android/app/libs/` | 1 | `38.1 MiB` | `sherpa-onnx-static-link-onnxruntime-2.0.3.aar` (`39,999,115 B`) | — |
| `models/seda-v0.2/` | 7 | `88.6 MiB` | `encoder.int8.onnx`, `decoder.onnx`, `joiner.int8.onnx`, `tokens.txt`, `README.md`, PLUS `lm/2gram.fst` (`2.17 MB`) and `lm/rnnlm.int8.onnx` (`17.88 MB`) | `models/seda-v0.1/` is **NOT** present locally |
| `outputs/clf4/onnx/` | 5 | `113.7 MiB` | `model.onnx` (`118.2 MB` fp32), `esikler.json`, `tokenizer/{vocab.txt, tokenizer.json, tokenizer_config.json}` | PyTorch checkpoints (`outputs/clf4/final/`), `model.int8.onnx`, and `clf1/clf2/clf3` are **NOT** present locally |
| `data/` | 9 | `0.1 MiB` | `generate.py`, `generate_targeted.py`, `split.py`, `taxonomy.json`, `validate.py`, `test_data.py`, `test_sentetik_anlatim/{ham_50.csv, secilen_10.csv}` | `data/raw/`, `data/splits/`, `data/splits_asr/`, `data/audio/`, `data/test_real/` are **NOT** present locally (gitignored) |
| `asr/` | 5 | `< 0.1 MiB` | `asr_eval.py`, `download_models.py`, `normalize.py`, `test_normalize.py`, `__init__.py` | — |
| `classifier/` | 10 | `< 0.1 MiB` | `common.py`, `evaluate.py`, `export_onnx.py`, `keywords.py`, `predict.py`, `train.py`, `wordpiece_ref.py`, `test_classifier.py`, `test_parity_golden.py`, `__init__.py` | — |
| `eval/` | 32 | `0.5 MiB` | `benchmark.py`, `error_analysis.py`, `multiseed.py`, `onnx_olcum.py`, `plot_results.py`, `ses_raporu.py`, `train_clf4.py`, `eval/sonuc/*.json`, `eval/grafikler/*.svg`, `eval/cihaz_olcum/README.md` | No physical-device JSONs in `eval/cihaz_olcum/` yet |
| `scripts/` | 16 | `0.1 MiB` | Synthetic audio pipeline (`run_pipeline.py`, `synthesize.py`, `phone_channel.py`, `asr_transcribe.py`, `elevenlabs_client.py`), metric checks (`metrik_tablolari.py`, `sayi_dogrula.py`), tests | — |
| `teacher/` | 3 | `< 0.1 MiB` | `compare_llms.py`, `lora_train.py`, `__init__.py` | No local LoRA adapters or teacher weights |
| `tts/` | 3 | `< 0.1 MiB` | `synthesize.py`, `__init__.py`, `voices/.gitkeep` | No voice files present locally |

> **Critical Planning Implication:** Because `data/splits_asr/` and PyTorch `outputs/clf4/final/` are **not** present in the local workspace, Increment 4 (ML calibration & `fp16` ONNX evaluation) must either (a) obtain the original splits from the project owner, or (b) run `clf4` ONNX evaluation against `data/test_sentetik_anlatim/` + newly curated evaluation sets while documenting exact provenance.

---

## 2. Model, Dataset, Voice/TTS & Dependency Licensing Governance Matrix

| Asset / Dependency | License / Terms | Commercial / Redistribution Risk | Required Governance Action |
|---|---|---|---|
| **Uyanık Repository Code & Docs** | **Apache-2.0** (`LICENSE`) | **LOW** — Permissive commercial use & redistribution. | Preserve Apache-2.0 header & attribution. |
| **`seda-v0.2` (`atasoglu/seda-v0.2`)** | **CC-BY-SA-4.0** | **HIGH (Commercial Blocker)** — Copyleft share-alike applies to redistributed model files & derivatives; attribution required (already shown in `MainActivity.kt:375`). | **Explicit Review Item:** Evaluate `seda-v0.1` (**Apache-2.0**) or a permissively licensed Turkish ASR before commercial store release; requires explicit coordinator approval before any swap. |
| **`clf4` Base Model (`ytu-ce-cosmos/turkish-small-bert-uncased`)** | Academic / Hugging Face model card (YTÜ COSMOS attribution) | **MEDIUM** — Verify exact license tag on Hugging Face model card before commercial launch. | Document exact upstream license verification in Phase 2.2 legal review. |
| **`sherpa-onnx` (`2.0.3` AAR)** | **Apache-2.0** | **LOW** — Permissive. | Keep NOTICE / Apache-2.0 attribution. |
| **`onnxruntime-android` (`1.22.0`)** | **MIT** | **LOW** — Permissive. | Standard MIT notice. |
| **AndroidX / Jetpack Compose / Kotlin** | **Apache-2.0** | **LOW** — Permissive. | Standard attribution. |
| **Android Built-In `TextToSpeech` (`SpeechTts.kt`)** | Platform OS API (uses device's installed TTS engine, e.g., Google TTS) | **LOW** — No bundled voice assets redistributed; relies on device Turkish voice pack. | Verify graceful fallback when Turkish TTS voice pack is missing. |
| **Synthetic Training Data — LLM & TTS Sources (`edge-tts`, `ElevenLabs`, `evren-voxcpm2`, `Chatterbox`)** | `edge-tts`: Microsoft online service ToS; `ElevenLabs`: ElevenLabs ToS (free/paid training restrictions); `Chatterbox`: **MIT** (+ Perth watermark); LLMs: respective provider ToS. | **MEDIUM–HIGH (Commercial)** — `README_pipeline.md` & `ROADMAP.md` explicitly warn that `edge-tts` and `ElevenLabs` ToS must be verified for commercial model training. | Before commercial V2 model retraining, audit ToS compliance and prefer consented real Turkish speech + permissively licensed open-source TTS (`Chatterbox` / open weights). |
