"""eval/asr_test.csv (dosya,metin) kayitlarini sherpa-onnx ile metne cevirir, jiwer ile WER hesaplar.

Kullanim:
  python -m asr.download_models
  python -m asr.asr_eval --csv eval/asr_test.csv --audio-dir eval/audio --models seda-v0.2 seda-v0.1
"""
import argparse
import csv
import sys
from pathlib import Path

import jiwer
import numpy as np
import soundfile as sf

from asr.normalize import normalize

KUYRUK_SANIYE = 1.5  # 1.28 sn'lik parcalarda son kelimenin dusmemesi icin sessizlik ekle


def recognizer_olustur(model_dir: Path, lm: bool, beam: bool, threads: int):
    import sherpa_onnx

    kw = dict(
        tokens=str(model_dir / "tokens.txt"),
        encoder=str(model_dir / "encoder.int8.onnx"),
        decoder=str(model_dir / "decoder.onnx"),
        joiner=str(model_dir / "joiner.int8.onnx"),
        num_threads=threads,
        sample_rate=16000,
        feature_dim=80,
    )
    if lm:
        kw.update(decoding_method="modified_beam_search", max_active_paths=4,
                  lm=str(model_dir / "lm" / "rnnlm.int8.onnx"), lm_scale=0.6,
                  lodr_fst=str(model_dir / "lm" / "2gram.fst"), lodr_scale=-0.5)
    elif beam:
        kw.update(decoding_method="modified_beam_search", max_active_paths=4)
    return sherpa_onnx.OnlineRecognizer.from_transducer(**kw)


def sesi_oku(yol: Path) -> tuple[np.ndarray, int]:
    x, sr = sf.read(str(yol), dtype="float32", always_2d=True)
    return x.mean(axis=1), sr  # mono


def cevir(rec, x: np.ndarray, sr: int) -> str:
    s = rec.create_stream()
    s.accept_waveform(sr, x)
    s.accept_waveform(sr, np.zeros(int(KUYRUK_SANIYE * sr), dtype=np.float32))
    s.input_finished()
    while rec.is_ready(s):
        rec.decode_stream(s)
    r = rec.get_result(s)
    return (r if isinstance(r, str) else r.text).strip()


def csv_oku(yol: Path) -> list[tuple[str, str]]:
    with open(yol, encoding="utf-8-sig", newline="") as f:
        rd = csv.DictReader(f)
        if not rd.fieldnames or not {"dosya", "metin"} <= set(rd.fieldnames):
            sys.exit(f"HATA: {yol} basliklari 'dosya,metin' olmali (bulunan: {rd.fieldnames}).")
        return [(r["dosya"].strip(), r["metin"]) for r in rd if r["dosya"].strip()]


def main() -> int:
    p = argparse.ArgumentParser()
    p.add_argument("--csv", type=Path, default=Path("eval/asr_test.csv"))
    p.add_argument("--audio-dir", type=Path, default=Path("eval/audio"))
    p.add_argument("--models-dir", type=Path, default=Path("models"))
    p.add_argument("--models", nargs="+", default=["seda-v0.2", "seda-v0.1"])
    p.add_argument("--lm", action="store_true", help="RNN LM + LODR ile beam search (kartta onerilen)")
    p.add_argument("--beam", action="store_true", help="LM'siz modified_beam_search")
    p.add_argument("--threads", type=int, default=2)
    p.add_argument("--out", type=Path, default=Path("eval/asr_results.csv"))
    a = p.parse_args()

    if not a.csv.exists():
        print(f"[bilgi] {a.csv} yok. Su basliklarla olusturun: dosya,metin\n"
              f"        Ses dosyalarini {a.audio_dir}/ altina koyun (16 kHz mono wav onerilir).")
        return 0
    kayitlar = csv_oku(a.csv)
    if not kayitlar:
        print(f"[bilgi] {a.csv} bos; henuz kayit yok.")
        return 0

    var, eksik = [], []
    for dosya, metin in kayitlar:
        yol = Path(dosya) if Path(dosya).is_absolute() else a.audio_dir / dosya
        (var if yol.exists() else eksik).append((yol, metin))
    if eksik:
        print(f"[uyari] {len(eksik)} ses dosyasi bulunamadi, atlaniyor:")
        for y, _ in eksik[:10]:
            print("   -", y)
    if not var:
        print("[bilgi] Hic ses dosyasi yok; WER hesaplanamadi.")
        return 0

    satirlar = []
    for ad in a.models:
        mdir = a.models_dir / ad
        if not (mdir / "encoder.int8.onnx").exists():
            print(f"[uyari] {ad} indirilmemis ({mdir}). Once: python -m asr.download_models")
            continue
        rec = recognizer_olustur(mdir, a.lm, a.beam, a.threads)
        refs, hyps = [], []
        for yol, metin in var:
            x, sr = sesi_oku(yol)
            h = normalize(cevir(rec, x, sr))
            r = normalize(metin)
            refs.append(r)
            hyps.append(h)
            satirlar.append({"model": ad, "dosya": str(yol), "referans": r, "hipotez": h})
        wer = jiwer.wer(refs, hyps) if any(refs) else float("nan")
        print(f"{ad}: WER = {wer * 100:.2f}%  ({len(refs)} kayit)")
    if satirlar:
        a.out.parent.mkdir(parents=True, exist_ok=True)
        with open(a.out, "w", encoding="utf-8", newline="") as f:
            w = csv.DictWriter(f, fieldnames=["model", "dosya", "referans", "hipotez"])
            w.writeheader()
            w.writerows(satirlar)
        print("ayrintilar:", a.out)
    return 0


if __name__ == "__main__":
    sys.exit(main())
