"""Ses ozeti, ASR-birlestirme, BERT vs. anahtar kelime ve temiz vs. ASR kiyas betigi.

Kullanim:
  python -m eval.benchmark --model outputs/clf2/final --tag clf2
  python -m eval.benchmark --onnx outputs/clf2/onnx/model.int8.onnx --tok outputs/clf2/onnx/tokenizer --tag clf2_int8
"""
from __future__ import annotations

import argparse
import json
from collections import defaultdict
from pathlib import Path

import numpy as np
import soundfile as sf

from classifier.common import ETIKETLER, jsonl_oku
from classifier.evaluate import tahminlerden_rapor
from classifier.keywords import tahmin as kw_tahmin
from classifier.predict import kumelere, olasiliklar_hf, olasiliklar_onnx

ASR_DOSYALAR = ["asr_uretim.jsonl", "asr_s1.jsonl", "asr_s2.jsonl", "asr_s3.jsonl", "asr_s4.jsonl"]
SPLITS = ["train", "val", "test", "test_model"]


def asr_birlestir(
    processed_dir: Path = Path("data/processed"),
    splits_dir: Path = Path("data/splits"),
    out_dir: Path = Path("data/splits_asr"),
) -> dict[str, list[dict]]:
    """data/processed/asr_*.jsonl kayitlarini data/splits/*.jsonl ile (uretici_model, tohum) uzerinden birlestirir."""
    asr_map: dict[tuple[str, int], dict] = {}
    for fn in ASR_DOSYALAR:
        p = processed_dir / fn
        if not p.exists():
            continue
        for r in jsonl_oku(p):
            asr_map[(r["uretici_model"], int(r["tohum"]))] = r

    out_dir.mkdir(parents=True, exist_ok=True)
    birlestirilmis: dict[str, list[dict]] = {}
    for sp in SPLITS:
        satirlar = jsonl_oku(splits_dir / f"{sp}.jsonl")
        yeni = []
        for r in satirlar:
            key = (r["uretici_model"], int(r["tohum"]))
            a = asr_map.get(key)
            if a is None:
                raise KeyError(f"ASR kaydi bulunamadi: split={sp}, key={key}")
            merged = dict(r)
            for alan in ("asr_text", "wer", "tts_kaynak", "ses_raw", "ses_phone", "telefon", "asr_model"):
                if alan in a:
                    merged[alan] = a[alan]
            yeni.append(merged)
        with open(out_dir / f"{sp}.jsonl", "w", encoding="utf-8") as f:
            for m in yeni:
                f.write(json.dumps(m, ensure_ascii=False) + "\n")
        birlestirilmis[sp] = yeni
    return birlestirilmis


