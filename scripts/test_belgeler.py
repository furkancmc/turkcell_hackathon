"""Belgelerdeki metriklerin eval/sonuc/*.json ile tutarli kaldigini denetler."""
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
