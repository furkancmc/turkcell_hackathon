import json
from pathlib import Path

import pytest

from scripts import common
from scripts.common import rng_for, run_stage, with_ids, yol_guvenli
from scripts.phone_channel import PhoneChannel


def test_rng_deterministik():
    assert rng_for(1, "a_L1").random() == rng_for(1, "a_L1").random()
    assert rng_for(1, "a_L1").random() != rng_for(2, "a_L1").random()


def test_test_real_yasak():
    with pytest.raises(SystemExit):
        yol_guvenli(Path("data/test_real/x.wav"))


def test_id_dosya_adi_ve_satir(tmp_path, monkeypatch):
    monkeypatch.setattr(common, "ERROR_LOG", tmp_path / "e.log")
    monkeypatch.setattr(common, "WORK_DIR", tmp_path / "w")
    f = tmp_path / "chatgpt1.jsonl"
    f.write_text('{"metin":"a"}\nbozuk\n{"metin":"b"}\n', encoding="utf-8")
    out = with_ids(f)
    ids = [json.loads(l)["id"] for l in out.read_text(encoding="utf-8").splitlines()]
    assert ids == ["chatgpt1_L1", "chatgpt1_L3"]            # bozuk satir atlandi, numara korundu
    assert "gecersiz JSON" in (tmp_path / "e.log").read_text(encoding="utf-8")


def test_bozuk_kayit_sureci_durdurmaz(tmp_path, monkeypatch):
    monkeypatch.setattr(common, "ERROR_LOG", tmp_path / "e.log")
    g, c = tmp_path / "g.jsonl", tmp_path / "c.jsonl"
    g.write_text("\n".join(json.dumps({"id": f"r{i}", "metin": "x"}) for i in range(5)), encoding="utf-8")

    def fn(r):
        if r["id"] == "r2":
            raise ValueError("bozuk")
        return {**r, "ok": 1}
    ok, hata = run_stage(g, c, fn, "t", flush_her=2)
    assert (ok, hata) == (4, 1)
    assert "r2" in (tmp_path / "e.log").read_text(encoding="utf-8")
    # resume: ikinci calistirmada islenmis olanlar atlanir, yalniz hatali tekrar denenir
    ok2, hata2 = run_stage(g, c, fn, "t")
    assert (ok2, hata2) == (0, 1)


def test_eksik_ses_hata_verir():
    with pytest.raises(FileNotFoundError):
        PhoneChannel().run({"id": "x", "ses_raw": "yok/yok.wav"})
