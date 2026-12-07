"""Hedefli ek egitim verisi uretici (clf4 icin):
- Yeni gercekci Turkiye senaryolari: sahte_telekom, sahte_edevlet_sgk, sahte_icra_vergi (+ zor normal karsiliklari)
- Zayif sinyalleri (sifre_bilgi_talebi, kurye_teslim) acik izlerle guclendirme.

Mevcut data/taxonomy.json listelerine dokunmaz -> eski tohumlar %100 korunur.
Yalnizca egitime eklenir; val / test / test_model sabit ve dokunulmaz kalir.

  python -m data.generate_targeted --n 180 --out data/raw/hedefli_v4.jsonl
"""
from __future__ import annotations

import argparse
import json
import os
import random
import re
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from dotenv import load_dotenv

from data.generate import ETIKETLER, SORU, TAXONOMY, istemci, llm_uret, temizle

YENI_SENARYOLAR = {
    "sahte_telekom": {
        "etiket": "dolandirici",
        "aciklama": "Sahte GSM/telekom operatörü görevlisi: 'hattınız kapanacak / tarifeniz yenileniyor / 5G geçişi' diyerek telefona gelen SMS onay kodunu, şifreyi veya kart bilgisini isteme.",
        "zorunlu_olasi": [["sifre_bilgi_talebi", "resmi_kimlik_iddiasi", "tehdit_aciliyet"],
                          ["sifre_bilgi_talebi", "resmi_kimlik_iddiasi", "gizlilik_telkini"],
                          ["sifre_bilgi_talebi", "para_altin_talebi", "tehdit_aciliyet"]],
    },
    "sahte_edevlet_sgk": {
        "etiket": "dolandirici",
        "aciklama": "Sahte e-Devlet/SGK/emekli promosyonu araması: 'emekli ikramiyeniz yatacak' diyerek e-Devlet şifresi, TC kimlik, SMS doğrulama kodu veya uzaktan erişim uygulaması yükleme isteme.",
        "zorunlu_olasi": [["sifre_bilgi_talebi", "resmi_kimlik_iddiasi", "tehdit_aciliyet"],
                          ["sifre_bilgi_talebi", "para_altin_talebi", "gizlilik_telkini"],
                          ["sifre_bilgi_talebi", "resmi_kimlik_iddiasi"]],
    },
    "sahte_icra_vergi": {
        "etiket": "dolandirici",
        "aciklama": "Sahte icra/hukuk bürosu/vergi dairesi: 'hakkınızda icra dosyası açıldı, bugün ödemezseniz eve haciz gelecek' diyerek acil para aktarımı veya bilgi isteme.",
        "zorunlu_olasi": [["resmi_kimlik_iddiasi", "tehdit_aciliyet", "para_altin_talebi"],
                          ["resmi_kimlik_iddiasi", "tehdit_aciliyet", "sifre_bilgi_talebi"],
                          ["tehdit_aciliyet", "para_altin_talebi", "gizlilik_telkini"]],
    },
    "kurye_altin_hedefli": {
        "etiket": "dolandirici",
        "aciklama": "Polis/savcı/banka kılığında evdeki altın/para/kartı teslim almak üzere kapıya kurye veya sivil görevli gönderilmesi.",
        "zorunlu_olasi": [["kurye_teslim", "para_altin_talebi", "gizlilik_telkini"],
                          ["kurye_teslim", "resmi_kimlik_iddiasi", "tehdit_aciliyet"],
                          ["kurye_teslim", "sifre_bilgi_talebi", "para_altin_talebi"]],
    },
    "sahte_banka_sifre": {
        "etiket": "dolandirici",
        "aciklama": "Sahte banka güvenlik birimi: 'kartınızdan izinsiz işlem yapılıyor' diyerek mobil bankacılık şifresi, SMS 6 haneli onay kodu, CVV veya AnyDesk benzeri uygulama isteme.",
        "zorunlu_olasi": [["sifre_bilgi_talebi", "resmi_kimlik_iddiasi", "tehdit_aciliyet"],
                          ["sifre_bilgi_talebi", "gizlilik_telkini", "tehdit_aciliyet"]],
    },
    "gercek_telekom": {
        "etiket": "normal",
        "aciklama": "Gerçek operatör/telekom müşteri hizmetleri: tarife bilgilendirme veya fatura hatırlatma. Şifre, SMS kodu, kart bilgisi veya acil para İSTEMEZ; yaşlı bunu açıkça belirtir.",
        "zorunlu_olasi": [[]],
    },
    "gercek_edevlet_sgk": {
        "etiket": "normal",
        "aciklama": "Gerçek kurum/belediye/hastane/SGK bilgilendirmesi: evrak veya randevu hatırlatması; şifre/kod/para istemez, sadece kuruma veya şubeye davet eder.",
        "zorunlu_olasi": [[]],
    },
    "gercek_banka_kargo_zor": {
        "etiket": "normal",
        "aciklama": "Gerçek banka veya kargo araması: kart şubede hazır veya paket kapıda teslim edildi. Yaşlı 'şifre falan sormadılar, para istemediler, kurye paketi bırakıp gitti' gibi zararsız ayrıntı verir.",
        "zorunlu_olasi": [[]],
    },
}


