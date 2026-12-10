"""Android icin gerekli buyuk dosyalari indirir/kopyalar (hepsi .gitignore'da, repoya girmez).

  python android/fetch_assets.py            # sherpa AAR + seda-v0.2 + (varsa) egitilmis siniflandirici
Siniflandirici icin once: python -m classifier.train ... && python -m classifier.export_onnx
Lisans: seda-v0.2 CC-BY-SA-4.0 (atif ve ayni-lisans sarti), sherpa-onnx Apache-2.0.
"""
import argparse
import shutil
import urllib.request
from pathlib import Path

ANDROID = Path(__file__).parent
APP = ANDROID / "app"
SHERPA_VERSION = "2.0.3"
AAR = f"sherpa-onnx-static-link-onnxruntime-{SHERPA_VERSION}.aar"  # ORT statik gomulu: onnxruntime-android ile cakismaz


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--clf-dir", type=Path, default=Path("outputs/clf4/onnx"))
    ap.add_argument("--models-dir", type=Path, default=Path("models"))
    ap.add_argument("--benchmark-wav", type=Path,
                    help="(istege bagli) 16 kHz mono 16 bit WAV; yalnizca DEBUG APK'nin olcum ekranina kopyalanir")
    a = ap.parse_args()

    (APP / "libs").mkdir(parents=True, exist_ok=True)
    aar = APP / "libs" / AAR
    if not aar.exists():
        url = f"https://github.com/k2-fsa/sherpa-onnx/releases/download/v{SHERPA_VERSION}/{AAR}"
        print("indiriliyor:", url)
        urllib.request.urlretrieve(url, aar)

    seda_src, seda_dst = a.models_dir / "seda-v0.2", APP / "src/main/assets/seda"
    seda_dst.mkdir(parents=True, exist_ok=True)
    if not (seda_src / "encoder.int8.onnx").exists():
        print(f"[uyari] {seda_src} yok. Once: python -m asr.download_models --models seda-v0.2")
    else:
        for f in ("encoder.int8.onnx", "decoder.onnx", "joiner.int8.onnx", "tokens.txt"):
            shutil.copy2(seda_src / f, seda_dst / f)
        print("seda-v0.2 kopyalandi ->", seda_dst)

    clf_dst = APP / "src/main/assets/classifier"
    clf_dst.mkdir(parents=True, exist_ok=True)
    # Dinamik int8 gercek veride F1'i dusurdugu icin varsayilan fp32 (model.onnx); yoksa int8'e dus
    model_dosya = "model.onnx" if (a.clf_dir / "model.onnx").exists() else "model.int8.onnx"
    olmayan = [f for f in (model_dosya, "esikler.json", "tokenizer/vocab.txt") if not (a.clf_dir / f).exists()]
    if olmayan:
        print(f"[uyari] siniflandirici dosyalari yok ({a.clf_dir}): {olmayan}. Egitip export_onnx calistirin.")
    else:
        for eski in ("model.onnx", "model.int8.onnx"):
            p_eski = clf_dst / eski
            if p_eski.exists() and eski != model_dosya:
                p_eski.unlink()
        shutil.copy2(a.clf_dir / model_dosya, clf_dst / model_dosya)
        shutil.copy2(a.clf_dir / "esikler.json", clf_dst / "esikler.json")
        shutil.copy2(a.clf_dir / "tokenizer/vocab.txt", clf_dst / "vocab.txt")
        print(f"siniflandirici ({model_dosya}) kopyalandi ->", clf_dst)

    if a.benchmark_wav:
        # src/debug/assets: yalnizca debug APK'ya girer; *.wav .gitignore'da oldugu icin repoya girmez
        wav_dst = APP / "src/debug/assets/benchmark"
        wav_dst.mkdir(parents=True, exist_ok=True)
        shutil.copy2(a.benchmark_wav, wav_dst / "ornek.wav")
        print("olcum WAV'i kopyalandi ->", wav_dst / "ornek.wav")


if __name__ == "__main__":
    main()
