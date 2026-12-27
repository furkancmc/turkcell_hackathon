"""README ve sunum icin sade, tek dilli SVG grafikler.

Harici gorsellestirme kutuphanesi yoktur (saf Python -> SVG). Tum degerler eval/sonuc/*.json ve
eval/cihaz_olcum/*.json dosyalarindan okunur; uretilen her SVG xml.etree ile dogrulanir.

Gorsel kurallar: mavi = Uyanik, gri = kiyas yontemi. Matrislerde tek tonlu mavi olcek satir oranini
gosterir. Metin hicbir zaman veri rengini almaz; izgara cizgileri ince ve geri plandadir.

  python -m eval.plot_results --tag clf4
"""
from __future__ import annotations

import argparse
import html
import json
import xml.etree.ElementTree as ET
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

OUT_DIR = Path("eval/grafikler")
SONUC_DIR = Path("eval/sonuc")
CIHAZ_DIR = Path("eval/cihaz_olcum")

FONT = "system-ui, -apple-system, 'Segoe UI', Roboto, Arial, sans-serif"
W = 840
SOL = 32  # sol kenar boslugu

INK, MUTED = "#191919", "#666666"
GRID, AXIS, BORDER = "#e7e7e7", "#c2c2c2", "#e1e4e8"
BLUE, GRAY = "#257de0", "#8c8c8c"
SIRALI = ["#84b9f3", "#338ced", "#0f4a96"]  # sirali uc adim (clf2 -> clf3 -> clf4)
ISI = ["#f1f6fd", "#cce3fd", "#9dc8f7", "#6aabf1", "#2370cd", "#1757ac", "#0e3d7e"]

KUME_AD = {"val": "Doğrulama", "test": "Görülmemiş senaryo", "test_model": "Görülmemiş üretici"}


# ---------------------------------------------------------------- yardimcilar
def _tr(x: float, n: int = 1) -> str:
    """Yarim yukari yuvarlar (belgelerdeki tablolarla ayni kural), Turkce ondalik virgul kullanir."""
    return str(Decimal(str(x)).quantize(Decimal(1).scaleb(-n), rounding=ROUND_HALF_UP)).replace(".", ",")


def _yuzde(oran: float, n: int = 1) -> str:
    return "%" + _tr(Decimal(str(oran)) * 100, n)


def _t(x: float, y: float, s: object, boy: float = 12, renk: str = INK, kalin: int = 400, hiza: str = "start") -> str:
    return (f'<text x="{x:.1f}" y="{y:.1f}" font-size="{boy}" fill="{renk}" font-weight="{kalin}" '
            f'text-anchor="{hiza}">{html.escape(str(s))}</text>')


def _cizgi(x1: float, y1: float, x2: float, y2: float, renk: str = GRID, kalinlik: float = 1) -> str:
    return f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{renk}" stroke-width="{kalinlik}"/>'


def _sutun(x: float, taban: float, gen: float, boy: float, renk: str) -> str:
    """Tabani duz, veri ucu 4 px yuvarlatilmis sutun. Sifir degerde hicbir sey cizilmez."""
    if boy <= 0:
        return ""
    r = min(4.0, boy, gen / 2)
    return (f'<path d="M{x:.1f},{taban:.1f} V{taban - boy + r:.1f} q0,{-r:.1f} {r:.1f},{-r:.1f} '
            f'H{x + gen - r:.1f} q{r:.1f},0 {r:.1f},{r:.1f} V{taban:.1f} Z" fill="{renk}"/>')


def _yatay(x: float, y: float, uzunluk: float, kalinlik: float, renk: str) -> str:
    """Sol ucu duz, veri ucu 4 px yuvarlatilmis yatay cubuk."""
    if uzunluk <= 0:
        return ""
    r = min(4.0, uzunluk, kalinlik / 2)
    return (f'<path d="M{x:.1f},{y:.1f} H{x + uzunluk - r:.1f} q{r:.1f},0 {r:.1f},{r:.1f} '
            f'V{y + kalinlik - r:.1f} q0,{r:.1f} {-r:.1f},{r:.1f} H{x:.1f} Z" fill="{renk}"/>')


def _gosterge(ogeler: list[tuple[str, str]], y: float = 86) -> list[str]:
    out, x = [], float(SOL)
    for ad, renk in ogeler:
        out.append(f'<rect x="{x:.1f}" y="{y - 9}" width="10" height="10" rx="2" fill="{renk}"/>')
        out.append(_t(x + 16, y, ad, 12, MUTED))
        x += 16 + len(ad) * 6.6 + 24
    return out


