# Uyanık — Cihaz Üzerinde Çalışan Türkçe Telefon Dolandırıcılığı Koruma Asistanı

> Yaşlı kullanıcıları telefon dolandırıcılığına karşı koruyan, **internetsiz, ses kaydetmeyen ve tamamen cihaz üzerinde çalışan** Türkçe yapay zekâ sistemi.
> *Turkcell "Yarının Teknoloji Liderleri" 2026–2027 projesi.*

---

## 1. Problem ve Yaklaşım

Türkiye'de polis, savcı, banka güvenlik birimi veya akraba kılığında yapılan telefon dolandırıcılıkları özellikle 65+ yaş grubunu hedef alıyor. Android 10+ işletim sistemi gizlilik ve güvenlik gerekçesiyle canlı telefon görüşmesi sesine erişimi engellediğinden, çağrı dinlemeye çalışan yaklaşımlar hem teknik hem yasal/KVKK açısından sürdürülebilir değildir.

**Uyanık'ın 3 katmanlı koruma yaklaşımı (çağrı dinlemeden, %100 yasal ve internetsiz):**
1. **Katman 1 — Görüşme içi "hatta tutma" koruması:** Rehber dışı bir görüşme **4 dakikayı** geçerse (dolandırıcının telefonu kapatmadan kullanıcıyı ATM/bankaya yönlendirdiği senaryo) sesi dinlemeden sakin bir hatırlatma bildirimi çıkar; **6 dakikayı** geçerse güvenilir yakına sessiz bilgi tetiklenir.
2. **Katman 2 — Tek tuş "Biri Aradı / Şüphelendim" sesli danışmanı:** Ana ekrandaki tek büyük tuşla kullanıcı şüphelendiği herhangi bir aramayı 10 saniyede anlatır; cihaz içi yapay zekâ 2 saniyede dolandırıcılık sinyallerini çıkarır.
3. **Katman 3 — Akıllı çağrı sonrası kontrol (yalnız nadir ve uzun bilinmeyen aramalarda):** Her aramada değil — yalnızca gelen, rehberde olmayan, daha önce *"Tanıdığımdı, bir daha sorma"* diye işaretlenmemiş ve **≥45 saniye** (30/45/60 sn ayarlanabilir) süren görüşmeler bittiğinde açılır.

Kullanıcının sesli cevabı **yalnızca RAM'de, internetsiz** işlenir; ses diske kaydedilmez ve hiçbir sunucuya gönderilmez.

---

## 2. Sistem Mimarisi

```text
3 Katmanlı Tetik:
  (1) 4+ dk yabancı görüşme içi hatırlatma (6 dk yakına bilgi)
  (2) Tek tuş "Biri Aradı / Şüphelendim" sesli danışman
  (3) 45+ sn rehber dışı + güvenli listede olmayan çağrı sonrası soru
        └─▶ Android TTS soruyu sesli okur ("Tanıdığımdı, bir daha sorma" seçeneğiyle)
              └─▶ Mikrofon (yalnızca RAM, kayıt yok)
                    └─▶ Akışlı Türkçe ASR: seda-v0.2 (sherpa-onnx, int8 CPU)
                          └─▶ Çok etiketli sinyal sınıflandırıcı: turkish-small-bert-uncased (ONNX fp32, MAX_LEN=192)
                                └─▶ İki kademeli karar motoru (Decision.kt ≡ classifier/common.py)
                                      ├─ YEŞİL   : Sinyal yok → sakin onay
                                      ├─ SARI    : ≥1 sinyal  → yalnız kullanıcıya hatırlatma
                                      └─ KIRMIZI : ≥2 güçlü sinyal VEYA (1 güçlü + gizlilik_telkini)
                                                    → tam ekran acil uyarı + "Yakınımı Hemen Ara" + yakın bildirimi
```

### 6 Sinyal Etiketi
- **Güçlü sinyaller:** `resmi_kimlik_iddiasi`, `para_altin_talebi`, `tehdit_aciliyet`, `sifre_bilgi_talebi`
- **Destekleyici sinyaller:** `gizlilik_telkini`, `kurye_teslim`

