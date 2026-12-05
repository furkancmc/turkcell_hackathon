"""Sentetik sesi telefon kanalina dusurur (ffmpeg) + istege bagli hafif gurultu (audiomentations).

ffmpeg zinciri: asetrate perde kaydirma [0.88, 0.94, 1.0, 1.06] -> 8 kHz -> highpass 300 Hz -> lowpass 3400 Hz
                -> Opus 12 kbps (sikistir) -> wav'a ac (16 kHz mono, ASR girdisi).
--variants N: her kayit icin N farkli bozulma; id sonuna _v1, _v2 eklenir (N=1 ise degismez).
--noise-level: none | low (SNR 22-30 dB) | mid (SNR 15-30 dB, varsayilan)
Cikti: data/audio/phone/{id}.wav ; kayda "telefon": {"perde","snr_db","varyant"} eklenir.

  python scripts/phone_channel.py --in data/work/x.synth.jsonl --out data/work/x.phone.jsonl
"""
import argparse
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts.common import AUDIO_PHONE, ffmpeg, rng_for, run_stage, yol_guvenli  # noqa: E402

PERDE = [0.88, 0.94, 1.0, 1.06]
SNR = {"none": None, "low": (22, 30), "mid": (15, 30)}
SR_IN = 16000  # synthesize.py ciktisi 16 kHz


class PhoneChannel:
    def __init__(self, seed: int = 0, variants: int = 1, noise_level: str = "mid"):
        self.seed, self.variants, self.snr = seed, max(1, variants), SNR[noise_level]

    def _bozulma(self, kaynak: Path, hedef: Path, perde: float) -> None:
        with tempfile.TemporaryDirectory() as d:
            opus = Path(d) / "k.ogg"
            filtre = (f"asetrate={int(SR_IN * perde)},aresample=8000,"
                      "highpass=f=300,lowpass=f=3400")
            ffmpeg("-i", str(kaynak), "-af", filtre, "-ac", "1", "-c:a", "libopus", "-b:a", "12k",
                   "-application", "voip", str(opus))
            ffmpeg("-i", str(opus), "-ac", "1", "-ar", "16000", "-c:a", "pcm_s16le", str(hedef))

    def _gurultu(self, wav: Path, snr_db: float, seed_rng) -> None:
        import numpy as np
        import soundfile as sf
        from audiomentations import AddGaussianSNR
        x, sr = sf.read(str(wav), dtype="float32")
        y = AddGaussianSNR(min_snr_db=snr_db, max_snr_db=snr_db, p=1.0)(samples=x, sample_rate=sr)
        sf.write(str(wav), np.clip(y, -1, 1), sr, subtype="PCM_16")

    def run(self, rec: dict) -> list[dict]:
        kaynak = Path(rec["ses_raw"])
        if not kaynak.exists():
            raise FileNotFoundError(f"ham ses yok: {kaynak}")
        AUDIO_PHONE.mkdir(parents=True, exist_ok=True)
        cikti = []
        for v in range(1, self.variants + 1):
            rid = rec["id"] if self.variants == 1 else f"{rec['id']}_v{v}"
            rng = rng_for(self.seed, rid, "telefon")
            perde = rng.choice(PERDE)
            snr = round(rng.uniform(*self.snr), 1) if self.snr else None
            hedef = AUDIO_PHONE / f"{rid}.wav"
            self._bozulma(kaynak, hedef, perde)
            if snr is not None:
                self._gurultu(hedef, snr, rng)
            cikti.append({**rec, "id": rid, "kaynak_id": rec["id"], "ses_phone": hedef.as_posix(),
                          "telefon": {"perde": perde, "snr_db": snr, "varyant": v}})
        return cikti


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--in", dest="girdi", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--seed", type=int, default=0)
    ap.add_argument("--variants", type=int, default=1)
    ap.add_argument("--noise-level", choices=list(SNR), default="mid")
    ap.add_argument("--limit", type=int)
    ap.add_argument("--no-resume", action="store_true")
    a = ap.parse_args()
    run_stage(yol_guvenli(a.girdi), a.out, PhoneChannel(a.seed, a.variants, a.noise_level).run,
              "phone_channel", a.limit, resume=not a.no_resume)
    return 0


if __name__ == "__main__":
    sys.exit(main())
