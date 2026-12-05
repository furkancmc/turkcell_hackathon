"""Turkce metin normalizasyonu (WER icin).

seda modelleri kucuk harfli, noktalamasiz, sayilari yaziyla yazan "konusma bicimi"
cikti uretir. Referansi da ayni bicime getirmezsek WER sisirilir.
"""
import re

_BIRLER = ["", "bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz", "dokuz"]
_ONLAR = ["", "on", "yirmi", "otuz", "kırk", "elli", "altmış", "yetmiş", "seksen", "doksan"]
_BASAMAK = [(10**9, "milyar"), (10**6, "milyon"), (10**3, "bin")]


def _yuzlu(n: int) -> list[str]:
    """0 < n < 1000 -> kelime listesi."""
    out = []
    y, kalan = divmod(n, 100)
    if y:
        out += ([] if y == 1 else [_BIRLER[y]]) + ["yüz"]
    o, b = divmod(kalan, 10)
    if o:
        out.append(_ONLAR[o])
    if b:
        out.append(_BIRLER[b])
    return out


def sayiyi_yaziya_cevir(n: int) -> str:
    if n == 0:
        return "sıfır"
    out = []
    for deger, ad in _BASAMAK:
        k, n = divmod(n, deger)
        if not k:
            continue
        # "bir bin" denmez, "bin" denir; milyon/milyar'da "bir" kalir.
        if ad == "bin" and k == 1:
            out.append("bin")
        else:
            out += _yuzlu(k) + [ad]
    out += _yuzlu(n)
    return " ".join(out)


def kucuk_harf(metin: str) -> str:
    """Turkce kurala gore kucult: I -> ı, İ -> i."""
    return metin.replace("I", "ı").replace("İ", "i").lower()


_RAKAM = re.compile(r"\d+")
_APOSTROF = re.compile(r"[’'`´]")
_NOKTALAMA = re.compile(r"[^\w\s]|_", re.UNICODE)


def normalize(metin: str) -> str:
    metin = kucuk_harf(metin)
    # "1.500" ve "1,5" gibi binlik/ondalik ayiraclarini rakamlari birlestirmek icin temizle
    metin = re.sub(r"(?<=\d)[.](?=\d{3}\b)", "", metin)
    metin = _APOSTROF.sub("", metin)  # Ankara'da -> ankarada
    metin = _RAKAM.sub(lambda m: " " + sayiyi_yaziya_cevir(int(m.group())) + " ", metin)
    metin = _NOKTALAMA.sub(" ", metin)
    return re.sub(r"\s+", " ", metin).strip()
