"""Ses pipeline raporu + ASR gurultusunun siniflandirici uzerindeki etkisi.

1) Ses: toplam sure, sure dagilimi, ses seviyesi (tepe), WER (kaynaga ve sureye gore).
2) Temiz metin vs ASR metni: ayni kayitlarda siniflandirici sonucu (yalnizca val/test/test_model; egitim kayitlari HARIC).

  python -m eval.ses_raporu --model outputs/clf2/final
Cikti: ekrana + eval/sonuc/ses_raporu.json
"""
import argparse
import json
import statistics as st
from collections import defaultdict
from pathlib import Path

import numpy as np
import soundfile as sf

from classifier.common import jsonl_oku
from classifier.evaluate import tahminlerden_rapor
from classifier.predict import kumelere, olasiliklar_hf

ASR_DOSYALAR = ["asr_uretim.jsonl", "asr_s1.jsonl", "asr_s2.jsonl", "asr_s3.jsonl", "asr_s4.jsonl"]


def orijinal_id(r: dict) -> str:
    """run_pipeline id'yi dosya_adi_Lsatir ile ezer; orijinal id = uretici_model-tohum."""
    return f"{r['uretici_model']}-{int(r['tohum']):06d}"


def kayitlari_yukle(dizin: Path) -> list[dict]:
    out, gorulen = [], set()
    for ad in ASR_DOSYALAR:
        for r in jsonl_oku(dizin / ad):
            k = orijinal_id(r)
            if k in gorulen or r.get("asr_text") is None:
                continue
            gorulen.add(k)
            r["oid"] = k
            out.append(r)
    return out


def ses_istatistik(R: list[dict]) -> dict:
    sure, tepe = {}, {}
    for r in R:
        x, sr = sf.read(r["ses_raw"])
        sure[r["oid"]] = len(x) / sr
        tepe[r["oid"]] = float(np.max(np.abs(x))) if len(x) else 0.0
    d = sorted(sure.values())
    q = lambda p: d[int(p * (len(d) - 1))]
    t = sorted(tepe.values())
    out = {"n": len(R), "toplam_dk": sum(d) / 60, "sure_medyan": q(.5), "sure_p90": q(.9), "sure_max": d[-1],
           "sure_30_ustu": sum(x > 30 for x in d),
           "tepe_medyan": t[len(t) // 2], "tepe_min": t[0], "tepe_max": t[-1],
           "cok_kisik_tepe<0.2": sum(x < 0.2 for x in t), "kirpilmis_tepe>=0.999": sum(x >= 0.999 for x in t)}
    print(f"\n== SES ({out['n']} kayit) ==")
    print(f"toplam {out['toplam_dk']:.0f} dk ({out['toplam_dk'] / 60:.1f} saat) | sure medyan {out['sure_medyan']:.1f} sn, "
          f"%90 {out['sure_p90']:.1f}, max {out['sure_max']:.1f} | 30 sn ustu: {out['sure_30_ustu']}")
    print(f"tepe seviye medyan {out['tepe_medyan']:.2f} (min {out['tepe_min']:.2f}, max {out['tepe_max']:.2f}) | "
          f"cok kisik(<0.2): {out['cok_kisik_tepe<0.2']} | kirpilmis: {out['kirpilmis_tepe>=0.999']}")
    out["_sure"] = sure
    return out


def wer_istatistik(R: list[dict], sure: dict) -> dict:
    w = [r["wer"] for r in R if r.get("wer") is not None]
    print(f"\n== WER ({len(w)} kayit) ==  ortalama {st.mean(w):.3f} | medyan {st.median(w):.3f} | max {max(w):.3f}")
    kaynak, kova = defaultdict(list), defaultdict(list)
    for r in R:
        if r.get("wer") is None:
            continue
        kaynak[r["tts_kaynak"].split(":")[0]].append(r["wer"])
        s = sure[r["oid"]]
        kova["<10 sn" if s < 10 else "10-20 sn" if s < 20 else "20-30 sn" if s < 30 else ">30 sn"].append(r["wer"])
    out = {"ortalama": st.mean(w), "medyan": st.median(w), "kaynaga_gore": {}, "sureye_gore": {}}
    for ad, v in sorted(kaynak.items()):
        out["kaynaga_gore"][ad] = {"n": len(v), "ortalama": st.mean(v)}
        print(f"  kaynak {ad:14} n={len(v):4}  ort WER {st.mean(v):.3f}")
    for ad in ["<10 sn", "10-20 sn", "20-30 sn", ">30 sn"]:
        v = kova.get(ad)
        if v:
            out["sureye_gore"][ad] = {"n": len(v), "ortalama": st.mean(v)}
            print(f"  sure {ad:9} n={len(v):4}  ort WER {st.mean(v):.3f}")
    return out


def siniflandirici(R: list[dict], model: str, splits: Path) -> dict:
    esik = json.loads((Path(model) / "esikler.json").read_text(encoding="utf-8"))
    out = {}
    for kume in ("val", "test", "test_model"):
        ids = {r["id"] for r in jsonl_oku(splits / f"{kume}.jsonl")}
        S = [r for r in R if r["oid"] in ids]
        if not S:
            continue
        sonuc = {}
        for ad, alan in (("temiz_metin", "metin"), ("asr_metni", "asr_text")):
            p = olasiliklar_hf(model, [r[alan] for r in S])
            rep = tahminlerden_rapor(S, kumelere(p, esik))
            sonuc[ad] = {k: rep[k] for k in ("recall_dolandirici", "yanlis_alarm_orani", "kirmizi_recall", "makro_f1")}
        out[kume] = {"n": len(S), **sonuc}
        print(f"\n== SINIFLANDIRICI: {kume} (n={len(S)}, sesi olan kayitlar) ==")
        print(f"{'':14}{'dolandirici recall':>20}{'yanlis alarm':>14}{'kirmizi recall':>16}{'sinyal F1':>11}")
        for ad in ("temiz_metin", "asr_metni"):
            r = sonuc[ad]
            print(f"{ad:14}{r['recall_dolandirici']:>20.3f}{r['yanlis_alarm_orani']:>14.3f}{r['kirmizi_recall']:>16.3f}{r['makro_f1']:>11.3f}")
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", default="outputs/clf2/final")
    ap.add_argument("--processed", type=Path, default=Path("data/processed"))
    ap.add_argument("--splits", type=Path, default=Path("data/splits"))
    ap.add_argument("--out", type=Path, default=Path("eval/sonuc/ses_raporu.json"))
    a = ap.parse_args()
    R = kayitlari_yukle(a.processed)
    ses = ses_istatistik(R)
    sure = ses.pop("_sure")
    rapor = {"ses": ses, "wer": wer_istatistik(R, sure), "siniflandirici": siniflandirici(R, a.model, a.splits)}
    a.out.parent.mkdir(parents=True, exist_ok=True)
    a.out.write_text(json.dumps(rapor, ensure_ascii=False, indent=2), encoding="utf-8")
    print("\nkaydedildi:", a.out)


if __name__ == "__main__":
    main()
