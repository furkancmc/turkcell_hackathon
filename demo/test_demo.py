"""Canli masaustu demo testleri (engine + yerel HTTP sunucusu)."""
import io
import json
import re
import threading
import urllib.request
from http.server import ThreadingHTTPServer
from pathlib import Path

import numpy as np
import pytest
import soundfile as sf

from demo.app import make_handler
from demo.engine import UyanikEngine


@pytest.fixture(scope="module")
def engine():
    if not Path("outputs/clf4/onnx/model.onnx").exists():
        pytest.skip("Egitilmis siniflandirici modeli yok")
    return UyanikEngine()


def test_info_and_text_analysis(engine):
    info = engine.info()
    assert len(info["etiketler"]) == 6
    assert len(info["senaryolar"]) >= 4

    dol = engine.analyze_text(
        "savcıyım dedi adın teröre karışmış parayı hemen güvenli hesaba aktar kimseye söyleme dedi"
    )
    assert dol["karar"] in ("sari", "kirmizi")
    assert set(dol["probs"]) == set(info["etiketler"])
    assert dol["bert_ms"] >= 0
    assert dol["keywords"]["karar"] == "kirmizi"

    nor = engine.analyze_text("hastaneden randevu hatırlatma için aradılar yarın sabah gel dediler")
    assert nor["karar"] == "yesil"


def test_onizleme_sonuclari_modelin_gercek_ciktisi(engine):
    """index.html'deki sunucusuz onizleme, modelin gercek kararindan farkli bir sonuc gosteremez."""
    html = Path("demo/index.html").read_text(encoding="utf-8")
    kararlar = json.loads(re.search(r"karar: (\[[^\]]+\])\[i\]", html).group(1))
    sinyaller = json.loads(re.search(r"sinyaller: (\[\[.*?\]\])\[i\]", html).group(1))
    anahtarlar = list(engine.info()["sinyal_bilgi"])
    for i, sc in enumerate(engine.info()["senaryolar"]):
        assert sc["metin"] in html, sc["baslik"]
        sonuc = engine.analyze_text(sc["metin"])
        assert sonuc["karar"] == kararlar[i], sc["baslik"]
        assert set(sonuc["sinyaller"]) == {anahtarlar[n] for n in sinyaller[i]}, sc["baslik"]


def test_http_endpoints(engine):
    server = ThreadingHTTPServer(("127.0.0.1", 0), make_handler(engine))
    port = server.server_address[1]
    t = threading.Thread(target=server.serve_forever, daemon=True)
    t.start()
    try:
        base = f"http://127.0.0.1:{port}"
        with urllib.request.urlopen(base + "/") as r:
            assert r.status == 200
            html = r.read().decode("utf-8")
            assert "Uyanık" in html

        with urllib.request.urlopen(base + "/api/info") as r:
            info = json.loads(r.read().decode("utf-8"))
            assert info["max_len"] == 192

        req = urllib.request.Request(
            base + "/api/analyze-text",
            data=json.dumps({"text": "kargom geldi adres sordu"}).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(req) as r:
            res = json.loads(r.read().decode("utf-8"))
            assert res["karar"] == "yesil"

        if engine.asr_available:
            buf = io.BytesIO()
            sf.write(buf, np.zeros(16000, dtype=np.float32), 16000, format="WAV")
            req_a = urllib.request.Request(
                base + "/api/analyze-audio",
                data=buf.getvalue(),
                headers={"Content-Type": "audio/wav"},
                method="POST",
            )
            with urllib.request.urlopen(req_a) as r:
                res_a = json.loads(r.read().decode("utf-8"))
                assert res_a["audio_sec"] == 1.0
                assert "asr_ms" in res_a
    finally:
        server.shutdown()
        server.server_close()
