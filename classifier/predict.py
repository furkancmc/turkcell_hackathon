"""Egitilmis modeli (HF ya da ONNX) test kumesinde degerlendirir.

  python -m classifier.predict --model outputs/clf/final --data data/splits/test.jsonl
  python -m classifier.predict --onnx outputs/clf/onnx/model.int8.onnx --tok outputs/clf/final --data ...
"""
import argparse
import json
from pathlib import Path

import numpy as np

from classifier.common import ETIKETLER, MAX_LEN, jsonl_oku, on_isle
from classifier.evaluate import raporla, tahminlerden_rapor


def sigmoid(x):
    return 1 / (1 + np.exp(-x))


def olasiliklar_hf(model_dir, metinler):
    import torch
    from transformers import AutoModelForSequenceClassification, AutoTokenizer
    tok = AutoTokenizer.from_pretrained(model_dir)
    m = AutoModelForSequenceClassification.from_pretrained(model_dir).eval()
    out = []
    with torch.no_grad():
        for i in range(0, len(metinler), 64):
            b = tok([on_isle(t) for t in metinler[i:i + 64]], truncation=True, max_length=MAX_LEN,
                    padding=True, return_tensors="pt")
            out.append(m(**b).logits.numpy())
    return sigmoid(np.concatenate(out))


def olasiliklar_onnx(onnx_yol, tok_dir, metinler):
    import onnxruntime as ort
    from transformers import AutoTokenizer
    tok = AutoTokenizer.from_pretrained(tok_dir)
    s = ort.InferenceSession(str(onnx_yol), providers=["CPUExecutionProvider"])
    girdiler = {i.name for i in s.get_inputs()}
    out = []
    for i in range(0, len(metinler), 32):
        b = tok([on_isle(t) for t in metinler[i:i + 32]], truncation=True, max_length=MAX_LEN,
                padding=True, return_tensors="np")
        out.append(s.run(None, {k: v.astype(np.int64) for k, v in b.items() if k in girdiler})[0])
    return sigmoid(np.concatenate(out))


def kumelere(p, esikler):
    return [{e for j, e in enumerate(ETIKETLER) if row[j] >= esikler[e]} for row in p]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--model")
    ap.add_argument("--onnx")
    ap.add_argument("--tok")
    ap.add_argument("--data", default="data/splits/test.jsonl")
    ap.add_argument("--text-field", default="metin")
    ap.add_argument("--esikler")
    ap.add_argument("--json-out")
    a = ap.parse_args()
    kayit = jsonl_oku(a.data)
    metinler = [k[a.text_field] for k in kayit]
    if a.onnx:
        p, ad, tokd = olasiliklar_onnx(a.onnx, a.tok, metinler), f"onnx:{Path(a.onnx).name}", a.tok
    else:
        p, ad, tokd = olasiliklar_hf(a.model, metinler), "bert", a.model
    ep = Path(a.esikler or Path(tokd) / "esikler.json")
    esik = json.loads(ep.read_text()) if ep.exists() else {e: 0.5 for e in ETIKETLER}
    raporla(ad, tahminlerden_rapor(kayit, kumelere(p, esik)), a.json_out)


if __name__ == "__main__":
    main()
