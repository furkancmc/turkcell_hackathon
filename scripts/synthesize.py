"""JSONL metinlerini sentetik sese cevirir. Referans ses YOK, klonlama YOK.

Kaynaklar (kayit basina seed ile rastgele):
  chatterbox : Chatterbox cok dilli, language_id="tr", audio_prompt_path VERILMEZ. Yalnizca GPU varsa.
  evren      : voxcpm2 (Evren API, bulut, GPU yok) deniz/ece/emre/kaan
  edge-tts   : tr-TR-EmelNeural / tr-TR-AhmetNeural, hiz rastgele ["-15%","-5%","+0%","+10%"] (internet gerekir)
GPU yoksa Chatterbox atlanir ve logda belirtilir.
Cikti: data/audio/raw/{id}.wav (mono, 16 bit, 16 kHz); kayda "tts_kaynak" ve "ses_raw" eklenir.

  python scripts/synthesize.py --in data/raw/x.jsonl --out data/work/x.synth.jsonl [--seed 0] [--limit N]
"""
import argparse
import asyncio
import hashlib
import json
import math
import shutil
import sys
import tempfile
from collections import Counter, defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts.common import AUDIO_RAW, ffmpeg, read_jsonl, rng_for, run_stage, with_ids  # noqa: E402
from scripts.elevenlabs_client import BudgetExceeded, Client, ElevenLabsError  # noqa: E402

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


EVREN_SESLER = ["deniz", "ece", "emre", "kaan"]  # ece/deniz kadin, emre/kaan erkek (API dokumani)
EVREN_HIZ = [0.85, 0.95, 1.0, 1.1]
# instructions verilirse ayni sesin tekrari garanti degil -> cesitlilik icin kayitlarin ~%30'unda kullanilir
EVREN_TARIF = ["An elderly Turkish woman speaking slowly on the phone, a little worried.",
               "An old Turkish man with a hoarse, tired voice, speaking hesitantly.",
               "A frightened elderly person speaking quietly and with pauses."]


class EvrenTTS:
    """Evren API, voxcpm2 (OpenAI uyumlu /v1/audio/speech). GPU gerekmez, bulut. .env: LLM_API_KEY, LLM_BASE_URL."""
    ad = "evren-voxcpm2"

    def __init__(self):
        import os
        from dotenv import load_dotenv
        from openai import OpenAI
        load_dotenv()
        key, base = os.getenv("LLM_API_KEY"), os.getenv("LLM_BASE_URL")
        if not (key and base):
            raise RuntimeError(".env icinde LLM_API_KEY/LLM_BASE_URL yok")
        self.client = OpenAI(api_key=key, base_url=base, timeout=180)

    def sentezle(self, metin: str, rng, hedef_wav: Path) -> str:
        ses, hiz = rng.choice(EVREN_SESLER), rng.choice(EVREN_HIZ)
        tarif = rng.choice(EVREN_TARIF) if rng.random() < 0.3 else None
        kw = {"extra_body": {"instructions": tarif}} if tarif else {}
        with tempfile.TemporaryDirectory() as d:
            src = Path(d) / "x.wav"
            son = None
            for deneme in range(3):
                try:
                    with self.client.audio.speech.with_streaming_response.create(
                            model="voxcpm2", voice=ses, input=metin, response_format="wav", speed=hiz, **kw) as r:
                        r.stream_to_file(str(src))
                    break
                except Exception as e:  # ag/oran siniri
                    son = e
                    import time
                    time.sleep(2 ** deneme)
            else:
                raise RuntimeError(f"evren tts basarisiz: {son}")
            ffmpeg("-i", str(src), "-ac", "1", "-ar", "16000", "-c:a", "pcm_s16le", str(hedef_wav))
        # voxcpm2 seviyesi tutarsiz (tepe 0.06..1.00 olculdu; 10/27 cok kisik ya da kirpilmis) -> tepeyi 0.7'ye esitle
        import numpy as np
        import soundfile as sf
        x, sr = sf.read(str(hedef_wav))
        tepe = float(np.max(np.abs(x))) if len(x) else 0.0
        if tepe > 1e-4:
            sf.write(str(hedef_wav), x * (0.7 / tepe), sr, subtype="PCM_16")
        return f"evren-voxcpm2:{ses}:{hiz}" + (":tarif" if tarif else "")