---

## 3. Değerlendirme Sonuçları

Tüm değerlendirmeler **sızıntısız sabit bölmeler** üzerinde yapılmıştır (`data/splits_asr/`):
- **Veri:** 1099 sentetik kayıt (453 normal, 646 dolandırıcı; `deepseek-v4.1-flash`, `gemma-4-31b`, `qwen3.8-flash-next`; 12 senaryo, 14 şehir ağzı, 60–85 yaş profili, kaçamak/"yarım ağız" cevap parametresi).
- **Genelleme bölmeleri:** `train` (718) / `val` (132) / **`test` (167 — eğitimde hiç görülmemiş `sahte_yatirim` ve `sigorta` aileleri)** / **`test_model` (82 — eğitimde hiç görülmemiş `gemma-4-31b` üslubu)**.

### 3.1. Sentetik Ses & Telefon Kanalı ASR Özeti (`seda-v0.2`, 1099 kayıt)
Kaynak: [eval/sonuc/ses_ozet.json](eval/sonuc/ses_ozet.json)
- **Toplam ses:** 1099 / 1099 kayıt, **0 hata**, **4,58 saat** (medyan 11,7 sn, maks 60,4 sn; 109 kayıt ≥ 30 sn).
- **Genel WER:** ortalama **%9,71**, medyan **%7,14** (`edge-tts`: %9,41 [n=537], `evren-voxcpm2`: %10,00 [n=562]).
- **Uzunluk dilimine göre WER:** `0–10sn` %11,97 → `10–20sn` %9,01 → `20–30sn` %6,87 → `30sn+` **%6,66**.

![Sentetik Ses ve ASR WER Analizi](eval/grafikler/04_ses_wer_analizi.svg)

### 3.2. Sınıflandırıcı: `clf3` (3 Tohum Ortalama ± Std) vs. `clf2` vs. Anahtar Kelime Tabanı
Kaynaklar: [eval/sonuc/clf3_multiseed.json](eval/sonuc/clf3_multiseed.json), [eval/sonuc/clf3_onnx_fp32_kiyas.json](eval/sonuc/clf3_onnx_fp32_kiyas.json), [eval/sonuc/clf2_kiyas.json](eval/sonuc/clf2_kiyas.json), [eval/sonuc/clf3_dilim.json](eval/sonuc/clf3_dilim.json)

![BERT vs Anahtar Kelime Yanlış Alarm Kıyası](eval/grafikler/01_bert_vs_regex.svg)

![Sınıflandırıcı Gelişimi (Temiz ve ASR)](eval/grafikler/02_model_gelisimi.svg)

![6 Sinyal ve Yarım Ağız Dilim Analizi](eval/grafikler/03_sinyal_ve_yarim_agiz.svg)

