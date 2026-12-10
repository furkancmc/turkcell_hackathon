"""gercek_test_degerlendir: sahte motorla (model/ses gerekmeden) uctan uca hesap testi."""
import json
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parent))

import gercek_test_degerlendir as gt  # noqa: E402

CSV = """dosya,metin,etiket,sinyaller,senaryo,katilimci
a.wav,savcı aradı para istedi,dolandirici,resmi_kimlik_iddiasi;para_altin_talebi,K01,G01
b.wav,kargo geldi dediler,normal,,N01,G01
c.wav,banka şifre istedi,dolandirici,sifre_bilgi_talebi,K02,G02
"""


def test_etiketler_ve_metrikler(tmp_path):
    (tmp_path / "etiketler.csv").write_text(CSV, encoding="utf-8")
    kayitlar = gt.etiketleri_oku(tmp_path / "etiketler.csv")
    assert [k["sinyaller"] for k in kayitlar][0] == ["resmi_kimlik_iddiasi", "para_altin_talebi"]

    # Sahte ASR: a dogru, b dogru, c'de bir kelime hatali ve sinyal kacirilmis
    asr = {"a.wav": ("savcı aradı para istedi", {"resmi_kimlik_iddiasi", "para_altin_talebi"}, "kirmizi"),
           "b.wav": ("kargo geldi dediler", set(), "yesil"),
           "c.wav": ("banka şifre dedi", set(), "yesil")}
    sonuc = gt.degerlendir(
        kayitlar,
        sesi_coz=lambda k: dict(zip(("text", "sinyaller", "karar"), asr[k["dosya"]])),
        metni_coz=lambda m: {"sinyaller": ["sifre_bilgi_talebi"] if "şifre" in m else [], "karar": "sari" if "şifre" in m else "yesil"},
    )
    assert sonuc["n_kayit"] == 3 and sonuc["n_katilimci"] == 2
    assert sonuc["wer"]["katilimci"]["G01"] == 0.0
    assert sonuc["wer"]["katilimci"]["G02"] == pytest.approx(1 / 3, abs=1e-4)
    assert sonuc["asr_girdi"]["recall_dolandirici"] == 0.5        # c kacirildi
    assert sonuc["asr_girdi"]["yanlis_alarm_orani"] == 0.0
    assert sonuc["referans_metin"]["recall_dolandirici"] == 0.5   # sahte metin cozucu a'yi bulamiyor
    json.dumps(sonuc, ensure_ascii=False)                          # JSON'a yazilabilir

    sentetik = json.loads((gt.KOK / "eval/sonuc/clf4_onnx_fp32_kiyas.json").read_text(encoding="utf-8"))
    tablo = gt.kiyas_tablosu(sonuc, sentetik)
    assert "**Gerçek kayıt (ASR)**" in tablo and "0,500" in tablo


def test_hatali_etiket_reddedilir(tmp_path):
    (tmp_path / "etiketler.csv").write_text(CSV.replace("normal,,", "belki,,"), encoding="utf-8")
    with pytest.raises(SystemExit):
        gt.etiketleri_oku(tmp_path / "etiketler.csv")
