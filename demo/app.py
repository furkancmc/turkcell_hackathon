"""Uyanik canli masaustu web demosu (sifir harici web bagimliligi, %100 cevrimdisi).

Kullanim:
  python -m demo.app
  python -m demo.app --port 8765 --open
  python -m demo.app --onnx outputs/clf2/onnx/model.int8.onnx --model outputs/clf2/onnx/tokenizer
"""
from __future__ import annotations

import argparse
import json
import sys
import webbrowser
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from demo.engine import UyanikEngine

INDEX_HTML = Path(__file__).with_name("index.html")
MAX_AUDIO_BYTES = 25 * 1024 * 1024  # 25 MB ust sinir


def make_handler(engine: UyanikEngine):
    html_bytes = INDEX_HTML.read_bytes()

    class DemoHandler(BaseHTTPRequestHandler):
        def _send_json(self, payload: dict, status: int = HTTPStatus.OK):
            body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
            self.send_response(status)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(body)

        def do_GET(self):
            if self.path in ("/", "/index.html"):
                self.send_response(HTTPStatus.OK)
                self.send_header("Content-Type", "text/html; charset=utf-8")
                self.send_header("Content-Length", str(len(html_bytes)))
                self.send_header("Cache-Control", "no-store")
                self.end_headers()
                self.wfile.write(html_bytes)
            elif self.path == "/api/info":
                self._send_json(engine.info())
            else:
                self._send_json({"error": "Bulunamadi"}, HTTPStatus.NOT_FOUND)

        def do_POST(self):
            try:
                length = int(self.headers.get("Content-Length", "0"))
            except ValueError:
                self._send_json({"error": "Gecersiz Content-Length"}, HTTPStatus.BAD_REQUEST)
                return

            if self.path == "/api/analyze-text":
                if length <= 0 or length > 200_000:
                    self._send_json({"error": "Bos veya cok uzun metin"}, HTTPStatus.BAD_REQUEST)
                    return
                try:
                    data = json.loads(self.rfile.read(length).decode("utf-8"))
                    res = engine.analyze_text(str(data.get("text", "")))
                    self._send_json(res)
                except Exception as e:
                    self._send_json({"error": f"Metin analizi hatasi: {e}"}, HTTPStatus.INTERNAL_SERVER_ERROR)
                return

            if self.path == "/api/analyze-audio":
                if length <= 0 or length > MAX_AUDIO_BYTES:
                    self._send_json({"error": "Ses boyutu gecersiz (en fazla 25 MB WAV)"}, HTTPStatus.BAD_REQUEST)
                    return
                try:
                    raw = self.rfile.read(length)
                    res = engine.analyze_audio_bytes(raw)
                    self._send_json(res)
                except Exception as e:
                    self._send_json({"error": f"Ses/ASR hatasi: {e}"}, HTTPStatus.INTERNAL_SERVER_ERROR)
                return

            self._send_json({"error": "Bulunamadi"}, HTTPStatus.NOT_FOUND)

        def log_message(self, fmt: str, *args):
            # Temiz konsol cikisi
            sys.stderr.write(f"[demo] {self.address_string()} - {fmt % args}\n")

    return DemoHandler


def main() -> int:
    ap = argparse.ArgumentParser(description="Uyanik canli masaustu demo sunucusu")
    ap.add_argument("--host", default="127.0.0.1")
    ap.add_argument("--port", type=int, default=8765)
    ap.add_argument("--model", type=Path, default=None, help="HF model veya ONNX tokenizer klasoru")
    ap.add_argument("--onnx", type=Path, default=None, help="ONNX model dosyasi (.onnx)")
    ap.add_argument("--asr-dir", type=Path, default=Path("models/seda-v0.2"))
    ap.add_argument("--lm", action="store_true", help="seda ASR icin RNN LM + beam search")
    ap.add_argument("--threads", type=int, default=2)
    ap.add_argument("--no-asr-warmup", action="store_true")
    ap.add_argument("--open", action="store_true", help="tarayiciyi otomatik ac")
    a = ap.parse_args()

    print("[demo] Modeller yukleniyor...", flush=True)
    engine = UyanikEngine(
        model_dir=a.model,
        onnx_path=a.onnx,
        asr_dir=a.asr_dir,
        use_lm=a.lm,
        threads=a.threads,
    )
    if not a.no_asr_warmup and engine.asr_available:
        print(f"[demo] ASR ({engine.asr_label}) onceden yukleniyor...", flush=True)
        engine.warmup_asr()

    url = f"http://{a.host}:{a.port}"
    server = ThreadingHTTPServer((a.host, a.port), make_handler(engine))
    print(f"[demo] Hazir! Tarayicida ac: {url}", flush=True)
    print(f"[demo] Siniflandirici: {engine.model_label} | ASR: {engine.asr_label}", flush=True)
    print("[demo] Durdurmak icin Ctrl+C", flush=True)
    if a.open:
        webbrowser.open(url)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n[demo] Kapatiliyor.")
    finally:
        server.server_close()
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
