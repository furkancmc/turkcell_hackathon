"""Sentetik "magdur cevabi" uretici.

Uygulama arama bitince yasliya "Arayan kendini polis/savci/banka gorevlisi olarak tanitti mi?
Sizden para, altin ya da bilgi istedi mi?" diye sorar. Kayit = yaslinin sesli cevabinin metni.

Her kayit icin yas, sehir/agiz, suphe duzeyi, senaryo, yarim agiz cevap vb. TOHUMDAN rastgele secilir
(ayni tohum -> ayni parametreler; tekrar uretilebilir).

.env: LLM_API_KEY, LLM_BASE_URL, LLM_MODEL  (OpenAI uyumlu uc nokta)

  python -m data.generate --n 60                 # gercek LLM
  python -m data.generate --n 60 --mock          # API'siz, sablonla (hat testi icin)
"""
import argparse
import json
import os
import random
import re
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

TAXONOMY = json.loads((Path(__file__).parent / "taxonomy.json").read_text(encoding="utf-8"))
ETIKETLER = list(TAXONOMY["etiketler"])
SORU = ("Arayan kendini polis, savcı ya da banka görevlisi olarak tanıttı mı? "
        "Sizden para, altın ya da bilgi istedi mi?")


def parametre_sec(tohum: int, senaryo: str | None = None) -> dict:
    rng = random.Random(tohum)
    p = TAXONOMY["parametreler"]
    sen = senaryo or rng.choice(list(TAXONOMY["senaryolar"]))
    s = TAXONOMY["senaryolar"][sen]
    if s["etiket"] == "dolandirici":
        olasi = s["sinyaller_olasi"]
        k = rng.randint(1, min(4, len(olasi)))
        sinyaller = sorted(rng.sample(olasi, k), key=ETIKETLER.index)
    else:
        sinyaller = []
    return {
        "senaryo": sen, "etiket": s["etiket"], "sinyaller": sinyaller,
        "yas": rng.choice(p["yas"]), "sehir_agiz": rng.choice(p["sehir_agiz"]),
        "suphe_duzeyi": rng.choice(p["suphe_duzeyi"]),
        "yarim_agiz": rng.choice(p["yarim_agiz_cevap"]),
        "uzunluk": rng.choice(p["cevap_uzunlugu"]), "ton": rng.choice(p["ses_tonu"]),
    }


def istem_olustur(pr: dict) -> str:
    s = TAXONOMY["senaryolar"][pr["senaryo"]]
    if pr["etiket"] == "dolandirici":
        sig = "\n".join(f"- {k}: {TAXONOMY['etiketler'][k]}" for k in pr["sinyaller"])
        durum = (f"Arayan bir DOLANDIRICIYDI. Senaryo: {s['aciklama']}\n"
                 f"Görüşmede şu sinyaller gerçekleşti (cevapta bunlara dair doğal izler olsun, "
                 f"ama etiket adlarını asla söyleme):\n{sig}")
    else:
        durum = (f"Arayan MEŞRU biriydi (dolandırıcı DEĞİL). Senaryo: {s['aciklama']}\n"
                 "Cevapta dolandırıcılık sinyali (para/altın/şifre talebi, tehdit, gizlilik) olmasın; "
                 "kişi sıradan bir aramayı anlatsın.")
    yarim = ("Kişi arayanın 'kimseye söyleme' telkini yüzünden soruya YARIM AĞIZLA, kaçamak ve "
             "bilgiyi tam vermeden cevap versin.") if pr["yarim_agiz"] else ""
    return (
        f"Bir telefon görüşmesi bitti ve uygulama yaşlı kullanıcıya şunu sordu: \"{SORU}\"\n"
        f"Kullanıcının SESLİ cevabını, konuşma dilinde ve ASR çıktısı gibi (noktalama az, "
        f"küçük harf, bazen tekrar/duraksama) yaz.\n\n"
        f"Kullanıcı: {pr['yas']} yaşında, {pr['sehir_agiz']} bölgesinden; ağız ve deyimleri buna uygun olsun. "
        f"Şüphe düzeyi: {pr['suphe_duzeyi']}. Ses tonu: {pr['ton']}. Uzunluk: {pr['uzunluk']}.\n"
        f"{durum}\n{yarim}\n\n"
        "Yalnızca kullanıcının söylediği metni döndür. Tırnak, açıklama veya başlık ekleme."
    ).strip()