def ses_ozeti_hesapla(birlestirilmis: dict[str, list[dict]]) -> dict:
    """Toplam sure, uzunluk dilimlerine ve TTS kaynagina gore WER, ses seviyesi kontrolu."""
    sureler, werler = [], []
    kaynak_wer: dict[str, list[float]] = defaultdict(list)
    dilim_wer: dict[str, list[float]] = defaultdict(list)
    split_wer: dict[str, list[float]] = defaultdict(list)
    model_wer: dict[str, list[float]] = defaultdict(list)
    raw_peaks, phone_peaks = [], []
    sessiz_raw = kirpilan_raw = eksik_ses = 0

    for sp, kayitlar in birlestirilmis.items():
        for r in kayitlar:
            w = float(r["wer"])
            werler.append(w)
            split_wer[sp].append(w)
            model_wer[r["uretici_model"]].append(w)
            tts_tur = str(r.get("tts_kaynak", "bilinmiyor")).split(":")[0]
            kaynak_wer[tts_tur].append(w)

            p_raw = Path(r.get("ses_raw", ""))
            p_phone = Path(r.get("ses_phone", ""))
            if p_raw.exists():
                x, sr = sf.read(str(p_raw), dtype="float32")
                dur = len(x) / float(sr) if sr else 0.0
                sureler.append(dur)
                pk = float(np.max(np.abs(x))) if len(x) else 0.0
                raw_peaks.append(pk)
                if pk < 0.05:
                    sessiz_raw += 1
                if pk >= 0.99:
                    kirpilan_raw += 1
                if dur < 10:
                    dilim_wer["0-10sn"].append(w)
                elif dur < 20:
                    dilim_wer["10-20sn"].append(w)
                elif dur < 30:
                    dilim_wer["20-30sn"].append(w)
                else:
                    dilim_wer["30sn+"].append(w)
            else:
                eksik_ses += 1

            if p_phone.exists():
                xp, _ = sf.read(str(p_phone), dtype="float32")
                phone_peaks.append(float(np.max(np.abs(xp))) if len(xp) else 0.0)

    def _stat(xs: list[float]) -> dict:
        if not xs:
            return {"n": 0}
        a = np.array(xs, dtype=np.float64)
        return {
            "n": int(len(a)),
            "ort": round(float(a.mean()), 4),
            "medyan": round(float(np.median(a)), 4),
            "p90": round(float(np.percentile(a, 90)), 4),
        }

    sure_arr = np.array(sureler, dtype=np.float64) if sureler else np.zeros(1)
    return {
        "n_toplam": len(werler),
        "eksik_ses": eksik_ses,
        "sure": {
            "toplam_saat": round(float(sure_arr.sum()) / 3600.0, 2),
            "toplam_dakika": round(float(sure_arr.sum()) / 60.0, 1),
            "medyan_sn": round(float(np.median(sure_arr)), 1),
            "p90_sn": round(float(np.percentile(sure_arr, 90)), 1),
            "maks_sn": round(float(sure_arr.max()), 1),
            "uzun_30sn_ustu_adet": int((sure_arr >= 30.0).sum()),
        },
        "wer_genel": _stat(werler),
        "wer_tts_kaynak": {k: _stat(v) for k, v in sorted(kaynak_wer.items())},
        "wer_uzunluk_dilimi": {k: _stat(dilim_wer[k]) for k in ("0-10sn", "10-20sn", "20-30sn", "30sn+") if k in dilim_wer},
        "wer_split": {k: _stat(v) for k, v in split_wer.items()},
        "wer_uretici_model": {k: _stat(v) for k, v in sorted(model_wer.items())},
        "ses_seviyesi": {
            "raw_peak_medyan": round(float(np.median(raw_peaks)), 3) if raw_peaks else None,
            "raw_peak_min": round(float(np.min(raw_peaks)), 3) if raw_peaks else None,
            "raw_peak_max": round(float(np.max(raw_peaks)), 3) if raw_peaks else None,
            "raw_sessiz_lt005": sessiz_raw,
            "raw_kirpilan_ge099": kirpilan_raw,
            "phone_peak_medyan": round(float(np.median(phone_peaks)), 3) if phone_peaks else None,
        },
    }


def bootstrap_ci(kayit: list[dict], tahminler: list[set], n_boot: int = 500, seed: int = 42) -> dict:
    """Temel metrikler icin %95 bootstrap guven araligi."""
    rng = np.random.default_rng(seed)
    n = len(kayit)
    metrikler = ("recall_dolandirici", "kirmizi_recall", "yanlis_alarm_orani", "makro_f1")
    ornekler = {m: [] for m in metrikler}
    for _ in range(n_boot):
        idx = rng.integers(0, n, size=n)
        k_b = [kayit[i] for i in idx]
        t_b = [tahminler[i] for i in idx]
        r = tahminlerden_rapor(k_b, t_b)
        for m in metrikler:
            v = r[m]
            if not np.isnan(v):
                ornekler[m].append(v)
    out = {}
    for m, vals in ornekler.items():
        if vals:
            out[m] = [round(float(np.percentile(vals, 2.5)), 3), round(float(np.percentile(vals, 97.5)), 3)]
    return out


def degerlendir_model(
    birlestirilmis: dict[str, list[dict]],
    model_dir: Path | None,
    onnx_yol: Path | None,
    tok_dir: Path | None,
    esikler_yol: Path | None = None,
    kume_adlari: tuple[str, ...] = ("val", "test", "test_model"),
    ci_hesapla: bool = True,
) -> dict:
    """Temiz metin ve ASR metninde BERT + anahtar kelime sonuclarini hesaplar."""
    tok_kok = tok_dir or model_dir
    ep = esikler_yol or (Path(onnx_yol).parent / "esikler.json" if onnx_yol else Path(tok_kok) / "esikler.json")
    esik = json.loads(ep.read_text(encoding="utf-8")) if ep.exists() else {e: 0.5 for e in ETIKETLER}

    def _predict(metinler: list[str]) -> np.ndarray:
        if onnx_yol:
            return olasiliklar_onnx(onnx_yol, tok_kok, metinler)
        return olasiliklar_hf(model_dir, metinler)

    sonuc: dict[str, dict] = {"esikler": esik}
    for sp in kume_adlari:
        kayit = birlestirilmis[sp]
        sonuc[sp] = {}
        for mod, alan in (("temiz", "metin"), ("asr", "asr_text")):
            metinler = [k[alan] for k in kayit]
            p = _predict(metinler)
            bert_tahmin = kumelere(p, esik)
            kw_t = [kw_tahmin(m) for m in metinler]

            r_bert = tahminlerden_rapor(kayit, bert_tahmin)
            r_kw = tahminlerden_rapor(kayit, kw_t)
            if ci_hesapla:
                r_bert["ci95"] = bootstrap_ci(kayit, bert_tahmin)
                r_kw["ci95"] = bootstrap_ci(kayit, kw_t)
            sonuc[sp][mod] = {"bert": r_bert, "keywords": r_kw}
    return sonuc


