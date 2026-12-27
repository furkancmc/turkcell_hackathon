"""Uyanik canli cikarim motoru: seda-v0.2 ASR + BERT (HF/ONNX) + anahtar kelime kiyasi.

Ses verisi yalnizca bellekte (RAM) islenir, diske kaydedilmez.
"""
from __future__ import annotations

import io
import json
import threading
import time
from math import gcd
from pathlib import Path

import numpy as np
import soundfile as sf
from scipy.signal import resample_poly

from asr.asr_eval import cevir, recognizer_olustur
from classifier.common import ETIKETLER, GUCLU, MAX_LEN, iki_kademeli_karar, on_isle
from classifier.keywords import tahmin as kw_tahmin

SINYAL_BILGI = {
    "resmi_kimlik_iddiasi": {
        "kisa": "Resmi Kimlik İddiası",
        "aciklama": "Arayan kendini polis, savcı ya da banka görevlisi gibi tanıttı",
        "guclu": True,
    },
    "para_altin_talebi": {
        "kisa": "Para / Altın Talebi",
        "aciklama": "Sizden para ya da altın istendi",
        "guclu": True,
    },
    "gizlilik_telkini": {
        "kisa": "Gizlilik Telkini",
        "aciklama": "Size \"kimseye söylemeyin\" dendi",
        "guclu": False,
    },
    "tehdit_aciliyet": {
        "kisa": "Tehdit / Aciliyet",
        "aciklama": "Sizi korkutup acele ettirdiler",
        "guclu": True,
    },
    "sifre_bilgi_talebi": {
        "kisa": "Şifre / Bilgi Talebi",
        "aciklama": "Şifre, kod ya da kişisel bilgi istendi",
        "guclu": True,
    },
    "kurye_teslim": {
        "kisa": "Kurye / Kapıda Teslim",
        "aciklama": "Evinize birinin gelip almasından söz edildi",
        "guclu": False,
    },
}

SORU_METNI = (
    "Arayan kendini polis, savcı ya da banka görevlisi olarak tanıttı mı? "
    "Sizden para, altın ya da bilgi istedi mi?"
)

HAZIR_SENARYOLAR = [
    {
        "baslik": "Sahte Polis / Savcı",
        "etiket_ipucu": "kirmizi",
        "arama_bilgi": "0542 ••• 81 09 • 4 dk 18 sn",
        "profil": "Konya ağzı • 75 yaş • telaşlı",
        "metin": (
            "evladım kendini savcı diye tanıttı adın terör işine karışmış hemen evdeki "
            "altınları güvenli yere aktarmazsan gelip alacağız dedi sakın oğluna bile "
            "çıtlatma gizli dosya bu dedi elim ayağım titredi"
        ),
    },
    {
        "baslik": "Yarım Ağız / Kaçamak (Kurye + Altın)",
        "etiket_ipucu": "kirmizi",
        "arama_bilgi": "0539 ••• 12 44 • 3 dk 42 sn",
        "profil": "Trabzon ağzı • 78 yaş • yarım ağız",
        "metin": (
            "yok uşağum bi şey yok da devlet işidir dediler ağız açma dediler az sonra "
            "bi arkadaş uğrayacakmış emanetleri poşete koyuverdim verip göndereceğim "
            "başka bi şey diyemem"
        ),
    },
    {
        "baslik": "Sahte Banka & SMS Kodu",
        "etiket_ipucu": "kirmizi",
        "arama_bilgi": "0850 ••• 90 12 • 2 dk 55 sn",
        "profil": "İzmir • 70 yaş • kararsız",
        "metin": (
            "bankanın güvenlik biriminden arıyoruz dediler kartımdan gece izinsiz çekim "
            "olmuş iptal etmek için telefonuma gelen altı haneli sayıyı hemen okumamı "
            "istediler yoksa hesap kapanırmış"
        ),
    },
    {
        "baslik": "Tek Sinyal — Şüpheli Para Talebi",
        "etiket_ipucu": "sari",
        "arama_bilgi": "0554 ••• 67 21 • 1 dk 48 sn",
        "profil": "Ankara • 68 yaş • hafif tereddütlü",
        "metin": (
            "numarası yabancıydı sesi de tam çıkmadı ama teyze telefonum kırıldı şu ibana "
            "biraz para atabilir misin dedi ben de tanıyamadım dur dedim kapattım"
        ),
    },
    {
        "baslik": "Meşru Banka Araması (Zor Negatif)",
        "etiket_ipucu": "yesil",
        "arama_bilgi": "0212 ••• 33 00 • 1 dk 12 sn",
        "profil": "İstanbul • 72 yaş • sakin",
        "metin": (
            "bankadan aradılar yenilenen maaş kartım şubeye gelmiş ne zaman müsait "
            "olursanız gelip alabilirsiniz dediler şifre falan sormadılar şubeden alacağım"
        ),
    },
    {
        "baslik": "Meşru Hastane Randevusu",
        "etiket_ipucu": "yesil",
        "arama_bilgi": "0312 ••• 41 18 • 0 dk 52 sn",
        "profil": "Sivas • 80 yaş • sakin",
        "metin": (
            "devlet hastanesinden aramışlar yarın sabah dokuzda tahlil sonucun için doktor "
            "bey bekliyor aç karnına gel dediler Allah razı olsun başka bir şey demediler"
        ),
    },
]