def ornek_plani(seed: int) -> dict:
    rng = random.Random(seed)
    p = TAXONOMY["parametreler"]
    dol = ["sahte_telekom", "sahte_edevlet_sgk", "sahte_icra_vergi", "kurye_altin_hedefli", "sahte_banka_sifre"]
    nor = ["gercek_telekom", "gercek_edevlet_sgk", "gercek_banka_kargo_zor"]
    sen = rng.choice(dol if rng.random() < 0.65 else nor)
    meta = YENI_SENARYOLAR[sen]
    sinyaller = sorted(rng.choice(meta["zorunlu_olasi"]), key=ETIKETLER.index)
    return {
        "senaryo": sen,
        "etiket": meta["etiket"],
        "sinyaller": sinyaller,
        "yas": rng.choice(p["yas"]),
        "sehir_agiz": rng.choice(p["sehir_agiz"]),
        "suphe_duzeyi": rng.choice(p["suphe_duzeyi"]),
        "uzunluk": rng.choice(["kısa (2-3 cümle)", "orta (3-5 cümle)", "uzun (5-7 cümle)"]),
        "ton": rng.choice(p["ses_tonu"]),
    }


def istem_yaz(pr: dict) -> str:
    meta = YENI_SENARYOLAR[pr["senaryo"]]
    if pr["etiket"] == "dolandirici":
        sig = "\n".join(f"- {k}: {TAXONOMY['etiketler'][k]}" for k in pr["sinyaller"])
        durum = (
            f"Arayan bir DOLANDIRICIYDI. Senaryo: {meta['aciklama']}\n"
            f"ÖNEMLİ: Cevapta aşağıda listelenen HER BİR sinyalin somut, doğal ve konuşma diliyle söylenmiş "
            f"bir izi mutlaka yer alsın (etiket adını asla yazma, hiçbir sinyali atlama):\n{sig}"
        )
    else:
        durum = (
            f"Arayan MEŞRU biriydi (dolandırıcı DEĞİL). Senaryo: {meta['aciklama']}\n"
            "Cevapta dolandırıcılık sinyali (para/altın/şifre/kod talebi, tehdit, gizlilik) olmasın; "
            "sıradan, zararsız bir görüşmeyi anlatsın."
        )
    return (
        f"Bir telefon görüşmesi bitti ve uygulama yaşlı kullanıcıya şunu sordu: \"{SORU}\"\n"
        f"Kullanıcının SESLİ cevabını konuşma dilinde ve ASR çıktısı gibi (noktalama az, küçük harf) yaz.\n"
        f"Kullanıcı: {pr['yas']} yaşında, {pr['sehir_agiz']} ağzı; şüphe: {pr['suphe_duzeyi']}; "
        f"ton: {pr['ton']}; uzunluk: {pr['uzunluk']}.\n{durum}\n"
        "Yalnızca kullanıcının söylediği metni döndür."
    )


