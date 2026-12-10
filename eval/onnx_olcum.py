"""ONNX fp32 / dinamik int8 boyut, hiz ve PyTorch'a gore logit farki olcumu -> JSON.

  python -m eval.onnx_olcum --model outputs/clf4/final --onnx-dir outputs/clf4/onnx --out eval/sonuc/clf4_onnx_olcum.json

Mevcut (export_onnx ile uretilmis) dosyalari olcer; yeniden disa aktarmaz.
Hiz olcumu makineye baglidir: JSON'a islemci bilgisi de yazilir.
"""
import argparse
import json
import platform
import time
from pathlib import Path

import numpy as np

ORNEKLER = ["evet savcıyım dedi parayı güvenli hesaba aktarmamı istedi kimseye söyleme dedi",
            "kargom geldi diye aradı adres sordu sağ olsun", "bankadan aradılar şifremi sordular korktum"]


def embedding_mb(onnx_yolu: Path) -> float:
    """word_embeddings agirlik tablosunun boyutu (MB). Dinamik MatMul nicemlemesi bu tabloya dokunmaz."""
    import onnx
    from onnx import numpy_helper
    m = onnx.load(str(onnx_yolu), load_external_data=False)
    for init in m.graph.initializer:
        if "word_embeddings" in init.name:
            return numpy_helper.to_array(init).nbytes / 1e6
    return float("nan")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", default="outputs/clf4/final")
    ap.add_argument("--onnx-dir", default="outputs/clf4/onnx")
    ap.add_argument("--out", default="eval/sonuc/clf4_onnx_olcum.json")
    ap.add_argument("--tekrar", type=int, default=50)
    a = ap.parse_args()

    import onnxruntime as ort
    import torch
    from transformers import AutoModelForSequenceClassification, AutoTokenizer

    from classifier.common import MAX_LEN, on_isle

    tok = AutoTokenizer.from_pretrained(a.model)
    m = AutoModelForSequenceClassification.from_pretrained(a.model).eval()
    ornek = tok([on_isle(t) for t in ORNEKLER], padding=True, truncation=True, max_length=MAX_LEN,
                return_tensors="pt")
    with torch.no_grad():
        ref = m(**ornek).logits.numpy()

    sonuc = {"ornek_sayisi_batch": len(ORNEKLER), "tekrar": a.tekrar,
             "islemci": platform.processor() or platform.machine(), "onnxruntime": ort.__version__,
             "max_len": MAX_LEN, "bicimler": {}}
    for ad, dosya in (("fp32", "model.onnx"), ("int8", "model.int8.onnx")):
        yol = Path(a.onnx_dir) / dosya
        s = ort.InferenceSession(str(yol), providers=["CPUExecutionProvider"])
        girdi_adlari = {i.name for i in s.get_inputs()}
        feed = {k: ornek[k].numpy().astype(np.int64) for k in ornek if k in girdi_adlari}
        s.run(None, feed)  # isinma
        t = time.perf_counter()
        for _ in range(a.tekrar):
            lg = s.run(None, feed)[0]
        ms_batch = (time.perf_counter() - t) / a.tekrar * 1000
        sonuc["bicimler"][ad] = {
            "dosya": dosya,
            "boyut_mb": round(yol.stat().st_size / 1e6, 1),
            "ms_batch": round(ms_batch, 1),
            "ms_ornek": round(ms_batch / len(ORNEKLER), 1),
            "maks_logit_farki_torch": round(float(np.abs(lg - ref).max()), 4),
        }
    sonuc["embedding_mb"] = round(embedding_mb(Path(a.onnx_dir) / "model.onnx"), 1)
    Path(a.out).write_text(json.dumps(sonuc, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(sonuc, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