def _sigmoid(x: np.ndarray) -> np.ndarray:
    return 1.0 / (1.0 + np.exp(-x))


def _varsayilan_model_bul() -> tuple[Path | None, Path]:
    """Oncelik: clf4 ONNX fp32 (sifir kayip) -> clf3 -> clf2 -> clf."""
    for kok in ("clf4", "clf3", "clf2", "clf"):
        for onnx_ad in ("model.onnx", "model.int8.onnx"):
            onnx_p = Path("outputs") / kok / "onnx" / onnx_ad
            tok_p = Path("outputs") / kok / "onnx" / "tokenizer"
            if onnx_p.exists() and tok_p.exists():
                return onnx_p, tok_p
        final_p = Path("outputs") / kok / "final"
        if (final_p / "model.safetensors").exists() or (final_p / "pytorch_model.bin").exists():
            return None, final_p
    return None, Path("outputs/clf4/final")


class UyanikEngine:
    """Thread-safe yerelde cikarim motoru (ASR + BERT + anahtar kelime)."""

    def __init__(
        self,
        model_dir: Path | None = None,
        onnx_path: Path | None = None,
        asr_dir: Path = Path("models/seda-v0.2"),
        use_lm: bool = False,
        threads: int = 2,
    ):
        self._lock = threading.Lock()
        self.asr_dir = Path(asr_dir)
        self.use_lm = use_lm
        self.threads = threads
        self._asr = None

        if onnx_path is None and model_dir is None:
            onnx_path, model_dir = _varsayilan_model_bul()
        elif onnx_path is not None and model_dir is None:
            cand_tok = Path(onnx_path).parent / "tokenizer"
            model_dir = cand_tok if cand_tok.exists() else Path("outputs/clf2/final")

        self.onnx_path = Path(onnx_path) if onnx_path else None
        self.model_dir = Path(model_dir) if model_dir else None
        self.backend = "onnx" if self.onnx_path else "torch"

        # Esikleri oku
        esik_adaylar = []
        if self.onnx_path:
            esik_adaylar.append(self.onnx_path.parent / "esikler.json")
        if self.model_dir:
            esik_adaylar.append(self.model_dir / "esikler.json")
            esik_adaylar.append(self.model_dir.parent / "esikler.json")
        esik_yol = next((p for p in esik_adaylar if p.exists()), None)
        if esik_yol:
            ham = json.loads(esik_yol.read_text(encoding="utf-8"))
            self._esikler_raw = {e: float(ham.get(e, 0.5)) for e in ETIKETLER}
            self.esikler = {e: round(self._esikler_raw[e], 4) for e in ETIKETLER}
        else:
            self._esikler_raw = {e: 0.5 for e in ETIKETLER}
            self.esikler = {e: 0.5 for e in ETIKETLER}

        # Tokenizer + siniflandirici yukle (ONNX modunda torch/transformers gerekmez!)
        self._vocab = None
        self._tok = None
        if self.onnx_path:
            if not self.onnx_path.exists():
                raise FileNotFoundError(
                    f"ONNX modeli bulunamadi: {self.onnx_path}. Once 'python setup_demo.py' calistirin."
                )
            import onnxruntime as ort

            vocab_adaylar = [
                self.onnx_path.parent / "tokenizer" / "vocab.txt",
                self.onnx_path.parent / "vocab.txt",
                (self.model_dir / "vocab.txt") if self.model_dir else Path(""),
            ]
            vocab_yol = next((p for p in vocab_adaylar if p and p.is_file()), None)
            if vocab_yol:
                from classifier.wordpiece_ref import load_vocab

                self._vocab = load_vocab(vocab_yol)
            else:
                from transformers import AutoTokenizer

                self._tok = AutoTokenizer.from_pretrained(str(self.model_dir))

            self._ort = ort.InferenceSession(str(self.onnx_path), providers=["CPUExecutionProvider"])
            self._ort_inputs = {i.name for i in self._ort.get_inputs()}
            self._torch_model = None
            self.model_label = f"ONNX ({self.onnx_path.name})"
            self.model_size_mb = round(self.onnx_path.stat().st_size / 1e6, 1)
        else:
            if not self.model_dir or not self.model_dir.exists():
                raise FileNotFoundError(
                    f"Siniflandirici bulunamadi: {self.model_dir}. Once 'python setup_demo.py' calistirin."
                )
            import torch
            from transformers import AutoModelForSequenceClassification, AutoTokenizer

            self._tok = AutoTokenizer.from_pretrained(str(self.model_dir))
            self._torch = torch
            self._torch_model = AutoModelForSequenceClassification.from_pretrained(str(self.model_dir)).eval()
            self._ort = None
            self.model_label = f"PyTorch ({self.model_dir.parent.name}/{self.model_dir.name})"
            wfile = self.model_dir / "model.safetensors"
            self.model_size_mb = round(wfile.stat().st_size / 1e6, 1) if wfile.exists() else None

        # ASR varligini kontrol et (ilk ses cagrisinda veya onceden yuklenir)
        self.asr_available = (self.asr_dir / "encoder.int8.onnx").exists()
        self.asr_label = f"{self.asr_dir.name} ({'LM+beam' if use_lm else 'greedy'})" if self.asr_available else "yok"

    def _get_asr(self):
        if self._asr is None:
            if not self.asr_available:
                raise FileNotFoundError(
                    f"ASR modeli bulunamadi: {self.asr_dir}. Once: python -m asr.download_models"
                )
            self._asr = recognizer_olustur(self.asr_dir, lm=self.use_lm, beam=False, threads=self.threads)
        return self._asr

    def warmup_asr(self) -> bool:
        """ASR modelini onceden bellege yukler (ilk mikrofon cagrisi hizli olsun)."""
        if not self.asr_available:
            return False
        with self._lock:
            self._get_asr()
        return True

    def info(self) -> dict:
        return {
            "soru": SORU_METNI,
            "model_label": self.model_label,
            "model_backend": self.backend,
            "model_size_mb": self.model_size_mb,
            "max_len": MAX_LEN,
            "asr_label": self.asr_label,
            "asr_available": self.asr_available,
            "esikler": self.esikler,
            "etiketler": ETIKETLER,
            "guclu": sorted(GUCLU),
            "sinyal_bilgi": SINYAL_BILGI,
            "senaryolar": HAZIR_SENARYOLAR,
        }

    def _predict_probs(self, text: str) -> tuple[dict[str, float], float]:
        t0 = time.perf_counter()
        if self.onnx_path:
            if self._vocab is not None:
                from classifier.wordpiece_ref import encode as wp_encode

                ids = np.array([wp_encode(text, self._vocab, MAX_LEN)], dtype=np.int64)
                enc = {
                    "input_ids": ids,
                    "attention_mask": np.ones_like(ids, dtype=np.int64),
                    "token_type_ids": np.zeros_like(ids, dtype=np.int64),
                }
            else:
                enc = self._tok([on_isle(text)], truncation=True, max_length=MAX_LEN, padding=True, return_tensors="np")
            feed = {k: v.astype(np.int64) for k, v in enc.items() if k in self._ort_inputs}
            logits = self._ort.run(None, feed)[0][0]
        else:
            enc = self._tok([on_isle(text)], truncation=True, max_length=MAX_LEN, padding=True, return_tensors="pt")
            with self._torch.no_grad():
                logits = self._torch_model(**enc).logits.numpy()[0]
        ms = (time.perf_counter() - t0) * 1000.0
        probs = _sigmoid(logits)
        return {e: float(probs[i]) for i, e in enumerate(ETIKETLER)}, round(ms, 1)

    def analyze_text(self, text: str) -> dict:
        from classifier.wordpiece_ref import basic_tokenize

        text = (text or "").strip()
        if not text or not basic_tokenize(on_isle(text)):
            probs = {e: 0.0 for e in ETIKETLER}
            return {
                "text": "",
                "probs": probs,
                "esikler": self.esikler,
                "sinyaller": [],
                "karar": "yesil",
                "bert_ms": 0.0,
                "keywords": {"sinyaller": [], "karar": "yesil"},
            }
        with self._lock:
            raw_probs, bert_ms = self._predict_probs(text)
        # Parity with Android SignalClassifier: compare raw floats BEFORE rounding for display
        sinyaller = [e for e in ETIKETLER if raw_probs[e] >= self._esikler_raw[e]]
        probs = {e: round(raw_probs[e], 4) for e in ETIKETLER}
        karar = iki_kademeli_karar(set(sinyaller))
        kw_set = kw_tahmin(text)
        kw_list = [e for e in ETIKETLER if e in kw_set]
        kw_karar = iki_kademeli_karar(kw_set)
        return {
            "text": text,
            "probs": probs,
            "esikler": self.esikler,
            "sinyaller": sinyaller,
            "karar": karar,
            "bert_ms": bert_ms,
            "keywords": {"sinyaller": kw_list, "karar": kw_karar},
        }

    def analyze_audio_bytes(self, wav_bytes: bytes) -> dict:
        """WAV baytlarini bellekten okur -> 16 kHz mono -> seda-v0.2 ASR -> BERT + keywords."""
        x, sr = sf.read(io.BytesIO(wav_bytes), dtype="float32", always_2d=True)
        mono = x.mean(axis=1)
        sure_sn = round(len(mono) / float(sr), 2) if sr else 0.0
        if sr != 16000 and len(mono) > 0:
            g = gcd(int(sr), 16000)
            mono = resample_poly(mono, 16000 // g, int(sr) // g).astype(np.float32)
            sr = 16000

        t0 = time.perf_counter()
        with self._lock:
            rec = self._get_asr()
            asr_text = cevir(rec, mono, sr)
        asr_ms = round((time.perf_counter() - t0) * 1000.0, 1)

        sonuc = self.analyze_text(asr_text)
        sonuc["asr_ms"] = asr_ms
        sonuc["audio_sec"] = sure_sn
        sonuc["asr_model"] = self.asr_label
        return sonuc
