"""seda-v0.1 ve seda-v0.2 modellerini indirir (yalnizca kok dizindeki sherpa-onnx dosyalari).

Dosya adlari Hugging Face model kartlarindan dogrulandi:
  atasoglu/seda-v0.1, atasoglu/seda-v0.2
Kok dizinde: encoder.int8.onnx, decoder.onnx, joiner.int8.onnx, tokens.txt
LM (istege bagli): lm/rnnlm.int8.onnx, lm/2gram.fst
Lisans: seda-v0.1 Apache-2.0, seda-v0.2 CC-BY-SA-4.0.
"""
import argparse
from pathlib import Path

from huggingface_hub import snapshot_download

REPOLAR = {"seda-v0.1": "atasoglu/seda-v0.1", "seda-v0.2": "atasoglu/seda-v0.2"}
DESENLER = ["encoder.int8.onnx", "decoder.onnx", "joiner.int8.onnx", "tokens.txt",
            "lm/rnnlm.int8.onnx", "lm/2gram.fst", "README.md"]


def indir(ad: str, hedef: Path) -> Path:
    yol = hedef / ad
    snapshot_download(REPOLAR[ad], local_dir=yol, allow_patterns=DESENLER)
    return yol


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--models", nargs="+", default=list(REPOLAR), choices=list(REPOLAR))
    p.add_argument("--out", type=Path, default=Path("models"))
    a = p.parse_args()
    for m in a.models:
        print("indiriliyor:", m)
        print("->", indir(m, a.out))
