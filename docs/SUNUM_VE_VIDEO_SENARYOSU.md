# Uyanık — Turkcell YTL Sunum Akışı (8 Slayt) ve Demo Video Akışı

> **Hazır Video:** [docs/video/uyanik_demo.mp4](video/uyanik_demo.mp4) (`1920×1080`, H.264, 1 dk) · **Türkçe Altyazı:** [docs/video/uyanik_demo.srt](video/uyanik_demo.srt)

---

## Bölüm A: 8 Slaytlık Jüri Sunum Akışı (5–7 Dakika)

| Slayt | Başlık | Ana Mesaj | Kullanılacak Görsel |
|---|---|---|---|
| **1** | **Kapak: Uyanık** | Yaşlıları telefon dolandırıcılığına karşı koruyan, internetsiz ve cihaz içi 3 katmanlı Türkçe yapay zekâ. | Mobil koruma kalkanı ekranı |
| **2** | **Problem** | Telefon dolandırıcılığı mağdur sayısı üç yılda %82,5 arttı; yalnız yaşayan 65+ bireyler anlık uyarıdan yoksun. Kara listeler geç kalır; Android 10+ canlı çağrı sesini 3. parti uygulamalara kapatır (canlı analiz ancak operatör tarafında, Faz 3); bulut çözümler KVKK & maliyet sorunudur. | Kısa vaka akışı (3 kutu) |
| **3** | **Çözüm: 3 Katmanlı Kalkan** | (1) Görüşme içi 4 dk/6 dk "hatta tutma" koruması, (2) Tek tuş *"Biri Aradı / Şüphelendim"* sesli danışmanı, (3) Yalnız 45+ sn yabancı + güvenli listede olmayan aramalarda çağrı sonrası kontrol. | 5 mobil ekran akışı (`docs/gorseller/cihaz_ve_arayuz/`) |
| **4** | **Cihaz İçi Mimari & Gizlilik** | 0 KB internet, 0 sn ses kaydı (yalnız RAM), `READ_CALL_LOG` ve `AccessibilityService` yok. `seda-v0.2` (sherpa-onnx) + `turkish-small-bert` (ONNX `fp32`, geliştirme CPU'sunda ~3 ms/örnek) + 2 kademeli karar. | Mimari akış diyagramı |
| **5** | **Neden Yapay Zekâ? (BERT vs. Regex)** | Görülmemiş aile testinde (ASR) kural tabanlı regex meşru aramaların **%66,7**'sinde yanlış alarm (%36,5 Kırmızı) üretir; Uyanık BERT bağlamı anlayarak bunu **%6,3**'e (Kırmızı %1,6) indirir. | `eval/grafikler/01_bert_vs_regex.svg` |
| **6** | **Bilimsel Değerlendirme & Dayanıklılık** | 1099 kayıt / 4,58 saat telefon-kanalı ASR (ortalama WER %9,71). Görülmemiş senaryo ve görülmemiş LLM üslubunda 3-tohumlu sonuçlar + farklı üsluplu serbest anlatımda düşen başarım (yakalama **%67,9**, yanlış alarm **%22,7**) + kaçamak (*yarım ağız*) cevap analizi + ONNX `fp32` vs `int8` mühendislik kararı. | `eval/grafikler/02_model_gelisimi.svg`, `03_yarim_agiz.svg`, `05_onnx_fp32_vs_int8.svg` |
| **7** | **Turkcell Entegrasyonu & İş Modeli** | 0 TL/kullanıcı bulut çıkarım maliyeti. Faz 1: Bağımsız MVP → Faz 2: **Turkcell Ailem + BiP** yakın bildirimi + şebeke risk skoru → Faz 3: Açık rızalı VoLTE/IMS operatör-kenarı canlı koruma + B2B2C banka ortaklığı. | 3 fazlı yol haritası |
| **8** | **Canlı Demo & Sıradaki Adım** | Çevrimdışı masaüstü demo (`python -m demo.app`), Samsung Galaxy Tab A8 (**371,7 MB** tepe RSS) ölçümü. Henüz yapılmayanlar açıkça söylenir: 65+ gerçek ses testi, SIM kartlı telefonda canlı çağrı testi ve 20 ailelik pilot. | Canlı `demo.app` ve `SM-X207` ekranı |

---

## Bölüm B: Demo Video Akışı (`docs/video/uyanik_demo.mp4`, 1 dk)

> **Kural:** Konsept/animasyon sahneleri **"Konsept Gösterim"**, telefon arayüzü **"Arayüz Önizlemesi"**, gerçek sesli model analizi **"Gerçek Model • seda-v0.2 + ONNX fp32"** etiketiyle açıkça ayrılır.

### 0:00 – 0:09 | Problem *(Konsept Gösterim)*
- Modern telefon arayüzüyle gelen bilinmeyen arama ve `"Arayan savcı olduğunu söylüyor. Kimseye söyleme diyor."`

### 0:09 – 0:18 | 3 Katmanlı Koruma *(Arayüz Önizlemesi)*
- 4 dk görüşme içi hatırlatma ve çağrı sonrası sesli kontrol ekranı (`Ses Kaydedilmez`, `İnternet İzni Yok`).

### 0:18 – 0:43 | Canlı Sesli Örnek Senaryo *(Gerçek Model — `seda-v0.2` + `ONNX fp32`)*
- Tıklama olmadan doğrudan **sesli konuşma örneği** oynatılır: *"Evladım, kendini savcı diye tanıttı. Adın soruşturmaya karışmış, hemen parayı güvenli hesaba aktar, sakın kimseye söyleme dedi."*
- Gerçek `seda-v0.2` yazıya döker → gerçek `clf4 ONNX fp32` **4 dolandırıcılık işaretini** (`Resmi Kimlik`, `Para/Altın`, `Gizlilik`, `Tehdit/Aciliyet`) tespit eder → **KIRMIZI** uyarı ve *"Güvenilir Yakınımı Ara"* ekranı gösterilir.

### 0:43 – 0:53 | Sonuç *(Sentetik test verisi)*
- *"Görülmemiş senaryolarda yakalama %94,2, yanlış alarm %6,3"* (anahtar kelime yönteminde yanlış alarm %66,7).

### 0:53 – 1:00 | Kapanış
- *"Uyanık. Çağrıyı dinlemez, yaşlıyı yalnız bırakmaz. Ekip Emocanlar."*
