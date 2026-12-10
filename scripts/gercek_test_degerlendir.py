"""Gercek gonullu kayitlarini degerlendirir: WER, sinyal tahmini ve Yesil/Sari/Kirmizi kararlari.

  python scripts/gercek_test_degerlendir.py --klasor data/test_real
  -> eval/sonuc/gercek_test.json  +  eval/sonuc/gercek_test_kiyas.md (sentetik test ile karsilastirma)

Klasor yapisi (data/test_real/ .gitignore'dadir; ses ve etiket dosyalari repoya GIRMEZ):
  data/test_real/etiketler.csv
  data/test_real/<dosya>.wav

etiketler.csv sutunlari (UTF-8, virgulle ayrilmis):
  dosya      : WAV dosya adi (klasore gore)
  metin      : okunan/soylenen metnin referans yazimi (senaryo karti ya da elle dokum)
  etiket     : dolandirici | normal
  sinyaller  : beklenen sinyaller, noktali virgulle (ör. resmi_kimlik_iddiasi;para_altin_talebi); yoksa bos
  senaryo    : senaryo karti kodu (ör. K03_sahte_polis)
  katilimci  : anonim katilimci kodu (ör. G01) — AD-SOYAD YAZILMAZ

Metrikler classifier/evaluate.py:tahminlerden_rapor ile hesaplanir; sentetik sonuclarla birebir ayni tanimlar.
"""
from __future__ import annotations

import argparse
import csv
import json
import sys
from collections import defaultdict
from pathlib import Path
from typing import Callable

KOK = Path(__file__).resolve().parent.parent
if str(KOK) not in sys.path:
    sys.path.insert(0, str(KOK))

GEREKLI_SUTUNLAR = {"dosya", "metin", "etiket", "sinyaller", "senaryo", "katilimci"}
METRIKLER = ("recall_dolandirici", "kirmizi_recall", "yanlis_alarm_orani", "yanlis_alarm_kirmizi", "makro_f1")


def etiketleri_oku(csv_yolu: Path) -> list[dict]:
    from classifier.common import ETIKETLER

    with open(csv_yolu, encoding="utf-8-sig", newline="") as f:
        rd = csv.DictReader(f)
        eksik = GEREKLI_SUTUNLAR - set(rd.fieldnames or [])
        if eksik:
            raise SystemExit(f"HATA: {csv_yolu} eksik sutunlar: {sorted(eksik)}")
        kayitlar = []
        for no, r in enumerate(rd, 2):
            etiket = r["etiket"].strip().lower()
            if etiket not in ("dolandirici", "normal"):
                raise SystemExit(f"HATA: {csv_yolu}:{no} etiket 'dolandirici' ya da 'normal' olmali: {etiket!r}")
            sinyaller = [s.strip() for s in r["sinyaller"].split(";") if s.strip()]
            bilinmeyen = [s for s in sinyaller if s not in ETIKETLER]
            if bilinmeyen:
                raise SystemExit(f"HATA: {csv_yolu}:{no} bilinmeyen sinyal: {bilinmeyen}")
            kayitlar.append({"dosya": r["dosya"].strip(), "metin": r["metin"].strip(), "etiket": etiket,
                             "sinyaller": sinyaller, "senaryo": r["senaryo"].strip(),
                             "katilimci": r["katilimci"].strip()})
    return kayitlar


def degerlendir(kayitlar: list[dict], sesi_coz: Callable[[dict], dict], metni_coz: Callable[[str], dict]) -> dict:
    """Saf cekirdek. sesi_coz(kayit) -> {'text', 'sinyaller', 'karar'}; metni_coz(metin) -> {'sinyaller', 'karar'}."""
    import jiwer

    from asr.normalize import normalize
    from classifier.evaluate import tahminlerden_rapor

    satirlar, asr_tahmin, ref_tahmin = [], [], []
    wer_grup: dict[str, list[tuple[str, str]]] = defaultdict(list)
    for k in kayitlar:
        s = sesi_coz(k)
        r = metni_coz(k["metin"])
        ref, hyp = normalize(k["metin"]), normalize(s["text"])
        wer_grup[k["katilimci"]].append((ref, hyp))
        asr_tahmin.append(set(s["sinyaller"]))
        ref_tahmin.append(set(r["sinyaller"]))
        satirlar.append({
            "dosya": k["dosya"], "katilimci": k["katilimci"], "senaryo": k["senaryo"], "etiket": k["etiket"],
            "beklenen_sinyaller": k["sinyaller"], "referans": ref, "asr_metin": hyp,
            "wer": round(jiwer.wer(ref, hyp), 4) if ref else None,
            "asr_sinyaller": sorted(s["sinyaller"]), "asr_karar": s["karar"],
            "referans_sinyaller": sorted(r["sinyaller"]), "referans_karar": r["karar"],
        })
    tum = [p for g in wer_grup.values() for p in g if p[0]]
    return {
        "n_kayit": len(kayitlar),
        "n_katilimci": len(wer_grup),
        "wer": {
            "genel": round(jiwer.wer([a for a, _ in tum], [b for _, b in tum]), 4) if tum else None,
            "katilimci": {kod: round(jiwer.wer([a for a, _ in g if a], [b for a, b in g if a]), 4)
                          for kod, g in sorted(wer_grup.items()) if any(a for a, _ in g)},
        },
        # Ses -> seda ASR -> BERT: gercek kullanim kosulu
        "asr_girdi": tahminlerden_rapor(kayitlar, asr_tahmin),
        # Referans metin -> BERT: ASR hatasi olmasaydi (ust sinir)
        "referans_metin": tahminlerden_rapor(kayitlar, ref_tahmin),
        "kayitlar": satirlar,
    }


