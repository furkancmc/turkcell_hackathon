"""(b) turkish-small-bert-uncased ile cok etiketli ince ayar (HF Trainer).

  python -m classifier.train --train data/splits/train.jsonl --val data/splits/val.jsonl --out outputs/clf
Esikler (sinyal basina) val kumesinde F1'e gore secilir ve outputs/clf/esikler.json'a yazilir.
"""
import argparse
import json
from pathlib import Path

import numpy as np
import torch
from sklearn.metrics import f1_score
from transformers import (AutoModelForSequenceClassification, AutoTokenizer, DataCollatorWithPadding, Trainer,
                          TrainingArguments, set_seed)

from classifier.common import ETIKETLER, MAX_LEN, MODEL_ADI, jsonl_oku, on_isle, y_matrisi


class Veri(torch.utils.data.Dataset):
    def __init__(self, kayit, tok):
        self.enc = tok([on_isle(k["metin"]) for k in kayit], truncation=True, max_length=MAX_LEN)
        self.y = y_matrisi(kayit)

    def __len__(self):
        return len(self.y)

    def __getitem__(self, i):
        d = {k: v[i] for k, v in self.enc.items()}
        d["labels"] = self.y[i]
        return d


def sigmoid(x):
    return 1 / (1 + np.exp(-x))


def esik_sec(y, p) -> list[float]:
    """Her sinyal icin F1'i en yuksek yapan esik (val'de)."""
    adaylar = np.arange(0.1, 0.91, 0.05)
    out = []
    for j in range(y.shape[1]):
        if y[:, j].sum() == 0:
            out.append(0.5)
            continue
        out.append(float(max(adaylar, key=lambda t: f1_score(y[:, j], p[:, j] >= t, zero_division=0))))
    return out


def metrics(ep):
    logits, y = ep
    pred = sigmoid(logits) >= 0.5
    return {"f1_makro": f1_score(y, pred, average="macro", zero_division=0)}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--train", default="data/splits/train.jsonl")
    ap.add_argument("--val", default="data/splits/val.jsonl")
    ap.add_argument("--out", default="outputs/clf")
    ap.add_argument("--epochs", type=float, default=5)
    ap.add_argument("--lr", type=float, default=5e-5)
    ap.add_argument("--bs", type=int, default=32)
    ap.add_argument("--seed", type=int, default=42)
    a = ap.parse_args()
    set_seed(a.seed)

    tok = AutoTokenizer.from_pretrained(MODEL_ADI)
    model = AutoModelForSequenceClassification.from_pretrained(
        MODEL_ADI, num_labels=len(ETIKETLER), problem_type="multi_label_classification",
        id2label=dict(enumerate(ETIKETLER)), label2id={e: i for i, e in enumerate(ETIKETLER)})
    tr, va = Veri(jsonl_oku(a.train), tok), Veri(jsonl_oku(a.val), tok)
    args = TrainingArguments(
        output_dir=a.out, num_train_epochs=a.epochs, learning_rate=a.lr,
        per_device_train_batch_size=a.bs, per_device_eval_batch_size=64, weight_decay=0.01,
        warmup_steps=0.1, eval_strategy="epoch", save_strategy="epoch", save_total_limit=1,
        load_best_model_at_end=True, metric_for_best_model="f1_makro", logging_steps=20,
        report_to="none", seed=a.seed, fp16=torch.cuda.is_available())
    tr_er = Trainer(model=model, args=args, train_dataset=tr, eval_dataset=va, compute_metrics=metrics,
                     data_collator=DataCollatorWithPadding(tok))
    tr_er.train()
    final = Path(a.out) / "final"
    tr_er.save_model(final)
    tok.save_pretrained(final)
    p = sigmoid(tr_er.predict(va).predictions)
    esik = dict(zip(ETIKETLER, esik_sec(va.y, p)))
    (final / "esikler.json").write_text(json.dumps(esik, indent=2), encoding="utf-8")
    print("esikler:", esik, "\nkaydedildi:", final)


if __name__ == "__main__":
    main()
