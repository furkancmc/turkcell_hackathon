"""Birkac LLM'i INCE AYARSIZ, ayni test kumesinde karsilastirir (sinyal etiketleme, few-shot).

Her model icin: metin -> JSON {"sinyaller":[...]} ; classifier.evaluate ile ayni metrikler.
OpenAI uyumlu uc nokta; .env: LLM_API_KEY, LLM_BASE_URL. Modeller --models ile verilir.

  python -m teacher.compare_llms --data data/splits/test.jsonl --models gpt-4o-mini model2 --limit 100
Anahtar yoksa dururken anlasilir mesaj verir. Gizli anahtar koda yazilmaz.
"""
import argparse
import json
import os
import sys
from pathlib import Path

from classifier.common import ETIKETLER, jsonl_oku
from classifier.evaluate import raporla, tahminlerden_rapor
from data.generate import TAXONOMY

SISTEM = (
    "Bir telefon görüşmesinden sonra yaşlı kullanıcının verdiği sesli cevabın metni verilecek. "
    "Metinde aşağıdaki dolandırıcılık sinyallerinden hangileri VAR, belirle. Meşru aramalarda (gerçek banka, "
    "kargo, hastane, belediye, akraba) sinyal yoktur.\n"
    + "\n".join(f"- {k}: {v}" for k, v in TAXONOMY["etiketler"].items())
    + '\nYalnızca JSON döndür: {"sinyaller": ["..."]}. Sinyal yoksa boş liste.'
)


def sinyal_coz(cevap: str) -> set[str]:
    try:
        i, j = cevap.index("{"), cevap.rindex("}") + 1
        return {s for s in json.loads(cevap[i:j]).get("sinyaller", []) if s in ETIKETLER}
    except (ValueError, json.JSONDecodeError):
        return set()


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--data", default="data/splits/test.jsonl")
    ap.add_argument("--models", nargs="+", required=True)
    ap.add_argument("--limit", type=int)
    ap.add_argument("--out", default="eval/teacher_karsilastirma.json")
    a = ap.parse_args()
    from dotenv import load_dotenv
    load_dotenv()
    key, base = os.getenv("LLM_API_KEY"), os.getenv("LLM_BASE_URL")
    if not (key and base):
        sys.exit("HATA: .env icinde LLM_API_KEY ve LLM_BASE_URL gerekli (.env.example'a bakin).")
    from openai import OpenAI
    istemci = OpenAI(api_key=key, base_url=base)
    kayit = jsonl_oku(a.data)[: a.limit]
    sonuc = {}
    for m in a.models:
        tahmin = []
        for k in kayit:
            try:
                r = istemci.chat.completions.create(
                    model=m, temperature=0, max_tokens=120,
                    messages=[{"role": "system", "content": SISTEM}, {"role": "user", "content": k["metin"]}])
                tahmin.append(sinyal_coz(r.choices[0].message.content or ""))
            except Exception as e:
                print(f"[uyari] {m} {k['id']}: {type(e).__name__}: {e}", file=sys.stderr)
                tahmin.append(set())
        rapor = tahminlerden_rapor(kayit, tahmin)
        raporla(m, rapor)
        sonuc[m] = rapor
    Path(a.out).parent.mkdir(parents=True, exist_ok=True)
    Path(a.out).write_text(json.dumps(sonuc, ensure_ascii=False, indent=2), encoding="utf-8")
    best = max(sonuc, key=lambda m: sonuc[m]["makro_f1"])
    print(f"\nEn iyi (makro F1): {best} -> bunu lora_train.py ile ince ayarlayin.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
