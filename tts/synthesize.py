"""JSONL metinlerini TTS ile seslendir -> gurultu/yankı ekle -> seda ile geri cevir -> "asr_metin" ekle.

TTS: Chatterbox Multilingual (MIT lisansli, ticari kullanima uygun; language_id="tr").
Referans sesler tts/voices/*.wav (kendi kaydiniz / izinli sesler). Sesler repoya girmez (.gitignore).

Asamalar:  --stage synth | augment | asr | all
  python -m tts.synthesize --in data/splits/test.jsonl --out-dir tts/out --stage all
Test icin: --backend copy  (TTS yerine --voices klasorundeki wav'lari dongusel kullanir; kalite degil BORU HATTI testi)
"""
import argparse
import json
import sys
from pathlib import Path

import numpy as np
import soundfile as sf

SR = 16000


def kayitlar_oku(yol: Path) -> list[dict]:
    return [json.loads(s) for s in yol.read_text(encoding="utf-8").splitlines() if s.strip()]


def sesleri_bul(voices: Path) -> list[Path]:
    v = sorted(voices.glob("*.wav"))
    if not v:
        sys.exit(f"HATA: {voices}/ icinde referans ses (.wav) yok. 5-15 sn, temiz, tek konusmaci kayitlar koyun.\n"
                 "     (Test icin: --backend copy --voices <wav klasoru>)")
    return v


