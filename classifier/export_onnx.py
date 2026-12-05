"""(d) ONNX'e cevir + int8 dinamik nicemleme + parite/boyut kontrolu.

  python -m classifier.export_onnx --model outputs/clf/final --out outputs/clf/onnx
Cikti: model.onnx (fp32), model.int8.onnx; ayrica tokenizer dosyalarini android icin kopyalar.
"""
import argparse
import shutil
import time
from pathlib import Path

import numpy as np
import torch
from onnxruntime.quantization import QuantType, quantize_dynamic
from transformers import AutoModelForSequenceClassification, AutoTokenizer

from classifier.common import MAX_LEN, on_isle

ORNEKLER = ["evet savcıyım dedi parayı güvenli hesaba aktarmamı istedi kimseye söyleme dedi",
            "kargom geldi diye aradı adres sordu sağ olsun", "bankadan aradılar şifremi sordular korktum"]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", default="outputs/clf/final")
    ap.add_argument("--out", default="outputs/clf/onnx")
    a = ap.parse_args()
    out = Path(a.out)
    out.mkdir(parents=True, exist_ok=True)
    tok = AutoTokenizer.from_pretrained(a.model)
    m = AutoModelForSequenceClassification.from_pretrained(a.model).eval()
    ornek = tok([on_isle(t) for t in ORNEKLER], padding=True, truncation=True, max_length=MAX_LEN, return_tensors="pt")
    adlar = ["input_ids", "attention_mask"] + (["token_type_ids"] if "token_type_ids" in ornek else [])
    girdi = tuple(ornek[k] for k in adlar)
    fp32 = out / "model.onnx"
    torch.onnx.export(
        m, girdi, str(fp32), input_names=adlar, output_names=["logits"], opset_version=17,
        dynamic_axes={**{k: {0: "batch", 1: "seq"} for k in adlar}, "logits": {0: "batch"}}, dynamo=False)
    int8 = out / "model.int8.onnx"
    quantize_dynamic(str(fp32), str(int8), weight_type=QuantType.QInt8, per_channel=True, op_types_to_quantize=["MatMul"])

    import onnxruntime as ort
    with torch.no_grad():
        ref = m(**ornek).logits.numpy()
    boyut = lambda p: p.stat().st_size / 1e6
    print(f"fp32: {boyut(fp32):.1f} MB | int8: {boyut(int8):.1f} MB")
    for ad, yol in (("fp32", fp32), ("int8", int8)):
        s = ort.InferenceSession(str(yol), providers=["CPUExecutionProvider"])
        feed = {k: ornek[k].numpy().astype(np.int64) for k in adlar}
        t = time.perf_counter()
        for _ in range(20):
            lg = s.run(None, {k: v for k, v in feed.items()})[0]
        ms = (time.perf_counter() - t) / 20 * 1000
        fark = float(np.abs(lg - ref).max())
        print(f"{ad}: maks |logit farki| vs torch = {fark:.4f} | {ms:.1f} ms/batch(3)")
    tok.save_pretrained(out / "tokenizer")
    # transformers 5.x yalnizca tokenizer.json yazar; Android WordPiece icin vocab.txt gerekir
    from huggingface_hub import hf_hub_download
    from classifier.common import MODEL_ADI
    shutil.copy(hf_hub_download(MODEL_ADI, "vocab.txt"), out / "tokenizer" / "vocab.txt")
    for f in ("esikler.json",):
        if (Path(a.model) / f).exists():
            shutil.copy(Path(a.model) / f, out / f)
    print("tamam:", out)


if __name__ == "__main__":
    main()
