"""Telefon kanalindan gecen sesi sherpa-onnx ile Turkce ASR'ye sokar, "asr_text" ve "wer" yazar.

Model secimi (log'lanir, UYDURMA YOK):
  1. atasoglu/seda-v0.2 : Hugging Face API'den lisans kontrol edilir; cc-by-sa-4.0 ise KULLANILIR
     (lisans sarti: atif + ayni lisans; README_pipeline.md'ye yazili).
  2. olmazsa atasoglu/seda-v0.1 (Apache-2.0).
  3. "zipformer-asr-turkish-v1" icin Hub'da arama yapilir; bulunsa bile dosya yapisi dogrulanmadan otomatik
     kullanilmaz, sizden onay istenir. Hicbiri indirilemezse betik DURUR.
Orijinal "metin" alanina DOKUNULMAZ. WER: jiwer, ikisi de asr/normalize.py ile normalize edilir.

  python scripts/asr_transcribe.py --in data/work/x.phone.jsonl --out data/processed/asr_x.jsonl
"""
import argparse
import json
import sys
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts.common import run_stage, yol_guvenli, read_jsonl  # noqa: E402

ADAYLAR = [("seda-v0.2", "atasoglu/seda-v0.2", {"cc-by-sa-4.0"}),
           ("seda-v0.1", "atasoglu/seda-v0.1", {"apache-2.0"})]


def hub_lisans(repo: str) -> str | None:
    try:
        with urllib.request.urlopen(f"https://huggingface.co/api/models/{repo}", timeout=20) as r:
            d = json.load(r)
        return ((d.get("cardData") or {}).get("license") or "").lower() or None
    except Exception as e:
        print(f"[asr] {repo} lisansi sorgulanamadi: {e}")
        return None


def model_sec(models_dir: Path) -> tuple[str, Path, str]:
    """-> (model_adi, yerel_dizin, neden)"""
    from asr.download_models import indir
    for ad, repo, kabul in ADAYLAR:
        lis = hub_lisans(repo)
        yerel = models_dir / ad
        var = (yerel / "encoder.int8.onnx").exists()
        if lis in kabul or (lis is None and var):
            neden = f"{repo}: lisans={lis or 'sorgulanamadi (yerel kopya kullaniliyor)'}"
            if not var:
                print(f"[asr] {ad} indiriliyor...")
                try:
                    indir(ad, models_dir)
                except Exception as e:
                    print(f"[asr] {ad} indirilemedi: {type(e).__name__}: {e}")
                    continue
            print(f"[asr] MODEL SECILDI: {ad} -- {neden}")
            return ad, yerel, neden
        print(f"[asr] {ad} atlandi: lisans={lis}")
    try:
        with urllib.request.urlopen("https://huggingface.co/api/models?search=zipformer-asr-turkish-v1", timeout=20) as r:
            bulunan = [m["id"] for m in json.load(r)]
    except Exception:
        bulunan = []
    sys.exit("HATA: seda-v0.2 ve seda-v0.1 indirilemedi/kullanilamadi. "
             f"'zipformer-asr-turkish-v1' aramasi: {bulunan or 'sonuc yok'}. Uydurma model kullanilmaz; "
             "ag baglantisini kontrol edin ya da hangi modeli kullanacagimi soyleyin.")


class Transcriber:
    def __init__(self, models_dir: Path = Path("models"), lm: bool = False, threads: int = 2):
        from asr.asr_eval import recognizer_olustur
        self.model_adi, self.dir, self.neden = model_sec(models_dir)
        self.rec = recognizer_olustur(self.dir, lm=lm, beam=False, threads=threads)
        self.wers: list[float] = []

    def run(self, rec: dict) -> dict:
        import jiwer
        import soundfile as sf
        from asr.asr_eval import cevir
        from asr.normalize import normalize
        x, sr = sf.read(rec["ses_phone"], dtype="float32", always_2d=True)
        metin = cevir(self.rec, x.mean(axis=1), sr)
        ref, hip = normalize(rec["metin"]), normalize(metin)
        wer = round(jiwer.wer(ref, hip), 4) if ref else None
        if wer is not None:
            self.wers.append(wer)
        return {**rec, "asr_text": metin, "wer": wer, "asr_model": self.model_adi}


def ortalama_wer(yol: Path) -> tuple[float | None, int]:
    w = [r["wer"] for r in read_jsonl(yol) if r.get("wer") is not None]
    return (sum(w) / len(w) if w else None), len(w)


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--in", dest="girdi", type=Path, required=True)
    ap.add_argument("--out", type=Path, required=True, help="onerilen: data/processed/asr_{orijinal_dosya}.jsonl")
    ap.add_argument("--models-dir", type=Path, default=Path("models"))
    ap.add_argument("--lm", action="store_true")
    ap.add_argument("--limit", type=int)
    ap.add_argument("--no-resume", action="store_true")
    a = ap.parse_args()
    t = Transcriber(a.models_dir, a.lm)
    run_stage(yol_guvenli(a.girdi), a.out, t.run, "asr_transcribe", a.limit, resume=not a.no_resume)
    m, n = ortalama_wer(a.out)
    print(f"ortalama WER: {m * 100:.2f}% ({n} kayit)" if m is not None else "WER hesaplanamadi")
    return 0


if __name__ == "__main__":
    sys.exit(main())
