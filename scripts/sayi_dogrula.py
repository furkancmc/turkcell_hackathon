"""Belgelerdeki ondalik sayilari ve yuzdeleri eval/sonuc/*.json ve eval/cihaz_olcum/*.json ile karsilastirir.

  python scripts/sayi_dogrula.py            # docs/SAYI_DOGRULAMA.md dosyasini uretir
  python scripts/sayi_dogrula.py --check    # JSON kaynagi bulunamayan metrik varsa 1 ile cikar

Desen, gorev tanimindaki grep ile aynidir: [0-9]+[,.][0-9]+ | %[0-9]+
Durumlar:
  uretildi      -> <!-- METRIK --> blogu icinde; scripts/metrik_tablolari.py JSON'dan yazar
  dogru         -> metrik_tablolari.KILIT_YOLLAR'daki adlandirilmis bir JSON degeriyle eslesti
  BELIRSIZ      -> yalnizca tesadufi bir JSON yapragiyla eslesti; kaynak KILIT_YOLLAR'a eklenmeli (--check basarisiz)
  metrik degil  -> surum, tarih, URL, dosya adi, parametre ya da asagidaki ISTISNALAR listesinde gerekcesiyle
  ESLESMEDI     -> elle incelenmeli (--check basarisiz olur)
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import metrik_tablolari as mt  # noqa: E402

KOK = mt.KOK
BELGELER = [KOK / "README.md", KOK / "docs" / "BASVURU_TASLAGI.md", KOK / "docs" / "SUNUM_VE_VIDEO_SENARYOSU.md",
            KOK / "android" / "README.md", KOK / "docs" / "basvuru_metinleri.md", KOK / "docs" / "ANDROID_VE_CIHAZ_DOGRULAMA.md",
            KOK / "ROADMAP.md", KOK / "README_pipeline.md", KOK / "eval" / "cihaz_olcum" / "README.md"]
CIKTI = KOK / "docs" / "SAYI_DOGRULAMA.md"
SAYI = re.compile(r"%[0-9]+(?:[,.][0-9]+)?|[0-9]+[,.][0-9]+")

# Metrik olmayan ya da JSON disi kaynagi olan sayilar: (belgedeki metin parcasi, gerekce)
ISTISNALAR = [
    ("Python 3.11", "surum"),
    ("Android-10%2B", "rozet URL'si"),
    ("v1.0-clf4", "surum etiketi"),
    ("v1.0--clf4", "surum etiketi"),
    ("seda-v0.2", "model adi"),
    ("seda-v0.1", "model adi"),
    ("Apache-2.0", "lisans adi"),
    ("CC-BY-SA-4.0", "lisans adi"),
    ("2.0.3", "sherpa-onnx surumu"),
    ("%100 çevrimdışı", "tasarim ozelligi (internetsiz calisma), olcum degil"),
    ("sabit 0,5 eşik", "esik parametresi"),
    ("0,7", "TTS ses tepe normalizasyon parametresi"),
    ("2026–2027", "yarisma donemi"),
    ("gemma-4-31b", "model adi"),
    ("qwen3.8", "model adi"),
    ("deepseek-v4.1", "model adi"),
    ("3,5 M TL", "yarisma odul havuzu (yarisma duyurusu)"),
    ("1.22.0", "onnxruntime-android surumu"),
    ("Faz 2.1", "gelistirme fazi numarasi"),
    ("Faz 2.2", "gelistirme fazi numarasi"),
    ("phase-2.2", "dokumantasyon dizin adi"),
    ("Faz 3.1", "gelistirme fazi numarasi"),
    ("phase-3.1", "dokumantasyon dizin adi"),
    ("V4.1", "uygulama surum etiketi"),
    ("4.1", "uygulama surum etiketi"),
    # Pazar verileri ve hedefler: docs/PAZAR_VE_REKABET.md
    ("63.021", "EGM verisi, Çalışkan 2025"),
    ("11.048", "EGM verisi, Çalışkan 2025"),
    ("20.166", "EGM verisi, Çalışkan 2025"),
    ("%82,5", "EGM verisi, Çalışkan 2025"),
    ("5.844", "EGM verisi, Çalışkan 2025"),
    ("9,58 milyon", "TÜİK 2025"),
    ("%20,5", "TÜİK 2025"),
    ("%62,1", "TÜİK 2025 (100 - 37,9)"),
    ("%62,9", "TÜİK 2025"),
    ("%53,2", "TÜİK BT Kullanım"),
    ("%76,8", "StatCounter Ekim 2026"),
    ("2,5 milyon", "türetilmiş: docs/pazar_verileri.json"),
    ("SAM'in %1", "ilk yıl hedefi, varsayım"),
    ("25.000", "ilk yıl abone hedefi, varsayım"),
    ("10.000 abone", "gelir senaryosu"),
    ("50.000 abone", "gelir senaryosu"),
    ("5,9 milyon TL", "türetilmiş: 10.000 × 49 × 12"),
    ("14,7 milyon TL", "türetilmiş: 25.000 × 49 × 12"),
    ("29,4 milyon TL", "türetilmiş: 50.000 × 49 × 12"),
    ("en az %85", "pilot hedefi"),
    ("en fazla %10", "pilot hedefi"),
    ("en az %60", "pilot hedefi"),
    ("en az %80", "pilot hedefi"),
    ("en az %70", "pilot hedefi"),
    ("ONNX Runtime 1.22", "surum"),
    ("yakalama ≥%85", "pilot hedefi"),
    ("yanlış alarm ≤%10", "pilot hedefi"),
    ("yanıt ≥%60", "pilot hedefi"),
    ("kullanım ≥%80", "pilot hedefi"),
    ("devam ≥%70", "pilot hedefi"),
    ("0.20", "komut satiri parametresi"),
    ("2,5 GB", "cihaz kullanilabilir RAM sinifi"),
    ("%100 / %150 / %200", "erisilebilirlik yazi tipi olcekleri"),
    ("100%` / `150%` / `200%", "erisilebilirlik yazi tipi olcekleri"),
]


def json_yapraklari() -> list[tuple[str, float]]:
    out = []

    def gez(d, yol):
        if isinstance(d, dict):
            for k, v in d.items():
                gez(v, f"{yol}.{k}" if yol else k)
        elif isinstance(d, list):
            for i, v in enumerate(d):
                gez(v, f"{yol}[{i}]")
        elif isinstance(d, (int, float)) and not isinstance(d, bool):
            out.append((yol, float(d)))

    # Oncelik: uretimdeki clf4 olcumleri once aranir; eski modeller (clf3, clf2) en son.
    oncelik = ["clf4_onnx_olcum", "clf4_onnx_fp32_kiyas", "clf4_multiseed", "clf4_dilim", "test_yeni_senaryo",
               "serbest_anlatim", "android_apk", "ses_ozet", "clf4_onnx_int8_kiyas", "clf4_kiyas", "ses_raporu",
               "clf3_multiseed", "clf3_onnx_fp32_kiyas", "clf3_onnx_int8_kiyas", "clf3_kiyas", "clf3_dilim", "clf2_kiyas"]
    dosyalar = sorted(mt.SONUC.glob("*.json"), key=lambda p: (oncelik.index(p.stem) if p.stem in oncelik else 99, p.name))
    for p in dosyalar:
        gez(json.loads(p.read_text(encoding="utf-8")), p.name + ":")
    gez(json.loads(mt.CIHAZ.read_text(encoding="utf-8")), mt.CIHAZ.name + ":")
    # guven araligi sinirlari ve tohum bazli ara degerler yalnizca son care olarak kullanilir
    return sorted(out, key=lambda yx: ("ci95" in yx[0] or ".tohumlar." in yx[0]))


def _esit(x: float, hedef: Decimal, basamak: int, olcekler) -> bool:
    q = Decimal(1).scaleb(-basamak)
    return any((Decimal(str(x)) * o).quantize(q, rounding=ROUND_HALF_UP) == hedef for o in olcekler)


def eslestir(token: str, kilitler, yapraklar) -> tuple[str, str]:
    """Once yalnizca adlandirilmis kilit sayilarla eslestirir (durum 'dogru').
    Kilitte yoksa ama bir JSON yapragiyla tesadufen ayni degerdeyse 'BELIRSIZ' (kaynak acikca tanimlanmali)."""
    yuzde = token.startswith("%")
    govde = token.lstrip("%").replace(",", ".")
    hedef = Decimal(govde)
    basamak = -hedef.as_tuple().exponent if "." in govde else 0
    olcekler = (100,) if yuzde else (1, 100)
    adaylar = [f"{ad} = {kaynak}" for ad, x, kaynak in kilitler if _esit(x, hedef, basamak, olcekler)]
    if adaylar:  # ayni degerde birden cok kilit varsa hepsi listelenir; baglama uyan secilir
        return "dogru", "<br>".join(adaylar)
    for yol, x in yapraklar:
        if _esit(x, hedef, basamak, olcekler):
            return "BELIRSIZ", f"aday: {yol}"
    return "ESLESMEDI", ""


def tara():
    k = mt.kaynaklar()
    kilitler = mt.kilit_kaynaklari(k)
    yapraklar = json_yapraklari()
    satirlar = []
    for belge in BELGELER:
        metin = belge.read_text(encoding="utf-8")
        blok_ici = False
        for no, satir in enumerate(metin.splitlines(), 1):
            if satir.startswith("<!-- METRIK:"):
                blok_ici = True
            elif satir.startswith("<!-- /METRIK"):
                blok_ici = False
            for m in SAYI.finditer(satir):
                tok = m.group(0)
                bas, son = max(0, m.start() - 25), m.end() + 25
                baglam = satir[bas:son]
                kaynak, durum = "", ""
                if blok_ici:
                    durum, kaynak = "uretildi", "scripts/metrik_tablolari.py"
                elif satir.lstrip().startswith("#") and m.start() < satir.index(" ") + 8:
                    durum, kaynak = "metrik degil", "bolum basligi numarasi"
                elif "http" in satir[max(0, m.start() - 60):m.start()] or re.search(r"\]\([^)]*$", satir[:m.start()]):
                    durum, kaynak = "metrik degil", "URL/baglanti"
                else:
                    ist = next((g for parca, g in ISTISNALAR if parca in satir[max(0, m.start() - 20):m.end() + 20]
                                and tok.lstrip("%").replace(",", ".") in parca.replace(",", ".")), None)
                    if ist:
                        durum, kaynak = "metrik degil", ist
                    else:
                        durum, kaynak = eslestir(tok, kilitler, yapraklar)
                satirlar.append((tok, f"{belge.relative_to(KOK).as_posix()}:{no}", kaynak, durum,
                                 baglam.replace("|", "\\|").replace("`", "")))
    return satirlar


def yaz(satirlar) -> str:
    say = {}
    for s in satirlar:
        say[s[3]] = say.get(s[3], 0) + 1
    out = ["# Sayı Doğrulama Tablosu", "",
           "> Bu dosya `python scripts/sayi_dogrula.py` ile **otomatik üretilir**; elle düzenlemeyin.",
           "> Belgelerdeki her ondalık sayı ve yüzde `eval/sonuc/*.json` değerleriyle (gösterilen hassasiyette, "
           "yarım yukarı yuvarlamayla) karşılaştırılır. *uretildi*: tablo betikle JSON'dan yazıldı; "
           "*dogru*: eşleşen JSON yolu verildi; *metrik degil*: sürüm, URL, parametre vb.", "",
           "**Özet:** " + ", ".join(f"{k}: {v}" for k, v in sorted(say.items())), "",
           "| Sayı | Konum | Kaynak | Durum | Bağlam |", "|---|---|---|---|---|"]
    out += [f"| {t} | {konum} | {kaynak} | {durum} | …{b}… |" for t, konum, kaynak, durum, b in satirlar]
    return "\n".join(out) + "\n"


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--check", action="store_true")
    a = ap.parse_args(argv)
    satirlar = tara()
    eslesmeyen = [s for s in satirlar if s[3] in ("ESLESMEDI", "BELIRSIZ")]
    if a.check:
        for s in eslesmeyen:
            print(s[3] + ":", s[0], s[1], s[4])
        return 1 if eslesmeyen else 0
    CIKTI.write_text(yaz(satirlar), encoding="utf-8", newline="\n")
    print(f"{CIKTI.relative_to(KOK).as_posix()} yazildi: {len(satirlar)} sayi, {len(eslesmeyen)} eslesmedi")
    for s in eslesmeyen:
        print(f"  {s[3]}:", s[0], s[1], s[4], s[2])
    return 0


if __name__ == "__main__":
    sys.exit(main())
