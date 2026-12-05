"""En iyi acik agirlikli modele PEFT/LoRA ile ince ayar (ogretmen model).

HAZIRLIK BETIGI: GPU yoksa calismayi reddeder. Bu makinede CALISTIRILMADI (yalnizca hazirlandi).
Girdi: JSONL (metin, sinyaller) -> hedef: {"sinyaller": [...]} JSON'u (instruction tuning).

  python -m teacher.lora_train --base <HF model id> --train data/splits/train.jsonl --val data/splits/val.jsonl
"""
import argparse
import json
import sys

from classifier.common import jsonl_oku


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--base", required=True, help="HF model kimligi (compare_llms'de kazanan acik model)")
    ap.add_argument("--train", default="data/splits/train.jsonl")
    ap.add_argument("--val", default="data/splits/val.jsonl")
    ap.add_argument("--out", default="outputs/teacher_lora")
    ap.add_argument("--epochs", type=float, default=3)
    ap.add_argument("--lr", type=float, default=2e-4)
    ap.add_argument("--r", type=int, default=16)
    ap.add_argument("--bs", type=int, default=4)
    ap.add_argument("--load-4bit", action="store_true", help="QLoRA (bitsandbytes gerekir)")
    a = ap.parse_args()

    import torch
    if not torch.cuda.is_available():
        sys.exit("GPU bulunamadi: LoRA egitimi calistirilmadi (betik hazir). Colab T4/GPU'da calistirin.")
    from datasets import Dataset
    from peft import LoraConfig, get_peft_model
    from transformers import (AutoModelForCausalLM, AutoTokenizer, DataCollatorForLanguageModeling, Trainer,
                              TrainingArguments)
    from teacher.compare_llms import SISTEM

    tok = AutoTokenizer.from_pretrained(a.base)
    tok.pad_token = tok.pad_token or tok.eos_token
    kw = {"torch_dtype": torch.bfloat16 if torch.cuda.is_bf16_supported() else torch.float16}
    if a.load_4bit:
        from transformers import BitsAndBytesConfig
        kw["quantization_config"] = BitsAndBytesConfig(load_in_4bit=True, bnb_4bit_compute_dtype=torch.float16)
    model = AutoModelForCausalLM.from_pretrained(a.base, device_map="auto", **kw)
    model = get_peft_model(model, LoraConfig(r=a.r, lora_alpha=2 * a.r, lora_dropout=0.05, task_type="CAUSAL_LM",
                                             target_modules="all-linear"))
    model.print_trainable_parameters()

    def hazirla(k):
        istem = f"{SISTEM}\n\nCevap metni: {k['metin']}\nJSON:"
        hedef = " " + json.dumps({"sinyaller": k["sinyaller"]}, ensure_ascii=False) + tok.eos_token
        p, h = tok(istem)["input_ids"], tok(hedef, add_special_tokens=False)["input_ids"]
        ids = (p + h)[:512]
        return {"input_ids": ids, "attention_mask": [1] * len(ids), "labels": ([-100] * len(p) + h)[:512]}

    tr = Dataset.from_list([hazirla(k) for k in jsonl_oku(a.train)])
    va = Dataset.from_list([hazirla(k) for k in jsonl_oku(a.val)])
    args = TrainingArguments(output_dir=a.out, num_train_epochs=a.epochs, learning_rate=a.lr,
                             per_device_train_batch_size=a.bs, gradient_accumulation_steps=4,
                             eval_strategy="epoch", save_strategy="epoch", save_total_limit=1, logging_steps=10,
                             bf16=torch.cuda.is_bf16_supported(), fp16=not torch.cuda.is_bf16_supported(),
                             report_to="none", warmup_steps=0.05)

    def pad(batch):  # labels'i de doldur
        m = max(len(b["input_ids"]) for b in batch)
        f = lambda key, v: [b[key] + [v] * (m - len(b[key])) for b in batch]
        return {k: torch.tensor(f(k, v)) for k, v in
                (("input_ids", tok.pad_token_id), ("attention_mask", 0), ("labels", -100))}

    Trainer(model=model, args=args, train_dataset=tr, eval_dataset=va, data_collator=pad).train()
    model.save_pretrained(f"{a.out}/adapter")
    tok.save_pretrained(f"{a.out}/adapter")
    print("LoRA adaptoru:", f"{a.out}/adapter")
    return 0


if __name__ == "__main__":
    sys.exit(main())