| Küme | Girdi | Model | Dolandırıcı Recall | Kırmızı Recall | Yanlış Alarm | Kırmızı FA | Makro F1 |
|---|---|---|---:|---:|---:|---:|---:|
| `val` (n=132) | temiz | `clf3` (3-seed ort±std) | **0,974 ± 0,011** | **0,974 ± 0,009** | **0,000 ± 0,000** | **0,000** | **0,768 ± 0,006** |
| `val` (n=132) | asr | `clf3` (3-seed ort±std) | **0,962 ± 0,018** | **0,962 ± 0,000** | **0,000 ± 0,000** | **0,000** | **0,773 ± 0,008** |
| `val` (n=132) | temiz | `keywords.py` (regex) | 0,962 | 0,885 | **0,796** | **0,426** | 0,643 |
| **`test`** (n=167, görülmemiş aile) | temiz | `clf2` (yalnız temiz eğitim) | 0,808 | 0,726 | 0,016 | 0,016 | 0,742 |
| **`test`** (n=167, görülmemiş aile) | temiz | **`clf3` (3-seed ort±std)** | **0,923 ± 0,021** | **0,845 ± 0,039** | **0,053 ± 0,020** | **0,021** | **0,747 ± 0,041** |
| **`test`** (n=167, görülmemiş aile) | **asr** | **`clf3` (3-seed ort±std)** | **0,923 ± 0,024** | **0,853 ± 0,025** | **0,042 ± 0,007** | **0,021** | **0,759 ± 0,033** |
| **`test`** (n=167, görülmemiş aile) | asr | `keywords.py` (regex) | 0,971 | 0,881 | **0,667** | **0,365** | 0,771 |
| **`test_model`** (n=82, `gemma`) | temiz | `clf2` (yalnız temiz eğitim) | 0,882 | 0,714 | 0,000 | 0,000 | 0,698 |
| **`test_model`** (n=82, `gemma`) | temiz | **`clf3` (3-seed ort±std)** | **0,954 ± 0,037** | **0,829 ± 0,023** | **0,054 ± 0,015** | **0,000** | **0,704 ± 0,018** |
| **`test_model`** (n=82, `gemma`) | **asr** | **`clf3` (3-seed ort±std)** | **0,948 ± 0,033** | **0,829 ± 0,023** | **0,011 ± 0,015** | **0,011** | **0,697 ± 0,018** |
| **`test_model`** (n=82, `gemma`) | asr | `keywords.py` (regex) | 0,843 | 0,657 | 0,097 | 0,000 | 0,630 |

**Temel bulgular:**
- **Neden BERT, neden regex yetmez?** Anahtar kelime tabanı (`keywords.py`) meşru banka/sigorta/kargo aramalarında geçen *banka, para, kart, şifre sormadı* gibi kelimeler yüzünden normal aramaların **%67–80'inde yanlış alarm** (%37–43'ünde KIRMIZI panik bildirimi) üretir. Uyanık BERT ise bağlamı anlayarak yanlış alarmı **%1–5** bandında tutar.
- **ASR-destekli eğitim (`clf3`) farkı:** Eğitim kümesindeki kayıtların telefon-kanalı `asr_text` kopyalarıyla çoğaltılması ve val üzerinde F-beta (`beta=1.25`) eşik ayarı, görülmemiş ailelerde kırmızı recall'u **0,726 → 0,853**, görülmemiş LLM (`gemma` ASR) üzerinde **0,714 → 0,829** seviyesine çıkardı.

### 3.3. ONNX Dışa Aktarım: `fp32` vs. Dinamik `int8` Kararı (`clf3`, `seed=42`)
Kaynaklar: [eval/sonuc/clf3_onnx_fp32_kiyas.json](eval/sonuc/clf3_onnx_fp32_kiyas.json), [eval/sonuc/clf3_onnx_int8_kiyas.json](eval/sonuc/clf3_onnx_int8_kiyas.json)

![ONNX fp32 vs dinamik int8 kararı](eval/grafikler/05_onnx_fp32_vs_int8.svg)

| Biçim | Boyut | CPU Gecikme (batch=3) | Maks Logit Farkı | `test` Temiz F1 | `test` ASR F1 | `test` Temiz Kırmızı FA |
|---|---:|---:|---:|---:|---:|---:|
| **ONNX `fp32` (`model.onnx`)** | 118,2 MB | **5,7 ms** | **0,0000** | **0,738** | **0,763** | **0,016** |
| ONNX dinamik `int8` (`model.int8.onnx`) | 79,8 MB | 3,8 ms | 1,2831 | 0,666 (-7,2p) | 0,742 | 0,063 (4×) |

Embedding tablosu (65,5 MB) dinamik MatMul nicemlemesinden etkilenmediği için `int8` yalnızca 38 MB yer kazandırırken `test` F1'ini 7,2 puan düşürdü ve kırmızı yanlış alarmı 4 katına çıkardı. Bu nedenle üretim ve canlı demoda **sıfır doğruluk kayıplı `fp32` (`model.onnx`, ~2 ms/örnek)** seçilmiştir.

---

## 4. Hızlı Başlangıç ve Canlı Masaüstü Demo

