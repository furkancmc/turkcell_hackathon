"""Ortak yardimcilar: yollar (hepsi depo kokune gore GORELI), JSONL, ffmpeg, hata logu, asama calistirici."""
import json
import random
import shutil
import subprocess
import sys
import time
from pathlib import Path
from typing import Callable, Iterable, Iterator


ROOT = Path(__file__).resolve().parent.parent
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from scripts.elevenlabs_client import BudgetExceeded  # noqa: E402

RAW_DIR = Path("data/raw")
AUDIO_RAW = Path("data/audio/raw")
AUDIO_PHONE = Path("data/audio/phone")
WORK_DIR = Path("data/work")
PROCESSED_DIR = Path("data/processed")
ERROR_LOG = Path("data/errors.log")
YASAK = "test_real"  # gercek ses test seti: pipeline asla dokunmaz

FFMPEG_KURULUM = (
    "ffmpeg bulunamadi. Kurulum:\n"
    "  Windows : winget install Gyan.FFmpeg   (ya da: choco install ffmpeg)\n"
    "  macOS   : brew install ffmpeg\n"
    "  Linux/Colab: apt-get install -y ffmpeg\n"
    "  (alternatif: pip install imageio-ffmpeg; bu betikler onu otomatik kullanir)"
)


def yol_guvenli(p: Path) -> Path:
    if YASAK in Path(p).parts:
        sys.exit(f"HATA: {p} gercek test setine isaret ediyor ({YASAK}); pipeline buna dokunmaz.")
    return Path(p)


def find_ffmpeg() -> str:
    exe = shutil.which("ffmpeg")
    if exe:
        return exe
    try:
        import imageio_ffmpeg
        return imageio_ffmpeg.get_ffmpeg_exe()
    except Exception:
        sys.exit(FFMPEG_KURULUM)


def ffmpeg(*args: str) -> None:
    r = subprocess.run([find_ffmpeg(), "-hide_banner", "-loglevel", "error", "-y", *args],
                       capture_output=True, text=True)
    if r.returncode != 0:
        raise RuntimeError(f"ffmpeg hata: {r.stderr.strip()[-400:]}")


def rng_for(seed: int, rec_id: str, salt: str = "") -> random.Random:
    """Kayit basina deterministik rastgelelik: --limit/--resume secimleri degistirmez."""
    return random.Random(f"{seed}:{salt}:{rec_id}")


def read_jsonl(path: Path) -> Iterator[dict]:
    with open(path, encoding="utf-8") as f:
        for n, line in enumerate(f, 1):
            if line.strip():
                try:
                    yield json.loads(line)
                except json.JSONDecodeError as e:
                    log_error("-", "okuma", f"{path}:{n} gecersiz JSON: {e}")


def append_jsonl(path: Path, records: Iterable[dict]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "a", encoding="utf-8") as f:
        for r in records:
            f.write(json.dumps(r, ensure_ascii=False) + "\n")


def done_ids(path: Path, key: str = "kaynak_id") -> set[str]:
    if not path.exists():
        return set()
    return {r.get(key) or r["id"] for r in read_jsonl(path)}


def read_raw(raw_dir: Path, limit: int | None = None) -> Iterator[tuple[str, dict]]:
    """data/raw/*.jsonl -> (dosya_adi, kayit). id = dosya adi + satir numarasi. Orijinal alanlara dokunmaz."""
    n = 0
    for f in sorted(yol_guvenli(raw_dir).glob("*.jsonl")):
        with open(f, encoding="utf-8") as fh:
            for lineno, line in enumerate(fh, 1):
                if not line.strip():
                    continue
                if limit is not None and n >= limit:
                    return
                try:
                    rec = json.loads(line)
                except json.JSONDecodeError as e:
                    log_error(f"{f.stem}_L{lineno}", "okuma", f"gecersiz JSON: {e}")
                    continue
                rec["id"] = f"{f.stem}_L{lineno}"
                rec["kaynak_dosya"] = f.name
                n += 1
                yield f.name, rec


def with_ids(path: Path) -> Path:
    """Ham JSONL'de "id" yoksa (dosya_adi_Lsatir) ekleyerek data/work/{ad}.ids.jsonl yazar ve onu dondurur."""
    path = yol_guvenli(path)
    ilk = next(read_jsonl(path), None)
    if ilk is None or "id" in ilk:
        return path
    cikti = WORK_DIR / f"{path.stem}.ids.jsonl"
    cikti.parent.mkdir(parents=True, exist_ok=True)
    cikti.unlink(missing_ok=True)
    append_jsonl(cikti, (r for _, r in read_raw(path.parent, None) if r["kaynak_dosya"] == path.name))
    return cikti


def log_error(rec_id: str, asama: str, mesaj: str) -> None:
    ERROR_LOG.parent.mkdir(parents=True, exist_ok=True)
    with open(ERROR_LOG, "a", encoding="utf-8") as f:
        f.write(f"{time.strftime('%Y-%m-%d %H:%M:%S')}\t{rec_id}\t{asama}\t{mesaj}\n")


def run_stage(girdi: Path, cikti: Path, fn: Callable[[dict], list[dict] | dict], asama: str,
              limit: int | None = None, resume: bool = True, flush_her: int = 50) -> tuple[int, int]:
    """JSONL -> JSONL. fn(kayit) tek kayit ya da kayit listesi (varyantlar) dondurur.
    Bozuk kayit sureci durdurmaz (errors.log). Her flush_her kayitta diske yazar. Donus: (basarili, hatali)."""
    yol_guvenli(girdi), yol_guvenli(cikti)
    if not girdi.exists():
        sys.exit(f"HATA: girdi yok: {girdi}")
    if not resume and cikti.exists():
        cikti.unlink()
    atla = done_ids(cikti)
    tampon, ok, hata, islenen = [], 0, 0, 0
    for rec in read_jsonl(girdi):
        if limit is not None and islenen >= limit:
            break
        islenen += 1
        if rec["id"] in atla:
            continue
        try:
            sonuc = fn(rec)
            sonuc = sonuc if isinstance(sonuc, list) else [sonuc]
            for s in sonuc:
                s.setdefault("kaynak_id", rec["id"])
            tampon += sonuc
            ok += 1
        except BudgetExceeded:  # kredi siniri: bozuk kayit DEGIL, surec durur (yazilanlar korunur)
            append_jsonl(cikti, tampon)
            raise
        except Exception as e:  # bozuk kayit tum sureci durdurmaz
            hata += 1
            log_error(rec["id"], asama, f"{type(e).__name__}: {e}")
        if len(tampon) >= flush_her:
            append_jsonl(cikti, tampon)
            tampon = []
    append_jsonl(cikti, tampon)
    print(f"[{asama}] {girdi.name}: {ok} basarili, {hata} hatali -> {cikti}")
    return ok, hata