def resample(x: np.ndarray, sr: int) -> np.ndarray:
    if sr == SR:
        return x
    import scipy.signal as ss
    from math import gcd
    g = gcd(SR, sr)
    return ss.resample_poly(x, SR // g, sr // g).astype(np.float32)


# ---- 1) sentez -------------------------------------------------------------
class ChatterboxTTS:
    def __init__(self, device: str):
        import torch
        from chatterbox.mtl_tts import ChatterboxMultilingualTTS
        self.torch = torch
        self.m = ChatterboxMultilingualTTS.from_pretrained(device=device, t3_model="v3")

    def __call__(self, metin: str, ref: Path) -> np.ndarray:
        wav = self.m.generate(metin, language_id="tr", audio_prompt_path=str(ref))
        x = wav.squeeze().cpu().numpy().astype(np.float32)
        return resample(x, self.m.sr)


class CopyTTS:
    """Yalnizca test: metni yok sayar, referans wav'i oldugu gibi dondurur."""
    def __call__(self, metin, ref):
        x, sr = sf.read(str(ref), dtype="float32", always_2d=True)
        return resample(x.mean(axis=1), sr)


def sentez(kayit, voices, out, backend, device, seed):
    tts = CopyTTS() if backend == "copy" else ChatterboxTTS(device)
    ses = sesleri_bul(voices)
    d = out / "temiz"
    d.mkdir(parents=True, exist_ok=True)
    rng = np.random.default_rng(seed)
    for k in kayit:
        yol = d / f"{k['id']}.wav"
        if yol.exists():
            k["ses_temiz"], k["ses_referans"] = str(yol), k.get("ses_referans")
            continue
        ref = ses[int(rng.integers(len(ses)))]
        sf.write(str(yol), tts(k["metin"], ref), SR)
        k["ses_temiz"], k["ses_referans"] = str(yol), ref.name
        print("sentez:", k["id"])


# ---- 2) augmentasyon -------------------------------------------------------
def sentetik_ir(rng, sure=0.35, rt=0.25) -> np.ndarray:
    """Ussel sonumlenen gurultuden basit oda impuls cevabi (harici dosya gerekmez)."""
    n = int(SR * sure)
    ir = rng.standard_normal(n) * np.exp(-np.arange(n) / (SR * rt / 6.9))
    ir[0] = 1.0
    return (ir / np.abs(ir).max()).astype(np.float32)


def augment_zinciri(seed: int):
    from audiomentations import AddGaussianSNR, BandPassFilter, Compose, Gain, OneOf, PolarityInversion  # noqa
    from audiomentations import ApplyImpulseResponse
    rng = np.random.default_rng(seed)
    ir_dir = Path("tts/_ir")
    ir_dir.mkdir(parents=True, exist_ok=True)
    for i in range(6):
        p = ir_dir / f"ir{i}.wav"
        if not p.exists():
            sf.write(str(p), sentetik_ir(rng, rt=float(rng.uniform(0.15, 0.6))), SR)
    return Compose([
        ApplyImpulseResponse(ir_path=str(ir_dir), p=0.5),
        OneOf([BandPassFilter(min_center_freq=1500, max_center_freq=1900, min_bandwidth_fraction=1.2,
                              max_bandwidth_fraction=1.6, p=1.0), Gain(min_gain_db=-3, max_gain_db=3, p=1.0)], p=0.4),  # "telefon" kanali
        AddGaussianSNR(min_snr_db=8, max_snr_db=30, p=0.9),
        Gain(min_gain_db=-6, max_gain_db=3, p=0.7),
    ])


def augment(kayit, out, seed):
    zincir = augment_zinciri(seed)
    d = out / "augment"
    d.mkdir(parents=True, exist_ok=True)
    for k in kayit:
        x, sr = sf.read(k["ses_temiz"], dtype="float32")
        y = zincir(samples=x, sample_rate=sr)
        y = np.clip(y, -1, 1)
        yol = d / f"{k['id']}.wav"
        sf.write(str(yol), y, sr)
        k["ses_augment"] = str(yol)


# ---- 3) geri cevirme -------------------------------------------------------
def asr_donustur(kayit, model_dir: Path, lm: bool):
    from asr.asr_eval import cevir, recognizer_olustur
    rec = recognizer_olustur(model_dir, lm=lm, beam=False, threads=2)
    for k in kayit:
        x, sr = sf.read(k["ses_augment"], dtype="float32", always_2d=True)
        k["asr_metin"] = cevir(rec, x.mean(axis=1), sr)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--in", dest="girdi", type=Path, required=True)
    ap.add_argument("--out-dir", type=Path, default=Path("tts/out"))
    ap.add_argument("--voices", type=Path, default=Path("tts/voices"))
    ap.add_argument("--stage", choices=["synth", "augment", "asr", "all"], default="all")
    ap.add_argument("--backend", choices=["chatterbox", "copy"], default="chatterbox")
    ap.add_argument("--device", default="cuda")
    ap.add_argument("--asr-model", type=Path, default=Path("models/seda-v0.2"))
    ap.add_argument("--lm", action="store_true")
    ap.add_argument("--seed", type=int, default=0)
    ap.add_argument("--limit", type=int)
    a = ap.parse_args()

    kayit = kayitlar_oku(a.girdi)[: a.limit]
    ara = a.out_dir / "ara.jsonl"          # asamalar arasi durum
    if a.stage != "synth" and a.stage != "all" and ara.exists():
        kayit = kayitlar_oku(ara)
    if a.stage in ("synth", "all"):
        sentez(kayit, a.voices, a.out_dir, a.backend, a.device, a.seed)
    if a.stage in ("augment", "all"):
        augment(kayit, a.out_dir, a.seed)
    if a.stage in ("asr", "all"):
        if not (a.asr_model / "encoder.int8.onnx").exists():
            sys.exit(f"HATA: {a.asr_model} yok. Once: python -m asr.download_models")
        asr_donustur(kayit, a.asr_model, a.lm)
    a.out_dir.mkdir(parents=True, exist_ok=True)
    for yol in (ara, a.out_dir / "asr_cikti.jsonl"):
        with open(yol, "w", encoding="utf-8") as f:
            for k in kayit:
                f.write(json.dumps(k, ensure_ascii=False) + "\n")
    print(f"{len(kayit)} kayit -> {a.out_dir/'asr_cikti.jsonl'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
