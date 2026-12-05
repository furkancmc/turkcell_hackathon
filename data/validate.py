"""JSONL dogrulama: format, etiket tutarliligi ve kopya kontrolu.

  python -m data.validate data/raw/uretim.jsonl
Cikis kodu 0 = temiz, 1 = hata var.
"""
import argparse
import json
import re
import sys
from collections import Counter
from pathlib import Path

from data.generate import ETIKETLER, TAXONOMY

ZORUNLU = {"id": str, "metin": str, "etiket": str, "senaryo": str, "sinyaller": list,
           "uretici_model": str, "tohum": int}


def anahtar(metin: str) -> str:
    return re.sub(r"[^\w]+", " ", metin.lower()).strip()


def dogrula(kayitlar: list[dict], min_uzunluk: int = 3, yakin_kopya_kelime: int = 8) -> list[str]:
    hata: list[str] = []
    idler, metinler, baslangic = set(), {}, {}
    for n, k in enumerate(kayitlar, 1):
        def e(msg): hata.append(f"satir {n} ({k.get('id')}): {msg}")
        for alan, tip in ZORUNLU.items():
            if alan not in k:
                e(f"alan yok: {alan}")
            elif not isinstance(k[alan], tip) or isinstance(k[alan], bool):
                e(f"{alan} tipi {tip.__name__} olmali")
        if any(a not in k for a in ZORUNLU):
            continue
        if k["id"] in idler:
            e("id tekrar")
        idler.add(k["id"])
        if k["etiket"] not in ("dolandirici", "normal"):
            e(f"etiket gecersiz: {k['etiket']}")
        if k["senaryo"] not in TAXONOMY["senaryolar"]:
            e(f"bilinmeyen senaryo: {k['senaryo']}")
        elif TAXONOMY["senaryolar"][k["senaryo"]]["etiket"] != k["etiket"]:
            e("senaryo ile etiket celisiyor")
        kotu = [s for s in k["sinyaller"] if s not in ETIKETLER]
        if kotu:
            e(f"bilinmeyen sinyal: {kotu}")
        if len(set(k["sinyaller"])) != len(k["sinyaller"]):
            e("sinyal tekrari")
        if k["etiket"] == "normal" and k["sinyaller"]:
            e("normal kayitta sinyal olmamali")
        if k["etiket"] == "dolandirici" and not k["sinyaller"]:
            e("dolandirici kayitta en az bir sinyal olmali")
        if len(k["metin"].split()) < min_uzunluk:
            e(f"metin cok kisa (<{min_uzunluk} kelime)")
        a = anahtar(k["metin"])
        if a in metinler:
            e(f"birebir kopya: {metinler[a]}")
        metinler.setdefault(a, k["id"])
        on = " ".join(a.split()[:yakin_kopya_kelime])
        if len(a.split()) >= yakin_kopya_kelime:
            if on in baslangic and baslangic[on] != k["id"]:
                e(f"yakin kopya (ayni ilk {yakin_kopya_kelime} kelime): {baslangic[on]}")
            baslangic.setdefault(on, k["id"])
    return hata


def oku(yol: Path) -> tuple[list[dict], list[str]]:
    kayit, hata = [], []
    for n, satir in enumerate(yol.read_text(encoding="utf-8").splitlines(), 1):
        if not satir.strip():
            continue
        try:
            kayit.append(json.loads(satir))
        except json.JSONDecodeError as ex:
            hata.append(f"satir {n}: gecersiz JSON ({ex.msg})")
    return kayit, hata


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("dosya", type=Path)
    ap.add_argument("--max-goster", type=int, default=20)
    a = ap.parse_args()
    if not a.dosya.exists():
        print(f"HATA: {a.dosya} yok")
        return 1
    kayit, hata = oku(a.dosya)
    hata += dogrula(kayit)
    print(f"{len(kayit)} kayit | etiket: {dict(Counter(k.get('etiket') for k in kayit))}")
    print("senaryo:", dict(Counter(k.get("senaryo") for k in kayit)))
    for h in hata[:a.max_goster]:
        print(" -", h)
    if len(hata) > a.max_goster:
        print(f" ... +{len(hata) - a.max_goster} hata daha")
    print("SONUC:", "TEMIZ" if not hata else f"{len(hata)} HATA")
    return 1 if hata else 0


if __name__ == "__main__":
    sys.exit(main())
