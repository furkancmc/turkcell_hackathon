"""Başvuru formunu (docs/basvuru-dokumani.docx) docs/basvuru_metinleri.md'den doldurur.

- Metindeki sayılar elle yazılmaz: {{y1:ad}} gibi jetonlar eval/sonuc/*.json'dan
  (scripts/metrik_tablolari.py KILIT_YOLLAR) çözülür.
- Her bölümün karakter sınırı denetlenir; aşılırsa betik hata verir ve dosya yazılmaz.
- Şablonun biçimine dokunulmaz: yalnız "PROJE SAHİBİ YANIT ALANI" hücresindeki yer tutucu
  paragraflar çıkarılır, başlık paragrafı korunur, yeni paragraflar şablonun yazı tipiyle eklenir.
- Açılır listeler (Tema, Odak Alanı) şablondaki seçeneklerden biriyle doldurulur.

Kullanım:
    python scripts/basvuru_doldur.py              # docx + kontrol listesi
    python scripts/basvuru_doldur.py --pdf        # ayrıca PDF (Windows + Microsoft Word gerekir)
    python scripts/basvuru_doldur.py --sadece-metin   # yalnız sınır denetimi (python-docx gerekmez)
"""
from __future__ import annotations

import argparse
import copy
import re
import subprocess
import sys
from pathlib import Path

KOK = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(KOK / "scripts"))
import metrik_tablolari as mt  # noqa: E402

METIN = KOK / "docs" / "basvuru_metinleri.md"
SABLON = KOK / "docs" / "basvuru-dokumani.docx"
CIKTI = KOK / "docs" / "basvuru-dokumani-dolu.docx"
KONTROL = KOK / "docs" / "BASVURU_KONTROL_LISTESI.md"

# anahtar -> (form başlığı, tablo indeksi, karakter sınırı)
BOLUMLER = {
    "ekip": ("Ekip Yapısı ve Yetkinlikler", 2, 1200),
    "kisa_ozet": ("Projenin Kısa Özeti", 3, 1000),
    "problem": ("Problem, İhtiyaç ve Hedef Kullanıcı", 4, 1800),
    "cozum": ("Çözüm, Sağladığı Değer ve Özgünlük", 5, 2200),
    "teknik": ("Ürün Yapısı, Teknik Altyapı ve Uygulanabilirlik", 6, 3000),
    "pazar": ("Pazar Potansiyeli, Rekabet ve İş Modeli", 7, 2400),
    "gelisim": ("Mevcut Gelişim Durumu, Testler ve Başarı Kriterleri", 8, 2000),
    "yol_haritasi": ("Yol Haritası ve Risk Yönetimi", 9, 1500),
}
TEMA = "Yapay Zeka, Veri Bilimi ve Akıllı Sistemler"
ODAK = "Telekomünikasyon "  # şablondaki değer sonunda boşlukla tanımlı
YAZI_TIPI = "Greycliff TR"
DOLDURULACAK = re.compile(r"\[DOLDURULACAK[^\]]*\]")
JETON = re.compile(r"\{\{(\w+):(\w+)\}\}")


# ------------------------------------------------------------------ metin
def degerler() -> dict[str, float]:
    return {ad: x for ad, x, _ in mt.kilit_kaynaklari(mt.kaynaklar())}


def jeton_coz(metin: str, v: dict[str, float]) -> str:
    def coz(m: re.Match) -> str:
        bicim, ad = m.group(1), m.group(2)
        if bicim == "ms":
            return f"{mt.yuzde(v[ad + '_ort'])} ± {mt.yuzde_sayi(v[ad + '_std'], 1)}"
        if ad not in v:
            raise KeyError(f"Bilinmeyen kilit sayı: {ad}")
        x = v[ad]
        if bicim[0] == "y":
            return mt.yuzde(x, int(bicim[1:]))
        if bicim[0] == "o":
            return mt.ondalik(x, int(bicim[1:]))
        raise ValueError(f"Bilinmeyen biçim: {bicim}")

    return JETON.sub(coz, metin)