# ---- mock (API'siz) -------------------------------------------------------
_MOCK_SIG = {
    "resmi_kimlik_iddiasi": ["savcıyım dedi", "polis olduğunu söyledi", "bankadanım dedi"],
    "para_altin_talebi": ["parayı güvenli hesaba aktarmamı istedi", "altınları vermemi istedi"],
    "gizlilik_telkini": ["kimseye söyleme dedi", "bankaya gitme dedi"],
    "tehdit_aciliyet": ["hemen yapmazsam tutuklanırmışım", "hesabım bloke olacakmış"],
    "sifre_bilgi_talebi": ["şifremi sordu", "telefona gelen kodu istedi"],
    "kurye_teslim": ["birini gönderecekmiş alsın diye", "kapıya kurye gelecekmiş"],
}
_MOCK_NORMAL = ["kargom geldi diye aradı adres sordu sağ olsun", "hastaneden randevu hatırlattılar",
                "belediyeden su kesintisi diye aradılar", "kızım aradı bayramda gelecekmiş",
                "bankadan kartım hazır diye aradı şubeye gelince alırım", "sigortadan poliçe yenileme dedi"]


def mock_uret(pr: dict, rng: random.Random) -> str:
    if pr["etiket"] == "normal":
        return rng.choice(_MOCK_NORMAL) + rng.choice(["", " bir şey istemedi", " yok bir şey"])
    parca = [rng.choice(_MOCK_SIG[k]) for k in pr["sinyaller"]]
    return ("evet " if rng.random() < .7 else "ıı ") + " ve ".join(parca) + rng.choice(["", " korktum", " ne yapayım"])


# ---- LLM ------------------------------------------------------------------
def istemci(model_ez: str | None = None):
    from dotenv import load_dotenv
    from openai import OpenAI
    load_dotenv()
    key, base, model = os.getenv("LLM_API_KEY"), os.getenv("LLM_BASE_URL"), os.getenv("LLM_MODEL")
    if not (key and base and (model or model_ez)):
        sys.exit("HATA: .env icinde LLM_API_KEY, LLM_BASE_URL, LLM_MODEL tanimli olmali "
                 "(.env.example'a bakin). API'siz denemek icin --mock kullanin.")
    return OpenAI(api_key=key, base_url=base, timeout=180), (model_ez or model)


# Dusunen (reasoning) modeller token butcesinin bir kismini dusunmeye harcar; 300 bos yanit verir.
MAX_TOKEN = int(os.getenv("LLM_MAX_TOKENS", "3000"))
# Dusunme KAPALI: acikken istek basina ~50 sn, kapaliyken ~3 sn (olculdu). LLM_THINKING=1 ile acilir.
DUSUNME = os.getenv("LLM_THINKING", "0") == "1"


def llm_uret(client, model: str, istem: str, tohum: int, deneme: int = 8) -> str:
    for i in range(deneme):
        try:
            r = client.chat.completions.create(
                model=model, temperature=1.0, seed=tohum, max_tokens=MAX_TOKEN,
                extra_body={"chat_template_kwargs": {"enable_thinking": DUSUNME}},
                messages=[{"role": "user", "content": istem}])
            return (r.choices[0].message.content or "").strip()
        except Exception as e:  # ag/oran siniri
            print(f"[uyari] tohum {tohum} deneme {i+1}: {type(e).__name__}: {e}", file=sys.stderr)
            time.sleep(min(5 * 2 ** i, 60))  # 429 (modelde en fazla 2 eszamanli istek) icin uzun bekleme
    return ""


def llm_toplu(client, model: str, grup: list) -> list[str]:
    """Tek istekte len(grup) kayit: istek basina sabit gecikme (~5-50 sn, sunucu yukune bagli) kayitlara bolunur.
    Ayristirilamayan kayit "" doner; --resume ile sonra tekrar denenir."""
    n = len(grup)
    bloklar = "\n\n".join(f"=== KULLANICI {i + 1} ===\n{istem_olustur(pr)}" for i, (_, pr, _) in enumerate(grup))
    istem = (f"Aşağıda {n} AYRI ve birbirinden BAĞIMSIZ istem var. Her biri için kendi kullanıcısının sesli cevabını yaz; "
             f"cevaplar üslup ve açılış bakımından birbirine benzemesin.\n\n{bloklar}\n\n"
             f"ÇIKTI BİÇİMİ: tam olarak {n} satır; her satır `[N] cevap metni` (N = kullanıcı numarası). "
             "Başka hiçbir şey yazma.")
    ham = llm_uret(client, model, istem, grup[0][0])
    bulunan = {int(m.group(1)): m.group(2) for m in re.finditer(r"^\s*\[(\d+)\]\s*(.+?)\s*$", ham, re.M)}
    return [bulunan.get(i + 1, "") for i in range(n)]


