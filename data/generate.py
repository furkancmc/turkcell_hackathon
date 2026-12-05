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
def istemci():
    from dotenv import load_dotenv
    from openai import OpenAI
    load_dotenv()
    key, base, model = os.getenv("LLM_API_KEY"), os.getenv("LLM_BASE_URL"), os.getenv("LLM_MODEL")
    if not (key and base and model):
        sys.exit("HATA: .env icinde LLM_API_KEY, LLM_BASE_URL, LLM_MODEL tanimli olmali "
                 "(.env.example'a bakin). API'siz denemek icin --mock kullanin.")
    return OpenAI(api_key=key, base_url=base), model


def llm_uret(client, model: str, istem: str, tohum: int, deneme: int = 3) -> str:
    for i in range(deneme):
        try:
            r = client.chat.completions.create(
                model=model, temperature=1.0, seed=tohum, max_tokens=300,
                messages=[{"role": "user", "content": istem}])
            return (r.choices[0].message.content or "").strip()
        except Exception as e:  # ag/oran siniri
            print(f"[uyari] tohum {tohum} deneme {i+1}: {type(e).__name__}: {e}", file=sys.stderr)
            time.sleep(2 ** i)
    return ""


def temizle(t: str) -> str:
    t = t.strip().strip('"“”').strip()
    return re.sub(r"\s+", " ", t)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--n", type=int, default=60, help="uretilecek kayit sayisi (once kucuk ornek)")
    ap.add_argument("--seed", type=int, default=0, help="baslangic tohumu")
    ap.add_argument("--out", type=Path, default=Path("data/raw/uretim.jsonl"))
    ap.add_argument("--mock", action="store_true")
    ap.add_argument("--fraud-ratio", type=float, default=0.6)
    a = ap.parse_args()

    if a.mock:
        client, model = None, "mock"
    else:
        client, model = istemci()
    a.out.parent.mkdir(parents=True, exist_ok=True)
    gorulen, yazilan = set(), 0
    dolandirici = [k for k, v in TAXONOMY["senaryolar"].items() if v["etiket"] == "dolandirici"]
    normal = [k for k, v in TAXONOMY["senaryolar"].items() if v["etiket"] == "normal"]
    with open(a.out, "w", encoding="utf-8") as f:
        for i in range(a.n):
            tohum = a.seed + i
            rng = random.Random(tohum * 7919)
            sen = rng.choice(dolandirici if rng.random() < a.fraud_ratio else normal)
            pr = parametre_sec(tohum, sen)
            metin = mock_uret(pr, rng) if a.mock else llm_uret(client, model, istem_olustur(pr), tohum)
            metin = temizle(metin)
            if not metin or metin.lower() in gorulen:
                continue
            gorulen.add(metin.lower())
            kayit = {"id": f"{model}-{tohum:06d}", "metin": metin, "etiket": pr["etiket"],
                     "senaryo": pr["senaryo"], "sinyaller": pr["sinyaller"],
                     "uretici_model": model, "tohum": tohum}
            f.write(json.dumps(kayit, ensure_ascii=False) + "\n")
            yazilan += 1
    print(f"{yazilan}/{a.n} kayit -> {a.out}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
