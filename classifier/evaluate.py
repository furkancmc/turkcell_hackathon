"""(c) Degerlendirme: dolandirici recall'u, yanlis alarm orani, sinyal bazinda F1, iki kademeli karar.

Tanimlar (kayit duzeyi):
  uyari          = karar != yesil
  recall         = dolandirici kayitlarin uyari alan orani
  yanlis alarm   = normal kayitlarin uyari alan orani (sari VEYA kirmizi)
  kirmizi FA     = normal kayitlarin KIRMIZI alan orani (yakina gereksiz bildirim -> en maliyetli hata)
  kirmizi recall = kirmizi beklenen (gercek sinyallerden kirmizi cikan) kayitlarda kirmizi yakalama orani
"""
import json
from collections import Counter

import numpy as np
from sklearn.metrics import precision_recall_fscore_support

from classifier.common import ETIKETLER, KIRMIZI, YESIL, iki_kademeli_karar, y_matrisi


def tahminlerden_rapor(kayit: list[dict], tahmin_kumeleri: list[set]) -> dict:
    y_gercek = y_matrisi(kayit)
    y_tahmin = np.zeros_like(y_gercek)
    for i, kume in enumerate(tahmin_kumeleri):
        for s in kume:
            y_tahmin[i, ETIKETLER.index(s)] = 1
    p, r, f, sup = precision_recall_fscore_support(y_gercek, y_tahmin, average=None, zero_division=0)
    sinyal = {e: {"precision": float(p[i]), "recall": float(r[i]), "f1": float(f[i]), "destek": int(sup[i])}
              for i, e in enumerate(ETIKETLER)}
    makro_f1 = float(np.mean([v["f1"] for v in sinyal.values() if v["destek"] > 0] or [0]))

    karar = [iki_kademeli_karar(s) for s in tahmin_kumeleri]
    beklenen = [iki_kademeli_karar(set(k["sinyaller"])) for k in kayit]
    dol = [i for i, k in enumerate(kayit) if k["etiket"] == "dolandirici"]
    nor = [i for i, k in enumerate(kayit) if k["etiket"] == "normal"]
    kir_bekl = [i for i, b in enumerate(beklenen) if b == KIRMIZI]
    oran = lambda ps, n: (sum(ps) / n) if n else float("nan")
    return {
        "n": len(kayit), "n_dolandirici": len(dol), "n_normal": len(nor),
        "recall_dolandirici": oran([karar[i] != YESIL for i in dol], len(dol)),
        "yanlis_alarm_orani": oran([karar[i] != YESIL for i in nor], len(nor)),
        "yanlis_alarm_kirmizi": oran([karar[i] == KIRMIZI for i in nor], len(nor)),
        "kirmizi_recall": oran([karar[i] == KIRMIZI for i in kir_bekl], len(kir_bekl)),
        "karar_dagilimi_dolandirici": dict(Counter(karar[i] for i in dol)),
        "karar_dagilimi_normal": dict(Counter(karar[i] for i in nor)),
        "karar_dogrulugu_kademe": oran([karar[i] == beklenen[i] for i in range(len(kayit))], len(kayit)),
        "makro_f1": makro_f1, "sinyal": sinyal,
        "senaryo_recall": {s: oran([karar[i] != YESIL for i in dol if kayit[i]["senaryo"] == s],
                                   sum(1 for i in dol if kayit[i]["senaryo"] == s))
                           for s in sorted({kayit[i]["senaryo"] for i in dol})},
    }


def raporla(ad: str, r: dict, yol=None):
    print(f"\n=== {ad} (n={r['n']}: {r['n_dolandirici']} dolandirici / {r['n_normal']} normal) ===")
    print(f"recall(dolandirici)      : {r['recall_dolandirici']:.3f}")
    print(f"yanlis alarm (sari+kirm) : {r['yanlis_alarm_orani']:.3f}")
    print(f"yanlis alarm (kirmizi)   : {r['yanlis_alarm_kirmizi']:.3f}")
    print(f"kirmizi recall           : {r['kirmizi_recall']:.3f}")
    print(f"kademe dogrulugu         : {r['karar_dogrulugu_kademe']:.3f}")
    print(f"makro F1 (sinyal)        : {r['makro_f1']:.3f}")
    for e, v in r["sinyal"].items():
        print(f"  {e:22s} P={v['precision']:.2f} R={v['recall']:.2f} F1={v['f1']:.2f} (n={v['destek']})")
    if yol:
        with open(yol, "w", encoding="utf-8") as f:
            json.dump({ad: r}, f, ensure_ascii=False, indent=2)