def temizle(t: str) -> str:
    t = t.strip().strip('"“”').strip()
    return re.sub(r"\s+", " ", t)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--n", type=int, default=60, help="uretilecek kayit sayisi (once kucuk ornek)")
    ap.add_argument("--seed", type=int, default=0, help="baslangic tohumu")
    ap.add_argument("--model", help=".env LLM_MODEL yerine bu modeli kullan")
    ap.add_argument("--out", type=Path, default=Path("data/raw/uretim.jsonl"))
    ap.add_argument("--mock", action="store_true")
    ap.add_argument("--resume", action="store_true", help="--out icindeki tohumlari atla, eksikleri ekle")
    ap.add_argument("--batch-size", type=int, default=8, help="tek istekte kac kayit (1 = tek tek)")
    ap.add_argument("--workers", type=int, default=4, help="paralel LLM istegi (Evren API: hesapta toplam en fazla 4)")
    ap.add_argument("--fraud-ratio", type=float, default=0.6)
    a = ap.parse_args()

    if a.mock:
        client, model = None, "mock"
    else:
        client, model = istemci(a.model)
    a.out.parent.mkdir(parents=True, exist_ok=True)
    gorulen, yazilan, yapilmis = set(), 0, set()
    dolandirici = [k for k, v in TAXONOMY["senaryolar"].items() if v["etiket"] == "dolandirici"]
    normal = [k for k, v in TAXONOMY["senaryolar"].items() if v["etiket"] == "normal"]
    isler = []
    for i in range(a.n):
        tohum = a.seed + i
        rng = random.Random(tohum * 7919)
        sen = rng.choice(dolandirici if rng.random() < a.fraud_ratio else normal)
        pr = parametre_sec(tohum, sen)
        isler.append((tohum, pr, rng))

    def uret(is_):
        tohum, pr, rng = is_
        return mock_uret(pr, rng) if a.mock else llm_uret(client, model, istem_olustur(pr), tohum)

    # LLM cagrilari yavas (dusunen model, ~1 dk); paralel gonder, sirayi koru, bittikce yaz.
    if a.resume and a.out.exists():
        for satir in a.out.read_text(encoding="utf-8").splitlines():
            r = json.loads(satir)
            gorulen.add(r["metin"].lower())
            yapilmis.add(r["tohum"])
        isler = [x for x in isler if x[0] not in yapilmis]
        print(f"[resume] {len(yapilmis)} kayit var, {len(isler)} eksik uretilecek", flush=True)
    B = 1 if a.mock else max(1, a.batch_size)
    gruplar = [isler[i:i + B] for i in range(0, len(isler), B)]

    def uret_grup(g):
        return [uret(x) for x in g] if B == 1 else llm_toplu(client, model, g)

    with open(a.out, "a" if a.resume else "w", encoding="utf-8") as f, ThreadPoolExecutor(max_workers=a.workers) as ex:
        def sonuclar():
            for g, ms in zip(gruplar, ex.map(uret_grup, gruplar)):
                yield from zip(g, ms)
        for k, (is_, metin) in enumerate(sonuclar(), 1):
            tohum, pr, _ = is_
            metin = temizle(metin)
            print(f"[{k}/{len(isler)}] tohum {tohum} {'ok' if metin else 'BOS'}", flush=True)
            if not metin or metin.lower() in gorulen:
                continue
            gorulen.add(metin.lower())
            kayit = {"id": f"{model}-{tohum:06d}", "metin": metin, "etiket": pr["etiket"],
                     "senaryo": pr["senaryo"], "sinyaller": pr["sinyaller"],
                     "uretici_model": model, "tohum": tohum}
            f.write(json.dumps(kayit, ensure_ascii=False) + "\n")
            f.flush()
            yazilan += 1
    print(f"{yazilan}/{a.n} kayit -> {a.out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