def _yuzde_ekseni(x0: float, x1: float, taban: float, boy: float, tikler, tavan: float) -> list[str]:
    out = []
    for p in tikler:
        gy = taban - p / tavan * boy
        out.append(_cizgi(x0, gy, x1, gy, AXIS if p == 0 else GRID))
        out.append(_t(x0 - 8, gy + 4, f"%{p}", 11, MUTED, hiza="end"))
    return out


def _isi(oran: float) -> tuple[str, str]:
    """0-1 oranini tek tonlu olcege ve okunur metin rengine cevirir."""
    i = max(0, min(int(oran * len(ISI)), len(ISI) - 1))
    return ISI[i], "#ffffff" if i >= 4 else INK


def _kaydet(ad: str, h: int, baslik: str, alt: str, parcalar: list[str], notu: str = "") -> Path:
    govde = "\n  ".join(p for p in parcalar if p)
    if notu:
        govde += "\n  " + _t(SOL, h - 20, notu, 11.5, MUTED)
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {h}" width="{W}" height="{h}" font-family="{FONT}" role="img" aria-label="{html.escape(baslik)}">
  <rect x="0.5" y="0.5" width="{W - 1}" height="{h - 1}" rx="6" fill="#ffffff" stroke="{BORDER}"/>
  {_t(SOL, 36, baslik, 16, INK, 600)}
  {_t(SOL, 57, alt, 12.5, MUTED)}
  {govde}