def toplu_uret(client, model: str, grup: list[tuple[int, dict]]) -> list[str]:
    n = len(grup)
    blok = "\n\n".join(f"=== KULLANICI {i + 1} ===\n{istem_yaz(pr)}" for i, (_, pr) in enumerate(grup))
    istem = (
        f"Aşağıda {n} AYRI ve BAĞIMSIZ istem var. Her biri için kendi kullanıcısının sesli cevabını yaz; "
        f"açılışlar ve üslup birbirine benzemesin.\n\n{blok}\n\n"
        f"ÇIKTI BİÇİMİ: tam olarak {n} satır; her satır `[N] cevap metni`. Başka hiçbir şey yazma."
    )
    ham = llm_uret(client, model, istem, grup[0][0])
    bulunan = {int(m.group(1)): m.group(2) for m in re.finditer(r"^\s*\[(\d+)\]\s*(.+?)\s*$", ham, re.M)}
    return [bulunan.get(i + 1, "") for i in range(n)]


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--n", type=int, default=180)
    ap.add_argument("--seed", type=int, default=8000)
    ap.add_argument("--batch-size", type=int, default=6)
    ap.add_argument("--workers", type=int, default=4)
    ap.add_argument("--out", type=Path, default=Path("data/raw/hedefli_v4.jsonl"))
    ap.add_argument("--resume", action="store_true")
    a = ap.parse_args()

    load_dotenv(Path(__file__).resolve().parent.parent / ".env")
    os.environ.setdefault("LLM_MAX_TOKENS", "7000")
    client, model = istemci()
    a.out.parent.mkdir(parents=True, exist_ok=True)

    isler = [(a.seed + i, ornek_plani(a.seed + i)) for i in range(a.n)]
    gorulen, yapilmis = set(), set()
    if a.resume and a.out.exists():
        for s in a.out.read_text(encoding="utf-8").splitlines():
            if not s.strip():
                continue
            r = json.loads(s)
            gorulen.add(r["metin"].lower())
            yapilmis.add(r["tohum"])
        isler = [x for x in isler if x[0] not in yapilmis]
        print(f"[resume] {len(yapilmis)} var, {len(isler)} eksik uretilecek", flush=True)

    gruplar = [isler[i:i + a.batch_size] for i in range(0, len(isler), a.batch_size)]
    yazilan = 0
    with open(a.out, "a" if a.resume else "w", encoding="utf-8") as f, ThreadPoolExecutor(max_workers=a.workers) as ex:
        def sonuclar():
            for g, ms in zip(gruplar, ex.map(lambda gr: toplu_uret(client, model, gr), gruplar)):
                yield from zip(g, ms)

        for k, ((tohum, pr), metin) in enumerate(sonuclar(), 1):
            metin = temizle(metin)
            print(f"[{k}/{len(isler)}] tohum {tohum} ({pr['senaryo']}) {'ok' if metin else 'BOS'}", flush=True)
            if not metin or metin.lower() in gorulen:
                continue
            gorulen.add(metin.lower())
            kayit = {
                "id": f"hedefli-{tohum:06d}",
                "metin": metin,
                "etiket": pr["etiket"],
                "senaryo": pr["senaryo"],
                "sinyaller": pr["sinyaller"],
                "uretici_model": model,
                "tohum": tohum,
            }
            f.write(json.dumps(kayit, ensure_ascii=False) + "\n")
            f.flush()
            yazilan += 1
    print(f"Tamam: {yazilan}/{len(isler)} yeni kayit -> {a.out}", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
