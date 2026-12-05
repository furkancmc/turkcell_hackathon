"""JSONL metinlerini sentetik sese cevirir. Referans ses YOK, klonlama YOK.

Kaynaklar (kayit basina seed ile rastgele):
  chatterbox : Chatterbox cok dilli, language_id="tr", audio_prompt_path VERILMEZ. Yalnizca GPU varsa.
  edge-tts   : tr-TR-EmelNeural / tr-TR-AhmetNeural, hiz rastgele ["-15%","-5%","+0%","+10%"] (internet gerekir)
GPU yoksa Chatterbox atlanir ve logda belirtilir.
Cikti: data/audio/raw/{id}.wav (mono, 16 bit, 16 kHz); kayda "tts_kaynak" ve "ses_raw" eklenir.

  python scripts/synthesize.py --in data/raw/x.jsonl --out data/work/x.synth.jsonl [--seed 0] [--limit N]
"""
import argparse
import asyncio
import sys
import tempfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts.common import AUDIO_RAW, ffmpeg, rng_for, run_stage, with_ids  # noqa: E402

EDGE_SESLER = ["tr-TR-EmelNeural", "tr-TR-AhmetNeural"]
EDGE_HIZ = ["-15%", "-5%", "+0%", "+10%"]


class Chatterbox:
    ad = "chatterbox"

    def __init__(self):
        import torch
        if not torch.cuda.is_available():
            raise RuntimeError("GPU yok")
        from chatterbox.mtl_tts import ChatterboxMultilingualTTS
        self.model = ChatterboxMultilingualTTS.from_pretrained(device="cuda")

    def sentezle(self, metin: str, rng, hedef_wav: Path) -> str:
        import soundfile as sf
        import scipy.signal as ss
        wav = self.model.generate(metin, language_id="tr")  # audio_prompt_path YOK
        x = wav.squeeze().cpu().numpy()
        sr = self.model.sr
        if sr != 16000:
            from math import gcd
            g = gcd(16000, sr)
            x = ss.resample_poly(x, 16000 // g, sr // g)
        sf.write(str(hedef_wav), x, 16000, subtype="PCM_16")
        return "chatterbox:tr:varsayilan"


class EdgeTTS:
    ad = "edge-tts"

    def __init__(self):
        import edge_tts  # noqa: F401

    def sentezle(self, metin: str, rng, hedef_wav: Path) -> str:
        import edge_tts
        ses, hiz = rng.choice(EDGE_SESLER), rng.choice(EDGE_HIZ)
        with tempfile.TemporaryDirectory() as d:
            mp3 = Path(d) / "x.mp3"
            son = None
            for deneme in range(3):
                try:
                    asyncio.run(edge_tts.Communicate(metin, ses, rate=hiz).save(str(mp3)))
                    break
                except Exception as e:  # ag hatasi
                    son = e
                    import time
                    time.sleep(2 ** deneme)
            else:
                raise RuntimeError(f"edge-tts basarisiz: {son}")
            ffmpeg("-i", str(mp3), "-ac", "1", "-ar", "16000", "-c:a", "pcm_s16le", str(hedef_wav))
        return f"edge-tts:{ses}:{hiz}"


class Synthesizer:
    def __init__(self, seed: int = 0, chatterbox: bool = True, extra_sources: list | None = None):
        self.seed = seed
        self.kaynaklar = []
        if chatterbox:
            try:
                self.kaynaklar.append(Chatterbox())
                print("[synthesize] Chatterbox AKTIF (GPU bulundu)")
            except Exception as e:
                print(f"[synthesize] Chatterbox ATLANDI ({type(e).__name__}: {e}); yalnizca edge-tts kullanilacak.")
        else:
            print("[synthesize] Chatterbox kapali (--no-chatterbox); yalnizca edge-tts.")
        try:
            self.kaynaklar.append(EdgeTTS())
        except ImportError:
            print("[synthesize] edge-tts kurulu degil (pip install edge-tts).")
        self.kaynaklar += extra_sources or []
        if not self.kaynaklar:
            sys.exit("HATA: kullanilabilir TTS kaynagi yok.")
        self.kullanilan: dict[str, int] = {}

    def run(self, rec: dict) -> dict:
        rng = rng_for(self.seed, rec["id"], "tts")
        kaynak = rng.choice(self.kaynaklar)
        AUDIO_RAW.mkdir(parents=True, exist_ok=True)
        wav = AUDIO_RAW / f"{rec['id']}.wav"
        etiket = kaynak.sentezle(rec["metin"], rng, wav)
        self.kullanilan[kaynak.ad] = self.kullanilan.get(kaynak.ad, 0) + 1
        return {**rec, "tts_kaynak": etiket, "ses_raw": wav.as_posix()}


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--in", dest="girdi", type=Path, required=True, help="data/raw/*.jsonl (id yoksa dosya_adi_Lsatir uretilir)")
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--seed", type=int, default=0)
    ap.add_argument("--limit", type=int)
    ap.add_argument("--no-resume", action="store_true")
    ap.add_argument("--no-chatterbox", action="store_true")
    a = ap.parse_args()
    a.girdi = with_ids(a.girdi)
    s = Synthesizer(a.seed, chatterbox=not a.no_chatterbox)
    ok, hata = run_stage(a.girdi, a.out, s.run, "synthesize", a.limit, resume=not a.no_resume)
    print("kaynak dagilimi:", s.kullanilan)
    return 0


if __name__ == "__main__":
    sys.exit(main())