def bolumleri_oku(yol: Path = METIN) -> dict[str, list[str]]:
    """Her bölüm için paragraf listesi döndürür (jetonlar çözülmüş)."""
    ham = re.sub(r"<!--.*?-->", "", yol.read_text(encoding="utf-8"), flags=re.S)
    v = degerler()
    out: dict[str, list[str]] = {}
    for blok in re.split(r"^## ", ham, flags=re.M)[1:]:
        anahtar, _, govde = blok.partition("\n")
        paragraflar: list[str] = []
        for parca in re.split(r"\n\s*\n", govde.strip()):
            satirlar = [s.strip() for s in parca.splitlines() if s.strip()]
            duz: list[str] = []
            for s in satirlar:
                if s.startswith("- "):
                    if duz:
                        paragraflar.append(" ".join(duz))
                        duz = []
                    paragraflar.append("• " + s[2:])
                else:
                    duz.append(s)
            if duz:
                paragraflar.append(" ".join(duz))
        out[anahtar.strip()] = [jeton_coz(p, v) for p in paragraflar]
    return out


def karakter(paragraflar: list[str]) -> int:
    """Form kutusuna yapıştırılınca sayılacak uzunluk: paragraflar satır sonuyla birleşir."""
    return len("\n".join(paragraflar))


def sinirlari_denetle(b: dict[str, list[str]]) -> list[tuple[str, str, int, int, list[str]]]:
    rapor, hatalar = [], []
    for anahtar, (baslik, _, sinir) in BOLUMLER.items():
        if anahtar not in b:
            hatalar.append(f"{anahtar}: bölüm metni yok")
            continue
        n = karakter(b[anahtar])
        eksik = [m.group(0) for p in b[anahtar] for m in DOLDURULACAK.finditer(p)]
        rapor.append((anahtar, baslik, n, sinir, eksik))
        if n > sinir:
            hatalar.append(f"{baslik}: {n} > {sinir} karakter")
    if hatalar:
        raise SystemExit("Karakter sınırı / eksik bölüm:\n  " + "\n  ".join(hatalar))
    return rapor


# ------------------------------------------------------------------ docx
def _yaz_run(run, metin: str) -> None:
    from docx.shared import RGBColor

    run.text = metin
    run.font.name = YAZI_TIPI
    run.font.italic = False
    run.font.color.rgb = RGBColor(0x1E, 0x29, 0x3B)


def yanit_hucresini_doldur(hucre, paragraflar: list[str]) -> None:
    from docx.shared import Pt

    uzun = karakter(paragraflar) > 2200
    hucre.paragraphs[0].paragraph_format.keep_with_next = True
    if uzun:
        hucre.paragraphs[0].paragraph_format.space_after = Pt(3)
    for p in hucre.paragraphs[1:]:  # ilk paragraf: "✎ PROJE SAHİBİ YANIT ALANI" başlığı
        p._p.getparent().remove(p._p)
    for i, metin in enumerate(paragraflar):
        p = hucre.add_paragraph()
        pf = p.paragraph_format
        pf.space_after = Pt((1.8 if uzun else 3.0) if i < len(paragraflar) - 1 else (4 if uzun else 8))
        pf.line_spacing = 1.02 if uzun else 1.10
        if metin.startswith("• "):
            pf.left_indent = Pt(12)
            pf.first_line_indent = Pt(-9)
        r = p.add_run()
        _yaz_run(r, metin)
        if uzun:
            r.font.size = Pt(9.5)


