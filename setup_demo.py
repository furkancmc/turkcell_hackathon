"""Tek komutla Uyanik canli demosunu hazirlayan kurulum betigi.

Repoyu yeni klonlayan bir kullanici/juri icin:
  pip install -r requirements-demo.txt
  python setup_demo.py
  python -m demo.app --open

Neler yapar:
  1. seda-v0.2 (sherpa-onnx Turkce ASR, CC-BY-SA-4.0) modelini models/seda-v0.2/ altina indirir.
  2. Egitilmis clf4 ONNX fp32 siniflandirici paketini GitHub Release'ten outputs/clf4/onnx/ altina indirir.
  3. (--android verilirse) Android projesinin libs/ ve assets/ klasorlerini de hazirlar.
"""
from __future__ import annotations

import argparse
import shutil
import subprocess
import sys
import urllib.request
import zipfile
from pathlib import Path

RELEASE_TAG = "v1.0-clf4"
CLF_ASSET_NAME = "clf4-onnx-fp32.zip"
CLF_RELEASE_URL = (
    f"https://github.com/furkancmc/turkcell_hackathon/releases/download/{RELEASE_TAG}/{CLF_ASSET_NAME}"
)


def _indir(url: str, hedef: Path) -> None:
    hedef.parent.mkdir(parents=True, exist_ok=True)
    tmp = hedef.with_suffix(hedef.suffix + ".part")
    print(f"[indir] {url}")

    def _ilerleme(blok: int, boyut: int, toplam: int) -> None:
        if toplam > 0:
            pct = min(100, int(blok * boyut * 100 / toplam))
            mb = min(toplam, blok * boyut) / 1e6
            tot_mb = toplam / 1e6
            sys.stdout.write(f"\r        {mb:5.1f} / {tot_mb:5.1f} MB (%{pct:3d})")
            sys.stdout.flush()

    urllib.request.urlretrieve(url, tmp, reporthook=_ilerleme)
    sys.stdout.write("\n")
    shutil.move(str(tmp), str(hedef))


def hazirla_asr(models_dir: Path) -> bool:
    seda = models_dir / "seda-v0.2"
    gerekli = ("encoder.int8.onnx", "decoder.onnx", "joiner.int8.onnx", "tokens.txt")
    if all((seda / f).exists() for f in gerekli):
        print(f"[OK] ASR modeli hazir: {seda}")
        return True
    print("[1/2] seda-v0.2 (sherpa-onnx Turkce ASR) indiriliyor...")
    subprocess.run(
        [sys.executable, "-m", "asr.download_models", "--models", "seda-v0.2", "--out", str(models_dir)],
        check=True,
    )
    return all((seda / f).exists() for f in gerekli)


def hazirla_clf(clf_dir: Path, url: str) -> bool:
    gerekli = (clf_dir / "model.onnx", clf_dir / "esikler.json", clf_dir / "tokenizer" / "vocab.txt")
    if all(p.exists() for p in gerekli):
        print(f"[OK] Siniflandirici (clf4 ONNX fp32) hazir: {clf_dir}")
        return True
    print("[2/2] Egitilmis clf4 ONNX fp32 modeli GitHub Release'ten indiriliyor...")
    arsiv = clf_dir.parent / CLF_ASSET_NAME
    _indir(url, arsiv)
    clf_dir.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(arsiv, "r") as zf:
        zf.extractall(clf_dir)
    arsiv.unlink(missing_ok=True)
    ok = all(p.exists() for p in gerekli)
    if ok:
        print(f"[OK] Siniflandirici acildi: {clf_dir}")
    return ok


def main() -> int:
    ap = argparse.ArgumentParser(description="Uyanik canli demo model kurulumu")
    ap.add_argument("--models-dir", type=Path, default=Path("models"))
    ap.add_argument("--clf-dir", type=Path, default=Path("outputs/clf4/onnx"))
    ap.add_argument("--clf-url", default=CLF_RELEASE_URL)
    ap.add_argument("--android", action="store_true", help="Android libs/ ve assets/ dosyalarini da hazirla")
    ap.add_argument("--check", action="store_true", help="indirme yapmadan yalnizca mevcut dosyalari kontrol et")
    a = ap.parse_args()

    if a.check:
        asr_ok = (a.models_dir / "seda-v0.2" / "encoder.int8.onnx").exists()
        clf_ok = (a.clf_dir / "model.onnx").exists() and (a.clf_dir / "tokenizer" / "vocab.txt").exists()
        print(f"ASR (seda-v0.2)      : {'HAZIR' if asr_ok else 'EKSIK'}")
        print(f"BERT (clf4 ONNX fp32): {'HAZIR' if clf_ok else 'EKSIK'}")
        return 0 if (asr_ok and clf_ok) else 1

    asr_ok = hazirla_asr(a.models_dir)
    clf_ok = hazirla_clf(a.clf_dir, a.clf_url)
    if not (asr_ok and clf_ok):
        sys.exit("HATA: Kurulum tamamlanamadi.")

    if a.android:
        print("[3/3] Android assets ve sherpa-onnx AAR hazirlaniyor...")
        subprocess.run(
            [sys.executable, "android/fetch_assets.py", "--clf-dir", str(a.clf_dir), "--models-dir", str(a.models_dir)],
            check=True,
        )

    print("\nKurulum tamam! Canli cevrimdisi demoyu baslatmak icin:")
    print(f"  {sys.executable} -m demo.app --open")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
