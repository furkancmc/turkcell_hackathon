"""ElevenLabs istemcisi. YALNIZCA su uc noktalar (anahtar yetkileri bunlarla sinirli):
  GET  /v1/voices                         (Voices: Read)
  GET  /v1/models                         (Models: Access)
  POST /v1/text-to-speech/{voice_id}      (Text to Speech: Access)
Ses olusturma/ekleme/silme, kullanici/abonelik uc noktalari CAGRILMAZ.

Anahtar yalnizca .env -> ELEVENLABS_API_KEY'den okunur; ekrana/loga/hata mesajina ASLA yazilmaz (maskelenir).
"""
import json
import os
import sys
import time
import urllib.error
import urllib.request

BASE = "https://api.elevenlabs.io"
import re

# (yontem, TAM yol deseni). /v1/voices/add, /v1/voices/{id} (silme), /v1/user... bu listede OLMADIGI icin reddedilir.
IZINLI = (
    ("GET", re.compile(r"^/v1/voices$")),
    ("GET", re.compile(r"^/v1/models$")),
    ("POST", re.compile(r"^/v1/text-to-speech/[A-Za-z0-9]+(\?output_format=[a-z0-9_]+)?$")),
)


class ElevenLabsError(RuntimeError):
    pass


class BudgetExceeded(RuntimeError):
    pass


def anahtar_oku() -> str:
    from dotenv import load_dotenv
    load_dotenv()
    k = os.getenv("ELEVENLABS_API_KEY", "").strip()
    if not k:
        sys.exit("HATA: .env icinde ELEVENLABS_API_KEY yok (.env.example'a bakin). Anahtari sohbete/koda yazmayin.")
    return k


class Client:
    def __init__(self, key: str | None = None, opener=None, bekleme: float = 0.4, max_deneme: int = 5):
        self._key = key or anahtar_oku()
        self._opener = opener or urllib.request.urlopen
        self.bekleme, self.max_deneme = bekleme, max_deneme
        self._son_cagri = 0.0

    def _maske(self, s: str) -> str:
        return s.replace(self._key, "***") if self._key else s

    def _istek(self, method: str, yol: str, govde: dict | None = None):
        if not any(m == method and rx.match(yol) for m, rx in IZINLI):
            raise ElevenLabsError(f"izinsiz istek reddedildi: {method} {yol.split('?')[0]}")
        veri = json.dumps(govde).encode() if govde is not None else None
        for deneme in range(self.max_deneme):
            gecen = time.time() - self._son_cagri
            if gecen < self.bekleme:
                time.sleep(self.bekleme - gecen)
            req = urllib.request.Request(BASE + yol, data=veri, method=method, headers={
                "xi-api-key": self._key, "Content-Type": "application/json", "Accept": "*/*"})
            try:
                self._son_cagri = time.time()
                with self._opener(req, timeout=120) as r:
                    return r.read(), dict(r.headers)
            except urllib.error.HTTPError as e:
                govde_hata = self._maske(e.read().decode("utf-8", "replace")[:500])
                if e.code in (429, 500, 502, 503, 504) and deneme < self.max_deneme - 1:
                    bekle = min(60, 2 ** deneme * 2)
                    ra = e.headers.get("Retry-After") if e.headers else None
                    time.sleep(float(ra) if ra and ra.isdigit() else bekle)
                    continue
                raise ElevenLabsError(f"HTTP {e.code} {yol.split('?')[0]}: {govde_hata}") from None
            except urllib.error.URLError as e:
                if deneme < self.max_deneme - 1:
                    time.sleep(2 ** deneme)
                    continue
                raise ElevenLabsError(f"ag hatasi: {self._maske(str(e))}") from None
        raise ElevenLabsError("deneme sayisi asildi")

    def voices(self) -> list[dict]:
        veri, _ = self._istek("GET", "/v1/voices")
        return json.loads(veri)["voices"]

    def models(self) -> list[dict]:
        veri, _ = self._istek("GET", "/v1/models")
        return json.loads(veri)

    def tts(self, voice_id: str, model_id: str, text: str, output_format: str = "pcm_16000") -> tuple[bytes, dict]:
        """-> (ses baytlari, yanit basliklari). pcm_16000 = ham 16-bit 16 kHz mono PCM."""
        return self._istek("POST", f"/v1/text-to-speech/{voice_id}?output_format={output_format}",
                           {"text": text, "model_id": model_id})
