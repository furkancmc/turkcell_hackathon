from classifier.common import KIRMIZI, SARI, YESIL, iki_kademeli_karar, on_isle
from classifier.keywords import tahmin


def test_on_isle_turkce():
    assert on_isle("IŞIK  İstanbul") == "ışık istanbul"


def test_iki_kademe():
    assert iki_kademeli_karar(set()) == YESIL
    assert iki_kademeli_karar({"kurye_teslim"}) == SARI
    assert iki_kademeli_karar({"gizlilik_telkini"}) == SARI
    assert iki_kademeli_karar({"resmi_kimlik_iddiasi"}) == SARI
    assert iki_kademeli_karar({"resmi_kimlik_iddiasi", "para_altin_talebi"}) == KIRMIZI
    assert iki_kademeli_karar({"para_altin_talebi", "gizlilik_telkini"}) == KIRMIZI


def test_anahtar_kelime():
    s = tahmin("Savcıyım dedi, kimseye söyleme dedi, parayı güvenli hesaba aktaracakmışım")
    assert {"resmi_kimlik_iddiasi", "gizlilik_telkini", "para_altin_talebi"} <= s
    assert tahmin("kargom geldi adres sordu") == set()
