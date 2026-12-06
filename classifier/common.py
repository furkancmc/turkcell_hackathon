"""Ortak: etiketler, Turkce on isleme, JSONL okuma, iki kademeli karar kurali."""
import json
from pathlib import Path

import numpy as np

ETIKETLER = ["resmi_kimlik_iddiasi", "para_altin_talebi", "gizlilik_telkini",
             "tehdit_aciliyet", "sifre_bilgi_talebi", "kurye_teslim"]
L2I = {e: i for i, e in enumerate(ETIKETLER)}
MODEL_ADI = "ytu-ce-cosmos/turkish-small-bert-uncased"
MAX_LEN = 192  # egitim verisinde en uzun 182 token; WordPieceTokenizer.kt ile ayni olmali

# "Guclu" sinyaller: tek basina bile ciddi sayilir. gizlilik_telkini ve kurye_teslim destekleyicidir.
GUCLU = {"resmi_kimlik_iddiasi", "para_altin_talebi", "tehdit_aciliyet", "sifre_bilgi_talebi"}
YESIL, SARI, KIRMIZI = "yesil", "sari", "kirmizi"


def on_isle(metin: str) -> str:
    """Model 'uncased': Turkce kurala gore kucult (I->ı, İ->i)."""
    return " ".join(metin.replace("I", "ı").replace("İ", "i").lower().split())


def iki_kademeli_karar(sinyaller: set[str]) -> str:
    """Sari: en az bir sinyal -> sadece kullaniciya hatirlatma.
    Kirmizi: en az 2 guclu sinyal VEYA (1 guclu + gizlilik telkini) -> yakina bildirim."""
    guclu = len(sinyaller & GUCLU)
    if guclu >= 2 or (guclu >= 1 and "gizlilik_telkini" in sinyaller):
        return KIRMIZI
    return SARI if sinyaller else YESIL


def jsonl_oku(yol) -> list[dict]:
    return [json.loads(s) for s in Path(yol).read_text(encoding="utf-8").splitlines() if s.strip()]


def y_matrisi(kayitlar: list[dict]) -> np.ndarray:
    y = np.zeros((len(kayitlar), len(ETIKETLER)), dtype=np.float32)
    for i, k in enumerate(kayitlar):
        for s in k["sinyaller"]:
            y[i, L2I[s]] = 1
    return y
