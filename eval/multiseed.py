"""Cok tohumlu (multi-seed) siniflandirici egitimi, ortalama ± std ve en iyi val modeli secimi.

  python -m eval.multiseed --seeds 42 123 2026 --out-root outputs/clf3_runs --best-out outputs/clf3/final
"""
from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
from pathlib import Path

import numpy as np

from eval.benchmark import asr_birlestir, degerlendir_model, tablo_yazdir


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--seeds", type=int, nargs="+", default=[42, 123, 2026])
    ap.add_argument("--train", default="data/splits_asr/train.jsonl")
    ap.add_argument("--val", default="data/splits_asr/val.jsonl")
    ap.add_argument("--epochs", type=float, default=14)
    ap.add_argument("--lr", type=float, default=3e-5)
    ap.add_argument("--bs", type=int, default=16)
    ap.add_argument("--beta", type=float, default=1.25)
    ap.add_argument("--pos-power", type=float, default=0.65)
    ap.add_argument("--asr-aug", action="store_true", default=True)
    ap.add_argument("--val-asr", action="store_true", default=True)
    ap.add_argument("--out-root", type=Path, default=Path("outputs/clf3_runs"))
    ap.add_argument("--best-out", type=Path, default=Path("outputs/clf3/final"))
    ap.add_argument("--tag", default="clf3")
    ap.add_argument("--sonuc-dir", type=Path, default=Path("eval/sonuc"))
    a = ap.parse_args()

    birlestirilmis = asr_birlestir()
    tohum_sonuclari = {}

    for seed in a.seeds:
        run_dir = a.out_root / f"seed_{seed}"
        cmd = [
            sys.executable, "-m", "classifier.train",
            "--train", a.train, "--val", a.val, "--out", str(run_dir),
            "--epochs", str(a.epochs), "--lr", str(a.lr), "--bs", str(a.bs),
            "--seed", str(seed), "--beta", str(a.beta), "--pos-power", str(a.pos_power),
        ]
        if a.asr_aug:
            cmd.append("--asr-aug")
        if a.val_asr:
            cmd.append("--val-asr")
        print(f"\n=== Egitim basliyor: seed={seed} -> {run_dir} ===", flush=True)
        subprocess.run(cmd, check=True)
        final_dir = run_dir / "final"
        sonuc = degerlendir_model(
            birlestirilmis, model_dir=final_dir, onnx_yol=None, tok_dir=final_dir, ci_hesapla=False
        )
        tohum_sonuclari[str(seed)] = sonuc
        tablo_yazdir(f"{a.tag} (seed={seed})", sonuc)

    # Ortalama ± std ozeti (tum tohumlar)
    metrikler = ("recall_dolandirici", "kirmizi_recall", "yanlis_alarm_orani", "yanlis_alarm_kirmizi", "makro_f1")
    ozet: dict = {"seeds": a.seeds, "ayarlar": {"epochs": a.epochs, "lr": a.lr, "bs": a.bs, "beta": a.beta, "pos_power": a.pos_power, "asr_aug": a.asr_aug, "val_asr": a.val_asr}, "ozet": {}}
    for sp in ("val", "test", "test_model"):
        ozet["ozet"][sp] = {}
        for mod in ("temiz", "asr"):
            ozet["ozet"][sp][mod] = {}
            for m in metrikler:
                vals = [tohum_sonuclari[str(s)][sp][mod]["bert"][m] for s in a.seeds]
                ozet["ozet"][sp][mod][m] = {"ort": round(float(np.mean(vals)), 4), "std": round(float(np.std(vals)), 4)}
            for sig in ("sifre_bilgi_talebi", "kurye_teslim"):
                vals = [tohum_sonuclari[str(s)][sp][mod]["bert"]["sinyal"][sig]["recall"] for s in a.seeds]
                ozet["ozet"][sp][mod][f"{sig}_recall"] = {"ort": round(float(np.mean(vals)), 4), "std": round(float(np.std(vals)), 4)}

    # En iyi tohumu YALNIZCA val (temiz + asr ort. makro F1) uzerinden sec -> sifir test sizintisi
    def _val_skor(seed: int) -> float:
        r = tohum_sonuclari[str(seed)]["val"]
        return 0.5 * (r["temiz"]["bert"]["makro_f1"] + r["asr"]["bert"]["makro_f1"])

    en_iyi_seed = max(a.seeds, key=_val_skor)
    ozet["secilen_en_iyi_seed"] = en_iyi_seed
    ozet["secim_kriteri"] = "val (temiz + asr) ortalama makro F1"
    ozet["tohumlar"] = tohum_sonuclari

    src_best = a.out_root / f"seed_{en_iyi_seed}" / "final"
    if a.best_out.exists():
        shutil.rmtree(a.best_out)
    a.best_out.parent.mkdir(parents=True, exist_ok=True)
    shutil.copytree(src_best, a.best_out)

    # Secilen en iyi model icin %95 bootstrap CI dahil tam kiyas raporu
    best_full = degerlendir_model(
        birlestirilmis, model_dir=a.best_out, onnx_yol=None, tok_dir=a.best_out, ci_hesapla=True
    )
    a.sonuc_dir.mkdir(parents=True, exist_ok=True)
    ms_yol = a.sonuc_dir / f"{a.tag}_multiseed.json"
    ms_yol.write_text(json.dumps(ozet, ensure_ascii=False, indent=2), encoding="utf-8")
    kiyas_yol = a.sonuc_dir / f"{a.tag}_kiyas.json"
    kiyas_yol.write_text(json.dumps(best_full, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"\n=== COK TOHUMLU OZET ({len(a.seeds)} seed: {a.seeds}) ===")
    for sp in ("val", "test", "test_model"):
        for mod in ("temiz", "asr"):
            d = ozet["ozet"][sp][mod]
            print(
                f"{sp:<11} {mod:<6} "
                f"DolRec={d['recall_dolandirici']['ort']:.3f}±{d['recall_dolandirici']['std']:.3f} | "
                f"KirmRec={d['kirmizi_recall']['ort']:.3f}±{d['kirmizi_recall']['std']:.3f} | "
                f"FA={d['yanlis_alarm_orani']['ort']:.3f}±{d['yanlis_alarm_orani']['std']:.3f} | "
                f"F1={d['makro_f1']['ort']:.3f}±{d['makro_f1']['std']:.3f} | "
                f"SifreR={d['sifre_bilgi_talebi_recall']['ort']:.2f} KuryeR={d['kurye_teslim_recall']['ort']:.2f}"
            )
    print(f"\nSecilen en iyi seed (val): {en_iyi_seed} -> {a.best_out}")
    print(f"Kaydedildi: {ms_yol} ve {kiyas_yol}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