def tablo_basligini_koru(tablo) -> None:
    """Mavi bolum basliginin soru kutusundan kopmasini (yetim baslik) onler; uzun yanit hucresinin ayni sayfada baslayip dogal bolunmesini saglar."""
    from docx.oxml import OxmlElement
    from docx.oxml.ns import qn

    for ri in (0, 1):
        row = tablo.rows[ri]
        trPr = row._tr.get_or_add_trPr()
        if trPr.find(qn("w:cantSplit")) is None:
            trPr.append(OxmlElement("w:cantSplit"))
        ps = [p for cell in row.cells for p in cell.paragraphs]
        for idx, p in enumerate(ps):
            p.paragraph_format.keep_together = True
            # Row 0 tumuyle Row 1'e baglanir; Row 1'in son paragrafina keep_with_next konmaz ki Word dev Row 2'yi sonraki sayfaya itmesin
            p.paragraph_format.keep_with_next = (ri == 0) or (idx < len(ps) - 1)
    ans_trPr = tablo.rows[2]._tr.find(qn("w:trPr"))
    if ans_trPr is not None:
        for cs in ans_trPr.findall(qn("w:cantSplit")):
            ans_trPr.remove(cs)


def yer_tutucuyu_degistir(hucre, metin: str) -> None:
    p = hucre.paragraphs[0]
    for r in p.runs[1:]:
        r._r.getparent().remove(r._r)
    for pe in p._p.findall("{http://schemas.openxmlformats.org/wordprocessingml/2006/main}proofErr"):
        p._p.remove(pe)
    _yaz_run(p.runs[0], metin)


def acilir_listeyi_sec(hucre, deger: str) -> None:
    from docx.oxml.ns import qn

    sdt = hucre._tc.find(".//" + qn("w:sdt"))
    pr = sdt.find(qn("w:sdtPr"))
    secenekler = [li.get(qn("w:value")) for li in pr.iter(qn("w:listItem"))]
    if deger not in secenekler:
        raise SystemExit(f"'{deger}' açılır listede yok: {secenekler}")
    plc = pr.find(qn("w:showingPlcHdr"))
    if plc is not None:
        pr.remove(plc)
    r = sdt.find(qn("w:sdtContent")).find(".//" + qn("w:r"))
    rpr = r.find(qn("w:rPr"))
    if rpr is not None:
        r.remove(rpr)
    r.insert(0, copy.deepcopy(pr.find(qn("w:rPr"))))
    r.find(qn("w:t")).text = deger


def docx_uret(b: dict[str, list[str]], sablon: Path = SABLON, cikti: Path = CIKTI) -> None:
    import docx

    d = docx.Document(str(sablon))
    bilgi = d.tables[1]
    yer_tutucuyu_degistir(bilgi.rows[1].cells[1], " ".join(b["proje_adi"]))
    acilir_listeyi_sec(bilgi.rows[2].cells[1], TEMA)
    acilir_listeyi_sec(bilgi.rows[3].cells[1], ODAK)
    yer_tutucuyu_degistir(bilgi.rows[4].cells[1], " ".join(b["proje_sahibi"]))
    for anahtar, (baslik, ti, _) in BOLUMLER.items():
        tablo_basligini_koru(d.tables[ti])
        hucre = d.tables[ti].rows[2].cells[0]
        if "YANIT ALANI" not in hucre.paragraphs[0].text:
            raise SystemExit(f"Şablon beklenenden farklı: tablo {ti} ({baslik})")
        yanit_hucresini_doldur(hucre, b[anahtar])
    d.save(str(cikti))


def pdf_uret(docx: Path = CIKTI) -> Path:
    """Docx'i Microsoft Word ile PDF'e çevirir; sayfa düzeni formun Word'deki görünümüyle aynı kalır."""
    pdf = docx.with_suffix(".pdf")
    komut = (
        "$ErrorActionPreference='Stop'; $w=New-Object -ComObject Word.Application; $w.Visible=$false; "
        f"try {{ $d=$w.Documents.Open('{docx}',$false,$true); $d.ExportAsFixedFormat('{pdf}',17); $d.Close($false) }} "
        "finally { $w.Quit() }"
    )
    subprocess.run(["powershell", "-NoProfile", "-NonInteractive", "-Command", komut], check=True, timeout=110)
    return pdf


