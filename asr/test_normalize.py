import pytest
from asr.normalize import kucuk_harf, normalize, sayiyi_yaziya_cevir


def test_turkce_kucuk_harf():
    assert kucuk_harf("IŞIK İSTANBUL") == "ışık istanbul"


@pytest.mark.parametrize("n,beklenen", [
    (0, "sıfır"), (7, "yedi"), (10, "on"), (21, "yirmi bir"), (100, "yüz"),
    (115, "yüz on beş"), (200, "iki yüz"), (1000, "bin"), (1100, "bin yüz"),
    (2500, "iki bin beş yüz"), (50000, "elli bin"), (1000000, "bir milyon"),
    (1500000, "bir milyon beş yüz bin"),
])
def test_sayilar(n, beklenen):
    assert sayiyi_yaziya_cevir(n) == beklenen


def test_normalize_genel():
    assert normalize("Merhaba, Ben Savcı'yım!") == "merhaba ben savcıyım"
    assert normalize("IRAK  ve İRAN.") == "ırak ve iran"
    assert normalize("50.000 lira ve 3 altın") == "elli bin lira ve üç altın"
    assert normalize("  ") == ""