```bash
python -m venv .venv
.venv\Scripts\activate            # Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env            # yalnızca veri üretimi için gerekir; demo tamamen çevrimdışıdır
```

### Çevrimdışı Canlı Masaüstü Demo (Mikrofon / WAV → `seda-v0.2` → `clf3` ONNX)
```bash
python -m demo.app --open
```
- Tarayıcıda açılan arayüz **%100 çevrimdışıdır** (harici CDN/ağ yok); mikrofonla konuşabilir, WAV yükleyebilir veya hazır senaryolarda BERT ile `keywords.py` farkını ve 65+ yaş Android telefon önizlemesini canlı görebilirsiniz.

### Testler ve Yeniden Üretim
```bash
python -m pytest -q demo/test_demo.py scripts/test_scripts.py data classifier/test_classifier.py
python -m eval.benchmark --model outputs/clf3/final --tag clf3 --ses-ozeti
python -m classifier.export_onnx --model outputs/clf3/final --out outputs/clf3/onnx
python android/fetch_assets.py --clf-dir outputs/clf3/onnx
```

---

## 5. Dizin Yapısı

| Dizin | İçerik |
|---|---|
| `demo/` | Çevrimdışı canlı masaüstü demo (`app.py`, `engine.py`, `index.html`, `test_demo.py`) |
| `android/` | 65+ yaş dostu Kotlin + Jetpack Compose uygulaması (`UyanikTheme`, `TrustedContactStore`, `CallScreeningService`, `seda-v0.2`, ONNX Runtime Mobile) |
| `classifier/` | `train.py` (ASR-destekli + F-beta), `predict.py`, `evaluate.py`, `export_onnx.py`, `keywords.py`, `common.py`, `wordpiece_ref.py` |
| `asr/` | `seda-v0.2` indirme, Türkçe normalizasyon ve `jiwer` WER ölçümü |
| `data/` | `taxonomy.json` (12 senaryo), `generate.py`, `validate.py`, `split.py` |
| `scripts/` | Sentetik ses pipeline'ı: TTS → telefon kanalı → `seda-v0.2` ASR (`README_pipeline.md`) |
| `eval/` | `benchmark.py`, `multiseed.py` ve `eval/sonuc/*.json` deney çıktıları |
| `teacher/` | LLM karşılaştırma ve LoRA eğitim betikleri |

---

## 6. Bilinen Sınırlar (Dürüst Notlar)

- **Sentetik veri:** Şu ana kadarki tüm metrikler LLM + sentetik TTS + telefon kanalı simülasyonu üzerindendir. Gerçek yaşlı gönüllülerle rızalı ses değerlendirmesi (`eval/asr_test.csv`) bir sonraki zorunlu doğrulama adımıdır.
- **Android derleme:** Uygulama ekranları ve cihaz içi çıkarım kodu hazırdır ancak JDK 17 / Android Studio ile fiziksel cihaz testi henüz yapılmamıştır. `FamilyNotifier` şu an yerel yer tutucudur (Firebase FCM entegrasyonu sıradadır).
- **Görüşme içi yönlendirme:** Mevcut tasarım görüşme bittikten sonra devreye girer; dolandırıcının telefonu kapatmadan kullanıcıyı yönlendirdiği senaryo için Faz 2'de uzun süren rehber dışı çağrıda titreşimli hatırlatma / operatör risk sinyali entegrasyonu planlanmaktadır.

---

## 7. Lisans ve Atıflar

- **seda-v0.2** (`atasoglu/seda-v0.2`): **CC-BY-SA-4.0** (atıf ve aynı lisansla paylaşım şartı; ticari ürünleşme aşamasında Apache-2.0 lisanslı `seda-v0.1` veya kendi ince ayarlı akustik model planlanmaktadır).
- **sherpa-onnx**: Apache-2.0.
- **turkish-small-bert-uncased** (`ytu-ce-cosmos/turkish-small-bert-uncased`): YTÜ COSMOS ekibine atıfla.
- Gizli anahtarlar yalnızca yerel `.env` dosyasında bulunur, repoya girmez.
