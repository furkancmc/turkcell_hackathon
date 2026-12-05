"""Hesaptaki sesleri listeler (Voices: Read) -> tablo + voices_candidates.json (SEÇİMİ SİZ YAPARSINIZ).

  python scripts/list_voices.py
Turkce ile uyumlu: verified_languages icinde tr ya da labels'ta Turkish/tr gecen sesler isaretlenir (TR*).
Kutuphaneden hesaba EKLENMEMIS sesler API ile kullanilamayabilir; bu betik yalnizca hesabinizdakileri gorur.
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts.elevenlabs_client import Client, ElevenLabsError  # noqa: E402


def turkce_mi(v: dict) -> tuple[bool, str]:
    for vl in v.get("verified_languages") or []:
        if str(vl.get("language", "")).lower() in ("tr", "turkish") or str(vl.get("locale", "")).lower().startswith("tr"):
            return True, "verified_languages"
    lab = " ".join(str(x).lower() for x in (v.get("labels") or {}).values())
    if "turkish" in lab or "türk" in lab or lab.split() and "tr" in lab.split():
        return True, "labels"
    return False, ""


def ozet(v: dict) -> dict:
    lab = v.get("labels") or {}
    tr, kaynak = turkce_mi(v)
    return {"voice_id": v["voice_id"], "name": v.get("name"), "category": v.get("category"),
            "gender": lab.get("gender"), "age": lab.get("age"), "accent": lab.get("accent"),
            "language": lab.get("language"), "use_case": lab.get("use_case") or lab.get("use case"),
            "verified_languages": [vl.get("language") or vl.get("locale") for vl in v.get("verified_languages") or []],
            "turkce_uyumlu": tr, "turkce_kaynak": kaynak}


def main() -> int:
    try:
        sesler = [ozet(v) for v in Client().voices()]
    except ElevenLabsError as e:
        print("HATA:", e)
        return 1
    sesler.sort(key=lambda s: (not s["turkce_uyumlu"], str(s["name"])))
    print(f"{'':3}{'voice_id':<24}{'name':<22}{'cinsiyet':<9}{'yas':<14}{'aksan':<12}{'dil/etiket':<12}kategori")
    print("-" * 110)
    for s in sesler:
        print(f"{'TR*' if s['turkce_uyumlu'] else '':3}{s['voice_id']:<24}{str(s['name'])[:21]:<22}{str(s['gender'] or '-'):<9}"
              f"{str(s['age'] or '-'):<14}{str(s['accent'] or '-')[:11]:<12}{str(s['language'] or '-')[:11]:<12}{s['category'] or '-'}")
    Path("voices_candidates.json").write_text(json.dumps(sesler, ensure_ascii=False, indent=2), encoding="utf-8")
    tr = [s for s in sesler if s["turkce_uyumlu"]]
    print(f"\n{len(sesler)} ses, {len(tr)} tanesi Turkce ile uyumlu isaretli (TR*). voices_candidates.json yazildi (git'e girmez).")
    if not tr:
        print("UYARI: Turkce dogrulanmis ses yok. Kutuphaneden hesabiniza eklemeniz gerekebilir; "
              "ElevenLabs Voice Library'de dil=Turkish filtresiyle seslerin 'Add to My Voices' ile eklenmesi lazim.")
    print("\nSECIM SIZDE: voices.json olusturun:\n"
          '  {"model_id": "<modelin model_id>", "voices": [{"voice_id": "...", "name": "..."}, ...]}')
    return 0


if __name__ == "__main__":
    sys.exit(main())
