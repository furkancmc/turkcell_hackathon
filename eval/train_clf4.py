"""Hedefli yeni veri (data/raw/hedefli_v4.jsonl) ile clf4 egitimi ve sabit testlerde clf3 kiyasi.

Bilimsel kural:
- val, test (sahte_yatirim + sigorta) ve test_model (gemma) %100 DOKUNULMAZ kalir (clf2/clf3/clf4 birebir adil kiyas).
- hedefli_v4.jsonl kayitlari deterministik olarak %85 train_v4 / %15 test_yeni (telekom/e-Devlet/icra genelleme olcumu) bolunur.
"""
from __future__ import annotations

import hashlib
import json
import subprocess
import sys
from collections import Counter
from pathlib import Path

from classifier.common import ETIKETLER, jsonl_oku
from classifier.evaluate import tahminlerden_rapor
from classifier.keywords import tahmin as kw_tahmin
from classifier.predict import kumelere, olasiliklar_hf


def _test_yeni_mi(tohum: int) -> bool:
    h = hashlib.sha256(f"hedefli:{tohum}".encode()).digest()
    return int.from_bytes(h[:4], "big") / 2**32 < 0.15


def main() -> int:
    hedefli_yol = Path("data/raw/hedefli_v4.jsonl")
    if not hedefli_yol.exists():
        sys.exit("HATA: data/raw/hedefli_v4.jsonl bulunamadi")

    mevcut_train = jsonl_oku("data/splits_asr/train.jsonl")
    hedefli = jsonl_oku(hedefli_yol)

    # Sema + bos metin kontrolu
    gecerli = [
        r for r in hedefli
        if r.get("metin", "").strip()
        and r.get("etiket") in ("dolandirici", "normal")
        and all(s in ETIKETLER for s in r.get("sinyaller", []))
        and (r["etiket"] == "normal" or len(r["sinyaller"]) > 0)
    ]
    h_train = [r for r in gecerli if not _test_yeni_mi(int(r["tohum"]))]
    h_test = [r for r in gecerli if _test_yeni_mi(int(r["tohum"]))]

    out_train = Path("data/splits_asr/train_v4.jsonl")
    out_test_yeni = Path("data/splits_asr/test_yeni.jsonl")
    with open(out_train, "w", encoding="utf-8") as f:
        for r in mevcut_train + h_train:
            f.write(json.dumps(r, ensure_ascii=False) + "\n")
    with open(out_test_yeni, "w", encoding="utf-8") as f:
        for r in h_test:
            f.write(json.dumps(r, ensure_ascii=False) + "\n")

    print(f"hedefli gecerli: {len(gecerli)} -> train_ek={len(h_train)}, test_yeni={len(h_test)}")
    print("train_ek senaryo dagilimi:", dict(Counter(r["senaryo"] for r in h_train)))
    print("train_v4 toplam:", len(mevcut_train) + len(h_train), flush=True)

    # 3 tohumlu clf4 egitimi (ayni val/test/test_model uzerinde)
    cmd = [
        sys.executable, "-u", "-m", "eval.multiseed",
        "--train", str(out_train),
        "--val", "data/splits_asr/val.jsonl",
        "--seeds", "42", "123", "2026",
        "--epochs", "14", "--lr", "3e-5", "--bs", "16",
        "--beta", "1.25", "--pos-power", "0.65",
        "--out-root", "outputs/clf4_runs",
        "--best-out", "outputs/clf4/final",
        "--tag", "clf4",
    ]
    subprocess.run(cmd, check=True)

    # Yeni senaryolar (telekom / e-Devlet / icra) holdout testi: clf3 vs clf4 vs keywords
    if h_test:
        sonuc_yeni = {}
        metinler = [r["metin"] for r in h_test]
        sonuc_yeni["keywords"] = tahminlerden_rapor(h_test, [kw_tahmin(m) for m in metinler])
        for ad, mdir in (("clf3", Path("outputs/clf3/final")), ("clf4", Path("outputs/clf4/final"))):
            esik = json.loads((mdir / "esikler.json").read_text(encoding="utf-8"))
            p = olasiliklar_hf(mdir, metinler)
            sonuc_yeni[ad] = tahminlerden_rapor(h_test, kumelere(p, esik))
        yol = Path("eval/sonuc/test_yeni_senaryo.json")
        yol.write_text(json.dumps(sonuc_yeni, ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"\n=== YENI SENARYOLAR (telekom / e-Devlet / icra, n={len(h_test)}) ===")
        for ad, r in sonuc_yeni.items():
            print(
                f"  {ad:<10s} DolRec={r['recall_dolandirici']:.3f} KirmRec={r['kirmizi_recall']:.3f} "
                f"FA={r['yanlis_alarm_orani']:.3f} F1={r['makro_f1']:.3f} "
                f"SifreR={r['sinyal']['sifre_bilgi_talebi']['recall']:.2f}"
            )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
