"""ElevenLabs modellerini listeler (Models: Access): Turkceyi destekleyen TTS modelleri + karakter kredi carpani.

  python scripts/list_models.py
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from scripts.elevenlabs_client import Client, ElevenLabsError  # noqa: E402


def turkce_destekler(m: dict) -> bool:
    return any(str(l.get("language_id", "")).lower() == "tr" or str(l.get("name", "")).lower() == "turkish"
               for l in m.get("languages") or [])


def main() -> int:
    try:
        modeller = Client().models()
    except ElevenLabsError as e:
        print("HATA:", e)
        return 1
    print(f"{'model_id':<34}{'ad':<30}{'TTS':<5}{'TR':<4}{'kredi/karakter':<15}max karakter/istek")
    print("-" * 105)
    for m in modeller:
        if not m.get("can_do_text_to_speech"):
            continue
        carpan = (m.get("model_rates") or {}).get("character_cost_multiplier", "?")
        print(f"{m['model_id']:<34}{str(m.get('name'))[:29]:<30}{'evet':<5}{'evet' if turkce_destekler(m) else 'hayir':<4}"
              f"{str(carpan):<15}{m.get('maximum_text_length_per_request', '?')}")
        if m.get("description"):
            print(f"    {m['description'][:100]}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
