# Uyanık — Turkcell YTL Sunum Akışı (8 Slayt) ve Demo Video Akışı

> **Hazır Video:** [docs/video/uyanik_demo.mp4](video/uyanik_demo.mp4) (`1920×1080`, H.264, ~1 dk 24 sn) · **Türkçe Altyazı:** [docs/video/uyanik_demo.srt](video/uyanik_demo.srt)

---

## Bölüm A: 8 Slaytlık Jüri Sunum Akışı (5–7 Dakika)

| Slayt | Başlık | Ana Mesaj | Kullanılacak Görsel |
|---|---|---|---|
| **1** | **Kapak: Uyanık** | Yaşlıları telefon dolandırıcılığına karşı koruyan, internetsiz ve cihaz içi 3 katmanlı Türkçe yapay zekâ. | Mobil koruma kalkanı ekranı |
| **2** | **Problem** | Türkiye'de polis/savcı/banka/telekom dolandırıcılığı 65+ yaş grubunu vuruyor. Kara listeler geç kalır; Android 10+ canlı çağrı sesini 3. parti uygulamalara kapatır (canlı analiz ancak operatör tarafında, Faz 3); bulut çözümler KVKK & maliyet sorunudur. | Kısa vaka akışı (3 kutu) |
| **3** | **Çözüm: 3 Katmanlı Kalkan** | (1) Görüşme içi 4 dk/6 dk "hatta tutma" koruması, (2) Tek tuş *"Biri Aradı / Şüphelendim"* sesli danışmanı, (3) Yalnız 45+ sn yabancı + güvenli listede olmayan aramalarda çağrı sonrası kontrol. | 5 mobil ekran akışı (`uyanik_ui_prototype.html` Sekme 2) |
| **4** | **Cihaz İçi Mimari & Gizlilik** | 0 KB internet, 0 sn ses kaydı (yalnız RAM), `READ_CALL_LOG` ve `AccessibilityService` yok. `seda-v0.2` (sherpa-onnx) + `turkish-small-bert` (ONNX `fp32`, geliştirme CPU'sunda ~3 ms/örnek) + 2 kademeli karar. | Mimari akış diyagramı |
| **5** | **Neden Yapay Zekâ? (BERT vs. Regex)** | Görülmemiş aile testinde (ASR) kural tabanlı regex meşru aramaların **%66,7**'sinde yanlış alarm (%36,5 Kırmızı) üretir; Uyanık BERT bağlamı anlayarak bunu **%6,3**'e (Kırmızı %1,6) indirir. | `eval/grafikler/01_bert_vs_regex.svg` |
| **6** | **Bilimsel Değerlendirme & Dayanıklılık** | 1099 kayıt / 4,58 saat telefon-kanalı ASR (ortalama WER %9,71). Görülmemiş senaryo ve görülmemiş LLM üslubunda 3-tohumlu sonuçlar + kaçamak (*yarım ağız*) cevap analizi + ONNX `fp32` vs `int8` mühendislik kararı. | `eval/grafikler/02_model_gelisimi.svg`, `03_sinyal_ve_yarim_agiz.svg`, `05_onnx_fp32_vs_int8.svg` |
| **7** | **Turkcell Entegrasyonu & İş Modeli** | 0 TL/kullanıcı bulut çıkarım maliyeti. Faz 1: Bağımsız MVP → Faz 2: **Turkcell Ailem + BiP** yakın bildirimi + şebeke risk skoru → Faz 3: Açık rızalı VoLTE/IMS operatör-kenarı canlı koruma + B2B2C banka ortaklığı. | 3 fazlı yol haritası |
| **8** | **Canlı Demo & Sınırlar** | Canlı çevrimdışı masaüstü demo (`python -m demo.app`) + dürüst sonraki adım: 20–30 rızalı gönüllüyle gerçek yaşlı sesi doğrulaması ve fiziksel telefon pilotu. | Canlı `demo.app` ekranı |

---

## Bölüm B: Demo Video Akışı (`docs/video/uyanik_demo.mp4`, ~1 dk 24 sn)

> **Kural:** Konsept/animasyon sahneleri **"Konsept Gösterim"**, telefon önizleme ekranları **"Arayüz Önizlemesi"**, canlı çıkarım kayıtları **"Gerçek Model"** etiketiyle açıkça ayrılır.

### 0:00 – 0:11 | Problem *(Konsept Gösterim)*
- **Görsel:** Sade yüksek kontrastlı animasyon: *"Arayan savcı olduğunu söylüyor. Kimseye söyleme diyor."*
- **Seslendirme:** *"Arayan savcı olduğunu söylüyor. Kimseye söyleme diyor. Panik anında yaşlılarımız yalnız bırakılıyor."*

### 0:11 – 0:25 | Telefon Paneli *(Arayüz Önizlemesi)*
- `Ana` ekranı (3 katmanlı koruma kalkanı), `4 dk` ekranı (hatta tutma hatırlatması) ve `Tetik` ekranı (45+ sn yabancı arama sonrası kontrol).

### 0:25 – 1:04 | Canlı Çevrimdışı Yapay Zekâ Demosu *(Gerçek Model — `ONNX fp32` + `seda-v0.2`)*
1. **Sahte savcı (serbest metin):** `"savcıyım dedi parayı güvenli hesaba aktar kimseye söyleme"` → **KIRMIZI**.
2. **Yarım ağız / kaçamak (`"yok uşağum"` senaryosu):** Anahtar kelime **YEŞİL** (kaçırdı), Uyanık BERT **SARI** (yakaladı).
3. **Gerçek banka kartı senaryosu:** Anahtar kelime *"şifre"* kelimesine takılıp **SARI** verirken Uyanık BERT bağlamı anlayıp **YEŞİL** der.

### 1:04 – 1:15 | Sonuç *(Sentetik test verisi)*
- *"Görülmemiş senaryolarda yakalama %94,2, yanlış alarm %6,3"* (anahtar kelime yönteminde yanlış alarm %66,7).

### 1:15 – 1:24 | Kapanış
- *"Uyanık. Çağrıyı dinlemez, yaşlıyı yalnız bırakmaz. Ekip Emocanlar."*
