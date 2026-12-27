"""Belgelerdeki metriklerin eval/sonuc/*.json ile tutarli kaldigini denetler."""
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import metrik_tablolari as mt  # noqa: E402
import sayi_dogrula as sd  # noqa: E402


def test_bicimleme_yarim_yukari_ve_turkce_virgul():
    assert mt.ondalik(0.6235) == "0,624"
    assert mt.yuzde(0.06349) == "%6,3"
    assert mt.ort_std({"ort": 0.9487, "std": 0.0045}) == "0,949 ± 0,005"


def test_metrik_tablolari_guncel():
    assert mt.main(["--check"]) == 0, "python scripts/metrik_tablolari.py calistirin"


def test_belgelerdeki_her_sayinin_kaynagi_var():
    assert sd.main(["--check"]) == 0, "python scripts/sayi_dogrula.py ciktisindaki ESLESMEDI/BELIRSIZ satirlari"


def test_kilit_yollari_json_da_var():
    k = mt.kaynaklar()
    for ad, yol in mt.KILIT_YOLLAR.items():
        assert isinstance(mt.al(k, yol), float), ad


def test_yuzde_carpimi_decimal_ile():
    # float'ta 0.0045*100 = 0.44999... olur; ROUND_HALF_UP ile 0,5 beklenir
    assert mt.yuzde(0.0045) == "%0,5"
    assert mt.yuzde_sayi(0.0045) == "0,5"


def test_basvuru_metinleri_sinirlar_ve_jetonlar():
    import basvuru_doldur as bd

    b = bd.bolumleri_oku()
    rapor = bd.sinirlari_denetle(b)  # sinir asilirsa SystemExit
    assert len(rapor) == len(bd.BOLUMLER)
    for paragraflar in b.values():
        for p in paragraflar:
            assert "{{" not in p and "}}" not in p, p


def test_gercek_ses_sonucu_olcum_dosyasi_olmadan_yazilamaz():
    """Gercek ses testi yapilmadan (gercek_test.json yokken) belgelerde bu teste ait sonuc bulunamaz."""
    if (mt.SONUC / "gercek_test.json").exists():
        return
    desen = re.compile(r"gerçek ses (?:testi|kaydı)[^.|;]*(?:%\d|WER)|katılımcıdan alınan|ön görüşme", re.I)
    belgeler = [mt.KOK / "README.md", mt.KOK / "ROADMAP.md", *(mt.KOK / "docs").rglob("*.md")]
    ihlal = [f"{b.name}:{no}: {s[:120]}" for b in belgeler
             for no, s in enumerate(b.read_text(encoding="utf-8").splitlines(), 1) if desen.search(s)]
    assert not ihlal, "\n".join(ihlal)


def test_basvuru_docx_uretilir(tmp_path):
    import pytest

    docx = pytest.importorskip("docx")
    import basvuru_doldur as bd

    if not bd.SABLON.exists():
        pytest.skip("sablon yok")
    out = tmp_path / "dolu.docx"
    bd.docx_uret(bd.bolumleri_oku(), cikti=out)
    d = docx.Document(str(out))
    for _, ti, _ in bd.BOLUMLER.values():
        hucre = d.tables[ti].rows[2].cells[0]
        assert "YANIT ALANI" in hucre.paragraphs[0].text
        assert len(hucre.paragraphs) > 1
        assert not hucre.paragraphs[1].text.endswith(("...]", "…]"))  # yer tutucu silinmis