def tablo_yazdir(ad: str, sonuc: dict) -> None:
    print(f"\n==================== {ad} ====================")
    print(f"{'Kume':<11} {'Girdi':<6} {'Yontem':<9} {'DolRec':>7} {'KirmRec':>8} {'FA':>6} {'FA_Kirm':>8} {'MakroF1':>8} {'SifreR':>7} {'KuryeR':>7}")
    print("-" * 88)
    for sp in ("val", "test", "test_model"):
        if sp not in sonuc:
            continue
        for mod in ("temiz", "asr"):
            for yontem in ("bert", "keywords"):
                r = sonuc[sp][mod][yontem]
                sr = r["sinyal"]["sifre_bilgi_talebi"]["recall"]
                kr = r["sinyal"]["kurye_teslim"]["recall"]
                print(
                    f"{sp:<11} {mod:<6} {yontem:<9} "
                    f"{r['recall_dolandirici']:7.3f} {r['kirmizi_recall']:8.3f} "
                    f"{r['yanlis_alarm_orani']:6.3f} {r['yanlis_alarm_kirmizi']:8.3f} "
                    f"{r['makro_f1']:8.3f} {sr:7.2f} {kr:7.2f}"
                )


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--model", type=Path, default=Path("outputs/clf2/final"))
    ap.add_argument("--onnx", type=Path, default=None)
    ap.add_argument("--tok", type=Path, default=None)
    ap.add_argument("--esikler", type=Path, default=None)
    ap.add_argument("--tag", default="clf2")
    ap.add_argument("--ses-ozeti", action="store_true", help="ses suresi, WER ve ses seviyesi ozetini de cikar")
    ap.add_argument("--no-ci", action="store_true")
    ap.add_argument("--out-dir", type=Path, default=Path("eval/sonuc"))
    a = ap.parse_args()

    a.out_dir.mkdir(parents=True, exist_ok=True)
    birlestirilmis = asr_birlestir()

    if a.ses_ozeti:
        ozet = ses_ozeti_hesapla(birlestirilmis)
        ozet_yol = a.out_dir / "ses_ozet.json"
        ozet_yol.write_text(json.dumps(ozet, ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"Ses ozeti -> {ozet_yol}")
        print(
            f"  Toplam: {ozet['n_toplam']} kayit, {ozet['sure']['toplam_saat']} saat "
            f"(medyan {ozet['sure']['medyan_sn']} sn, maks {ozet['sure']['maks_sn']} sn, >=30sn: {ozet['sure']['uzun_30sn_ustu_adet']})"
        )
        print(f"  Genel WER: ort {ozet['wer_genel']['ort']*100:.2f}%, medyan {ozet['wer_genel']['medyan']*100:.2f}%")
        print("  TTS kaynak WER:", {k: f"{v['ort']*100:.2f}% (n={v['n']})" for k, v in ozet["wer_tts_kaynak"].items()})
        print("  Uzunluk dilimi WER:", {k: f"{v['ort']*100:.2f}% (n={v['n']})" for k, v in ozet["wer_uzunluk_dilimi"].items()})
        print("  Ses seviyesi:", ozet["ses_seviyesi"])

    sonuc = degerlendir_model(
        birlestirilmis,
        model_dir=None if a.onnx else a.model,
        onnx_yol=a.onnx,
        tok_dir=a.tok or a.model,
        esikler_yol=a.esikler,
        ci_hesapla=not a.no_ci,
    )
    out_yol = a.out_dir / f"{a.tag}_kiyas.json"
    out_yol.write_text(json.dumps(sonuc, ensure_ascii=False, indent=2), encoding="utf-8")
    tablo_yazdir(a.tag, sonuc)
    print(f"\nKaydedildi: {out_yol}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
