"""Android'deki Kotlin WordPieceTokenizer'in Python referansi (HF BertTokenizer ile karsilastirilir).

Algoritma: on_isle -> bosluk/noktalama ayir -> kelime basina en uzun eslesme (##) -> [CLS] ... [SEP].
Kotlin testi icin sabit ornek uretir: python -m classifier.wordpiece_ref --fixture android/app/src/test/resources/wordpiece_fixture.json
"""
import argparse
import json
import unicodedata
from pathlib import Path

from classifier.common import MAX_LEN, MODEL_ADI, on_isle


MAX_INPUT_CHARS = 4096


def _punct(c: str) -> bool:
    cp = ord(c)
    if 33 <= cp <= 47 or 58 <= cp <= 64 or 91 <= cp <= 96 or 123 <= cp <= 126:
        return True
    return unicodedata.category(c).startswith("P")


def basic_tokenize(text: str) -> list[str]:
    out, cur = [], []
    for c in text:
        if c.isspace() or unicodedata.category(c) in ("Cc", "Cf") and c not in "\t\n\r":
            if cur: out.append("".join(cur)); cur = []
        elif _punct(c):
            if cur: out.append("".join(cur)); cur = []
            out.append(c)
        else:
            cur.append(c)
    if cur:
        out.append("".join(cur))
    return out


def wordpiece(word: str, vocab: dict[str, int]) -> list[str]:
    if len(word) > 100:
        return ["[UNK]"]
    pieces, start = [], 0
    while start < len(word):
        end, found = len(word), None
        while start < end:
            sub = word[start:end]
            if start > 0:
                sub = "##" + sub
            if sub in vocab:
                found = sub
                break
            end -= 1
        if found is None:
            return ["[UNK]"]
        pieces.append(found)
        start = end
    return pieces


def encode(text: str, vocab: dict[str, int], max_len: int = MAX_LEN) -> list[int]:
    capped = text[:MAX_INPUT_CHARS]
    toks = []
    for w in basic_tokenize(on_isle(capped)):
        toks += wordpiece(w, vocab)
    toks = ["[CLS]"] + toks[: max_len - 2] + ["[SEP]"]
    return [vocab[t] for t in toks]


def load_vocab(path) -> dict[str, int]:
    return {l.rstrip("\n"): i for i, l in enumerate(Path(path).read_text(encoding="utf-8").splitlines())}


ORNEKLER = [
    "Evet, savcıyım dedi; parayı güvenli hesaba aktarmamı istedi!",
    "IŞIK İstanbul'dan aradılar kimseye söyleme dedi",
    "kargom geldi diye aradı adres sordu sağ olsun",
    "bankadan aradılar şifremi sordular, 3 kere \"hemen\" dediler (korktum)",
    "",
    "ıı yani şey hıh tamam tamam",
]

if __name__ == "__main__":
    from huggingface_hub import hf_hub_download
    from transformers import AutoTokenizer
    ap = argparse.ArgumentParser()
    ap.add_argument("--fixture")
    a = ap.parse_args()
    vocab = load_vocab(hf_hub_download(MODEL_ADI, "vocab.txt"))
    hf = AutoTokenizer.from_pretrained(MODEL_ADI)
    uyus = 0
    for t in ORNEKLER:
        mine, ref = encode(t, vocab), hf(on_isle(t), truncation=True, max_length=MAX_LEN)["input_ids"]
        uyus += mine == ref
        print("OK " if mine == ref else "FARK", repr(t[:40]), len(mine))
    print(f"{uyus}/{len(ORNEKLER)} ornek HF ile birebir")
    if a.fixture:
        Path(a.fixture).parent.mkdir(parents=True, exist_ok=True)
        Path(a.fixture).write_text(json.dumps(
            [{"metin": t, "ids": encode(t, vocab)} for t in ORNEKLER], ensure_ascii=False, indent=1), encoding="utf-8")
