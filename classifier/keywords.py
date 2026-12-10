"""(a) Anahtar kelime tabani: regex kokleriyle sinyal tespiti. Egitim gerektirmez.

  python -m classifier.keywords --data data/splits/test.jsonl
"""
import argparse
import re

from classifier.common import ETIKETLER, jsonl_oku, on_isle

KURALLAR = {
    "resmi_kimlik_iddiasi": r"\b(savcı|savci|polis|jandarma|komiser|müfettiş|memur|bddk|masak|emniyet|"
                            r"mahkeme|banka(dan|nın)? (yetkili|görevli|güvenlik)|güvenlik birimi|bankadanım|"
                            r"görevliyim|görevlisi(yim)?)",
    "para_altin_talebi": r"\b(para|altın|altin|dolar|euro|döviz|kripto|hesab\w* aktar|güvenli hesap|"
                         r"havale|eft|yatır\w*|çek\w* altın|bilezik)",
    "gizlilik_telkini": r"(kimseye (söyleme|bir şey|anlatma)|söyleme\w* dedi|gizli|bankaya gitme|"
                        r"kimseyle konuşma|ailene|haber verme)",
    "tehdit_aciliyet": r"(tutukla|hapis|bloke|soruşturma|dava|acil|hemen|şimdi yapmaz|yoksa|"
                       r"gözaltı|el konul|cezai)",
    "sifre_bilgi_talebi": r"(şifre|sifre|kod\w*|cvv|kart (bilgi|numara)|tc kimlik|kimlik numara|"
                          r"uygulama (indir|yükle)|anydesk|uzaktan)",
    "kurye_teslim": r"(kurye|birini gönder|adamı gönder|kapıya (gel|ge)|alsın diye|teslim al|"
                    r"görevli gelecek|eve gelecek)",
}
_DERLI = {k: re.compile(v) for k, v in KURALLAR.items()}


def tahmin(metin: str) -> set[str]:
    t = on_isle(metin)
    return {k for k, rx in _DERLI.items() if rx.search(t)}


def main():
    # sklearn yalnizca degerlendirmede gerekir; demo (requirements-demo.txt) bu modulu sklearn'siz kullanir
    from classifier.evaluate import raporla, tahminlerden_rapor

    ap = argparse.ArgumentParser()
    ap.add_argument("--data", default="data/splits/test.jsonl")
    ap.add_argument("--text-field", default="metin")
    ap.add_argument("--json-out")
    a = ap.parse_args()
    kayit = jsonl_oku(a.data)
    raporla("anahtar_kelime", tahminlerden_rapor(kayit, [tahmin(k[a.text_field]) for k in kayit]), a.json_out)


if __name__ == "__main__":
    main()
