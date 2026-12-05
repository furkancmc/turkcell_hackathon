"""synthesize -> phone_channel -> asr_transcribe zincirini calistirir.

  python scripts/run_pipeline.py --limit 5            # ONCE bunu calistirin; tabloyu kontrol edin
  python scripts/run_pipeline.py --confirm-full       # onaydan SONRA tum veri
  python scripts/run_pipeline.py --confirm-full --resume   # yarida kalirsa devam

Guvenlik: --limit YOKSA --confirm-full zorunludur (onaysiz tum veri islenmez).
Her --batch (50) kaynak kayitta cikti diske yazilir. Bozuk kayit data/errors.log'a gider, surec surer.
Cikti: data/processed/asr_{orijinal_dosya}.jsonl ; gercek test seti data/test_real/ asla okunmaz/yazilmaz.
"""
import argparse
import sys
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts.common import (ERROR_LOG, PROCESSED_DIR, RAW_DIR, append_jsonl, done_ids, log_error,  # noqa: E402
                            read_jsonl, read_raw, yol_guvenli)
from scripts.asr_transcribe import Transcriber  # noqa: E402
from scripts.phone_channel import SNR, PhoneChannel  # noqa: E402
from scripts.elevenlabs_client import BudgetExceeded  # noqa: E402
from scripts.synthesize import Synthesizer, add_eleven_args, kur_elevenlabs  # noqa: E402


def tablo(satirlar: list[dict]) -> None:
    print(f"\n{'id':<22} {'metin':<42} {'asr_text':<42} {'wer':>6}")
    print("-" * 116)
    for r in satirlar:
        kisalt = lambda s, n: (s[: n - 1] + "…") if len(s) > n else s
        wer = "-" if r.get("wer") is None else f"{r['wer']:.2f}"
        print(f"{kisalt(r['id'], 22):<22} {kisalt(r['metin'], 42):<42} {kisalt(r['asr_text'], 42):<42} {wer:>6}")


def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--raw-dir", type=Path, default=RAW_DIR)
    ap.add_argument("--limit", type=int, help="yalnizca ilk N kayit (deneme)")
    ap.add_argument("--confirm-full", action="store_true", help="--limit olmadan tum veriyi islemek icin ZORUNLU")
    ap.add_argument("--resume", action="store_true", help="islenmis kayitlari atlayip devam et")
    ap.add_argument("--seed", type=int, default=0)
    ap.add_argument("--variants", type=int, default=1)
    ap.add_argument("--noise-level", choices=list(SNR), default="mid")
    ap.add_argument("--batch", type=int, default=50)
    ap.add_argument("--no-chatterbox", action="store_true")
    ap.add_argument("--lm", action="store_true")
    ap.add_argument("--models-dir", type=Path, default=Path("models"))
    add_eleven_args(ap)
    a = ap.parse_args()

    yol_guvenli(a.raw_dir)
    if a.limit is None and not a.confirm_full:
        sys.exit("DURDU: tum veriyi islemek icin once --limit 5 ile deneyin, sonucu onaylayin, sonra --confirm-full ekleyin.")
    dosyalar = sorted(a.raw_dir.glob("*.jsonl"))
    if not dosyalar:
        sys.exit(f"HATA: {a.raw_dir}/ altinda .jsonl yok. ChatGPT cikti dosyalarinizi oraya koyun.")

    # ElevenLabs plani (tabakali) --limit sonrasi kayit kumesi uzerinden onceden hesaplanir
    tum = [r for _, r in read_raw(a.raw_dir, a.limit)]
    eleven, plan = kur_elevenlabs(a, tum)
    synth = Synthesizer(a.seed, chatterbox=not a.no_chatterbox, eleven=eleven, plan=plan)
    phone = PhoneChannel(a.seed, a.variants, a.noise_level)
    asr = Transcriber(a.models_dir, a.lm)

    toplam_ok = toplam_hata = 0
    durdu = False
    yazilanlar: list[dict] = []
    kalan = a.limit
    for dosya in dosyalar:
        if kalan is not None and kalan <= 0:
            break
        out = PROCESSED_DIR / f"asr_{dosya.name}"
        if not a.resume and out.exists():
            out.unlink()
        atla = done_ids(out) if a.resume else set()
        tampon: list[dict] = []
        sayac = 0
        for _, rec in read_raw(a.raw_dir, None):
            if rec["kaynak_dosya"] != dosya.name:
                continue
            if kalan is not None and sayac >= kalan:
                break
            sayac += 1
            if rec["id"] in atla:
                continue
            try:
                sonuc = [asr.run(p) for p in phone.run(synth.run(rec))]
                tampon += sonuc
                toplam_ok += 1
            except BudgetExceeded as e:
                append_jsonl(out, tampon)
                yazilanlar += tampon
                print(f"\nDURDU (kredi siniri): {e}\nDevam icin: --resume (sinir artirilabilir: --max-chars)")
                durdu = True
                break
            except Exception as e:
                toplam_hata += 1
                log_error(rec["id"], "pipeline", f"{type(e).__name__}: {e}")
            if (toplam_ok + toplam_hata) % a.batch == 0 and tampon:
                append_jsonl(out, tampon)
                yazilanlar += tampon
                tampon = []
                print(f"[pipeline] {toplam_ok + toplam_hata} kayit islendi (diske yazildi)")
        if durdu:
            break
        append_jsonl(out, tampon)
        yazilanlar += tampon
        if kalan is not None:
            kalan -= sayac

    if a.limit is not None:
        tablo(yazilanlar[: max(a.limit, 5) * a.variants])
    wers = [r["wer"] for r in yazilanlar if r.get("wer") is not None]
    toplam = toplam_ok + toplam_hata
    print("\n=== OZET ===")
    print(f"islenen kaynak kayit: {toplam_ok} basarili, {toplam_hata} hatali (hata orani {toplam_hata / toplam * 100 if toplam else 0:.1f}%)")
    print(f"uretilen cikti kaydi: {len(yazilanlar)} | ortalama WER: {sum(wers) / len(wers) * 100:.2f}%" if wers else "WER yok")
    print(f"ASR modeli: {asr.model_adi} ({asr.neden})")
    print("TTS kaynaklari:", synth.kullanilan, "| hatalar:", ERROR_LOG if toplam_hata else "yok")
    if eleven:
        print(f"ElevenLabs: {eleven.harcanan_karakter} karakter ~ {eleven.harcanan_kredi:.0f} kredi harcandi, "
              f"{eleven.api_cagri} API cagrisi, {eleven.onbellek_isabet} onbellek isabeti")
        print("  sesler:", dict(eleven.ses_kullanim), "| model:", eleven.model_id)
        for r in yazilanlar:
            if str(r.get("tts_kaynak", "")).startswith("elevenlabs"):
                print("  dosya:", r["ses_phone"], "<-", r["ses_raw"], "|", r["tts_kaynak"])
    return 0


if __name__ == "__main__":
    sys.exit(main())
