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


# ---- ElevenLabs (ag/anahtar GEREKTIRMEZ: sahte istemci) -------------------------------
from collections import Counter  # noqa: E402

from scripts.elevenlabs_client import BudgetExceeded, Client, ElevenLabsError  # noqa: E402
from scripts.synthesize import ElevenLabsSource, plan_elevenlabs  # noqa: E402


class SahteIstemci:
    def __init__(self):
        self.cagrilar = []

    def tts(self, voice_id, model_id, text, fmt):
        self.cagrilar.append((voice_id, text))
        return b"\x00\x01" * 800, {"Character-Cost": str(len(text))}


def _kayitlar(n_per=20):
    return [{"id": f"{s}_{e}_{i}", "senaryo": s, "etiket": e}
            for s, e in [("a", "dolandirici"), ("b", "dolandirici"), ("c", "normal")] for i in range(n_per)]


def test_plan_tabakali_ve_deterministik():
    k = _kayitlar()
    voices = [{"voice_id": "v1"}, {"voice_id": "v2"}, {"voice_id": "v3"}]
    p = plan_elevenlabs(k, 0.20, voices, seed=1)
    assert len(p) == 12                                               # round(60*0.2)
    tabaka = Counter(i.split("_")[0] for i in p)
    assert set(tabaka.values()) == {4}                                # her senaryodan orantili
    assert p == plan_elevenlabs(k, 0.20, voices, seed=1)
    assert set(p.values()) == {"v1", "v2", "v3"}
    assert plan_elevenlabs(k, 0, voices, 1) == {}


def test_oran_1_hepsi(tmp_path):
    assert len(plan_elevenlabs(_kayitlar(5), 1.0, [{"voice_id": "v"}], 0)) == 15


def test_butce_onbellek_ve_maliyet(tmp_path):
    c = SahteIstemci()
    src = ElevenLabsSource(c, "m", 0.5, max_chars=25, cache_dir=tmp_path / "c")
    h = tmp_path / "o.wav"
    assert src.sentezle("on karakter", None, h, "v1") == "elevenlabs:v1:m"       # 11 karakter
    assert h.exists() and src.harcanan_karakter == 11 and src.harcanan_kredi == 11.0   # baslik 'character-cost'
    src.sentezle("on karakter", None, h, "v1")                                  # onbellek: API yok
    assert len(c.cagrilar) == 1 and src.onbellek_isabet == 1
    with pytest.raises(BudgetExceeded):
        src.sentezle("bu metin yirmi beski asar", None, h, "v1")                # 11+25 > 25


def test_anahtar_hata_mesajinda_maskelenir():
    import io
    import urllib.error

    def opener(req, timeout):
        raise urllib.error.HTTPError(req.full_url, 401, "x", {}, io.BytesIO(b"bad key sk_SIR in header"))
    c = Client(key="sk_SIR", opener=opener, bekleme=0, max_deneme=1)
    with pytest.raises(ElevenLabsError) as e:
        c.voices()
    assert "sk_SIR" not in str(e.value) and "***" in str(e.value)


def test_izinsiz_uc_nokta_reddedilir():
    c = Client(key="k", opener=lambda *a, **k: None, bekleme=0)
    for yol in ("/v1/user", "/v1/user/subscription", "/v1/voices/add", "/v1/voices/abc", "/v1/models/x"):
        with pytest.raises(ElevenLabsError):
            c._istek("GET", yol)
    for yol in ("/v1/voices/add", "/v1/voices/abc", "/v1/voices"):      # yanlis yontem (ekleme/silme) de reddedilir
        with pytest.raises(ElevenLabsError):
            c._istek("POST", yol, {})
    with pytest.raises(ElevenLabsError):
        c._istek("DELETE", "/v1/voices/abc")
