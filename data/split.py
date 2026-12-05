"""Senaryo ailesine ve uretici modele gore bolme.

- --holdout-family: bu senaryo ailesi TAMAMEN teste gider (varsa karsi_aile'deki zor negatifleri de,
  boylece testte hem pozitif hem karsi negatif olur). Egitimde hic gorulmez -> genelleme olcumu.
- --holdout-model: bu uretici modelin kalan tum kayitlari "test_model" kumesine gider
  (egitimdeki uretici uslubuna asiri uyumu olcer).
- Kalan kayitlar train/val'e tohum bazli (ayni tohum hep ayni tarafta) bolunur.

  python -m data.split data/raw/uretim.jsonl --holdout-family sahte_yatirim --out data/splits
"""
import argparse
import hashlib
import json
import sys
from collections import Counter
from pathlib import Path

from data.generate import TAXONOMY


def val_mu(k: dict, oran: float) -> bool:
    h = hashlib.sha256(f"{k['uretici_model']}:{k['tohum']}".encode()).digest()
    return int.from_bytes(h[:4], "big") / 2**32 < oran


def bol(kayitlar, holdout_family, holdout_model=None, val_orani=0.15):
    if holdout_family not in TAXONOMY["senaryolar"] or TAXONOMY["senaryolar"][holdout_family]["etiket"] != "dolandirici":
        raise ValueError(f"holdout-family bir dolandirici senaryo ailesi olmali: {holdout_family}")
    test_aileler = {holdout_family} | {
        s for s, v in TAXONOMY["senaryolar"].items() if v.get("karsi_aile") == holdout_family}
    out = {"train": [], "val": [], "test": [], "test_model": []}
    for k in kayitlar:
        if k["senaryo"] in test_aileler:
            out["test"].append(k)
        elif holdout_model and k["uretici_model"] == holdout_model:
            out["test_model"].append(k)
        else:
            out["val" if val_mu(k, val_orani) else "train"].append(k)
    # sizinti kontrolu
    assert not ({k["senaryo"] for k in out["train"] + out["val"]} & test_aileler)
    return out, test_aileler


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("girdi", type=Path)
    ap.add_argument("--holdout-family", default="sahte_yatirim")
    ap.add_argument("--holdout-model", default=None)
    ap.add_argument("--val-orani", type=float, default=0.15)
    ap.add_argument("--out", type=Path, default=Path("data/splits"))
    a = ap.parse_args()
    kayit = [json.loads(s) for s in a.girdi.read_text(encoding="utf-8").splitlines() if s.strip()]
    out, test_aileler = bol(kayit, a.holdout_family, a.holdout_model, a.val_orani)
    a.out.mkdir(parents=True, exist_ok=True)
    for ad, liste in out.items():
        with open(a.out / f"{ad}.jsonl", "w", encoding="utf-8") as f:
            for k in liste:
                f.write(json.dumps(k, ensure_ascii=False) + "\n")
        print(f"{ad:10s} {len(liste):5d}  {dict(Counter(k['etiket'] for k in liste))}")
    print("teste ayrilan aileler:", sorted(test_aileler))
    return 0


if __name__ == "__main__":
    sys.exit(main())
