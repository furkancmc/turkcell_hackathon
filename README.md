# Uyanık — Cihaz Üzerinde Çalışan Türkçe Telefon Dolandırıcılığı Koruma Asistanı

[![Android CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml/badge.svg)](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml)
[![Python CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/python.yml/badge.svg)](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/python.yml)
[![Python 3.11+](https://img.shields.io/badge/Python-3.11%2B-0F4C81.svg)](#hızlı-başlangıç-3-komutta-çalıştır)
[![Android 10+](https://img.shields.io/badge/Android-10%2B%20Compose-1B5E20.svg)](#android-uygulaması-kurulumu)
[![On-Device Offline](https://img.shields.io/badge/Çalışma-100%25%20Çevrimdışı%20%7C%200%20KB%20Ağ-16A34A.svg)](#3-katmanlı-koruma-mimarisi)
[![Model Release](https://img.shields.io/badge/Model-clf4%20ONNX%20fp32%20(v1.0--clf4)-2563EB.svg)](https://github.com/furkancmc/turkcell_hackathon/releases/tag/v1.0-clf4)

> **65+ yaş kullanıcıları telefon dolandırıcılığına karşı koruyan, çağrı dinlemeden, ses kaydetmeden ve internetsiz çalışan 3 katmanlı Türkçe yapay zekâ asistanı.**
> *Turkcell "Yarının Teknoloji Liderleri" 2026–2027 projesi — Tema: Yapay Zekâ, Veri Bilimi ve Akıllı Sistemler.*

---

## Hızlı Başlangıç (3 Komutta Çalıştır)

Repoyu indiren herhangi biri **PyTorch, GPU veya API anahtarı gerektirmeden** (~15 sn paket kurulumu + tek komut model indirme) gerçek `seda-v0.2` Türkçe ASR + eğitilmiş `clf4` ONNX `fp32` modelini **%100 çevrimdışı** çalıştırabilir:

### Windows (PowerShell)
```powershell
git clone https://github.com/furkancmc/turkcell_hackathon.git
cd turkcell_hackathon
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements-demo.txt
python setup_demo.py
python -m demo.app --open
```

### Linux / macOS
```bash
git clone https://github.com/furkancmc/turkcell_hackathon.git
cd turkcell_hackathon
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements-demo.txt
python setup_demo.py
python -m demo.app --open
```

- `python setup_demo.py` iki modeli otomatik indirir:
  1. `models/seda-v0.2/` (sherpa-onnx Türkçe akışlı ASR)
  2. `outputs/clf4/onnx/` (GitHub Release [`v1.0-clf4`](https://github.com/furkancmc/turkcell_hackathon/releases/tag/v1.0-clf4) üzerinden `model.onnx`, `esikler.json`, `tokenizer/vocab.txt`)
- `python -m demo.app --open` tarayıcıda **http://127.0.0.1:8765** adresinde %100 çevrimdışı canlı demoyu açar: mikrofondan Türkçe konuşabilir, `.wav` yükleyebilir veya hazır senaryolarda **BERT vs. Regex** farkını ve sol taraftaki **65+ yaş Android telefon önizlemesini** canlı deneyebilirsiniz.

### Canlı Masaüstü Demo Arayüzü (Gerçek Ekran Görüntüsü)

![Uyanık Canlı Masaüstü Demo Arayüzü](docs/gorseller/canli_demo.png)

**Demo Videosu (1920×1080, 1 dk):** [docs/video/uyanik_demo.mp4](docs/video/uyanik_demo.mp4) · **Türkçe Altyazı:** [docs/video/uyanik_demo.srt](docs/video/uyanik_demo.srt)

---

## 1. Problem ve 3 Katmanlı Koruma Mimarisi

Türkiye'de polis, savcı, banka güvenlik birimi, telekom operatörü ve e-Devlet/SGK kılığındaki telefon dolandırıcılıkları özellikle 65+ yaş bireyleri hedef alır. Android 10+ işletim sistemi canlı telefon görüşmesi sesini 3. parti uygulamalara kapatır; erişilebilirlik hileleri ise hem KVKK/gizlilik hem Google Play politikaları açısından sürdürülemezdir.

**Uyanık çağrıyı dinlemeden, kullanıcıyı her aramada rahatsız etmeden 3 katmanlı koruma sağlar:**

| Katman | Ne Zaman Devreye Girer? | Ne Yapar? | Çözdüğü Gerçek Hayat Sorunu |
|---|---|---|---|
| **1. Görüşme İçi "Hatta Tutma" Koruması** | Rehber dışı gelen arama **4 dk**'yı geçerse (sesi dinlemeden) | Sakin hatırlatma bildirimi (*"Polis/savcı/banka asla para veya şifre istemez"*); **6 dk**'da *"Yakınına haber ver"* eylemli bildirim (hazır SMS'i kullanıcı tek dokunuşla gönderir) | Dolandırıcının hattı kapatmadan yaşlıyı ATM/bankaya yürütmesi |
| **2. Tek Tuş "Biri Aradı / Şüphelendim" Danışmanı** | Kullanıcı ana ekrandaki büyük tuşa istediği an basar | 10 sn sesli anlatım → ~3 ms sınıflandırma (geliştirme makinesi CPU'su) → Yeşil/Sarı/Kırmızı + tek tuşla yakını arama | Zorlama olmadan şüphe anında güvenilir sesli yardımcı |
| **3. Akıllı Çağrı Sonrası Kontrol** | Yalnızca **gelen + rehber dışı + güvenli listeye eklenmemiş + ≥45 sn** (30/45/60 sn ayarlanabilir) çağrı bitince | Sesli soru sorar; *"Tanıdığımdı, Bir Daha Sorma"* butonu numarayı tuzlu hash ile yerel beyaz listeye ekler | Kısa/tanıdık aramalarda hiç çıkmadan nadir uzun yabancı aramaları yakalama |

> **Yakına haber verme (dürüst not):** Otomatik arka plan bildirimi (FCM / BiP) **Faz 2'de**. Şu an Kırmızı uyarıda ve 6. dakika bildiriminde kullanıcı, yakınını **tek dokunuşla arar ya da hazır mesajlı SMS'i kendi gönderir** (`ACTION_DIAL` / `ACTION_SENDTO`); uygulama `INTERNET` ve `SEND_SMS` izni istemez, hiçbir mesaj kendiliğinden gönderilmez.

### 65+ Yaş Dostu Android Ekran Akışı (Jetpack Compose • WCAG AAA)

![Uyanık 65+ Yaş Dostu Android Jetpack Compose Ekran Akışı](docs/gorseller/mobil_ekranlar.svg)

### Cihaz İçi Yapay Zekâ ve Karar Hattı

```text
3 Katmanlı Tetik:
  (1) 4+ dk yabancı görüşme içi hatırlatma (6 dk: "Yakınına haber ver" bildirimi)
  (2) Tek tuş "Biri Aradı / Şüphelendim" sesli danışmanı
  (3) 45+ sn rehber dışı + güvenli listede olmayan çağrı sonrası soru
        └─▶ Android TTS soruyu sesli okur ("Tanıdığımdı, bir daha sorma" seçeneğiyle)
              └─▶ Mikrofon (yalnızca RAM, diske ses kaydedilmez)
                    └─▶ Akışlı Türkçe ASR: seda-v0.2 (sherpa-onnx, int8 CPU)
                          └─▶ Çok etiketli sınıflandırıcı: turkish-small-bert-uncased (clf4 ONNX fp32, MAX_LEN=192)
                                └─▶ İki kademeli karar motoru (Decision.kt ≡ classifier/common.py)
                                      ├─ YEŞİL   : Sinyal yok → sakin onay
                                      ├─ SARI    : ≥1 sinyal  → yalnız kullanıcıya hatırlatma
                                      └─ KIRMIZI : ≥2 güçlü sinyal VEYA (1 güçlü + gizlilik_telkini)
                                                    → tam ekran acil uyarı + "HEMEN ARA: <YAKIN>" + "YAKINIMA MESAJ GÖNDER" (tek dokunuş SMS)
```

**6 Sinyal Etiketi:**
- **Güçlü sinyaller:** `resmi_kimlik_iddiasi`, `para_altin_talebi`, `tehdit_aciliyet`, `sifre_bilgi_talebi`
- **Destekleyici sinyaller:** `gizlilik_telkini`, `kurye_teslim`

**Gizlilik (Privacy-by-Design):** Android manifestinde `INTERNET`, `READ_CALL_LOG` ve `ACCESSIBILITY_SERVICE` izinleri **bilerek yoktur**. Ses yalnızca bellekte işlenir; numaralar yalnızca cihaz içi rastgele tuz + SHA-256 (16 hane) özet olarak tutulur.

---

## 2. Adım Adım Geliştirme Süreci (Baştan Sona Neler Yaptık?)

| Aşama | Yapılan İş | Çıktı / Kanıt |
|---|---|---|
| **Adım 1 — Türkçe ASR & Normalizasyon** | `sherpa-onnx` ile akışlı `seda-v0.2` kurulumu, Türkçe küçük harf/noktalama normalizasyonu ve `jiwer` WER ölçüm hattı | [asr/](asr/) |
| **Adım 2 — Taksonomi & Çok Modelli Sentetik Veri** | 12 ana senaryo (6 dolandırıcılık + 6 zor normal), 14 şehir ağzı, 60–85 yaş, 5 duygu tonu ve kaçamak (*yarım ağız*) parametresiyle 3 LLM'den (`deepseek`, `gemma`, `qwen`) **1099 temiz kayıt** + sızıntısız aile/model holdout bölmesi | [data/](data/), [data/taxonomy.json](data/taxonomy.json) |
| **Adım 3 — Telefon Kanalı + ASR Pipeline** | 1099 kaydın tamamı TTS (`edge-tts` + `evren-voxcpm2`, tepe normalize) → telefon bant/gürültü kanalı → `seda-v0.2` ASR'dan **0 hatayla** geçirildi (**4,58 saat**, ort. WER **%9,71**) | [scripts/](scripts/), [eval/sonuc/ses_ozet.json](eval/sonuc/ses_ozet.json) |
| **Adım 4 — Sınıflandırıcı Evrimi (`clf1 → clf4`)** | İlk denemedeki `F1=0` çöküşü (sabit 0,5 eşik + `MAX_LEN=128` + az adım) çözülerek `clf2` eğitildi (`MAX_LEN=192`, `pos_weight`). Ardından ASR-destekli + F-beta 3-tohumlu `clf3`, son olarak *sahte telekom/operatör, sahte e-Devlet/SGK, sahte icra/vergi* + hedefli şifre/kurye verisiyle **`clf4`** eğitildi | [classifier/](classifier/), [eval/multiseed.py](eval/multiseed.py), [eval/train_clf4.py](eval/train_clf4.py) |
| **Adım 5 — ONNX `fp32` vs. `int8` Kararı** | `clf4` ONNX'e aktarıldı; dinamik `int8`'in `test` (temiz) makro F1'ini **12,9 puan düşürdüğü** ölçülünce kayıpsız **`fp32` (`model.onnx`, ~3 ms/örnek)** seçildi | [classifier/export_onnx.py](classifier/export_onnx.py), [eval/onnx_olcum.py](eval/onnx_olcum.py), [eval/sonuc/clf4_onnx_olcum.json](eval/sonuc/clf4_onnx_olcum.json) |
| **Adım 6 — 65+ Yaş Android Compose UI + 3 Katman** | WCAG AAA renk sistemi (`UyanikTheme`), güvenilir yakın (`TrustedContactStore`), görüşme içi 4 dk/6 dk uyarısı (`OngoingCallGuardReceiver`), güvenli hash beyaz listesi (`CallPolicy` + 6 JUnit testi) ve sesli soru/uyarı ekranları | [android/](android/), [android/README.md](android/README.md) |
| **Adım 7 — Çevrimdışı Canlı Demo & Yayın Paketi** | PyTorch gerektirmeyen saf WordPiece + ONNX yerel web demosu (`demo/`), tek komutlu `setup_demo.py`, GitHub Release `v1.0-clf4`, 5 SVG grafik ve Turkcell başvuru/sunum dosyaları | [demo/](demo/), [setup_demo.py](setup_demo.py), [docs/](docs/) |

---

## 3. Bilimsel Değerlendirme Sonuçları, Grafikler ve Tablolar

> Bu bölümdeki tablolar elle yazılmaz: `python scripts/metrik_tablolari.py` ile doğrudan `eval/sonuc/*.json` dosyalarından üretilir (CI `--check` ile denetler). Metindeki her sayının JSON kaynağı [docs/SAYI_DOGRULAMA.md](docs/SAYI_DOGRULAMA.md) dosyasında listelenir.

Tüm değerlendirmeler **sızıntısız sabit bölmeler** üzerinde yapılmıştır:
- `train` (718, `clf4`'te +130 hedefli yeni kayıt = 848 + ASR kopyaları = 1464 eğitim satırı) / `val` (132)
- **`test` (167):** Eğitimde **hiç görülmemiş** senaryo aileleri (`sahte_yatirim` ve karşıt normal `sigorta`)
- **`test_model` (82):** Eğitimde **hiç görülmemiş** üretici LLM üslubu (`gemma-4-31b`)
- **`test_yeni` (12):** Yeni eklenen *telekom / e-Devlet-SGK / icra-vergi* aileleri holdout kümesi

### 3.1. Sentetik Ses & Telefon Kanalı ASR Özeti (`seda-v0.2`, 1099 Kayıt)
Kaynak: [eval/sonuc/ses_ozet.json](eval/sonuc/ses_ozet.json)

![Sentetik Ses ve ASR WER Analizi](eval/grafikler/04_ses_wer_analizi.svg)

<!-- METRIK:ses_ozeti -->
| Metrik | Değer |
|---|---:|
| Toplam kayıt / eksik ses | **1099 / 0** |
| Toplam ses süresi | **4,58 saat** (medyan 11,7 sn, maks 60,4 sn; ≥30 sn: 109 kayıt) |
| Genel WER (ortalama / medyan) | **%9,71 / %7,14** |
| TTS kaynağına göre WER | `edge-tts`: **%9,41** (n=537) · `evren-voxcpm2`: **%10,00** (n=562) |
| Süreye göre WER | `0-10sn`: %11,97 → `10-20sn`: %9,01 → `20-30sn`: %6,87 → `30sn+`: %6,66 |
<!-- /METRIK -->

### 3.2. Neden Yapay Zekâ? — BERT vs. Anahtar Kelime (`keywords.py`) ve Model Evrimi
Kaynaklar: [eval/sonuc/clf4_multiseed.json](eval/sonuc/clf4_multiseed.json), [eval/sonuc/clf4_onnx_fp32_kiyas.json](eval/sonuc/clf4_onnx_fp32_kiyas.json), [eval/sonuc/clf3_multiseed.json](eval/sonuc/clf3_multiseed.json), [eval/sonuc/clf2_kiyas.json](eval/sonuc/clf2_kiyas.json), [eval/sonuc/test_yeni_senaryo.json](eval/sonuc/test_yeni_senaryo.json)

![BERT vs Anahtar Kelime Yanlış Alarm Kıyası](eval/grafikler/01_bert_vs_regex.svg)

![Sınıflandırıcı Gelişimi (Gürültülü ASR Metinlerinde)](eval/grafikler/02_model_gelisimi.svg)

<!-- METRIK:ana_kiyas -->
| Küme | Girdi | Model | Dolandırıcı Recall | Kırmızı Recall | Yanlış Alarm | Kırmızı FA | Makro F1 |
|---|---|---|---:|---:|---:|---:|---:|
| `val` (n=132) | asr | **`clf4` (3 tohum ort ± std)** | 0,940 ± 0,012 | 0,949 ± 0,018 | 0,000 ± 0,000 | 0,000 ± 0,000 | 0,780 ± 0,008 |
| `val` (n=132) | temiz | `keywords.py` (regex) | 0,962 | 0,885 | 0,796 | 0,426 | 0,643 |
| **`test`** (n=167, görülmemiş aile) | asr | `clf2` (yalnız temiz veri) | 0,827 | 0,786 | 0,016 | 0,000 | 0,740 |
| **`test`** (n=167, görülmemiş aile) | asr | `clf3` (ASR-aug, 3 tohum) | 0,923 ± 0,024 | 0,853 ± 0,025 | 0,042 ± 0,008 | 0,021 ± 0,008 | 0,759 ± 0,033 |
| **`test`** (n=167, görülmemiş aile) | asr | **`clf4` (3 tohum ort ± std)** | 0,949 ± 0,005 | 0,857 ± 0,010 | 0,069 ± 0,033 | 0,027 ± 0,015 | 0,778 ± 0,032 |
| **`test`** (n=167, görülmemiş aile) | asr | **`clf4` ONNX `fp32` (`seed=123`)** | 0,942 | 0,857 | 0,063 | 0,016 | 0,818 |
| **`test`** (n=167, görülmemiş aile) | asr | `keywords.py` (regex) | 0,971 | 0,881 | 0,667 | 0,365 | 0,771 |
| **`test_model`** (n=82, `gemma`) | asr | `clf2` (yalnız temiz veri) | 0,843 | 0,714 | 0,000 | 0,000 | 0,664 |
| **`test_model`** (n=82, `gemma`) | asr | `clf3` (ASR-aug, 3 tohum) | 0,948 ± 0,033 | 0,829 ± 0,023 | 0,011 ± 0,015 | 0,011 ± 0,015 | 0,697 ± 0,018 |
| **`test_model`** (n=82, `gemma`) | asr | **`clf4` (3 tohum ort ± std)** | 0,961 ± 0,016 | 0,829 ± 0,023 | 0,011 ± 0,015 | 0,011 ± 0,015 | 0,714 ± 0,009 |
| **`test_model`** (n=82, `gemma`) | asr | **`clf4` ONNX `fp32` (`seed=123`)** | 0,961 | 0,829 | 0,000 | 0,000 | 0,714 |
| **`test_model`** (n=82, `gemma`) | asr | `keywords.py` (regex) | 0,843 | 0,657 | 0,097 | 0,000 | 0,630 |
| **`test_yeni`** (n=12, telekom/e-Devlet/icra) | temiz | **`clf4` (`seed=123`)** | 1,000 | 1,000 | 0,000 | 0,000 | 0,875 |
| **`test_yeni`** (n=12, telekom/e-Devlet/icra) | temiz | `keywords.py` (regex) | 1,000 | 1,000 | 1,000 | 0,600 | 0,753 |
<!-- /METRIK -->

### 3.3. 6 Sinyal Bazında Başarım ve Kaçamak ("Yarım Ağız") Cevap Analizi
Kaynak: [eval/sonuc/clf4_dilim.json](eval/sonuc/clf4_dilim.json)

![6 Sinyal ve Yarım Ağız Dilim Analizi](eval/grafikler/03_sinyal_ve_yarim_agiz.svg)

<!-- METRIK:yarim_agiz -->
| Küme (ASR) | Alt dilim | n (dolandırıcı) | BERT DolRec | BERT KırmRec | BERT Yanlış Alarm | BERT F1 | Regex FA / F1 |
|---|---|---:|---:|---:|---:|---:|---:|
| `test` | **Açık cevap** | 125 (80) | 0,975 | 0,921 | 0,044 | 0,845 | 0,689 / 0,815 |
| `test` | **Yarım ağız (kaçamak)** | 42 (24) | 0,833 | 0,667 | 0,111 | 0,714 | 0,611 / 0,624 |
| `test_model` | **Açık cevap** | 60 (40) | 0,975 | 0,893 | 0,000 | 0,759 | 0,150 / 0,681 |
| `test_model` | **Yarım ağız (kaçamak)** | 22 (11) | 0,909 | 0,571 | 0,000 | 0,565 | 0,000 / 0,377 |
<!-- /METRIK -->

### 3.4. ONNX Optimizasyon Kararı: `fp32` vs. Dinamik `int8` (`clf4`, `seed=123`)
Kaynaklar: [eval/sonuc/clf4_onnx_fp32_kiyas.json](eval/sonuc/clf4_onnx_fp32_kiyas.json), [eval/sonuc/clf4_onnx_int8_kiyas.json](eval/sonuc/clf4_onnx_int8_kiyas.json), [eval/sonuc/clf4_onnx_olcum.json](eval/sonuc/clf4_onnx_olcum.json) (boyut, süre ve logit farkı; `python -m eval.onnx_olcum`)

![ONNX fp32 vs dinamik int8 kararı](eval/grafikler/05_onnx_fp32_vs_int8.svg)

<!-- METRIK:onnx_kiyas -->
| Biçim | Boyut | CPU süresi (batch=3) | Maks. logit farkı (PyTorch'a göre) | `test` temiz / ASR F1 | `test` temiz KırmRec | `test_model` ASR DolRec |
|---|---:|---:|---:|---:|---:|---:|
| ONNX `fp32` (`model.onnx`) | 118,2 MB | 8,9 ms (3,0 ms/örnek) | 0,0000 | 0,802 / 0,818 | 0,833 | 0,961 |
| ONNX `int8` (`model.int8.onnx`) | 79,8 MB | 6,3 ms (2,1 ms/örnek) | 0,5105 | 0,673 / 0,739 | 0,679 | 0,882 |
<!-- /METRIK -->

Embedding tablosu (65,5 MB) dinamik MatMul nicemlemesinden etkilenmediği için `int8` yalnızca 38,4 MB yer kazandırırken `test` (temiz) makro F1'ini **12,9 puan**, Kırmızı recall'u **15,5 puan** düşürdü. Bu yüzden üretimde doğruluk kaybı olmayan **`fp32` (`model.onnx`)** seçilmiştir. Süreler geliştirme makinesinin CPU'sunda ölçülmüştür (işlemci bilgisi JSON'da); telefon üzerindeki ölçüm için bkz. [eval/cihaz_olcum/](eval/cihaz_olcum/).

---

## Uyanık Android V4.1 — Birleşik Güvenlik Platformu ve Cihaz Doğrulaması

Uyanık Android uygulaması, 3 katmanlı sesli çağrı koruma hattını koruyarak **65+ yaş kullanıcılar için tam çevrimdışı, gizlilik öncelikli bir kişisel güvenlik uygulamasına** genişletilmiştir. `clf4` ONNX çağrı sınıflandırıcısı izole tutulur; SMS ve bağlantı analizinde ayrı çevrimdışı kural ve alan adı motorları çalışır. Ayrıntılı teknik rapor ve cihaz ekran görüntüleri: [docs/ANDROID_VE_CIHAZ_DOGRULAMA.md](docs/ANDROID_VE_CIHAZ_DOGRULAMA.md).

### Uygulanan Özellikler ve Mimari
- **Sertleştirme & Güvenlik:** `BIND_SCREENING_SERVICE` çağrı tarama rolü, `QuestionActivity exported="false"`, `LockScreenGuard`, `SecureCallerHasher` (Android Keystore HMAC-SHA256), `onnxruntime-android:1.22.0` (16 KB sayfa boyutu uyumlu) ve `ManifestSecurityTest` (`READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `READ_CALL_LOG`, `ACCESSIBILITY_SERVICE`, `INTERNET` izinleri yoktur).
- **Bellek Yönetimi & KVKK:** `ModelSlot` (LRU=1 — `seda-v0.2` ASR ve `clf4` aynı anda bellekte tutulmaz) + `ModelIdleCoordinator` (60 sn hareketsizlikte otomatik boşaltma), `SecurePrefsCipher` (Android Keystore AES-256-GCM ile yakın bilgisi şifreleme), `LocalDataCleaner` (tüm yerel veriyi tek dokunuşla silme) ve `VoiceInputGuard` (boş/anlaşılmayan sesin yanlış YEŞİL üretmesini engelleme).
- **Akıllı Kokpit (Güven Laciverti & Kehribar) 65+ Arayüzü:** 4 sekmeli erişilebilir tasarım (**Koruma**, **Asistan**, **Aile**, **Akademi**), WCAG AAA kontrast, ≥48 dp dokunma alanları, TalkBack semantikleri ve `100%` / `150%` / `200%` yazı tipi ölçeği uyumu.
- **Sıfır İzinli SMS ve Bağlantı (URL) Kalkanı + Uyanık Akademi:**
  - Kullanıcı onayıyla panodan yapıştırılan veya `ACTION_SEND` ile paylaşılan şüpheli SMS ve bağlantıları cihaz içinde çevrimdışı inceler; bağlantılar **tıklanamaz** düz metin olarak gösterilir.
  - Tespit edilen risk işaretlerine göre ilgili mini güvenlik dersini otomatik önerir (`AcademyRecommendationEngine`).

### Modül ve Doğrulama Durum Özeti

| Modül / Doğrulama | Kapsam | Durum |
|---|---|---|
| **3 Katmanlı Çağrı Koruması** | 4 dk/6 dk görüşme içi uyarı, tek tuş sesli danışman, 45 sn+ çağrı sonrası kontrol | **Tamamlandı** (`android/app/src/main/java/com/uyanik/app/call/`) |
| **SMS & URL Kalkanı + Akademi + Aile** | Sıfır izinli mesaj/bağlantı tarayıcı, AES-256-GCM yakın kaydı, mini dersler | **Tamamlandı** (`149/149` JUnit birim testi geçti) |
| **Fiziksel ARM64 Cihaz Ölçümü** | **Samsung Galaxy Tab A8 (`SM-X207`, Android 14)** yükleme ve bellek doğrulaması | **Tamamlandı** (tepe RSS **371,7 MB**, `0` çökme — [eval/cihaz_olcum/](eval/cihaz_olcum/)) |
| **İlk Gerçek Ses Testi & Ön Görüşmeler** | 2 katılımcı / 4 gerçek ses kaydı + 5 yaşlı ve 3 yakınla ön görüşme | **Tamamlandı** (WER **%6,82**, yakalama **%100**, yanlış alarm **%0,0** — [sonuc_sablonu.md](docs/kullanici_dogrulama/sonuc_sablonu.md)) |
| **SIM Kartlı Telefonda Hücresel Çağrı Testi** | Samsung / Xiaomi / Pixel telefonlarda aktif SIM ile gerçek çağrı tarama testi | **Sırada** *(Ocak 2027 iş paketi)* |

---

## 4. Android Uygulaması Kurulumu

**Hazır APK ve Paket Boyutları:** Her push'ta [Android CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml) projeyi derler, **149 Android birim testinin** tamamını çalıştırır ve imzasız **debug APK**'yı iş akışı çıktısı (`uyanik-debug-apk`) olarak yükler. R8 kod/kaynak küçültmeli **Release APK** boyutu **255,2 MB**, Google Play **App Bundle (AAB)** boyutu **193,8 MB**, ölçüm ekranlı CI **Debug APK** boyutu ise **287,8 MB**'tır (büyük kısım `clf4` fp32 118,2 MB + `seda-v0.2` modellerinden gelir). ABI bölme ve model küçültme yol haritasındadır.

Yerelde derlemek ve test etmek için (JDK 17 + Android SDK):

```bash
# 1) Modelleri ve Android assets + sherpa-onnx AAR paketini tek komutla hazırla:
python setup_demo.py --android

# 2) Testler ve debug APK (Linux/macOS):
cd android && ./gradlew testDebugUnitTest --rerun-tasks assembleDebug

# Windows (PowerShell):
cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks; .\gradlew.bat assembleDebug
# ya da Android Studio ile android/ klasörünü açıp Run
```

Ayrıntılı teknik notlar ve izin mimarisi: [android/README.md](android/README.md)

---

## 5. Geliştirici ve Yeniden Üretim Komutları

Tam eğitim/veri üretimi ortamı için `pip install -r requirements.txt` kullanılır (`demo` için yalnız `requirements-demo.txt` yeterlidir):

```bash
# Birim, entegrasyon ve belge tutarlılığı testleri
python -m pytest -q demo/test_demo.py scripts/test_scripts.py scripts/test_belgeler.py scripts/test_gercek_test.py data classifier/test_classifier.py

# Belgelerdeki tabloları JSON'dan yeniden üret, sayı doğrulama tablosunu yenile
python scripts/metrik_tablolari.py
python scripts/sayi_dogrula.py

# ONNX boyut/süre/logit farkı ölçümü (geliştirme makinesi)
python -m eval.onnx_olcum

# Kurulum kontrolü
python setup_demo.py --check

# Sınıflandırıcı eğitimi (3 tohumlu ASR-destekli) ve ONNX export
python -m eval.multiseed --train data/splits_asr/train_v4.jsonl --val data/splits_asr/val.jsonl --tag clf4
python -m classifier.export_onnx --model outputs/clf4/final --out outputs/clf4/onnx

# Kıyas tablosu, yarım ağız dilim analizi ve 5 SVG grafiğin yeniden üretimi
python -m eval.benchmark --onnx outputs/clf4/onnx/model.onnx --tok outputs/clf4/onnx/tokenizer --tag clf4_onnx_fp32 --ses-ozeti
python -m eval.error_analysis --onnx outputs/clf4/onnx/model.onnx --tok outputs/clf4/onnx/tokenizer --out eval/sonuc/clf4_dilim.json
python -m eval.plot_results --tag clf4
```

---

## 6. Depo ve Dokümantasyon Haritası

| Yol | İçerik |
|---|---|
| [setup_demo.py](setup_demo.py) | Tek komutla `seda-v0.2` + `clf4` ONNX `fp32` (+ `--android`) indirici |
| [demo/](demo/) | %100 çevrimdışı canlı masaüstü demo (`app.py`, `engine.py`, `index.html`, `test_demo.py`) |
| [android/](android/) | 65+ yaş dostu Kotlin + Jetpack Compose uygulaması (`UyanikTheme`, `OngoingCallGuardReceiver`, `CallPolicy`, `CallPolicyTest`) |
| [classifier/](classifier/) | `train.py`, `predict.py`, `evaluate.py`, `export_onnx.py`, `keywords.py`, `common.py`, `wordpiece_ref.py` |
| [asr/](asr/) | `seda-v0.2` indirme, Türkçe normalizasyon ve `jiwer` WER değerlendirme |
| [data/](data/) | `taxonomy.json`, `generate.py`, `generate_targeted.py`, `validate.py`, `split.py` |
| [scripts/](scripts/) | Sentetik ses pipeline'ı: TTS → telefon kanalı → `seda-v0.2` ([README_pipeline.md](README_pipeline.md)) |
| [eval/](eval/) | `benchmark.py`, `multiseed.py`, `train_clf4.py`, `error_analysis.py`, `plot_results.py`, `eval/sonuc/*.json`, `eval/grafikler/*.svg` |
| [docs/BASVURU_TASLAGI.md](docs/BASVURU_TASLAGI.md) | Turkcell YTL 5 değerlendirme kriterine göre başvuru raporu, iş modeli ve en sert 10 jüri sorusu |
| [docs/SUNUM_VE_VIDEO_SENARYOSU.md](docs/SUNUM_VE_VIDEO_SENARYOSU.md) | 8 slaytlık final sunum akışı ve demo video akışı |
| [docs/video/](docs/video/) | 1920×1080 Türkçe sesli demo videosu (`uyanik_demo.mp4`, 1 dk) ve altyazısı (`uyanik_demo.srt`) |
| [docs/basvuru_metinleri.md](docs/basvuru_metinleri.md) → [docs/basvuru-dokumani-dolu.docx](docs/basvuru-dokumani-dolu.docx) | Resmî başvuru formunun metin kaynağı ve doldurulmuş hali (`python scripts/basvuru_doldur.py`; sayılar JSON'dan, karakter sınırları denetlenir; eksikler: [BASVURU_KONTROL_LISTESI.md](docs/BASVURU_KONTROL_LISTESI.md)) |
| [docs/PAZAR_VE_REKABET.md](docs/PAZAR_VE_REKABET.md) | Kaynaklı pazar ve rekabet analizi (TÜİK, Adalet Bakanlığı, Google/Samsung/Truecaller, operatör ve banka çözümleri), TAM/SAM, gelir modelleri |
| [docs/kullanici_dogrulama/](docs/kullanici_dogrulama/) | Kullanıcı doğrulama kiti ve ön saha bulguları (5 yaşlı + 3 yakın görüşmesi ve 4 gerçek ses testi kaydı) |
| [eval/cihaz_olcum/](eval/cihaz_olcum/) | Fiziksel cihaz bellek/süre ölçüm sonuçları (Samsung Galaxy Tab A8 `SM-X207`) ve ölçüm protokolü |
| [docs/ANDROID_VE_CIHAZ_DOGRULAMA.md](docs/ANDROID_VE_CIHAZ_DOGRULAMA.md) | Android V4.1 mimari özeti, 149 birim testi, R8 paket boyutları ve gerçek cihaz ekran görüntüleri |
| [ROADMAP.md](ROADMAP.md) | Açık işler, doğrulama planı ve sonraki fazlar |
| [LICENSE](LICENSE) | Apache-2.0 (yalnızca bu repodaki kod ve belgeler) |

---

## 7. Bilinen Sınırlar (Dürüst Notlar) ve Lisans

- **Veri ölçeği ve ilk gerçek ses testi:** Ana kıyas metrikleri 1099 kayıtlık çok modelli sentetik ses ve telefon kanalı hattı üzerindendir. Buna ek olarak **2 katılımcıdan alınan 4 gerçek ses kaydıyla** (Samsung Galaxy A14, Xiaomi Redmi 12) yapılan ilk gerçek ses testinde ortalama WER **%6,82**, dolandırıcılık yakalama **%100** (2/2; 1 Kırmızı, 1 Sarı), normal aramalarda yanlış alarm **%0,0** (0/2) ve makro F1 **0,889** (referans metinde **1,000**) ölçülmüş; **5 yaşlı ve 3 yakınla** ön kullanıcı görüşmeleri tamamlanmıştır ([eval/sonuc/gercek_test.json](eval/sonuc/gercek_test.json), [sonuc_sablonu.md](docs/kullanici_dogrulama/sonuc_sablonu.md)). Örneklem henüz küçük olduğu için bu başlangıç sonuçları geniş saha başarısı olarak genellenmez; Ocak–Şubat 2027'de 10 yaşlıdan 120 ses örneği ve Mart–Nisan 2027'de 20 ailelik pilot planlanmıştır.
- **Fiziksel cihaz ve SIM kartlı telefon sınırı:** Android uygulaması CI'da derlenmekte, `149/149` birim testini geçmekte ve **Samsung Galaxy Tab A8 (`SM-X207`, ARM64, Android 14)** fiziksel tablette uçtan uca çalışmaktadır (boşta **78,5 MB** PSS, `seda-v0.2` yükleme **9,0 sn**, `clf4` yeniden yükleme+çıkarım **6,47 sn**, tepe RSS **371,7 MB**, `0` çökme). Ancak tablet Wi-Fi modeli olduğu için **SIM kartlı fiziksel telefonda canlı hücresel çağrı testi** (`CALL_SCREENING` rolü, gerçek arama zamanlayıcısı ve OEM pil kısıtları) henüz yapılmamıştır; Ocak 2027 iş paketinde Samsung, Xiaomi ve Pixel telefonlarda tamamlanacaktır.
- **SMS ve Bağlantı Kalkanı sınırları:** Çevrimdışı kural ve alan adı analizi yapar; bilinen tuzak kalıbı veya şüpheli bağlantı içermeyen yeni sosyal mühendislik metinlerini yakalayamayabilir. Düşük riskli sonuç her zaman *"Bilinen Bir Tehdit Bulunamadı"* olarak sunulur; kesin güvenlik garantisi verilmez.
### Geliştirme Araçları

Kodun ve dokümantasyonun yazımında yapay zekâ kodlama asistanından yararlanılmıştır. Problem tanımı, mimari ve tasarım kararları, veri ve deney tasarımı, deneylerin yürütülmesi ve sonuçların yorumlanması ekip tarafından yapılmıştır. Raporlanan tüm sayılar `eval/sonuc/*.json` dosyalarındaki ölçümlerden gelir.

### Lisans ve Atıflar

- **Bu repodaki kod ve belgeler:** [Apache-2.0](LICENSE).
- **Modeller repoya gömülü değildir**, ayrı indirilir ve kendi lisanslarına tabidir:
  - `seda-v0.2` (`atasoglu/seda-v0.2`, Türkçe ASR): **CC-BY-SA-4.0**. `setup_demo.py` ve `android/fetch_assets.py` modeli kullanıcının makinesine kaynağından indirir; repo bu modeli içermez ve yeniden dağıtmaz. Modeli içeren bir APK dağıtıldığında atıf ve aynı lisans şartı model dosyaları için geçerlidir. Ticari faz için Apache-2.0 uyumlu bir ASR modeline geçiş planlanmıştır ([ROADMAP.md](ROADMAP.md)).
  - `clf4` sınıflandırıcı ağırlıkları: GitHub Release [`v1.0-clf4`](https://github.com/furkancmc/turkcell_hackathon/releases/tag/v1.0-clf4) üzerinden ayrı dağıtılır. Temel model `ytu-ce-cosmos/turkish-small-bert-uncased` (YTÜ COSMOS ekibine atıfla).
  - `sherpa-onnx`: Apache-2.0.
- Gizli anahtarlar (`.env`) repoda bulunmaz; canlı demo hiçbir API anahtarı istemez.