def kiyas_tablosu(gercek: dict, sentetik: dict) -> str:
    """Gercek kayitlar ile sentetik test (clf4 ONNX fp32, ASR girdisi) yan yana."""
    def f(x):
        return "—" if x is None or x != x else f"{x:.3f}".replace(".", ",")

    basliklar = ["Küme", "n", "Dolandırıcı Recall", "Kırmızı Recall", "Yanlış Alarm", "Kırmızı FA", "Makro F1"]
    out = ["| " + " | ".join(basliklar) + " |", "|---|---:|---:|---:|---:|---:|---:|"]
    for ad, r in (("Sentetik `test` (ASR)", sentetik["test"]["asr"]["bert"]),
                  ("Sentetik `test_model` (ASR)", sentetik["test_model"]["asr"]["bert"]),
                  ("**Gerçek kayıt (ASR)**", gercek["asr_girdi"]),
                  ("Gerçek kayıt (referans metin)", gercek["referans_metin"])):
        out.append(f"| {ad} | {r['n']} | " + " | ".join(f(r[m]) for m in METRIKLER) + " |")
    wer = gercek["wer"]["genel"]
    out.append("")
    out.append(f"WER — sentetik telefon kanalı: {f(sentetik.get('_wer_sentetik'))} · "
               f"gerçek kayıt: {f(wer)} ({gercek['n_katilimci']} katılımcı, {gercek['n_kayit']} kayıt)")
    return "\n".join(out) + "\n"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--klasor", type=Path, default=Path("data/test_real"))
    ap.add_argument("--onnx", type=Path, default=Path("outputs/clf4/onnx/model.onnx"))
    ap.add_argument("--asr-dir", type=Path, default=Path("models/seda-v0.2"))
    ap.add_argument("--lm", action="store_true", help="seda RNN LM ile beam search")
    ap.add_argument("--out", type=Path, default=Path("eval/sonuc/gercek_test.json"))
    ap.add_argument("--kiyas-out", type=Path, default=Path("eval/sonuc/gercek_test_kiyas.md"))
    a = ap.parse_args(argv)

    csv_yolu = a.klasor / "etiketler.csv"
    if not csv_yolu.exists():
        print(f"[bilgi] {csv_yolu} yok. Bicim icin: docs/kullanici_dogrulama/ses_testi_protokolu.md")
        return 1
    kayitlar = etiketleri_oku(csv_yolu)
    eksik = [k["dosya"] for k in kayitlar if not (a.klasor / k["dosya"]).exists()]
    if eksik:
        raise SystemExit(f"HATA: {len(eksik)} ses dosyasi yok: {eksik[:5]}")

    from demo.engine import UyanikEngine

    motor = UyanikEngine(onnx_path=a.onnx, asr_dir=a.asr_dir, use_lm=a.lm)

    def sesi_coz(k):
        r = motor.analyze_audio_bytes((a.klasor / k["dosya"]).read_bytes())
        return {"text": r["text"], "sinyaller": r["sinyaller"], "karar": r["karar"]}

    def metni_coz(metin):
        r = motor.analyze_text(metin)
        return {"sinyaller": r["sinyaller"], "karar": r["karar"]}

    sonuc = degerlendir(kayitlar, sesi_coz, metni_coz)
    sonuc["model"] = {"onnx": a.onnx.as_posix(), "asr": a.asr_dir.as_posix(), "lm": a.lm}
    a.out.parent.mkdir(parents=True, exist_ok=True)
    a.out.write_text(json.dumps(sonuc, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    sentetik = json.loads((KOK / "eval/sonuc/clf4_onnx_fp32_kiyas.json").read_text(encoding="utf-8"))
    sentetik["_wer_sentetik"] = json.loads((KOK / "eval/sonuc/ses_ozet.json").read_text(encoding="utf-8"))["wer_genel"]["ort"]
    tablo = kiyas_tablosu(sonuc, sentetik)
    a.kiyas_out.write_text("# Gerçek Kayıt ve Sentetik Test Karşılaştırması\n\n"
                           f"> `python scripts/gercek_test_degerlendir.py` ile üretildi. Kaynak: [{a.out.name}]({a.out.name}).\n\n"
                           + tablo, encoding="utf-8")
    print(tablo)
    print("yazildi:", a.out.as_posix(), a.kiyas_out.as_posix())
    return 0


if __name__ == "__main__":
    sys.exit(main())