AUDIO_CACHE = Path("data/audio/cache")


class ElevenLabsSource:
    """ElevenLabs TTS. Sesi/modeli SIZ secersiniz (voices.json). Ayni metin+ses+model icin API'ye tekrar gidilmez."""
    ad = "elevenlabs"

    def __init__(self, client, model_id: str, multiplier: float, max_chars: int,
                 cache_dir: Path = AUDIO_CACHE, output_format: str = "pcm_16000"):
        self.client, self.model_id, self.multiplier = client, model_id, multiplier
        self.max_chars, self.cache_dir, self.fmt = max_chars, cache_dir, output_format
        self.harcanan_karakter = 0
        self.harcanan_kredi = 0.0
        self.onbellek_isabet = 0
        self.api_cagri = 0
        self.ses_kullanim: Counter = Counter()

    def _anahtar(self, voice_id: str, metin: str) -> Path:
        h = hashlib.sha256(f"{voice_id}|{self.model_id}|{self.fmt}|{metin}".encode()).hexdigest()
        return self.cache_dir / f"{h}.wav"

    def onbellekte_mi(self, voice_id: str, metin: str) -> bool:
        return self._anahtar(voice_id, metin).exists()

    def sentezle(self, metin: str, rng, hedef_wav: Path, voice_id: str) -> str:
        import numpy as np
        import soundfile as sf
        etiket = f"elevenlabs:{voice_id}:{self.model_id}"
        onb = self._anahtar(voice_id, metin)
        if onb.exists():
            self.onbellek_isabet += 1
        else:
            if self.harcanan_karakter + len(metin) > self.max_chars:
                raise BudgetExceeded(f"--max-chars={self.max_chars} siniri doldu "
                                     f"(harcanan {self.harcanan_karakter}, siradaki {len(metin)} karakter).")
            ses, basliklar = self.client.tts(voice_id, self.model_id, metin, self.fmt)
            self.api_cagri += 1
            self.harcanan_karakter += len(metin)
            # gercek maliyet: yanit basligi "character-cost" varsa o, yoksa karakter x model carpani
            hb = {k.lower(): v for k, v in basliklar.items()}
            try:
                self.harcanan_kredi += float(hb["character-cost"])
            except (KeyError, ValueError):
                self.harcanan_kredi += len(metin) * self.multiplier
            self.cache_dir.mkdir(parents=True, exist_ok=True)
            sf.write(str(onb), np.frombuffer(ses, dtype="<i2"), 16000, subtype="PCM_16")
        shutil.copyfile(onb, hedef_wav)
        self.ses_kullanim[voice_id] += 1
        return etiket


def plan_elevenlabs(kayitlar: list[dict], oran: float, voices: list[dict], seed: int) -> dict[str, str]:
    """Kayitlarin yalnizca `oran` kadari ElevenLabs'e gider. Secim (senaryo, etiket) tabakalidir:
    her tabaka orantili pay alir (en buyuk kalan yontemi), toplam = round(N*oran). Sonuc: {kayit_id: voice_id}.
    Sesler secilenlere (sirali id) karistirilmis sirayla dagitilir -> dengeli, deterministik, --resume'dan bagimsiz."""
    if oran <= 0 or not kayitlar or not voices:
        return {}
    hedef = round(len(kayitlar) * min(oran, 1.0))
    tabakalar: dict[tuple, list[str]] = defaultdict(list)
    for r in kayitlar:
        tabakalar[(r.get("senaryo"), r.get("etiket"))].append(r["id"])
    rng = rng_for(seed, "plan", "eleven")
    pay = {k: len(v) * min(oran, 1.0) for k, v in tabakalar.items()}
    taban = {k: math.floor(x) for k, x in pay.items()}
    kalan = hedef - sum(taban.values())
    sirali = sorted(pay, key=lambda k: (-(pay[k] - taban[k]), rng.random()))
    for k in sirali[:max(kalan, 0)]:
        taban[k] += 1
    secilen: list[str] = []
    for k, ids in tabakalar.items():
        ids = sorted(ids)
        rng.shuffle(ids)
        secilen += ids[:taban[k]]
    secilen.sort()
    sesler = voices[:]
    rng.shuffle(sesler)
    return {rid: sesler[n % len(sesler)]["voice_id"] for n, rid in enumerate(secilen)}


