<div align="center">

# 🛡️ Uyanık

### Telefon dolandırıcılığına karşı 65+ yaş için cihaz üzerinde çalışan Türkçe yapay zekâ koruması

**Çağrıyı dinlemez · Ses kaydetmez · İnternet izni istemez · Yaşlıyı yalnız bırakmaz**

[![Android CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml/badge.svg)](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml)
[![Python CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/python.yml/badge.svg)](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/python.yml)
[![Python 3.11+](https://img.shields.io/badge/Python-3.11%2B-0F4C81.svg)](#-hızlı-başlangıç)
[![Android 10+](https://img.shields.io/badge/Android-10%2B%20Compose-1B5E20.svg)](#-android-uygulaması-ve-cihaz-doğrulaması)
[![Çevrimdışı](https://img.shields.io/badge/Çalışma-100%25%20Çevrimdışı%20%7C%200%20KB%20Ağ-16A34A.svg)](#-mimari)
[![Model Release](https://img.shields.io/badge/Model-clf4%20ONNX%20fp32%20(v1.0--clf4)-2563EB.svg)](https://github.com/furkancmc/turkcell_hackathon/releases/tag/v1.0-clf4)
[![Lisans](https://img.shields.io/badge/Lisans-Apache--2.0-64748B.svg)](LICENSE)

*Turkcell "Yarının Teknoloji Liderleri" 2026–2027 · Tema: Yapay Zekâ, Veri Bilimi ve Akıllı Sistemler · Ekip Emocanlar*

[**Hızlı Bakış**](#-hızlı-bakış) ·
[**Demo ve Video**](#-demo-ve-video) ·
[**Mimari**](#-mimari) ·
[**Sonuçlar**](#-ölçüm-sonuçları) ·
[**Android ve Cihaz**](#-android-uygulaması-ve-cihaz-doğrulaması) ·
[**Hızlı Başlangıç**](#-hızlı-başlangıç) ·
[**Sınırlar**](#-bilinen-sınırlar-dürüst-notlar) ·
[**Belgeler**](#-depo-haritası)

</div>

---

## 📌 Hızlı Bakış

65 yaş üstü kullanıcılar polis, savcı, banka, telekom ve e-Devlet/SGK kılığındaki telefon dolandırıcılarının ana hedefidir. Android 10+ üçüncü taraf uygulamalara canlı çağrı sesini kapattığı için çağrıyı dinleyerek koruma sürdürülebilir değildir. Uyanık bu sınırın içinde kalır: **şüphe anında kullanıcının kendi anlatımını** cihaz içinde analiz eder, uzun yabancı aramalarda **sesi dinlemeden** hatırlatma yapar.

| Ölçüt | Sonuç | Kanıt |
|---|---|---|
| Görülmemiş senaryo ailesinde yakalama (`test`, n=167, ASR) | **%94,2** | [clf4_onnx_fp32_kiyas.json](eval/sonuc/clf4_onnx_fp32_kiyas.json) |
| Aynı kümede normal aramalarda yanlış alarm | **%6,3** (anahtar kelime yöntemi: **%66,7**) | [clf4_onnx_fp32_kiyas.json](eval/sonuc/clf4_onnx_fp32_kiyas.json) |
| Görülmemiş üretici model üslubunda (`test_model`, n=82) | yakalama **%96,1**, yanlış alarm **%0,0** | [clf4_onnx_fp32_kiyas.json](eval/sonuc/clf4_onnx_fp32_kiyas.json) |
| Sentetik ses ve telefon kanalı hattı | **1099** kayıt, **4,58 saat**, **0** hata | [ses_ozet.json](eval/sonuc/ses_ozet.json) |
| İlk gerçek ses testi (2 katılımcı, 4 kayıt) | WER **%6,82**, yakalama **%100**, yanlış alarm **%0,0** | [gercek_test.json](eval/sonuc/gercek_test.json) |
| Fiziksel Samsung Galaxy Tab A8 (`SM-X207`, ARM64) | tepe bellek **371,7 MB** RSS, **0** çökme | [samsung_SM-X207.json](eval/cihaz_olcum/samsung_SM-X207.json) |
| Android birim testleri | **149 / 149** geçti | [Android CI](https://github.com/furkancmc/turkcell_hackathon/actions/workflows/android.yml) |
| Maliyet ve gizlilik | bulut çıkarım maliyeti yok, `INTERNET` izni yok | [android/README.md](android/README.md) |

> [!NOTE]
> Ana metrikler sentetik veri üzerindedir. İlk gerçek ses testi küçük bir ön doğrulamadır ve **SIM kartlı telefonda hücresel çağrı testi henüz yapılmamıştır**. Ayrıntı: [Bilinen Sınırlar](#-bilinen-sınırlar-dürüst-notlar).

![Uyanık genel performans özeti](eval/grafikler/08_cihaz_bellek_ve_genelleme.svg)

---

## 🎬 Demo ve Video

- **Demo videosu (1920×1080, 1 dk, Türkçe sesli):** [docs/video/uyanik_demo.mp4](docs/video/uyanik_demo.mp4) · **Altyazı:** [docs/video/uyanik_demo.srt](docs/video/uyanik_demo.srt)
- **Canlı masaüstü demo:** `python -m demo.app --open` komutu %100 çevrimdışı çalışır. Mikrofondan konuşabilir, `.wav` yükleyebilir veya hazır senaryolarda **BERT ile anahtar kelime yöntemini** yan yana görebilirsiniz.

![Uyanık canlı masaüstü demo arayüzü](docs/gorseller/canli_demo.png)

---

## 🧩 Mimari

Uyanık çağrıyı dinlemeden, kullanıcıyı her aramada rahatsız etmeden **3 katmanlı** koruma sağlar:

| Katman | Ne zaman devreye girer? | Ne yapar? | Çözdüğü sorun |
|---|---|---|---|
| **1. Görüşme içi hatırlatma** | Rehber dışı gelen arama **4 dk**'yı geçerse (ses dinlenmez) | Sakin bildirim: *"Polis/savcı/banka asla para veya şifre istemez"*. **6 dk**'da *"Yakınına haber ver"* bildirimi; hazır SMS'i kullanıcı tek dokunuşla gönderir | Dolandırıcının hattı kapatmadan yaşlıyı bankaya yürütmesi |
| **2. Tek tuş danışman** | Kullanıcı ana ekrandaki büyük tuşa istediği an basar | 10 sn sesli anlatım → cihaz içi analiz → Yeşil / Sarı / Kırmızı + tek tuşla yakını arama | Şüphe anında güvenilir sesli yardımcı |
| **3. Çağrı sonrası kontrol** | Yalnızca **gelen + rehber dışı + güvenli listede olmayan + ≥45 sn** çağrı bitince | Sesli soru sorar; *"Tanıdığımdı, Bir Daha Sorma"* numarayı tuzlu hash ile yerel beyaz listeye alır | Kısa ve tanıdık aramalarda hiç çıkmadan nadir uzun yabancı aramaları yakalamak |

```mermaid
flowchart LR
    subgraph T["Tetikleyiciler (çağrı sesi dinlenmez)"]
        A1["Katman 1: yabancı arama ≥4 dk"]
        A2["Katman 2: Biri Aradı / Şüphelendim tuşu"]
        A3["Katman 3: ≥45 sn yabancı çağrı sonrası"]
    end
    subgraph D["Cihaz içi hat (0 KB ağ, ses diske yazılmaz)"]
        B1["Mikrofon → yalnız RAM"]
        B2["Akışlı Türkçe ASR: seda-v0.2"]
        B3["Çok etiketli BERT: clf4 ONNX fp32"]
        B4["6 sinyal + iki kademeli karar"]
        B1 --> B2 --> B3 --> B4
    end
    A1 --> B1
    A2 --> B1
    A3 --> B1
    B4 --> G["YEŞİL: sinyal yok, sakin onay"]
    B4 --> S["SARI: en az 1 sinyal, yalnız kullanıcıya uyarı"]
    B4 --> K["KIRMIZI: tam ekran uyarı, HEMEN ARA ve hazır SMS"]
    style G fill:#DCFCE7,stroke:#16A34A,color:#14532D
    style S fill:#FEF3C7,stroke:#D97706,color:#92400E
    style K fill:#FEE2E2,stroke:#DC2626,color:#991B1B
```

![Uyanık cihaz içi koruma ve karar mimarisi](eval/grafikler/00_sistem_mimarisi_ve_karar.svg)

### Karar kuralı

| Sinyal | Rol |
|---|---|
| `resmi_kimlik_iddiasi`, `para_altin_talebi`, `tehdit_aciliyet`, `sifre_bilgi_talebi` | **Güçlü** |
| `gizlilik_telkini`, `kurye_teslim` | Destekleyici |

- 🟢 **Yeşil:** sinyal yok.
- 🟡 **Sarı:** en az 1 sinyal var, Kırmızı koşulu sağlanmıyor.
- 🔴 **Kırmızı:** **≥2 güçlü sinyal** veya **1 güçlü sinyal + `gizlilik_telkini`**.

> [!IMPORTANT]
> **Yakına haber verme:** Otomatik arka plan bildirimi (FCM / BiP) **Faz 2**'dedir. Şu an Kırmızı uyarıda ve 6. dakika bildiriminde kullanıcı yakınını **tek dokunuşla arar veya hazır mesajı kendisi gönderir** (`ACTION_DIAL` / `ACTION_SENDTO`). Uygulama `INTERNET` ve `SEND_SMS` izni istemez; hiçbir mesaj kendiliğinden gönderilmez.

**Gizlilik (tasarım gereği):** Manifestte `INTERNET`, `READ_CALL_LOG`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS` ve `ACCESSIBILITY_SERVICE` izinleri bilerek yoktur (`ManifestSecurityTest` denetler). Ses yalnızca bellekte işlenir; numaralar cihaz içi anahtarla özetlenerek (HMAC) saklanır.

### 65+ dostu Android ekran akışı

![Uyanık Android ekran akışı](docs/gorseller/mobil_ekranlar.svg)

---

## 📊 Ölçüm Sonuçları

> [!TIP]
> Tablolar elle yazılmaz: `python scripts/metrik_tablolari.py` bunları doğrudan `eval/sonuc/*.json` dosyalarından üretir ve CI `--check` ile denetler. Grafikler de `python -m eval.plot_results --tag clf4` ile aynı JSON'lardan çizilir. Metindeki her sayının kaynağı [docs/SAYI_DOGRULAMA.md](docs/SAYI_DOGRULAMA.md) dosyasındadır.

**Sızıntısız sabit bölmeler:**

| Bölme | Boyut | Ne ölçer? |
|---|---:|---|
| `train` / `val` | 718 (+130 hedefli yeni kayıt) / 132 | Eğitim ve eşik kalibrasyonu |
| **`test`** | 167 | Eğitimde **hiç görülmemiş** senaryo aileleri (`sahte_yatirim` ve karşıt normal `sigorta`) |
| **`test_model`** | 82 | Eğitimde **hiç görülmemiş** üretici LLM üslubu (`gemma-4-31b`) |
| **`test_yeni`** | 12 | Yeni eklenen telekom, e-Devlet/SGK ve icra/vergi aileleri |

### 1. Karar dağılımı ve karışıklık matrisi

Aynı görülmemiş kümede iki yöntem yan yana: anahtar kelime yöntemi meşru bankacılık çağrılarını da alarm sayarken BERT normal çağrıların büyük kısmını Yeşil tutar.

![Karar dağılımı ve karışıklık matrisi](eval/grafikler/06_karar_ve_karisiklik_matrisi.svg)

### 2. Neden yapay zekâ? BERT ve anahtar kelime karşılaştırması

![BERT ve anahtar kelime yanlış alarm kıyası](eval/grafikler/01_bert_vs_regex.svg)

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

### 3. Model gelişimi (`clf2 → clf3 → clf4`)

![Sınıflandırıcı gelişimi](eval/grafikler/02_model_gelisimi.svg)

### 4. Sinyal bazında başarım (ısı haritası)

![Sinyal ısı haritası](eval/grafikler/07_sinyal_isi_haritasi.svg)

### 5. Kaçamak ("yarım ağız") cevap analizi

Yaşlı kullanıcı dolandırıcının telkiniyle bilgi saklamaya çalıştığında da model dolandırıcılığı yakalar; ancak bu dilimde Kırmızı recall düşer. Bu, gerçek kullanıcı testinde özellikle izlenecek zayıf noktadır.

![Sinyal ve yarım ağız analizi](eval/grafikler/03_sinyal_ve_yarim_agiz.svg)

<!-- METRIK:yarim_agiz -->
| Küme (ASR) | Alt dilim | n (dolandırıcı) | BERT DolRec | BERT KırmRec | BERT Yanlış Alarm | BERT F1 | Regex FA / F1 |
|---|---|---:|---:|---:|---:|---:|---:|
| `test` | **Açık cevap** | 125 (80) | 0,975 | 0,921 | 0,044 | 0,845 | 0,689 / 0,815 |
| `test` | **Yarım ağız (kaçamak)** | 42 (24) | 0,833 | 0,667 | 0,111 | 0,714 | 0,611 / 0,624 |
| `test_model` | **Açık cevap** | 60 (40) | 0,975 | 0,893 | 0,000 | 0,759 | 0,150 / 0,681 |
| `test_model` | **Yarım ağız (kaçamak)** | 22 (11) | 0,909 | 0,571 | 0,000 | 0,565 | 0,000 / 0,377 |
<!-- /METRIK -->

### 6. Sentetik ses ve ASR hattı (`seda-v0.2`)

![Ses ve WER analizi](eval/grafikler/04_ses_wer_analizi.svg)

<!-- METRIK:ses_ozeti -->
| Metrik | Değer |
|---|---:|
| Toplam kayıt / eksik ses | **1099 / 0** |
| Toplam ses süresi | **4,58 saat** (medyan 11,7 sn, maks 60,4 sn; ≥30 sn: 109 kayıt) |
| Genel WER (ortalama / medyan) | **%9,71 / %7,14** |
| TTS kaynağına göre WER | `edge-tts`: **%9,41** (n=537) · `evren-voxcpm2`: **%10,00** (n=562) |
| Süreye göre WER | `0-10sn`: %11,97 → `10-20sn`: %9,01 → `20-30sn`: %6,87 → `30sn+`: %6,66 |
<!-- /METRIK -->

### 7. ONNX kararı: `fp32` mi `int8` mi?

![ONNX fp32 ve int8 kıyası](eval/grafikler/05_onnx_fp32_vs_int8.svg)

<!-- METRIK:onnx_kiyas -->
| Biçim | Boyut | CPU süresi (batch=3) | Maks. logit farkı (PyTorch'a göre) | `test` temiz / ASR F1 | `test` temiz KırmRec | `test_model` ASR DolRec |
|---|---:|---:|---:|---:|---:|---:|
| ONNX `fp32` (`model.onnx`) | 118,2 MB | 8,9 ms (3,0 ms/örnek) | 0,0000 | 0,802 / 0,818 | 0,833 | 0,961 |
| ONNX `int8` (`model.int8.onnx`) | 79,8 MB | 6,3 ms (2,1 ms/örnek) | 0,5105 | 0,673 / 0,739 | 0,679 | 0,882 |
<!-- /METRIK -->

Embedding tablosu (65,5 MB) dinamik MatMul nicemlemesinden etkilenmediği için `int8` yalnızca 38,4 MB yer kazandırırken `test` (temiz) makro F1'ini **12,9 puan**, Kırmızı recall'u **15,5 puan** düşürdü. Bu yüzden üretimde kayıpsız **`fp32` (`model.onnx`)** seçildi. Süreler geliştirme makinesi CPU'sunda ölçülmüştür; telefon ölçümü için [eval/cihaz_olcum/](eval/cihaz_olcum/) dizinine bakın.

---

## 📱 Android Uygulaması ve Cihaz Doğrulaması

Android V4.1, 3 katmanlı çağrı korumasını **tamamen çevrimdışı kişisel güvenlik uygulamasına** genişletir. `clf4` yalnızca çağrı sınıflandırması içindir; SMS ve bağlantı analizi ayrı çevrimdışı kural ve alan adı motorlarıyla çalışır. Teknik ayrıntı: [docs/ANDROID_VE_CIHAZ_DOGRULAMA.md](docs/ANDROID_VE_CIHAZ_DOGRULAMA.md).

| Modül | Kapsam | Durum |
|---|---|---|
| **3 katmanlı çağrı koruması** | 4 dk / 6 dk uyarı, tek tuş danışman, çağrı sonrası kontrol | ✅ Tamamlandı |
| **SMS ve bağlantı kalkanı, Akademi, Aile** | Sıfır izinli tarama (panodan veya paylaşımla), tıklanamaz önizleme, AES-256-GCM ile şifreli yakın kaydı, mini dersler | ✅ Tamamlandı (**149/149** birim testi) |
| **Fiziksel ARM64 cihaz ölçümü** | Samsung Galaxy Tab A8 (`SM-X207`, Android 14) | ✅ Tamamlandı (tepe **371,7 MB** RSS, **0** çökme) |
| **İlk gerçek ses testi ve ön görüşmeler** | 2 katılımcı, 4 kayıt; 5 yaşlı ve 3 yakınla görüşme | ✅ Tamamlandı ([sonuç şablonu](docs/kullanici_dogrulama/sonuc_sablonu.md)) |
| **SIM kartlı telefonda hücresel çağrı testi** | Samsung / Xiaomi / Pixel telefonlarda aktif SIM ile çağrı tarama | ⏳ Sırada (Ocak 2027 iş paketi) |

| Fiziksel cihaz: Koruma | Fiziksel cihaz: Sesli asistan |
|:---:|:---:|
| <img src="docs/gorseller/cihaz_ve_arayuz/05_smx207_cockpit_protect_portrait.png" alt="SM-X207 Koruma ekranı" width="260"> | <img src="docs/gorseller/cihaz_ve_arayuz/03_smx207_cockpit_assistant_landscape.png" alt="SM-X207 Sesli asistan ekranı" width="480"> |

**Paket boyutları:** Release APK (R8) **255,2 MB**, Google Play AAB **193,8 MB**, CI Debug APK **287,8 MB**. Büyük kısmı `clf4` fp32 (118,2 MB) ve `seda-v0.2` modellerinden gelir; ABI bölme ve model küçültme yol haritasındadır.

<details>
<summary><b>Android uygulamasını derleme ve test etme</b></summary>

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

---

## 🚀 Hızlı Başlangıç

PyTorch, GPU veya API anahtarı gerekmez. Gerçek `seda-v0.2` ASR ve `clf4` ONNX `fp32` modeli yerelde çalışır.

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
<summary><b>Geliştirici ve yeniden üretim komutları</b></summary>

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
<summary><b>Adım adım geliştirme süreci</b></summary>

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

---

## 🚧 Bilinen Sınırlar (Dürüst Notlar)

- **Veri ölçeği:** Ana kıyas metrikleri 1099 kayıtlık çok modelli sentetik ses ve telefon kanalı hattı üzerindendir. **2 katılımcıdan 4 gerçek ses kaydıyla** (Samsung Galaxy A14, Xiaomi Redmi 12) yapılan ilk testte ortalama WER **%6,82**, dolandırıcılık yakalama **%100** (2/2; 1 Kırmızı, 1 Sarı), normal aramalarda yanlış alarm **%0,0** (0/2) ve makro F1 **0,889** (referans metinde **1,000**) ölçüldü. **5 yaşlı ve 3 yakınla** ön görüşmeler tamamlandı ([gercek_test.json](eval/sonuc/gercek_test.json)). Örneklem küçük olduğu için bu sonuçlar geniş saha başarısı olarak genellenmez. Ocak–Şubat 2027'de 10 yaşlıdan 120 ses örneği, Mart–Nisan 2027'de 20 ailelik pilot planlanmıştır.
- **SIM kartlı telefon testi yok:** Uygulama CI'da derlenir, **149/149** birim testini geçer ve **Samsung Galaxy Tab A8 (`SM-X207`, ARM64, Android 14)** fiziksel tablette uçtan uca çalışır (boşta **78,5 MB** PSS, `seda-v0.2` yükleme **9,0 sn**, `clf4` yeniden yükleme ve çıkarım **6,47 sn**, tepe RSS **371,7 MB**, **0** çökme). Tablet Wi-Fi modeli olduğundan **hücresel `CALL_SCREENING` rolü, gerçek arama zamanlayıcısı ve OEM pil kısıtları SIM kartlı telefonda henüz denenmemiştir**; Ocak 2027'de Samsung, Xiaomi ve Pixel telefonlarda yapılacaktır.
- **SMS ve bağlantı kalkanı:** Çevrimdışı kural ve alan adı analizi yapar; bilinen kalıp içermeyen yeni sosyal mühendislik metinlerini yakalayamayabilir. Düşük riskli sonuç her zaman *"Bilinen Bir Tehdit Bulunamadı"* olarak sunulur; güvenlik garantisi verilmez.
- **Geliştirme araçları:** Kod ve dokümantasyonun yazımında yapay zekâ kodlama asistanından yararlanılmıştır. Problem tanımı, mimari kararlar, veri ve deney tasarımı, deneylerin yürütülmesi ve yorumlanması ekibe aittir. Raporlanan tüm sayılar `eval/sonuc/*.json` ölçümlerinden gelir.

---

## 📚 Depo Haritası

| Yol | İçerik |
|---|---|
| [demo/](demo/) · [setup_demo.py](setup_demo.py) | %100 çevrimdışı canlı masaüstü demo ve tek komutlu model indirici |
| [android/](android/) | Kotlin + Jetpack Compose uygulaması ve birim testleri |
| [classifier/](classifier/) · [asr/](asr/) · [data/](data/) | Sınıflandırıcı eğitimi/ONNX export, ASR ve WER hattı, taksonomi ve veri üretimi |
| [eval/](eval/) | Kıyas, çok tohumlu eğitim, hata analizi, `plot_results.py`, `sonuc/*.json`, `grafikler/*.svg`, [cihaz_olcum/](eval/cihaz_olcum/) |
| [scripts/](scripts/) | Sentetik ses hattı ([README_pipeline.md](README_pipeline.md)), metrik tabloları ve sayı doğrulama |
| [docs/BASVURU_TASLAGI.md](docs/BASVURU_TASLAGI.md) | Turkcell değerlendirme kriterlerine göre başvuru raporu, iş modeli ve jüri soruları |
| [docs/basvuru_metinleri.md](docs/basvuru_metinleri.md) · [docs/basvuru-dokumani-dolu.docx](docs/basvuru-dokumani-dolu.docx) | Resmî başvuru formunun metin kaynağı ve doldurulmuş hali ([eksikler](docs/BASVURU_KONTROL_LISTESI.md)) |
| [docs/SUNUM_VE_VIDEO_SENARYOSU.md](docs/SUNUM_VE_VIDEO_SENARYOSU.md) · [docs/video/](docs/video/) | Final sunum akışı, demo video ve altyazısı |
| [docs/PAZAR_VE_REKABET.md](docs/PAZAR_VE_REKABET.md) | Kaynaklı pazar ve rekabet analizi |
| [docs/kullanici_dogrulama/](docs/kullanici_dogrulama/) | Kullanıcı doğrulama kiti ve ön saha bulguları |
| [docs/ANDROID_VE_CIHAZ_DOGRULAMA.md](docs/ANDROID_VE_CIHAZ_DOGRULAMA.md) | Android V4.1 mimarisi, birim testleri, paket boyutları, gerçek cihaz görüntüleri |
| [ROADMAP.md](ROADMAP.md) · [LICENSE](LICENSE) | Açık işler ve sonraki fazlar · Apache-2.0 (yalnızca bu repodaki kod ve belgeler) |

### Lisans ve atıflar

- **Bu repodaki kod ve belgeler:** [Apache-2.0](LICENSE).
- **Modeller repoya gömülü değildir**, ayrı indirilir ve kendi lisanslarına tabidir:
  - `seda-v0.2` (`atasoglu/seda-v0.2`, Türkçe ASR): **CC-BY-SA-4.0**. `setup_demo.py` ve `android/fetch_assets.py` modeli kaynağından indirir; repo bu modeli yeniden dağıtmaz. Modeli içeren bir APK dağıtıldığında model dosyaları için atıf ve aynı lisans şartı geçerlidir. Ticari faz için Apache-2.0 uyumlu bir ASR modeline geçiş planlanmıştır ([ROADMAP.md](ROADMAP.md)).
  - `clf4` ağırlıkları: GitHub Release [`v1.0-clf4`](https://github.com/furkancmc/turkcell_hackathon/releases/tag/v1.0-clf4) üzerinden ayrı dağıtılır. Temel model `ytu-ce-cosmos/turkish-small-bert-uncased` (YTÜ COSMOS ekibine atıfla).
  - `sherpa-onnx`: Apache-2.0.
- Gizli anahtarlar (`.env`) repoda bulunmaz; canlı demo API anahtarı istemez.
