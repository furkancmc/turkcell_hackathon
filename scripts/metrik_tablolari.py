"""README ve basvuru belgelerindeki metrik tablolarini eval/sonuc/*.json dosyalarindan uretir.

  python scripts/metrik_tablolari.py          # belgelerdeki <!-- METRIK:ad --> bloklarini gunceller
  python scripts/metrik_tablolari.py --check  # belgeler guncel degilse 1 ile cikar (CI)
  python scripts/metrik_tablolari.py --kilit  # kilit sayilari yazdirir

Kural: belgelerde hicbir metrik elle yazilmaz. Tablolar bu betikle uretilir; duz metindeki
sayilar scripts/sayi_dogrula.py ile JSON'a karsi denetlenir.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

KOK = Path(__file__).resolve().parent.parent
SONUC = KOK / "eval" / "sonuc"
BELGELER = [KOK / "README.md", KOK / "docs" / "BASVURU_TASLAGI.md"]
BLOK = re.compile(r"(<!-- METRIK:(?P<ad>[a-z0-9_]+) -->\n)(?P<govde>.*?)(<!-- /METRIK -->)", re.S)


# ---------------------------------------------------------------- bicimleme
def yuvarla(x: float, basamak: int) -> Decimal:
    return Decimal(str(x)).quantize(Decimal(1).scaleb(-basamak), rounding=ROUND_HALF_UP)


def ondalik(x: float, basamak: int = 3) -> str:
    """0.8182 -> '0,818' (Turkce ondalik virgul)."""
    return str(yuvarla(x, basamak)).replace(".", ",")


def yuzde_sayi(x: float, basamak: int = 1) -> str:
    """0.0045 -> '0,5'. Carpim Decimal'de yapilir (float'ta 0.0045*100 = 0.44999... olur)."""
    d = (Decimal(str(x)) * 100).quantize(Decimal(1).scaleb(-basamak), rounding=ROUND_HALF_UP)
    return str(d).replace(".", ",")


def yuzde(x: float, basamak: int = 1) -> str:
    """0.0635 -> '%6,3'."""
    return "%" + yuzde_sayi(x, basamak)


def ort_std(d: dict, basamak: int = 3) -> str:
    return f"{ondalik(d['ort'], basamak)} ± {ondalik(d['std'], basamak)}"


def yukle(ad: str) -> dict:
    return json.loads((SONUC / f"{ad}.json").read_text(encoding="utf-8"))


# ---------------------------------------------------------------- veri
CIHAZ = KOK / "eval" / "cihaz_olcum" / "samsung_SM-X207.json"


def kaynaklar() -> dict:
    return {"cihaz": json.loads(CIHAZ.read_text(encoding="utf-8"))} | {ad: yukle(ad) for ad in (
        "ses_ozet", "clf2_kiyas", "clf3_multiseed", "clf4_multiseed", "clf4_onnx_fp32_kiyas",
        "clf4_onnx_int8_kiyas", "clf4_dilim", "clf4_onnx_olcum", "test_yeni_senaryo", "serbest_anlatim", "android_apk")}


METRIKLER = ("recall_dolandirici", "kirmizi_recall", "yanlis_alarm_orani", "yanlis_alarm_kirmizi", "makro_f1")


def tek(d: dict) -> list[str]:
    return [ondalik(d[m]) for m in METRIKLER]


def coklu(d: dict) -> list[str]:
    return [ort_std(d[m]) for m in METRIKLER]


# ---------------------------------------------------------------- tablolar
def tablo(baslik: list[str], hizala: list[str], satirlar: list[list[str]]) -> str:
    out = ["| " + " | ".join(baslik) + " |", "|" + "|".join(hizala) + "|"]
    out += ["| " + " | ".join(s) + " |" for s in satirlar]
    return "\n".join(out) + "\n"


def t_ses(k: dict) -> str:
    s = k["ses_ozet"]
    w, su = s["wer_genel"], s["sure"]
    tk, ud = s["wer_tts_kaynak"], s["wer_uzunluk_dilimi"]
    return tablo(["Metrik", "Değer"], ["---", "---:"], [
        ["Toplam kayıt / eksik ses", f"**{s['n_toplam']} / {s['eksik_ses']}**"],
        ["Toplam ses süresi", f"**{ondalik(su['toplam_saat'], 2)} saat** (medyan {ondalik(su['medyan_sn'], 1)} sn, "
                              f"maks {ondalik(su['maks_sn'], 1)} sn; ≥30 sn: {su['uzun_30sn_ustu_adet']} kayıt)"],
        ["Genel WER (ortalama / medyan)", f"**{yuzde(w['ort'], 2)} / {yuzde(w['medyan'], 2)}**"],
        ["TTS kaynağına göre WER", " · ".join(f"`{ad}`: **{yuzde(v['ort'], 2)}** (n={v['n']})" for ad, v in tk.items())],
        ["Süreye göre WER", " → ".join(f"`{ad}`: {yuzde(v['ort'], 2)}" for ad, v in ud.items())],
    ])


def t_ana(k: dict) -> str:
    c2, c3, c4 = k["clf2_kiyas"], k["clf3_multiseed"]["ozet"], k["clf4_multiseed"]["ozet"]
    fp, yeni = k["clf4_onnx_fp32_kiyas"], k["test_yeni_senaryo"]
    seed = k["clf4_multiseed"].get("secilen_en_iyi_seed", 123)
    adlar = {"val": "`val` (n=132)", "test": "**`test`** (n=167, görülmemiş aile)",
             "test_model": "**`test_model`** (n=82, `gemma`)"}
    s = [[adlar["val"], "asr", "**`clf4` (3 tohum ort ± std)**", *coklu(c4["val"]["asr"])],
         [adlar["val"], "temiz", "`keywords.py` (regex)", *tek(fp["val"]["temiz"]["keywords"])]]
    for kume in ("test", "test_model"):
        s += [[adlar[kume], "asr", "`clf2` (yalnız temiz veri)", *tek(c2[kume]["asr"]["bert"])],
              [adlar[kume], "asr", "`clf3` (ASR-aug, 3 tohum)", *coklu(c3[kume]["asr"])],
              [adlar[kume], "asr", "**`clf4` (3 tohum ort ± std)**", *coklu(c4[kume]["asr"])],
              [adlar[kume], "asr", f"**`clf4` ONNX `fp32` (`seed={seed}`)**", *tek(fp[kume]["asr"]["bert"])],
              [adlar[kume], "asr", "`keywords.py` (regex)", *tek(fp[kume]["asr"]["keywords"])]]
    yk = "**`test_yeni`** (n=12, telekom/e-Devlet/icra)"
    s += [[yk, "temiz", f"**`clf4` (`seed={seed}`)**", *tek(yeni["clf4"])],
          [yk, "temiz", "`keywords.py` (regex)", *tek(yeni["keywords"])]]
    return tablo(["Küme", "Girdi", "Model", "Dolandırıcı Recall", "Kırmızı Recall", "Yanlış Alarm", "Kırmızı FA",
                  "Makro F1"], ["---", "---", "---", "---:", "---:", "---:", "---:", "---:"], s)


def t_dilim(k: dict) -> str:
    d = k["clf4_dilim"]["yarim_agiz"]
    s = []
    for kume in ("test", "test_model"):
        for dilim, ad in (("acik_cevap", "Açık cevap"), ("yarim_agiz", "Yarım ağız (kaçamak)")):
            x = d[kume]["asr"][dilim]
            b, r = x["bert"], x["keywords"]
            s.append([f"`{kume}`", f"**{ad}**", f"{x['n']} ({x['n_dolandirici']})", ondalik(b["recall_dolandirici"]),
                      ondalik(b["kirmizi_recall"]), ondalik(b["yanlis_alarm_orani"]), ondalik(b["makro_f1"]),
                      f"{ondalik(r['yanlis_alarm_orani'])} / {ondalik(r['makro_f1'])}"])
    return tablo(["Küme (ASR)", "Alt dilim", "n (dolandırıcı)", "BERT DolRec", "BERT KırmRec", "BERT Yanlış Alarm",
                  "BERT F1", "Regex FA / F1"], ["---", "---", "---:", "---:", "---:", "---:", "---:", "---:"], s)


def t_onnx(k: dict) -> str:
    o = k["clf4_onnx_olcum"]["bicimler"]
    s = []
    for ad, kiyas in (("fp32", "clf4_onnx_fp32_kiyas"), ("int8", "clf4_onnx_int8_kiyas")):
        x, kk = o[ad], k[kiyas]
        s.append([f"ONNX `{ad}` (`{x['dosya']}`)", f"{ondalik(x['boyut_mb'], 1)} MB",
                  f"{ondalik(x['ms_batch'], 1)} ms ({ondalik(x['ms_ornek'], 1)} ms/örnek)",
                  ondalik(x["maks_logit_farki_torch"], 4),
                  f"{ondalik(kk['test']['temiz']['bert']['makro_f1'])} / {ondalik(kk['test']['asr']['bert']['makro_f1'])}",
                  ondalik(kk["test"]["temiz"]["bert"]["kirmizi_recall"]),
                  ondalik(kk["test_model"]["asr"]["bert"]["recall_dolandirici"])])
    return tablo(["Biçim", "Boyut", "CPU süresi (batch=3)", "Maks. logit farkı (PyTorch'a göre)", "`test` temiz / ASR F1",
                  "`test` temiz KırmRec", "`test_model` ASR DolRec"],
                 ["---", "---:", "---:", "---:", "---:", "---:", "---:"], s)


def t_kaynak(k: dict) -> str:
    """Hangi sonuc hangi veriden geliyor; gercek ve sentetik ayrimi."""
    ses, fp, yeni, serbest, apk = (k[a] for a in ("ses_ozet", "clf4_onnx_fp32_kiyas", "test_yeni_senaryo",
                                                  "serbest_anlatim", "android_apk"))

    def yf(d: dict) -> str:
        return f"Yakalama {yuzde(d['recall_dolandirici'])}, yanlış alarm {yuzde(d['yanlis_alarm_orani'])}"

    hat = "Sentetik: LLM metni, TTS sesi, simüle telefon kanalı, gerçek ASR çıktısı"
    s = [
        ["Eğitim ve ana testler (tamamı)", f"{ses['n_toplam']} kayıt", hat, f"Ortalama WER {yuzde(ses['wer_genel']['ort'], 2)}",
         "[ses_ozet.json](eval/sonuc/ses_ozet.json)"],
        ["`test`: görülmemiş senaryo", f"{fp['test']['asr']['bert']['n']} kayıt", hat, yf(fp["test"]["asr"]["bert"]),
         "[clf4_onnx_fp32_kiyas.json](eval/sonuc/clf4_onnx_fp32_kiyas.json)"],
        ["`test_model`: görülmemiş üretici", f"{fp['test_model']['asr']['bert']['n']} kayıt", hat,
         yf(fp["test_model"]["asr"]["bert"]), "[clf4_onnx_fp32_kiyas.json](eval/sonuc/clf4_onnx_fp32_kiyas.json)"],
        ["`test_yeni`: telekom, e-Devlet, icra", f"{yeni['clf4']['n']} kayıt", "Sentetik: LLM metni (ses ve ASR yok)",
         yf(yeni["clf4"]), "[test_yeni_senaryo.json](eval/sonuc/test_yeni_senaryo.json)"],
        ["Serbest anlatım: farklı üslup", f"{serbest['clf4']['n']} kayıt", "Sentetik: LLM metni (ses ve ASR yok)",
         yf(serbest["clf4"]), "[serbest_anlatim.json](eval/sonuc/serbest_anlatim.json)"],
        ["Bellek ve yükleme süresi", "1 cihaz", "**Gerçek ölçüm**: Samsung Galaxy Tab A8",
         f"Tepe RSS {ondalik(k['cihaz']['olcumler']['tepe_rss_mb'], 1)} MB", "[samsung_SM-X207.json](eval/cihaz_olcum/samsung_SM-X207.json)"],
        ["Paket boyutu ve birim testleri", f"{apk['birim_test_sayisi']} test", "**Gerçek ölçüm**: derleme ve CI çıktısı",
         f"Release APK {ondalik(apk['release_r8_mb'], 1)} MB", "[android_apk.json](eval/sonuc/android_apk.json)"],
        ["65 yaş üstü kullanıcıların sesi", "0 kayıt", "**Henüz toplanmadı**", "Yok", "[Protokol](docs/kullanici_dogrulama/ses_testi_protokolu.md)"],
        ["SIM kartlı telefonda hücresel çağrı", "0 test", "**Henüz yapılmadı**", "Yok", "[Yol haritası](ROADMAP.md)"],
    ]
    return tablo(["Ne ölçüldü", "Büyüklük", "Verinin türü", "Sonuç", "Kaynak"], ["---", "---:", "---", "---", "---"], s)


def al(k: dict, yol: str) -> float:
    """'dosya:a.b.c' yolundaki degeri dondurur."""
    dosya, anahtarlar = yol.split(":")
    d = k[dosya]
    for a in anahtarlar.split("."):
        d = d[a]
    return float(d)


# Duz metinde (tablolar disinda) kullanilan her metrik burada adiyla ve JSON yoluyla tanimlanir.
# scripts/sayi_dogrula.py duz metindeki sayilari YALNIZCA bu listeyle eslestirir.
KILIT_YOLLAR = {
    # ses hatti
    "ses_toplam_saat": "ses_ozet:sure.toplam_saat",
    "wer_ort": "ses_ozet:wer_genel.ort",
    "wer_medyan": "ses_ozet:wer_genel.medyan",
    "wer_30sn_ustu": "ses_ozet:wer_uzunluk_dilimi.30sn+.ort",
    # clf4 ONNX fp32 (seed=123), ASR
    "fp32_test_dolrec": "clf4_onnx_fp32_kiyas:test.asr.bert.recall_dolandirici",
    "fp32_test_kirmrec": "clf4_onnx_fp32_kiyas:test.asr.bert.kirmizi_recall",
    "fp32_test_fa": "clf4_onnx_fp32_kiyas:test.asr.bert.yanlis_alarm_orani",
    "fp32_test_kirm_fa": "clf4_onnx_fp32_kiyas:test.asr.bert.yanlis_alarm_kirmizi",
    "fp32_test_f1": "clf4_onnx_fp32_kiyas:test.asr.bert.makro_f1",
    "fp32_test_temiz_f1": "clf4_onnx_fp32_kiyas:test.temiz.bert.makro_f1",
    "fp32_test_temiz_kirmrec": "clf4_onnx_fp32_kiyas:test.temiz.bert.kirmizi_recall",
    "fp32_tm_dolrec": "clf4_onnx_fp32_kiyas:test_model.asr.bert.recall_dolandirici",
    "fp32_tm_kirmrec": "clf4_onnx_fp32_kiyas:test_model.asr.bert.kirmizi_recall",
    "fp32_tm_fa": "clf4_onnx_fp32_kiyas:test_model.asr.bert.yanlis_alarm_orani",
    "fp32_tm_f1": "clf4_onnx_fp32_kiyas:test_model.asr.bert.makro_f1",
    "fp32_tm_kurye_recall": "clf4_onnx_fp32_kiyas:test_model.asr.bert.sinyal.kurye_teslim.recall",
    "fp32_test_sifre_recall": "clf4_onnx_fp32_kiyas:test.asr.bert.sinyal.sifre_bilgi_talebi.recall",
    # regex, ASR
    "regex_val_fa": "clf4_onnx_fp32_kiyas:val.asr.keywords.yanlis_alarm_orani",
    "regex_test_dolrec": "clf4_onnx_fp32_kiyas:test.asr.keywords.recall_dolandirici",
    "regex_test_fa": "clf4_onnx_fp32_kiyas:test.asr.keywords.yanlis_alarm_orani",
    "regex_test_kirm_fa": "clf4_onnx_fp32_kiyas:test.asr.keywords.yanlis_alarm_kirmizi",
    "regex_tm_fa": "clf4_onnx_fp32_kiyas:test_model.asr.keywords.yanlis_alarm_orani",
    # clf4 3 tohum, ASR
    "ms_test_dolrec_ort": "clf4_multiseed:ozet.test.asr.recall_dolandirici.ort",
    "ms_test_dolrec_std": "clf4_multiseed:ozet.test.asr.recall_dolandirici.std",
    "ms_test_kirmrec_ort": "clf4_multiseed:ozet.test.asr.kirmizi_recall.ort",
    "ms_test_kirmrec_std": "clf4_multiseed:ozet.test.asr.kirmizi_recall.std",
    "ms_test_f1_ort": "clf4_multiseed:ozet.test.asr.makro_f1.ort",
    "ms_test_f1_std": "clf4_multiseed:ozet.test.asr.makro_f1.std",
    "ms_tm_dolrec_ort": "clf4_multiseed:ozet.test_model.asr.recall_dolandirici.ort",
    "ms_tm_dolrec_std": "clf4_multiseed:ozet.test_model.asr.recall_dolandirici.std",
    "ms_tm_kirmrec_ort": "clf4_multiseed:ozet.test_model.asr.kirmizi_recall.ort",
    "ms_tm_kirmrec_std": "clf4_multiseed:ozet.test_model.asr.kirmizi_recall.std",
    "ms_tm_fa_ort": "clf4_multiseed:ozet.test_model.asr.yanlis_alarm_orani.ort",
    "ms_tm_fa_std": "clf4_multiseed:ozet.test_model.asr.yanlis_alarm_orani.std",
    "ms_tm_f1_ort": "clf4_multiseed:ozet.test_model.asr.makro_f1.ort",
    "ms_tm_f1_std": "clf4_multiseed:ozet.test_model.asr.makro_f1.std",
    # test_yeni
    "yeni_dolrec": "test_yeni_senaryo:clf4.recall_dolandirici",
    "yeni_fa": "test_yeni_senaryo:clf4.yanlis_alarm_orani",
    "yeni_f1": "test_yeni_senaryo:clf4.makro_f1",
    # yarim agiz dilimi (ASR)
    "acik_test_dolrec": "clf4_dilim:yarim_agiz.test.asr.acik_cevap.bert.recall_dolandirici",
    "acik_test_kirmrec": "clf4_dilim:yarim_agiz.test.asr.acik_cevap.bert.kirmizi_recall",
    "acik_test_f1": "clf4_dilim:yarim_agiz.test.asr.acik_cevap.bert.makro_f1",
    "yarim_test_dolrec": "clf4_dilim:yarim_agiz.test.asr.yarim_agiz.bert.recall_dolandirici",
    "yarim_test_kirmrec": "clf4_dilim:yarim_agiz.test.asr.yarim_agiz.bert.kirmizi_recall",
    "yarim_test_f1": "clf4_dilim:yarim_agiz.test.asr.yarim_agiz.bert.makro_f1",
    "yarim_tm_dolrec": "clf4_dilim:yarim_agiz.test_model.asr.yarim_agiz.bert.recall_dolandirici",
    "yarim_tm_kirmrec": "clf4_dilim:yarim_agiz.test_model.asr.yarim_agiz.bert.kirmizi_recall",
    "yarim_tm_fa": "clf4_dilim:yarim_agiz.test_model.asr.yarim_agiz.bert.yanlis_alarm_orani",
    "yarim_tm_f1": "clf4_dilim:yarim_agiz.test_model.asr.yarim_agiz.bert.makro_f1",
    "yarim_tm_regex_f1": "clf4_dilim:yarim_agiz.test_model.asr.yarim_agiz.keywords.makro_f1",
    # ONNX olcum
    "int8_test_temiz_f1": "clf4_onnx_int8_kiyas:test.temiz.bert.makro_f1",
    "int8_test_temiz_kirmrec": "clf4_onnx_int8_kiyas:test.temiz.bert.kirmizi_recall",
    "fp32_mb": "clf4_onnx_olcum:bicimler.fp32.boyut_mb",
    "int8_mb": "clf4_onnx_olcum:bicimler.int8.boyut_mb",
    "embedding_mb": "clf4_onnx_olcum:embedding_mb",
    "fp32_ms_batch": "clf4_onnx_olcum:bicimler.fp32.ms_batch",
    "fp32_ms_ornek": "clf4_onnx_olcum:bicimler.fp32.ms_ornek",
    "fp32_logit_farki": "clf4_onnx_olcum:bicimler.fp32.maks_logit_farki_torch",
    # Android (CI derlemesi ve eval/cihaz_olcum/samsung_SM-X207.json)
    "apk_debug_mb": "android_apk:boyut_mb",
    "apk_release_mb": "android_apk:release_r8_mb",
    "aab_release_mb": "android_apk:aab_r8_mb",
    "tab_a8_soguk_acilis_ms": "cihaz:olcumler.soguk_acilis_ms",
    "tab_a8_rss_mb": "cihaz:olcumler.tepe_rss_mb",
    "tab_a8_tepe_pss_mb": "cihaz:olcumler.tepe_rss_aninda_pss_mb",
    "tab_a8_bosta_pss_mb": "cihaz:olcumler.bosta_pss_mb",
    "tab_a8_bosta_rss_mb": "cihaz:olcumler.bosta_rss_mb",
    "tab_a8_acilis_pss_mb": "cihaz:olcumler.soguk_acilis_pss_mb",
    "tab_a8_acilis_rss_mb": "cihaz:olcumler.soguk_acilis_rss_mb",
    "tab_a8_asr_pss_mb": "cihaz:olcumler.asr_aktif_pss_mb",
    "tab_a8_asr_rss_mb": "cihaz:olcumler.asr_aktif_rss_mb",
    "tab_a8_clf4_pss_mb": "cihaz:olcumler.clf4_aktif_pss_mb",
    "tab_a8_clf4_rss_mb": "cihaz:olcumler.clf4_aktif_rss_mb",
    "tab_a8_bosaltma_pss_mb": "cihaz:olcumler.bellek_serbest_birakma_sonrasi_pss_mb",
    "tab_a8_bosaltma_rss_mb": "cihaz:olcumler.bellek_serbest_birakma_sonrasi_rss_mb",
    "tab_a8_asr_sn": "cihaz:olcumler.asr_yukleme_sn",
    "tab_a8_clf4_sn": "cihaz:olcumler.clf4_yeniden_yukleme_ve_cikarim_sn",
    # serbest anlatim kumesi (LLM uretimi, n=50, yazili metin)
    "serbest_dolrec": "serbest_anlatim:clf4.recall_dolandirici",
    "serbest_fa": "serbest_anlatim:clf4.yanlis_alarm_orani",
    "serbest_f1": "serbest_anlatim:clf4.makro_f1",
    "serbest_regex_dolrec": "serbest_anlatim:keywords.recall_dolandirici",
    "serbest_regex_fa": "serbest_anlatim:keywords.yanlis_alarm_orani",
    "serbest_regex_f1": "serbest_anlatim:keywords.makro_f1",
}


def kilit_kaynaklari(k: dict) -> list[tuple[str, float, str]]:
    """(ad, ham deger, kaynak aciklamasi). Turetilmis degerler formuluyle birlikte verilir."""
    out = [(ad, al(k, yol), yol.replace(":", ".json: ")) for ad, yol in KILIT_YOLLAR.items()]
    v = {ad: x for ad, x, _ in out}
    out += [
        ("int8_f1_kaybi_puan", (v["fp32_test_temiz_f1"] - v["int8_test_temiz_f1"]) * 100,
         "türetilmiş: (fp32_test_temiz_f1 − int8_test_temiz_f1) × 100"),
        ("int8_kirmrec_kaybi_puan", (v["fp32_test_temiz_kirmrec"] - v["int8_test_temiz_kirmrec"]) * 100,
         "türetilmiş: (fp32_test_temiz_kirmrec − int8_test_temiz_kirmrec) × 100"),
        ("int8_kazanc_mb", v["fp32_mb"] - v["int8_mb"], "türetilmiş: fp32_mb − int8_mb"),
    ]
    return out


def kilit_sayilar(k: dict) -> dict[str, str]:
    """Okunabilir ozet (--kilit)."""
    return {ad: f"{x:.4f}  ({kaynak})" for ad, x, kaynak in kilit_kaynaklari(k)}


URETICILER = {"ses_ozeti": t_ses, "ana_kiyas": t_ana, "yarim_agiz": t_dilim, "onnx_kiyas": t_onnx,
             "veri_kaynaklari": t_kaynak}


def uret_belge(metin: str, k: dict) -> str:
    def degistir(m: re.Match) -> str:
        ad = m.group("ad")
        if ad not in URETICILER:
            raise SystemExit(f"bilinmeyen METRIK blogu: {ad}")
        return m.group(1) + URETICILER[ad](k) + m.group(4)
    return BLOK.sub(degistir, metin)


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    ap.add_argument("--kilit", action="store_true")
    a = ap.parse_args(argv)
    k = kaynaklar()
    if a.kilit:
        print(json.dumps(kilit_sayilar(k), ensure_ascii=False, indent=2))
        return 0
    eski_kalan = []
    for yol in BELGELER:
        eski = yol.read_text(encoding="utf-8")
        yeni = uret_belge(eski, k)
        if yeni != eski:
            if a.check:
                eski_kalan.append(yol.relative_to(KOK).as_posix())
            else:
                yol.write_text(yeni, encoding="utf-8", newline="\n")
                print("guncellendi:", yol.relative_to(KOK).as_posix())
    if eski_kalan:
        print("GUNCEL DEGIL (python scripts/metrik_tablolari.py calistirin):", ", ".join(eski_kalan))
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
