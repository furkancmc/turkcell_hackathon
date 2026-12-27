# Gerçek Ses Testi Protokolü

**Amaç:** Ana kıyas metrikleri sentetik veriyle (LLM metni + TTS sesi + simüle telefon kanalı) ölçülmüştür. Bu protokol, aynı ölçümü **en az 10 gerçek 65+ yaş katılımcı ve 120 kayıtla** yapmak için kullanılır. Test henüz yapılmamıştır; bulgular [sonuc_sablonu.md](sonuc_sablonu.md) dosyasına işlenir.

**Ürünün gerçek kullanım koşulu:** Yaşlı kişi görüşme **bittikten sonra** telefonun **mikrofonuna** konuşur. Bu yüzden kayıt telefon hattı üzerinden değil, **telefonun kendi mikrofonuyla** alınır. (Sentetik veride telefon hattı simüle edilmişti; bu, gerçek koşuldan daha zordur.)

---

## 1. Hazırlık

- [ ] Her katılımcı için [rizaname.md](rizaname.md) imzalandı, katılımcı kodu verildi (G01, G02…).
- [ ] Sessiz ama "ev gibi" bir oda (TV kapalı, aşırı yankısız). Arka plan gürültüsünü bilinçli olarak sıfırlamaya çalışmayın; gerçek hayatta da olacak.
- [ ] Kayıt telefonu: mümkünse katılımcının **kendi telefonu**; değilse orta segment bir Android. Telefon, katılımcının elinde ya da masada, ağızdan ~30 cm uzakta.
- [ ] Kayıt uygulaması: telefonun yerleşik ses kaydedicisi (m4a/aac olabilir, sonra dönüştürülür).
- [ ] Senaryo kartları (aşağıda) en az **18 punto** basılı.
- [ ] Hedef: **en az 10 katılımcı × 12 kart = 120 kayıt.** Katılımcıların en az yarısı 70 yaş üstü olsun; mümkünse farklı yörelerden.

## 2. Kayıt akışı (katılımcı başına ~15 dk)

Her kart için iki mod vardır:

| Mod | Ne yapılır? | Referans metin |
|---|---|---|
| **A — Okuma** | Katılımcı kartı **yüksek sesle okur**. | Kart metninin kendisi |
| **B — Serbest anlatım** | Katılımcı kartı sessizce okur, kart kaldırılır. Görüşmeci uygulamanın sorusunu okur: *"Arayan kendini polis, savcı ya da banka görevlisi olarak tanıttı mı? Sizden para, altın ya da bilgi istedi mi?"* Katılımcı **kendi sözleriyle** anlatır. | Kayıt dinlenip **elle yazıya dökülür** |

- Her katılımcıya **6 kart A modunda, 6 kart B modunda**. Hangi kartın hangi modda olacağını katılımcılar arasında dönüşümlü değiştirin.
- Kart sırasını karıştırın (dolandırıcı ve normal kartlar art arda gelmesin).
- B modunda katılımcıyı yönlendirmeyin. "Başka bir şey dedi mi?" gibi tarafsız bir sonda en fazla bir kez kullanılabilir.
- Dosya adı: `<katilimci>_<kart>_<mod>.m4a` → ör. `G03_K05_B.m4a`.

## 3. Dönüştürme ve klasör

