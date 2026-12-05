import json
import subprocess
import sys
from pathlib import Path

from data.generate import parametre_sec, istem_olustur
from data.split import bol
from data.validate import dogrula


def _mock(tmp_path, n=120):
    out = tmp_path / "u.jsonl"
    subprocess.run([sys.executable, "-m", "data.generate", "--n", str(n), "--mock", "--out", str(out)], check=True)
    return [json.loads(s) for s in out.read_text(encoding="utf-8").splitlines()]


def test_tohum_tekrar_uretilebilir():
    assert parametre_sec(5, "kurye_altin") == parametre_sec(5, "kurye_altin")
    assert parametre_sec(5, "kurye_altin") != parametre_sec(6, "kurye_altin")


def test_istem_etiket_adi_sizdirmaz_talimati_icerir():
    pr = parametre_sec(1, "sahte_polis_savci")
    assert "etiket adlarını asla söyleme" in istem_olustur(pr)


def test_mock_cikti_dogrulanir(tmp_path):
    k = _mock(tmp_path)
    assert len(k) > 30
    # mock sablonlari az cesitli oldugundan yakin kopya beklenir; bicim hatasi olmamali
    assert [h for h in dogrula(k) if "yakin kopya" not in h] == []


def test_validate_hatalari_yakalar():
    k = {"id": "a", "metin": "evet savcıyım dedi parayı istedi", "etiket": "dolandirici", "senaryo": "sahte_polis_savci",
         "sinyaller": ["resmi_kimlik_iddiasi"], "uretici_model": "m", "tohum": 1}
    kopya = dict(k, id="b")
    bozuk_sinyal = dict(k, id="c", metin="baska bir metin burada var", sinyaller=["uydurma"])
    celiski = dict(k, id="d", metin="bambaska konusma olmus bu", etiket="normal")
    h = "\n".join(dogrula([k, kopya, bozuk_sinyal, celiski]))
    assert "birebir kopya" in h and "bilinmeyen sinyal" in h and "celisiyor" in h


def test_bolme_sizinti_yok(tmp_path):
    k = _mock(tmp_path, 300)
    out, aileler = bol(k, "sahte_yatirim")
    assert {"sahte_yatirim", "sigorta"} <= aileler
    egitim = {x["senaryo"] for x in out["train"] + out["val"]}
    assert not egitim & aileler
    assert {x["senaryo"] for x in out["test"]} <= aileler
    assert sum(len(v) for v in out.values()) == len(k)