class Synthesizer:
    def __init__(self, seed: int = 0, chatterbox: bool = True, evren: bool = True, eleven: "ElevenLabsSource | None" = None,
                 plan: dict[str, str] | None = None):
        self.seed = seed
        self.eleven, self.plan = eleven, plan or {}
        self.kaynaklar = []
        if chatterbox:
            try:
                self.kaynaklar.append(Chatterbox())
                print("[synthesize] Chatterbox AKTIF (GPU bulundu)")
            except Exception as e:
                print(f"[synthesize] Chatterbox ATLANDI ({type(e).__name__}: {e}); yalnizca edge-tts kullanilacak.")
        else:
            print("[synthesize] Chatterbox kapali (--no-chatterbox); yalnizca edge-tts.")
        if evren:
            try:
                self.kaynaklar.append(EvrenTTS())
                print("[synthesize] Evren voxcpm2 AKTIF")
            except Exception as e:
                print(f"[synthesize] Evren voxcpm2 ATLANDI ({type(e).__name__}: {e})")
        try:
            self.kaynaklar.append(EdgeTTS())
        except ImportError:
            print("[synthesize] edge-tts kurulu degil (pip install edge-tts).")
        if not self.kaynaklar and not eleven:
            sys.exit("HATA: kullanilabilir TTS kaynagi yok.")
        self.kullanilan: dict[str, int] = {}

    def run(self, rec: dict) -> dict:
        rng = rng_for(self.seed, rec["id"], "tts")
        AUDIO_RAW.mkdir(parents=True, exist_ok=True)
        wav = AUDIO_RAW / f"{rec['id']}.wav"
        if self.eleven and rec["id"] in self.plan:
            ad, etiket = "elevenlabs", self.eleven.sentezle(rec["metin"], rng, wav, self.plan[rec["id"]])
        else:
            if not self.kaynaklar:
                raise RuntimeError("bu kayit icin TTS kaynagi yok (yalnizca ElevenLabs plani var)")
            kaynak = rng.choice(self.kaynaklar)
            ad, etiket = kaynak.ad, kaynak.sentezle(rec["metin"], rng, wav)
        self.kullanilan[ad] = self.kullanilan.get(ad, 0) + 1
        return {**rec, "tts_kaynak": etiket, "ses_raw": wav.as_posix()}


def add_eleven_args(ap: argparse.ArgumentParser) -> None:
    ap.add_argument("--elevenlabs-ratio", type=float, default=0.20, help="ElevenLabs ile seslendirilecek kayit orani (0=kapali)")
    ap.add_argument("--max-chars", type=int, default=80000, help="ElevenLabs'e gonderilecek toplam KARAKTER siniri")
    ap.add_argument("--voices-file", type=Path, default=Path("voices.json"), help="SIZIN sectiginiz sesler + model")
    ap.add_argument("--elevenlabs-model", help="voices.json'daki model_id'yi ezer")
    ap.add_argument("--no-elevenlabs", action="store_true")