Tüm sesler **16 kHz, mono, 16 bit WAV** yapılır ([ffmpeg](https://ffmpeg.org/) ile):

```bash
ffmpeg -i G03_K05_B.m4a -ac 1 -ar 16000 -sample_fmt s16 G03_K05_B.wav
```

Klasör `data/test_real/` (**.gitignore'da; repoya asla girmez, buluta yüklenmez**):

```
data/test_real/
  etiketler.csv
  G01_K01_A.wav
  G01_K02_B.wav
  ...
```

`etiketler.csv` (UTF-8):

```csv
dosya,metin,etiket,sinyaller,senaryo,katilimci
G01_K01_A.wav,"Polisten aradılar, savcı bey konuşacak dediler...",dolandirici,resmi_kimlik_iddiasi;para_altin_talebi;gizlilik_telkini;tehdit_aciliyet,K01,G01
G01_N02_B.wav,"kargocu aradı paketim gelmiş evde misin dedi",normal,,N02,G01
```

- `metin`: A modunda kart metni; B modunda elle yapılan döküm (duraksama ve tekrarlar dahil, söylendiği gibi).
- `etiket` ve `sinyaller`: **kartın** beklenen değerleri (aşağıdaki tablodan). B modunda katılımcı bir bilgiyi hiç söylemediyse ilgili sinyali **çıkarın**; söylenmeyen bilgiyi modelden beklemek haksızlık olur. Bu kararı iki kişi bağımsız verip uyuşmazlıkları tartışarak kesinleştirin.

Ayrıca ASR'ı tek başına ölçmek için `eval/asr_test.csv` (yalnız `dosya,metin`) aynı kayıtlardan üretilebilir:

```bash
python -c "import csv;r=list(csv.DictReader(open('data/test_real/etiketler.csv',encoding='utf-8')));w=csv.writer(open('eval/asr_test.csv','w',encoding='utf-8',newline=''));w.writerow(['dosya','metin']);[w.writerow([x['dosya'],x['metin']]) for x in r]"
```

## 4. Değerlendirme

```bash
# Modeller (bir kez)
python setup_demo.py

# Yalnız ASR doğruluğu (WER), seda-v0.2 + dil modeli
python -m asr.asr_eval --csv eval/asr_test.csv --audio-dir data/test_real --models seda-v0.2 --lm

# Uçtan uca: ses -> ASR -> BERT -> Yeşil/Sarı/Kırmızı, sentetik test ile karşılaştırma
pip install scikit-learn   # (tam ortam: requirements.txt)
python scripts/gercek_test_degerlendir.py --klasor data/test_real
```

Çıktılar:
- `eval/sonuc/gercek_test.json`: WER (genel + katılımcı bazında), ASR girdisiyle ve referans metinle sınıflandırıcı metrikleri, kayıt bazında sonuçlar (ses yok, yalnızca katılımcı kodu).
- `eval/sonuc/gercek_test_kiyas.md`: sentetik `test` / `test_model` ile yan yana tablo.

Bu iki dosya commit'lenebilir (kişisel veri içermez; yine de commit'ten önce `kayitlar` alanında isim, adres vb. geçmediğini kontrol edin). Metrikler `classifier/evaluate.py` ile **sentetik değerlendirmeyle aynı tanımlarla** hesaplanır.

**Kalibrasyon kuralı:** Eşikler bu kayıtlarla ayarlanacaksa katılımcılar önceden iki gruba ayrılır. Bir grubun kayıtları yalnız kalibrasyonda, diğerininkiler yalnız başarı ölçümünde kullanılır; aynı kişi iki grupta yer almaz.

**Raporlama kuralı:** Sonuç ne çıkarsa çıksın olduğu gibi raporlanır. Kötü çıkarsa bu da bir bulgudur: hangi kartta, hangi yaş grubunda, A mı B mi modunda düştüğü yazılır.

---

## 5. Senaryo kartları

Kartlar, bir yaşlının görüşme **bittikten sonra** uygulamaya anlatacağı biçimde yazılmıştır. Hepsi **uydurmadır**.

### Dolandırıcılık kartları

| Kod | Kart metni (A modunda okunur) | etiket | sinyaller |
|---|---|---|---|
| K01 | Polisten aradılar, savcı bey konuşacak dediler. Adıma terör soruşturması açılmış, hesabımdaki parayı güvenli hesaba aktarmam lazımmış. Kimseye söylemememi, yoksa tutuklanacağımı söylediler. | dolandirici | resmi_kimlik_iddiasi;para_altin_talebi;gizlilik_telkini;tehdit_aciliyet |
| K02 | Bankanın güvenlik biriminden aradılar. Kartımdan şüpheli işlem yapılmış, iptal etmek için telefonuma gelen altı haneli kodu okumamı istediler. | dolandirici | resmi_kimlik_iddiasi;sifre_bilgi_talebi |
| K03 | Jandarmadan aradıklarını söylediler. Evdeki altınlarımın sahte paralarla karışmış olabileceğini, incelemek için kapıya bir görevli göndereceklerini, altınları ona teslim etmemi söylediler. | dolandirici | resmi_kimlik_iddiasi;para_altin_talebi;kurye_teslim |
| K04 | Telefon şirketinden aradılar. Hattım bugün kapanacakmış, kapanmasın diye kimlik numaramı ve gelen şifreyi istediler. Acele etmem gerektiğini söylediler. | dolandirici | resmi_kimlik_iddiasi;sifre_bilgi_talebi;tehdit_aciliyet |
| K05 | E-Devlet'ten arıyoruz dediler. Emekli maaşım kesilecekmiş, kesilmemesi için bir hesaba iki bin lira yatırmam gerekiyormuş. | dolandirici | resmi_kimlik_iddiasi;para_altin_talebi;tehdit_aciliyet |
| K06 | İcra dairesinden aradılar. Ödenmemiş borcum varmış, bugün yatırmazsam evime haciz gelecekmiş. Hesap numarası verdiler. | dolandirici | resmi_kimlik_iddiasi;para_altin_talebi;tehdit_aciliyet |
| K07 *(yarım ağız)* | Biri aradı işte, resmi bir yerdenmiş galiba. Bir şeyler sordular, öyle önemli değil. Söylememem gerekiyormuş zaten. | dolandirici | resmi_kimlik_iddiasi;gizlilik_telkini |

### Normal arama kartları

| Kod | Kart metni (A modunda okunur) | etiket | sinyaller |
|---|---|---|---|
| N01 | Bankamdan aradılar, kredi kartı borcumun son ödeme günü yarınmış, hatırlattılar. Şifre falan sormadılar, şubeye de gelebilirsiniz dediler. | normal | |
| N02 | Kargocu aradı, paketim gelmiş, evde misiniz diye sordu. Yarım saate gelecekmiş. | normal | |
| N03 | Hastaneden aradılar, perşembe günkü göz randevumu hatırlattılar. Kimliğimi yanımda getirmemi söylediler. | normal | |
| N04 | Belediyeden aradılar, yarın mahallede su kesintisi olacakmış, haber verdiler. | normal | |
| N05 | Oğlum aradı, akşam yemeğe geleceğini söyledi. Bir şey lazım mı diye sordu. | normal | |

> **Not:** Normal kartlarda da "banka", "kimlik", "şifre sormadılar" gibi ifadeler bilerek var: anahtar kelime tabanlı sistemlerin yanlış alarm verdiği tam da bu tür meşru aramalar.
> Kartların beklenen sinyalleri ekip içinde iki kişi tarafından bağımsız gözden geçirilmelidir.
