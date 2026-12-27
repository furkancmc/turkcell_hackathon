"""Serbest anlatim kumesinde (data/test_sentetik_anlatim/ham_50.csv) model ve anahtar kelime kiyasi.

Kume LLM ile uretilmistir (50 kayit, yazili metin; ses veya ASR yok). Egitim verisinden farkli bir uslupta
yazilmis, clf4 yayimlandiktan sonra eklenmistir; egitimde ve esik ayarinda kullanilmaz.

  python -m eval.serbest_anlatim      # eval/sonuc/serbest_anlatim.json
"""
from __future__ import annotations

import json
from pathlib import Path

import numpy as np

from classifier.common import ETIKETLER, MAX_LEN
from classifier.evaluate import tahminlerden_rapor
from classifier.keywords import tahmin as kw_tahmin
from classifier.wordpiece_ref import encode, load_vocab
from eval.increment4_audit import load_synthetic_ham50

MODEL_DIR = Path("outputs/clf4/onnx")
CIKTI = Path("eval/sonuc/serbest_anlatim.json")


def model_tahminleri(metinler: list[str], model_dir: Path = MODEL_DIR) -> list[set[str]]:
    import onnxruntime as ort

    oturum = ort.InferenceSession(str(model_dir / "model.onnx"), providers=["CPUExecutionProvider"])
    girdiler = {i.name for i in oturum.get_inputs()}
    vocab = load_vocab(model_dir / "tokenizer" / "vocab.txt")
    esik = json.loads((model_dir / "esikler.json").read_text(encoding="utf-8"))
    out = []
    for m in metinler:
        ids = np.array([encode(m, vocab, MAX_LEN)], dtype=np.int64)
        besle = {"input_ids": ids, "attention_mask": np.ones_like(ids), "token_type_ids": np.zeros_like(ids)}
        logit = oturum.run(None, {k: v for k, v in besle.items() if k in girdiler})[0][0]
        olasilik = 1.0 / (1.0 + np.exp(-logit))
        out.append({e for i, e in enumerate(ETIKETLER) if olasilik[i] >= esik[e]})
    return out


def main() -> int:
    kayitlar = load_synthetic_ham50()
    metinler = [k["anlatim"] for k in kayitlar]
    sonuc = {
        "veri": "data/test_sentetik_anlatim/ham_50.csv",
        "veri_turu": "LLM ile uretilmis yazili anlatim (ses/ASR yok)",
        "clf4": tahminlerden_rapor(kayitlar, model_tahminleri(metinler)),
        "keywords": tahminlerden_rapor(kayitlar, [kw_tahmin(m) for m in metinler]),
    }
    CIKTI.write_text(json.dumps(sonuc, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")
    for ad in ("clf4", "keywords"):
        r = sonuc[ad]
        print(f"{ad}: yakalama={r['recall_dolandirici']:.3f} yanlis_alarm={r['yanlis_alarm_orani']:.3f} "
              f"kirmizi_yakalama={r['kirmizi_recall']:.3f} f1={r['makro_f1']:.3f}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
