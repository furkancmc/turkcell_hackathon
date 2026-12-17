"""Python side of the 200-vector Python/Kotlin parity golden harness."""
import json
from pathlib import Path

from classifier.common import MAX_LEN, iki_kademeli_karar, on_isle
from classifier.wordpiece_ref import MAX_INPUT_CHARS, basic_tokenize, encode, load_vocab

GOLDEN_PATH = Path("android/app/src/test/resources/parity_golden_200.json")
VOCAB_PATH = Path("outputs/clf4/onnx/tokenizer/vocab.txt")


def test_parity_golden_200_vectors():
    assert GOLDEN_PATH.exists(), f"Missing golden fixture: {GOLDEN_PATH}"
    assert VOCAB_PATH.exists(), f"Missing vocab: {VOCAB_PATH}"
    data = json.loads(GOLDEN_PATH.read_text(encoding="utf-8"))
    vocab = load_vocab(VOCAB_PATH)

    text_vectors = data["text_vectors"]
    assert len(text_vectors) == 200
    assert data["max_len"] == MAX_LEN
    assert data["max_input_chars"] == MAX_INPUT_CHARS

    for vec in text_vectors:
        t = vec["text"]
        got_ids = encode(t, vocab, MAX_LEN)
        assert got_ids == vec["ids"], f"Token ID mismatch on vector {vec['id']}"
        assert len(got_ids) <= MAX_LEN
        assert got_ids[0] == vocab["[CLS]"]
        assert got_ids[-1] == vocab["[SEP]"]
        got_blank = len(basic_tokenize(on_isle(t[:MAX_INPUT_CHARS]))) == 0
        assert got_blank == vec["is_blank"], f"Blank mismatch on vector {vec['id']}"

    decision_vectors = data["decision_vectors"]
    assert len(decision_vectors) == 64
    for dv in decision_vectors:
        assert iki_kademeli_karar(set(dv["signals"])) == dv["decision"]