</svg>
'''
    ET.fromstring(svg)  # bozuk XML uretilmesini engeller
    yol = OUT_DIR / ad
    yol.write_text(svg, encoding="utf-8", newline="\n")
    return yol


def _gruplu(gruplar: list[tuple[str, str, list[float]]], renkler: list[str], *, taban: float, boy: float,
            etiketli: set[int], std: list[list[float]] | None = None, x0: float = 72, x1: float = W - SOL,
            gen: float = 24) -> list[str]:
    """Gruplu sutun grafigi (0-1 oranlari, %0-%100 ekseni). etiketli: degeri yazilacak seri indeksleri."""
    out = _yuzde_ekseni(x0, x1, taban, boy, (0, 25, 50, 75, 100), 100)
    adim = (x1 - x0) / len(gruplar)
    aralik = 2 if len(etiketli) < len(renkler) else 20  # her sutun etiketliyse etiketler carpismasin
    for gi, (ad, alt, degerler) in enumerate(gruplar):
        cx = x0 + (gi + 0.5) * adim
        bas = cx - (len(degerler) * gen + (len(degerler) - 1) * aralik) / 2
        for si, v in enumerate(degerler):
            bx = bas + si * (gen + aralik)
            out.append(_sutun(bx, taban, gen, v * boy, renkler[si]))
            s = std[gi][si] if std else 0.0
            if s:
                out.append(_cizgi(bx + gen / 2, taban - min(1, v + s) * boy, bx + gen / 2, taban - (v - s) * boy, INK, 1.2))
            if si in etiketli:
                etiket = _t(bx + gen / 2, taban - min(1, v + s) * boy - 7, _yuzde(v), 11.5, INK, 600, "middle")
                # beyaz kontur, izgara cizgisinin rakamlarin icinden gecmesini onler
                out.append(etiket.replace("<text ", '<text stroke="#ffffff" stroke-width="4" paint-order="stroke" ', 1))
        out.append(_t(cx, taban + 20, ad, 12, INK, hiza="middle"))
        if alt:
            out.append(_t(cx, taban + 36, alt, 11, MUTED, hiza="middle"))
    return out


# ---------------------------------------------------------------- grafikler
def yanlis_alarm(kiyas: dict) -> Path:
    gruplar = []
    for k, ad in KUME_AD.items():
        d = kiyas[k]["asr"]
        gruplar.append((ad, f"{k} · {d['bert']['n_normal']} normal çağrı",
                        [d["bert"]["yanlis_alarm_orani"], d["keywords"]["yanlis_alarm_orani"]]))
    p = _gosterge([("Uyanık (BERT)", BLUE), ("Anahtar kelime", GRAY)])
    p += _gruplu(gruplar, [BLUE, GRAY], taban=310, boy=190, etiketli={0, 1})
    return _kaydet("01_bert_vs_regex.svg", 368, "Normal çağrılarda yanlış alarm oranı",
                   "Sarı veya Kırmızı karar verilen normal çağrıların payı, ASR metni. Düşük olan iyidir.", p)


def model_gelisimi(clf2: dict, clf3: dict, clf4: dict) -> Path:
    metrikler = [("recall_dolandirici", "Yakalama"), ("kirmizi_recall", "Kırmızı yakalama"), ("makro_f1", "Makro F1")]
    gruplar, std = [], []
    for k in ("test", "test_model"):
        for m, ad in metrikler:
            oz3, oz4 = clf3["ozet"][k]["asr"][m], clf4["ozet"][k]["asr"][m]
            gruplar.append((ad, k, [clf2[k]["asr"]["bert"][m], oz3["ort"], oz4["ort"]]))
            std.append([0.0, oz3["std"], oz4["std"]])
    p = _gosterge([("clf2: temiz metin", SIRALI[0]), ("clf3: ASR destekli", SIRALI[1]),
                   ("clf4: ASR + hedefli veri", SIRALI[2])])
    p += _gruplu(gruplar, SIRALI, taban=310, boy=190, etiketli={2}, std=std)
    return _kaydet("02_model_gelisimi.svg", 388, "Sınıflandırıcının sürümler arası gelişimi",
                   "Görülmemiş senaryo (test) ve görülmemiş üretici (test_model) kümeleri, ASR metni", p,
                   "clf3 ve clf4: 3 tohum ortalaması, dikey çizgi ±1 standart sapma. clf2: tek eğitim.")


def yarim_agiz(dilim: dict) -> Path:
    gruplar = []
    for k in ("test", "test_model"):
        d = dilim["yarim_agiz"][k]["asr"]
        for m, ad in (("recall_dolandirici", "Yakalama"), ("kirmizi_recall", "Kırmızı yakalama")):
            gruplar.append((ad, k, [d["acik_cevap"]["bert"][m], d["yarim_agiz"]["bert"][m]]))
    p = _gosterge([("Açık cevap", SIRALI[2]), ("Kaçamak cevap", SIRALI[0])])
    p += _gruplu(gruplar, [SIRALI[2], SIRALI[0]], taban=310, boy=190, etiketli={0, 1})
    n = [dilim["yarim_agiz"][k]["asr"]["yarim_agiz"]["n_dolandirici"] for k in ("test", "test_model")]
    return _kaydet("03_yarim_agiz.svg", 388, "Kaçamak cevaplarda başarım",
                   "Kullanıcı olayı eksik anlattığında Uyanık'ın yakalama oranları, ASR metni", p,
                   f"Kaçamak cevap dilimi küçüktür: test {n[0]}, test_model {n[1]} dolandırıcılık kaydı.")


def ses_wer(ses: dict) -> Path:
    x0, x1, taban, boy, tavan = 72, W - SOL, 272, 170, 15
    p = _yuzde_ekseni(x0, x1, taban, boy, (0, 5, 10, 15), tavan)
    dilimler = list(ses["wer_uzunluk_dilimi"].items())
    adim = (x1 - x0) / len(dilimler)
    for i, (ad, d) in enumerate(dilimler):
        cx, b = x0 + (i + 0.5) * adim, d["ort"] * 100 / tavan * boy
        p.append(_sutun(cx - 12, taban, 24, b, BLUE))
        p.append(_t(cx, taban - b - 7, _yuzde(d["ort"], 2), 11.5, INK, 600, "middle"))
        p.append(_t(cx, taban + 20, ad.replace("sn+", " sn ve üzeri").replace("sn", " sn").replace("  ", " "),
                    12, INK, hiza="middle"))
        p.append(_t(cx, taban + 36, f"{d['n']} kayıt", 11, MUTED, hiza="middle"))
    return _kaydet("04_ses_wer_analizi.svg", 330, "Kayıt süresine göre kelime hata oranı (WER)",
                   f"seda-v0.2, telefon kanalından geçirilmiş {ses['n_toplam']} sentetik kayıt. Düşük olan iyidir.", p)


def onnx_kiyas(fp32: dict, int8: dict) -> Path:
    secim = [("test", "temiz", "makro_f1", "Makro F1"), ("test", "temiz", "kirmizi_recall", "Kırmızı yakalama"),
             ("test", "asr", "makro_f1", "Makro F1"), ("test_model", "asr", "recall_dolandirici", "Yakalama")]
    gruplar = [(ad, f"{k} · {'ASR' if g == 'asr' else 'temiz metin'}", [fp32[k][g]["bert"][m], int8[k][g]["bert"][m]])
               for k, g, m, ad in secim]
    p = _gosterge([("fp32 (seçilen)", BLUE), ("int8", GRAY)])
    p += _gruplu(gruplar, [BLUE, GRAY], taban=310, boy=190, etiketli={0, 1})
    return _kaydet("05_onnx_fp32_vs_int8.svg", 368, "ONNX biçimine göre başarım",
                   "int8 nicemleme modeli küçültür, ancak başarımı düşürür", p)


def karisiklik_matrisi(kiyas: dict) -> Path:
    d0 = kiyas["test"]["asr"]
    hg, hb, ara = 88, 70, 2
    p: list[str] = []
    for x0, baslik, d in ((SOL + 92, "Uyanık (BERT)", d0["bert"]), (SOL + 92 + 3 * hg + 68, "Anahtar kelime", d0["keywords"])):
        ort = x0 + (3 * hg + 2 * ara) / 2
        p.append(_t(ort, 94, baslik, 13.5, INK, 600, "middle"))
        for ci, ad in enumerate(("Kırmızı", "Sarı", "Yeşil")):
            p.append(_t(x0 + ci * (hg + ara) + hg / 2, 120, ad, 12, MUTED, hiza="middle"))
        for ri, (dag, n) in enumerate(((d["karar_dagilimi_dolandirici"], d["n_dolandirici"]),
                                       (d["karar_dagilimi_normal"], d["n_normal"]))):
            for ci, karar in enumerate(("kirmizi", "sari", "yesil")):
                v = dag.get(karar, 0)
                zemin, yazi = _isi(v / n)
                bx, by = x0 + ci * (hg + ara), 130 + ri * (hb + ara)
                p.append(f'<rect x="{bx}" y="{by}" width="{hg}" height="{hb}" fill="{zemin}"/>')
                p.append(_t(bx + hg / 2, by + 34, v, 19, yazi, 600, "middle"))
                p.append(_t(bx + hg / 2, by + 53, _yuzde(v / n), 11.5, yazi, hiza="middle"))
        p.append(_t(ort, 298, f"Yakalama {_yuzde(d['recall_dolandirici'])}   ·   "
                              f"Yanlış alarm {_yuzde(d['yanlis_alarm_orani'])}", 12.5, INK, hiza="middle"))
    for ri, (ad, n) in enumerate((("Dolandırıcılık", d0["bert"]["n_dolandirici"]), ("Normal", d0["bert"]["n_normal"]))):
        y = 130 + ri * (hb + ara) + hb / 2
        p.append(_t(SOL, y, ad, 12.5, INK, 600))
        p.append(_t(SOL, y + 17, f"{n} çağrı", 11.5, MUTED))
    return _kaydet("06_karisiklik_matrisi.svg", 348, "Karışıklık matrisi",
                   f"Görülmemiş senaryo kümesi (test, {d0['bert']['n']} kayıt, ASR). Satır: gerçek sınıf, sütun: verilen karar.",
                   p, "Yüzdeler ve renk koyuluğu satır içindeki paydır. Kırmızı ve Sarı kararların ikisi de uyarı sayılır.")


def sinyal_matrisi(kiyas: dict) -> Path:
    sinyaller = [("resmi_kimlik_iddiasi", "Resmî kimlik iddiası"), ("para_altin_talebi", "Para veya altın talebi"),
                 ("tehdit_aciliyet", "Tehdit ve aciliyet"), ("sifre_bilgi_talebi", "Şifre veya bilgi talebi"),
                 ("gizlilik_telkini", "Gizlilik telkini"), ("kurye_teslim", "Kurye ile teslim")]
    x0, hg, hb, ara = 236, 188, 36, 2
    p = []
    for ci, (k, ad) in enumerate(KUME_AD.items()):
        p.append(_t(x0 + ci * (hg + ara) + hg / 2, 92, ad, 12.5, INK, 600, "middle"))
        p.append(_t(x0 + ci * (hg + ara) + hg / 2, 108, k, 11, MUTED, hiza="middle"))
    for ri, (s, ad) in enumerate(sinyaller):
        y = 118 + ri * (hb + ara)
        p.append(_t(SOL, y + 23, ad, 12.5))
        for ci, k in enumerate(KUME_AD):
            d, bx = kiyas[k]["asr"]["bert"]["sinyal"][s], x0 + ci * (hg + ara)
            zemin, yazi = _isi((d["f1"] - 0.5) / 0.4) if d["destek"] else ("#f7f7f7", MUTED)
            p.append(f'<rect x="{bx}" y="{y}" width="{hg}" height="{hb}" fill="{zemin}"/>')
            p.append(_t(bx + hg / 2, y + 23, _tr(d["f1"], 2) if d["destek"] else "örnek yok",
                        13 if d["destek"] else 11.5, yazi, 600 if d["destek"] else 400, "middle"))
    return _kaydet("07_sinyal_isi_haritasi.svg", 384, "Sinyal bazında F1 skoru",
                   "Uyanık'ın altı dolandırıcılık sinyalini tanıma başarısı, ASR metni", p,
                   "Renk ölçeği 0,50 ile 0,90 arasındadır, koyu olan iyidir. “Örnek yok”: o kümede bu sinyali taşıyan kayıt bulunmuyor.")


def cihaz_bellek(cihaz: dict) -> Path:
    o = cihaz["olcumler"]
    asamalar = [("Boşta", o["bosta_pss_mb"]), ("Konuşma tanıma etkin", o["asr_aktif_pss_mb"]),
                ("Sınıflandırıcı etkin", o["clf4_aktif_pss_mb"]),
                ("Modeller boşaltıldıktan sonra", o["bellek_serbest_birakma_sonrasi_pss_mb"])]
    x0, gen, tavan = 236, 500, 350
    p = [_cizgi(x0, 78, x0, 78 + len(asamalar) * 36, AXIS)]
    for i, (ad, mb) in enumerate(asamalar):
        y = 86 + i * 36
        p += [_t(SOL, y + 14, ad, 12.5), _yatay(x0, y, mb / tavan * gen, 20, BLUE),
              _t(x0 + mb / tavan * gen + 8, y + 14, f"{_tr(mb)} MB", 12, INK, 600)]
    return _kaydet("08_cihaz_bellek.svg", 266, "Fiziksel cihazda bellek kullanımı (PSS)",
                   "Samsung Galaxy Tab A8 (SM-X207), Android 14, ARM64", p,
                   f"Uçtan uca akışta ölçülen tepe RSS: {_tr(o['tepe_rss_mb'])} MB. RSS paylaşılan sayfaları da içerir.")


def pazar_hunisi(v: dict) -> Path:
    n0 = v["nufus_65_ustu"] / 1e6
    n1 = n0 * v["pay_65_74"]
    n2 = n1 * v["pay_internet_65_74"]
    n3 = n2 * v["pay_android"]
    adimlar = [("65 yaş üstü nüfus", "TAM", n0), ("65-74 yaş grubu", f"× {_yuzde(v['pay_65_74'])}", n1),
               ("İnternet kullanan", f"× {_yuzde(v['pay_internet_65_74'])}", n2),
               ("Android kullanan", f"× {_yuzde(v['pay_android'])}  (SAM)", n3)]
    x0, gen = 236, 480
    p = [_cizgi(x0, 78, x0, 78 + len(adimlar) * 44, AXIS)]
    for i, (ad, alt, n) in enumerate(adimlar):
        y = 90 + i * 44
        p += [_t(SOL, y + 7, ad, 12.5), _t(SOL, y + 23, alt, 11, MUTED), _yatay(x0, y, n / n0 * gen, 20, BLUE),
              _t(x0 + n / n0 * gen + 8, y + 14, f"{_tr(n, 2)} milyon", 12, INK, 600)]
    return _kaydet("09_pazar_buyuklugu.svg", 300, "Ulaşılabilir pazarın hesaplanması",
                   "Türkiye, kişi sayısı. Her adım bir öncekinin verilen oranıdır.", p,
                   "Android payı genel nüfus verisidir; yaş grubuna göre farklı olabilir. Kaynaklar: TÜİK, StatCounter.")


def _yukle(yol: Path) -> dict:
    return json.loads(yol.read_text(encoding="utf-8"))


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--tag", default="clf4", help="ana model etiketi (clf3 veya clf4)")
    tag = ap.parse_args().tag

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    fp32 = _yukle(SONUC_DIR / f"{tag}_onnx_fp32_kiyas.json")
    for yol in (
        yanlis_alarm(fp32),
        model_gelisimi(_yukle(SONUC_DIR / "clf2_kiyas.json"), _yukle(SONUC_DIR / "clf3_multiseed.json"),
                       _yukle(SONUC_DIR / "clf4_multiseed.json")),
        yarim_agiz(_yukle(SONUC_DIR / f"{tag}_dilim.json")),
        ses_wer(_yukle(SONUC_DIR / "ses_ozet.json")),
        onnx_kiyas(fp32, _yukle(SONUC_DIR / f"{tag}_onnx_int8_kiyas.json")),
        karisiklik_matrisi(fp32),
        sinyal_matrisi(fp32),
        cihaz_bellek(_yukle(CIHAZ_DIR / "samsung_SM-X207.json")),
        pazar_hunisi(_yukle(Path("docs/pazar_verileri.json"))),
    ):
        print("olusturuldu:", yol.as_posix())
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