def kur_elevenlabs(a, kayitlar: list[dict]):
    """-> (ElevenLabsSource | None, plan). voices.json yoksa/anahtar yoksa NEDENIYLE atlar; asla kredi harcatmaz."""
    if a.no_elevenlabs or a.elevenlabs_ratio <= 0:
        print("[elevenlabs] kapali.")
        return None, {}
    if not a.voices_file.exists():
        print(f"[elevenlabs] ATLANDI: {a.voices_file} yok. Once `python scripts/list_voices.py`, seslerinizi ve modeli secip "
              f"{a.voices_file} olusturun.")
        return None, {}
    cfg = json.loads(a.voices_file.read_text(encoding="utf-8"))
    model_id = a.elevenlabs_model or cfg.get("model_id")
    voices = cfg.get("voices") or []
    if not model_id or not voices:
        sys.exit(f"HATA: {a.voices_file} icinde 'model_id' ve en az bir 'voices' girdisi olmali.")
    client = Client()
    try:
        modeller = {m["model_id"]: m for m in client.models()}
        hesap_sesleri = {v["voice_id"] for v in client.voices()}
    except ElevenLabsError as e:
        sys.exit(f"HATA: ElevenLabs dogrulamasi basarisiz: {e}")
    if model_id not in modeller or not modeller[model_id].get("can_do_text_to_speech"):
        sys.exit(f"HATA: model '{model_id}' hesapta/TTS'te yok. Gecerli: {[m for m, v in modeller.items() if v.get('can_do_text_to_speech')]}")
    eksik = [v["voice_id"] for v in voices if v["voice_id"] not in hesap_sesleri]
    if eksik:
        sys.exit(f"HATA: bu voice_id'ler hesabinizda yok (Voice Library'den 'Add to My Voices' gerekebilir): {eksik}")
    carpan = float((modeller[model_id].get("model_rates") or {}).get("character_cost_multiplier", 1.0))
    src = ElevenLabsSource(client, model_id, carpan, a.max_chars)
    plan = plan_elevenlabs(kayitlar, a.elevenlabs_ratio, voices, a.seed)
    yeni_kar = sum(len(r["metin"]) for r in kayitlar if r["id"] in plan
                   and not src.onbellekte_mi(plan[r["id"]], r["metin"]))
    print(f"[elevenlabs] model={model_id} (x{carpan} kredi/karakter) | {len(plan)}/{len(kayitlar)} kayit, "
          f"{len(voices)} ses | ONGORULEN: {yeni_kar} karakter ~ {yeni_kar * carpan:.0f} kredi "
          f"(onbellekte olmayanlar) | sinir --max-chars={a.max_chars}")
    if yeni_kar > a.max_chars:
        print(f"[elevenlabs] UYARI: tahmin sinirdan buyuk; {a.max_chars} karakterde duracak (--resume ile devam edilir).")
    return src, plan


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--in", dest="girdi", type=Path, required=True, help="data/raw/*.jsonl (id yoksa dosya_adi_Lsatir uretilir)")
    ap.add_argument("--out", type=Path, required=True)
    ap.add_argument("--seed", type=int, default=0)
    ap.add_argument("--limit", type=int)
    ap.add_argument("--no-resume", action="store_true")
    ap.add_argument("--no-chatterbox", action="store_true")
    ap.add_argument("--no-evren", action="store_true")
    add_eleven_args(ap)
    a = ap.parse_args()
    a.girdi = with_ids(a.girdi)
    kayitlar = list(read_jsonl(a.girdi))[: a.limit]
    eleven, plan = kur_elevenlabs(a, kayitlar)
    s = Synthesizer(a.seed, chatterbox=not a.no_chatterbox, evren=not a.no_evren, eleven=eleven, plan=plan)
    try:
        run_stage(a.girdi, a.out, s.run, "synthesize", a.limit, resume=not a.no_resume)
    except BudgetExceeded as e:
        print("DURDU:", e)
    print("kaynak dagilimi:", s.kullanilan)
    if eleven:
        print(f"ElevenLabs: {eleven.harcanan_karakter} karakter, ~{eleven.harcanan_kredi:.0f} kredi, "
              f"{eleven.api_cagri} API cagrisi, {eleven.onbellek_isabet} onbellek, sesler: {dict(eleven.ses_kullanim)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