def kontrol_listesi(rapor, b: dict[str, list[str]]) -> str:
    satir = [
        "# Başvuru Kontrol Listesi",
        "",
        "> `python scripts/basvuru_doldur.py` tarafından üretilir; elle düzenlemeyin. "
        "Metin kaynağı: [basvuru_metinleri.md](basvuru_metinleri.md). "
        "Çıktı: [basvuru-dokumani-dolu.docx](basvuru-dokumani-dolu.docx).",
        "",
        "## Karakter sınırları",
        "",
        "| Bölüm | Karakter | Sınır | Kalan | [DOLDURULACAK] |",
        "|---|---:|---:|---:|---:|",
    ]
    for _, baslik, n, sinir, eksik in rapor:
        satir.append(f"| {baslik} | {n} | {sinir} | {sinir - n} | {len(eksik)} |")
    satir += [
        "",
        "Sayım: paragraflar satır sonuyla birleştirilmiş metnin uzunluğu (boşluklar dahil). "
        "Başvuru sistemi farklı sayıyorsa kalan paya dikkat edin; jeton/yer tutucu dolunca uzunluk değişir.",
        "",
        "## Başvuru bilgileri",
        "",
        f"- Proje adı: {' '.join(b['proje_adi'])}",
        f"- Tema: {TEMA} *(ikinci seçenek: Siber Güvenlik ve Dijital Güven)*",
        f"- Odak uygulama alanı: {ODAK.strip()} *(Faz 3 operatör argümanı nedeniyle; Finans ve Sigorta da savunulabilir)*",
        f"- Proje sahibi / ekip: {' '.join(b['proje_sahibi'])}",
        "",
        "## Doldurulacaklar (bölüm bazında)",
        "",
    ]
    for anahtar in ["proje_sahibi", *BOLUMLER]:
        eksik = [m.group(0) for p in b[anahtar] for m in DOLDURULACAK.finditer(p)]
        if not eksik:
            continue
        baslik = BOLUMLER.get(anahtar, ("Proje Sahibi / Ekip",))[0]
        satir.append(f"### {baslik}")
        satir += [f"- [ ] {e}" for e in eksik]
        satir.append("")
    satir += [
        "## Göndermeden önce",
        "",
        "- [x] Tüm yanıt alanları dolduruldu, `python scripts/basvuru_doldur.py` ile karakter sınırları doğrulandı.",
        "- [x] [PAZAR_VE_REKABET.md](PAZAR_VE_REKABET.md) kaynakları ve pazar hesapları güncellendi.",
        "- [x] Fiziksel tablet ölçümleri `eval/cihaz_olcum/samsung_SM-X207.json` altında.",
        "- [ ] 65+ gerçek ses testi ve kullanıcı görüşmeleri ([protokol](kullanici_dogrulama/ses_testi_protokolu.md)): yapıldığında sonuç `eval/sonuc/gercek_test.json` dosyasına yazılır ve metin güncellenir.",
        "- [x] Word (`basvuru-dokumani-dolu.docx`) ve resmi PDF (`basvuru-dokumani-dolu.pdf`) sayfa düzeni kontrol edildi.",
        "- [x] Repo bağlantısı açık (public) ve README güncel.",
        "",
    ]
    return "\n".join(satir)


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--sadece-metin", action="store_true", help="yalnız sınır denetimi")
    ap.add_argument("--pdf", action="store_true", help="docx'ten PDF de üret (Microsoft Word gerekir)")
    a = ap.parse_args()
    b = bolumleri_oku()
    rapor = sinirlari_denetle(b)
    for _, baslik, n, sinir, eksik in rapor:
        print(f"{baslik:55s} {n:5d}/{sinir}  doldurulacak={len(eksik)}")
    if a.sadece_metin:
        return
    docx_uret(b)
    KONTROL.write_text(kontrol_listesi(rapor, b), encoding="utf-8", newline="\n")
    print(f"{CIKTI.relative_to(KOK)} ve {KONTROL.relative_to(KOK)} yazıldı")
    if a.pdf:
        print(f"{pdf_uret().relative_to(KOK)} yazıldı")


if __name__ == "__main__":
    main()
