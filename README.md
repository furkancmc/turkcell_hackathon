<div align="center">

# Uyanık

**65 yaş üstü için, telefon dolandırıcılığına karşı cihaz üzerinde çalışan Türkçe yapay zekâ**

Çağrıyı dinlemez. Ses kaydetmez. İnternet izni istemez.

[![Android CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml/badge.svg)](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml)
[![Python CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/python.yml/badge.svg)](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/python.yml)
[![Lisans: Apache-2.0](https://img.shields.io/badge/lisans-Apache--2.0-555555.svg)](LICENSE)

[Nasıl çalışır](#nasıl-çalışır) · [Sonuçlar](#sonuçlar) · [Android](#android-uygulaması) · [Kurulum](#kurulum) · [Sınırlar](#bilinen-sınırlar) · [Belgeler](#depo-haritası)

</div>

Telefon dolandırıcıları kendilerini polis, savcı veya banka görevlisi olarak tanıtır ve en çok yaşlıları hedef alır. Android 10 ve sonrası, üçüncü taraf uygulamaların çağrı sesini dinlemesine izin vermez. Uyanık bu yüzden çağrıyı değil **kullanıcının kendi anlatımını** analiz eder: kullanıcı görüşmede ne söylendiğini 10 saniyede anlatır, uygulama riski telefonun içinde değerlendirir ve ne yapması gerektiğini söyler.

| Dolandırıcılığı yakalama | Normal çağrıda yanlış alarm | Tepe bellek (Galaxy Tab A8) | Buluta gönderilen veri |
|:---:|:---:|:---:|:---:|
| **%94,2** | **%6,3** | **371,7 MB** | **Yok** |

<sub>İlk iki değer, eğitimde hiç görülmemiş senaryolardan oluşan 167 sentetik kayıtlık test kümesindendir. Kaynaklar: [model ölçümü](eval/sonuc/clf4_onnx_fp32_kiyas.json), [cihaz ölçümü](eval/cihaz_olcum/samsung_SM-X207.json).</sub>

![Uyanık masaüstü demosu](docs/gorseller/canli_demo.png)

**[Bir dakikalık demo videosu](docs/video/uyanik_demo.mp4)** (Türkçe sesli, [altyazı](docs/video/uyanik_demo.srt))

## Nasıl çalışır

```mermaid
flowchart LR
    A["Kullanıcının<br/>sesli anlatımı"] --> B["Konuşma tanıma<br/>seda-v0.2"]
    B --> C["Sınıflandırma<br/>Türkçe BERT (clf4)"]
    C --> D["6 dolandırıcılık<br/>sinyali"]
    D --> E["Karar<br/>Yeşil / Sarı / Kırmızı"]
```

Tüm adımlar cihazda çalışır; ses yalnızca bellekte tutulur, diske yazılmaz.

### Üç koruma katmanı

| Katman | Ne zaman | Ne yapar |
|---|---|---|
| **Görüşme sırasında** | Rehber dışı gelen arama 4 dakikayı geçince | Sesi dinlemeden hatırlatır: polis, savcı ve banka para veya şifre istemez. 6. dakikada yakına haber vermeyi önerir. |
| **İstendiğinde** | Kullanıcı ana ekrandaki tuşa basınca | 10 saniyelik anlatımı analiz eder, sonucu gösterir ve yakını tek dokunuşla aratır. |
| **Görüşmeden sonra** | Rehberde ve güvenli listede olmayan, en az 45 saniyelik gelen arama bitince | Görüşmeyi sorar. Tanıdık numara bir daha sorulmamak üzere güvenli listeye alınabilir. |

### Karar kuralı

| Karar | Koşul |
|---|---|
| **Yeşil** | Hiçbir sinyal yok |
| **Sarı** | En az bir sinyal var, Kırmızı koşulu sağlanmıyor |
| **Kırmızı** | En az iki güçlü sinyal **veya** bir güçlü sinyal ile gizlilik telkini |

Güçlü sinyaller: resmî kimlik iddiası, para veya altın talebi, tehdit ve aciliyet, şifre veya bilgi talebi. Destekleyici sinyaller: gizlilik telkini ve kurye ile teslim.

### Gizlilik

Uygulama `INTERNET`, `READ_CALL_LOG`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS` ve `ACCESSIBILITY_SERVICE` izinlerini istemez; bunu `ManifestSecurityTest` denetler. Numaralar cihaz içi anahtarla özetlenerek (HMAC) saklanır. Hiçbir mesaj kendiliğinden gönderilmez: yakını arama veya hazır mesajı gönderme adımını kullanıcı tamamlar. Otomatik yakın bildirimi Faz 2'dedir.

## Sonuçlar

Model, eğitimde yer almayan iki ayrı kümede sınandı: **görülmemiş senaryolar** (`test`, 167 kayıt) ve **görülmemiş üretici modelin üslubu** (`test_model`, 82 kayıt). Aksi belirtilmedikçe girdi, telefon kanalından geçirilmiş sesin konuşma tanıma (ASR) çıktısıdır.

### Karışıklık matrisi

![Uyanık ve anahtar kelime yöntemi için karışıklık matrisi](eval/grafikler/06_karisiklik_matrisi.svg)

Anahtar kelime yöntemi dolandırıcılığı biraz daha sık yakalar (104 çağrıda 101'e karşı 98), ancak bunu normal çağrıların üçte ikisinde alarm vererek yapar. Uyanık'ta yanlış alarm 63 normal çağrıda 42'den 4'e iner. Sürekli yanlış uyaran bir uygulama kısa sürede kapatılacağı için bu fark belirleyicidir.

### Yanlış alarm

![Üç kümede yanlış alarm oranları](eval/grafikler/01_bert_vs_regex.svg)

### Sinyal bazında başarım

![Altı sinyalin F1 skorları](eval/grafikler/07_sinyal_isi_haritasi.svg)

En zayıf nokta, üslubu görülmemiş kayıtlarda kurye ile teslim sinyalidir.

### Kaçamak cevaplar

![Açık ve kaçamak cevaplarda yakalama oranları](eval/grafikler/03_yarim_agiz.svg)

Dolandırıcı çoğu zaman "kimseye söyleme" der ve kullanıcı olayı eksik anlatabilir. Bu durumda model yakalamayı büyük ölçüde sürdürür, ancak Kırmızı karar verme oranı belirgin biçimde düşer. Gerçek kullanıcı testlerinde öncelikle bu izlenecektir.

### Ayrıntılı ölçümler

<details>
<summary>Tüm modeller ve kümeler</summary>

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

`FA`: yanlış alarm. `val` eşik kalibrasyonunda kullanılmıştır; `test_yeni` yalnızca 12 kayıttır.

</details>

<details>
<summary>Model gelişimi (clf2, clf3, clf4)</summary>

![Sınıflandırıcı sürümlerinin karşılaştırması](eval/grafikler/02_model_gelisimi.svg)

</details>

<details>
<summary>Kaçamak cevap tablosu</summary>

<!-- METRIK:yarim_agiz -->
| Küme (ASR) | Alt dilim | n (dolandırıcı) | BERT DolRec | BERT KırmRec | BERT Yanlış Alarm | BERT F1 | Regex FA / F1 |
|---|---|---:|---:|---:|---:|---:|---:|
| `test` | **Açık cevap** | 125 (80) | 0,975 | 0,921 | 0,044 | 0,845 | 0,689 / 0,815 |
| `test` | **Yarım ağız (kaçamak)** | 42 (24) | 0,833 | 0,667 | 0,111 | 0,714 | 0,611 / 0,624 |
| `test_model` | **Açık cevap** | 60 (40) | 0,975 | 0,893 | 0,000 | 0,759 | 0,150 / 0,681 |
| `test_model` | **Yarım ağız (kaçamak)** | 22 (11) | 0,909 | 0,571 | 0,000 | 0,565 | 0,000 / 0,377 |
<!-- /METRIK -->

</details>

<details>
<summary>Sentetik ses ve konuşma tanıma</summary>

![Kayıt süresine göre WER](eval/grafikler/04_ses_wer_analizi.svg)

<!-- METRIK:ses_ozeti -->
| Metrik | Değer |
|---|---:|
| Toplam kayıt / eksik ses | **1099 / 0** |
| Toplam ses süresi | **4,58 saat** (medyan 11,7 sn, maks 60,4 sn; ≥30 sn: 109 kayıt) |
| Genel WER (ortalama / medyan) | **%9,71 / %7,14** |
| TTS kaynağına göre WER | `edge-tts`: **%9,41** (n=537) · `evren-voxcpm2`: **%10,00** (n=562) |
| Süreye göre WER | `0-10sn`: %11,97 → `10-20sn`: %9,01 → `20-30sn`: %6,87 → `30sn+`: %6,66 |
<!-- /METRIK -->

</details>

<details>
<summary>ONNX biçimi: fp32 ve int8</summary>

![fp32 ve int8 başarımı](eval/grafikler/05_onnx_fp32_vs_int8.svg)

<!-- METRIK:onnx_kiyas -->
| Biçim | Boyut | CPU süresi (batch=3) | Maks. logit farkı (PyTorch'a göre) | `test` temiz / ASR F1 | `test` temiz KırmRec | `test_model` ASR DolRec |
|---|---:|---:|---:|---:|---:|---:|
| ONNX `fp32` (`model.onnx`) | 118,2 MB | 8,9 ms (3,0 ms/örnek) | 0,0000 | 0,802 / 0,818 | 0,833 | 0,961 |
| ONNX `int8` (`model.int8.onnx`) | 79,8 MB | 6,3 ms (2,1 ms/örnek) | 0,5105 | 0,673 / 0,739 | 0,679 | 0,882 |
<!-- /METRIK -->

`int8` yalnızca 38,4 MB kazandırırken `test` (temiz) makro F1'ini **12,9 puan**, Kırmızı recall'u **15,5 puan** düşürdü; bu yüzden **`fp32`** seçildi. Embedding tablosu (65,5 MB) dinamik nicemlemeden etkilenmez. Süreler geliştirme makinesinin CPU'sunda ölçülmüştür.

</details>

Tablolar ve grafikler elle yazılmaz; `eval/sonuc/*.json` ölçümlerinden üretilir. Metindeki sayıların kaynağı [sayı doğrulama tablosundadır](docs/SAYI_DOGRULAMA.md).

## Android uygulaması

Kotlin ve Jetpack Compose ile yazılmıştır, Android 10 ve üzerinde çalışır. Çağrı korumasına ek olarak çevrimdışı SMS ve bağlantı kontrolü, güvenilir yakın kaydı ve kısa güvenlik dersleri içerir.

| Koruma ekranı | Sesli asistan |
|:---:|:---:|
| <img src="docs/gorseller/cihaz_ve_arayuz/05_smx207_cockpit_protect_portrait.png" alt="Koruma ekranı, Galaxy Tab A8" width="250"> | <img src="docs/gorseller/cihaz_ve_arayuz/03_smx207_cockpit_assistant_landscape.png" alt="Sesli asistan ekranı, Galaxy Tab A8" width="500"> |

![Fiziksel cihazda bellek kullanımı](eval/grafikler/08_cihaz_bellek.svg)

| Doğrulama | Durum |
|---|---|
| Birim testleri | 149 / 149 geçti |
| Fiziksel ARM64 cihaz (Galaxy Tab A8) | Uçtan uca çalıştı, çökme yok |
| Gerçek ses ön testi | 2 katılımcı, 4 kayıt tamamlandı |
| SIM kartlı telefonda hücresel çağrı | **Henüz yapılmadı**, Ocak 2027'de planlı |

Paket boyutları: release APK **255,2 MB**, Google Play AAB **193,8 MB**, debug APK **287,8 MB**. Ayrıntılar: [Android ve cihaz doğrulama](docs/ANDROID_VE_CIHAZ_DOGRULAMA.md).

<details>
<summary>Uygulamayı derleme ve test etme</summary>

JDK 17 ve Android SDK gerekir. Her push'ta [Android CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml) projeyi derler, birim testlerini çalıştırır ve debug APK'yı `uyanik-debug-apk` çıktısı olarak yükler.

```bash
# 1) Modelleri, Android assets ve sherpa-onnx AAR paketini hazırla
python setup_demo.py --android

# 2) Testler ve debug APK (Linux/macOS)
cd android && ./gradlew testDebugUnitTest --rerun-tasks assembleDebug

# Windows (PowerShell)
cd android; .\gradlew.bat testDebugUnitTest --rerun-tasks; .\gradlew.bat assembleDebug
```

Ayrıntılı notlar ve izin mimarisi: [android/README.md](android/README.md)

</details>

## Kurulum

Masaüstü demo için Python 3.11 veya üzeri yeterlidir; PyTorch, GPU veya API anahtarı gerekmez.

**Windows (PowerShell)**

```powershell
git clone https://github.com/furkancmc/turkcell_hackathon.git
cd turkcell_hackathon
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements-demo.txt
python setup_demo.py
python -m demo.app --open
```

**Linux / macOS**

```bash
git clone https://github.com/furkancmc/turkcell_hackathon.git
cd turkcell_hackathon
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements-demo.txt
python setup_demo.py
python -m demo.app --open
```

`setup_demo.py` iki modeli indirir: `models/seda-v0.2/` (sherpa-onnx Türkçe akışlı ASR) ve `outputs/clf4/onnx/` (GitHub Release [`v1.0-clf4`](https://github.com/furkancmc/turkcell_hackathon/releases/tag/v1.0-clf4) üzerinden `model.onnx`, `esikler.json`, `tokenizer/vocab.txt`). Demo **http://127.0.0.1:8765** adresinde açılır.

<details>
<summary>Geliştirici ve yeniden üretim komutları</summary>

Tam eğitim ve veri üretimi için `pip install -r requirements.txt` kullanılır (demo için yalnız `requirements-demo.txt` yeterlidir).

```bash
# Birim, entegrasyon ve belge tutarlılığı testleri
python -m pytest -q demo/test_demo.py scripts/test_scripts.py scripts/test_belgeler.py scripts/test_gercek_test.py data classifier/test_classifier.py eval/test_increment4_audit.py

# Belgelerdeki tabloları JSON'dan yeniden üret, sayı doğrulama tablosunu yenile
python scripts/metrik_tablolari.py
python scripts/sayi_dogrula.py

# ONNX boyut/süre/logit farkı ölçümü (geliştirme makinesi)
python -m eval.onnx_olcum

# Kurulum kontrolü
python setup_demo.py --check

# Sınıflandırıcı eğitimi (3 tohumlu, ASR-destekli) ve ONNX export
python -m eval.multiseed --train data/splits_asr/train_v4.jsonl --val data/splits_asr/val.jsonl --tag clf4
python -m classifier.export_onnx --model outputs/clf4/final --out outputs/clf4/onnx

# Kıyas tablosu, yarım ağız analizi ve tüm SVG grafiklerin yeniden üretimi
python -m eval.benchmark --onnx outputs/clf4/onnx/model.onnx --tok outputs/clf4/onnx/tokenizer --tag clf4_onnx_fp32 --ses-ozeti
python -m eval.error_analysis --onnx outputs/clf4/onnx/model.onnx --tok outputs/clf4/onnx/tokenizer --out eval/sonuc/clf4_dilim.json
python -m eval.plot_results --tag clf4
```

</details>

<details>
<summary>Geliştirme süreci</summary>

| Aşama | Yapılan iş | Çıktı |
|---|---|---|
| **1. Türkçe ASR ve normalizasyon** | `sherpa-onnx` ile akışlı `seda-v0.2`, Türkçe normalizasyon ve `jiwer` WER hattı | [asr/](asr/) |
| **2. Taksonomi ve çok modelli sentetik veri** | 12 ana senaryo (6 dolandırıcılık + 6 zor normal), 14 şehir ağzı, 60–85 yaş, 5 duygu tonu ve kaçamak (*yarım ağız*) parametresiyle 3 LLM'den **1099 temiz kayıt**; sızıntısız aile ve model holdout bölmesi | [data/](data/), [taxonomy.json](data/taxonomy.json) |
| **3. Telefon kanalı ve ASR hattı** | 1099 kaydın tamamı TTS (`edge-tts` + `evren-voxcpm2`) → telefon bant/gürültü kanalı → `seda-v0.2` ile **0 hatayla** işlendi | [scripts/](scripts/), [ses_ozet.json](eval/sonuc/ses_ozet.json) |
| **4. Sınıflandırıcı evrimi (`clf1 → clf4`)** | İlk denemedeki `F1=0` çöküşü (sabit eşik, kısa `MAX_LEN`, az adım) giderilip `clf2` eğitildi; ASR-destekli 3-tohumlu `clf3`, ardından telekom / e-Devlet / icra ve hedefli şifre-kurye verisiyle **`clf4`** | [classifier/](classifier/), [eval/](eval/) |
| **5. ONNX `fp32` ve `int8` kararı** | `int8` makro F1'i düşürdüğü için kayıpsız `fp32` seçildi | [export_onnx.py](classifier/export_onnx.py), [clf4_onnx_olcum.json](eval/sonuc/clf4_onnx_olcum.json) |
| **6. Android Compose arayüzü ve 3 katman** | WCAG AAA renk sistemi, güvenilir yakın, görüşme içi 4 dk / 6 dk uyarı, hash beyaz liste | [android/](android/) |
| **7. Çevrimdışı demo ve yayın paketi** | PyTorch gerektirmeyen WordPiece + ONNX web demosu, tek komutlu kurulum, GitHub Release, SVG grafikler, başvuru ve sunum dosyaları | [demo/](demo/), [docs/](docs/) |

</details>

## Bilinen sınırlar

- **Veri ölçeği:** Ana kıyas metrikleri 1099 kayıtlık çok modelli sentetik ses ve telefon kanalı hattı üzerindendir. **2 katılımcıdan 4 gerçek ses kaydıyla** (Samsung Galaxy A14, Xiaomi Redmi 12) yapılan ilk testte ortalama WER **%6,82**, dolandırıcılık yakalama **%100** (2/2; 1 Kırmızı, 1 Sarı), normal aramalarda yanlış alarm **%0,0** (0/2) ve makro F1 **0,889** (referans metinde **1,000**) ölçüldü. **5 yaşlı ve 3 yakınla** ön görüşmeler tamamlandı ([gercek_test.json](eval/sonuc/gercek_test.json)). Örneklem küçük olduğu için bu sonuçlar geniş saha başarısı olarak genellenmez. Ocak–Şubat 2027'de 10 yaşlıdan 120 ses örneği, Mart–Nisan 2027'de 20 ailelik pilot planlanmıştır.
- **SIM kartlı telefon testi yok:** Uygulama CI'da derlenir, **149/149** birim testini geçer ve **Samsung Galaxy Tab A8 (`SM-X207`, ARM64, Android 14)** fiziksel tablette uçtan uca çalışır (boşta **78,5 MB** PSS, `seda-v0.2` yükleme **9,0 sn**, `clf4` yeniden yükleme ve çıkarım **6,47 sn**, tepe RSS **371,7 MB**, **0** çökme). Tablet Wi-Fi modeli olduğundan **hücresel `CALL_SCREENING` rolü, gerçek arama zamanlayıcısı ve OEM pil kısıtları SIM kartlı telefonda henüz denenmemiştir**; Ocak 2027'de Samsung, Xiaomi ve Pixel telefonlarda yapılacaktır.
- **SMS ve bağlantı kalkanı:** Çevrimdışı kural ve alan adı analizi yapar; bilinen kalıp içermeyen yeni sosyal mühendislik metinlerini yakalayamayabilir. Düşük riskli sonuç her zaman *"Bilinen Bir Tehdit Bulunamadı"* olarak sunulur; güvenlik garantisi verilmez.
- **Geliştirme araçları:** Kod ve dokümantasyonun yazımında yapay zekâ kodlama asistanından yararlanılmıştır. Problem tanımı, mimari kararlar, veri ve deney tasarımı, deneylerin yürütülmesi ve yorumlanması ekibe aittir. Raporlanan tüm sayılar `eval/sonuc/*.json` ölçümlerinden gelir.

## Depo haritası

| Yol | İçerik |
|---|---|
| [demo/](demo/) | Çevrimdışı masaüstü demo |
| [android/](android/) | Kotlin ve Jetpack Compose uygulaması |
| [classifier/](classifier/) · [asr/](asr/) · [data/](data/) | Sınıflandırıcı, konuşma tanıma ve veri üretimi |
| [eval/](eval/) | Ölçümler, sonuç dosyaları ve grafikler |
| [scripts/](scripts/) | Sentetik ses hattı ([ayrıntılar](README_pipeline.md)), metrik tabloları ve sayı doğrulama |
| [Başvuru raporu](docs/BASVURU_TASLAGI.md) | Değerlendirme kriterlerine göre rapor, iş modeli ve jüri soruları |
| [Başvuru formu](docs/basvuru-dokumani-dolu.docx) | Doldurulmuş resmî form ([metin kaynağı](docs/basvuru_metinleri.md), [kontrol listesi](docs/BASVURU_KONTROL_LISTESI.md)) |
| [Pazar ve rekabet](docs/PAZAR_VE_REKABET.md) | Kaynaklı pazar analizi |
| [Kullanıcı doğrulama](docs/kullanici_dogrulama/) | Görüşme rehberi, rızaname ve test protokolü |
| [Sunum ve video](docs/SUNUM_VE_VIDEO_SENARYOSU.md) | Sunum akışı ve video senaryosu |
| [Yol haritası](ROADMAP.md) | Açık işler ve sonraki fazlar |

## Lisans ve atıflar

- **Bu repodaki kod ve belgeler:** [Apache-2.0](LICENSE).
- **Modeller repoya gömülü değildir**, ayrı indirilir ve kendi lisanslarına tabidir:
  - `seda-v0.2` (`atasoglu/seda-v0.2`, Türkçe ASR): **CC-BY-SA-4.0**. `setup_demo.py` ve `android/fetch_assets.py` modeli kaynağından indirir; repo bu modeli yeniden dağıtmaz. Modeli içeren bir APK dağıtıldığında model dosyaları için atıf ve aynı lisans şartı geçerlidir. Ticari faz için Apache-2.0 uyumlu bir ASR modeline geçiş planlanmıştır ([ROADMAP.md](ROADMAP.md)).
  - `clf4` ağırlıkları: GitHub Release [`v1.0-clf4`](https://github.com/furkancmc/turkcell_hackathon/releases/tag/v1.0-clf4) üzerinden ayrı dağıtılır. Temel model `ytu-ce-cosmos/turkish-small-bert-uncased` (YTÜ COSMOS ekibine atıfla).
  - `sherpa-onnx`: Apache-2.0.
- Gizli anahtarlar (`.env`) repoda bulunmaz; canlı demo API anahtarı istemez.

---

<sub>Ekip Emocanlar · Turkcell Yarının Teknoloji Liderleri 2026–2027 · Yapay Zekâ, Veri Bilimi ve Akıllı Sistemler</sub>
