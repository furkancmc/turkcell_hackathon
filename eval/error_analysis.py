"""Hata ve dilim analizi: yarim_agiz (kacamak cevap) performansi, senaryo kirilimi ve zayif sinyal ornekleri.

  python -m eval.error_analysis --onnx outputs/clf3/onnx/model.onnx --tok outputs/clf3/onnx/tokenizer --out eval/sonuc/clf3_dilim.json
"""
from __future__ import annotations

import argparse
import json
from pathlib import Path

from classifier.common import ETIKETLER, jsonl_oku
from classifier.evaluate import tahminlerden_rapor
from classifier.keywords import tahmin as kw_tahmin
from classifier.predict import kumelere, olasiliklar_hf, olasiliklar_onnx
from data.generate import parametre_sec


def _yarim_agiz_mi(kayit: dict) -> bool:
    """Tohum + senaryodan yarim_agiz parametresini deterministik olarak yeniden uretir."""
    try:
        pr = parametre_sec(int(kayit["tohum"]), kayit["senaryo"])
        return bool(pr["yarim_agiz"])
    except Exception:
        return False


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", type=Path, default=None)
    ap.add_argument("--onnx", type=Path, default=Path("outputs/clf3/onnx/model.onnx"))
    ap.add_argument("--tok", type=Path, default=Path("outputs/clf3/onnx/tokenizer"))
    ap.add_argument("--esikler", type=Path, default=None)
    ap.add_argument("--out", type=Path, default=Path("eval/sonuc/clf3_dilim.json"))
    ap.add_argument("--val-ornek", action="store_true", help="yalniz val uzerinde zayif sinyal yanlis negatiflerini yazdir")
    a = ap.parse_args()

    ep = a.esikler or (a.onnx.parent / "esikler.json" if a.onnx else a.model / "esikler.json")
    esik = json.loads(ep.read_text(encoding="utf-8"))

    def _predict(metinler: list[str]):
        if a.onnx and not a.model:
            return olasiliklar_onnx(a.onnx, a.tok, metinler)
        return olasiliklar_hf(a.model, metinler)

    rapor: dict = {"esikler": esik, "yarim_agiz": {}}

    # Val uzerinde zayif sinyal hata analizi (test'e hic bakmadan)
    if a.val_ornek:
        va = jsonl_oku("data/splits_asr/val.jsonl")
        p_va = _predict([r["metin"] for r in va])
        for sig in ("sifre_bilgi_talebi", "kurye_teslim"):
            j = ETIKETLER.index(sig)
            th = esik[sig]
            fns = [(float(p_va[i, j]), va[i]) for i in range(len(va)) if sig in va[i]["sinyaller"] and p_va[i, j] < th]
            tps = [(float(p_va[i, j]), va[i]) for i in range(len(va)) if sig in va[i]["sinyaller"] and p_va[i, j] >= th]
            print(f"\n=== VAL {sig} (esik={th:.2f}, TP={len(tps)}, FN={len(fns)}) ===")
            for prob, r in sorted(fns, key=lambda x: x[0])[:8]:
                print(f"  FN p={prob:.2f} | {r['senaryo']:22s} | {r['metin'][:140]}")

    # Yarim agiz (kacamak cevap) vs normal cevap dilim analizi (val, test, test_model; temiz + asr)
    for sp in ("val", "test", "test_model"):
        kayitlar = jsonl_oku(f"data/splits_asr/{sp}.jsonl")
        rapor["yarim_agiz"][sp] = {}
        for mod, alan in (("temiz", "metin"), ("asr", "asr_text")):
            metinler = [r[alan] for r in kayitlar]
            p = _predict(metinler)
            bert_t = kumelere(p, esik)
            kw_t = [kw_tahmin(m) for m in metinler]

            dilimler = {}
            for grup_ad, kosul in (
                ("yarim_agiz", lambda r: _yarim_agiz_mi(r)),
                ("acik_cevap", lambda r: not _yarim_agiz_mi(r)),
            ):
                idx = [i for i, r in enumerate(kayitlar) if kosul(r)]
                if not idx:
                    continue
                k_sub = [kayitlar[i] for i in idx]
                rb = tahminlerden_rapor(k_sub, [bert_t[i] for i in idx])
                rk = tahminlerden_rapor(k_sub, [kw_t[i] for i in idx])
                dilimler[grup_ad] = {
                    "n": len(k_sub),
                    "n_dolandirici": rb["n_dolandirici"],
                    "n_normal": rb["n_normal"],
                    "bert": {
                        "recall_dolandirici": round(rb["recall_dolandirici"], 4),
                        "kirmizi_recall": round(rb["kirmizi_recall"], 4),
                        "yanlis_alarm_orani": round(rb["yanlis_alarm_orani"], 4),
                        "makro_f1": round(rb["makro_f1"], 4),
                    },
                    "keywords": {
                        "recall_dolandirici": round(rk["recall_dolandirici"], 4),
                        "kirmizi_recall": round(rk["kirmizi_recall"], 4),
                        "yanlis_alarm_orani": round(rk["yanlis_alarm_orani"], 4),
                        "makro_f1": round(rk["makro_f1"], 4),
                    },
                }
            rapor["yarim_agiz"][sp][mod] = dilimler

    a.out.parent.mkdir(parents=True, exist_ok=True)
    a.out.write_text(json.dumps(rapor, ensure_ascii=False, indent=2), encoding="utf-8")
    print("\n=== YARIM AGIZ (KACAMAK) vs ACIK CEVAP DILIM ANALIZI ===")
    for sp, mods in rapor["yarim_agiz"].items():
        for mod in ("temiz", "asr"):
            for g, d in mods[mod].items():
                b, k = d["bert"], d["keywords"]
                print(
                    f"{sp:<11} {mod:<5} {g:<11} (n={d['n']:3d}, dol={d['n_dolandirici']:2d}) | "
                    f"BERT DolR={b['recall_dolandirici']:.3f} KirmR={b['kirmizi_recall']:.3f} FA={b['yanlis_alarm_orani']:.3f} F1={b['makro_f1']:.3f} | "
                    f"KW FA={k['yanlis_alarm_orani']:.3f} F1={k['makro_f1']:.3f}"
                )
    print(f"\nKaydedildi: {a.out}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
