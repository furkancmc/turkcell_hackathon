# Uyanık — Turkcell YTL Sunum Akışı (8 Slayt) ve 3 Dakikalık Demo Video Senaryosu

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

## Bölüm B: 3 Dakikalık Demo Video Çekim Senaryosu

> **Kural:** Konsept/animasyon sahneleri köşede **"Konsept Gösterim"** etiketiyle, gerçek ekran kayıtları **"Canlı Çevrimdışı Sistem"** etiketiyle açıkça ayrılır.

### 0:00 – 0:35 | Problem & Konsept Açılış *(Konsept Gösterim)*
- **Görüntü:** 75 yaşında bir kullanıcının telefonu bilinmeyen numaradan çalıyor; *"Kendimi savcı olarak tanıtıyorum, kimseye söyleme, hattı kapatma..."*
- **Seslendirme:** *"Her gün yüzlerce yaşlımız telefonda panikle yönlendirilerek birikimini kaybediyor. Peki çağrıyı gizlice dinlemeden, tek bir byte internete göndermeden onları nasıl koruruz?"*

### 0:35 – 1:15 | 3 Katmanlı Koruma Akışı *(Canlı Ekran — `demo.app` Sol Telefon Paneli)*
1. **`Ana` ekranı:** Koruma kalkanı + güvenilir yakın (*Oğlum Ahmet*) + dev *"Biri Aradı / Şüphelendim"* butonu gösterilir.
2. **`4dk` ekranı:** Dolandırıcı hattı kapatmadığında 4. dakikada çıkan sakin hatırlatma şeridi gösterilir (*"ses dinlenmeden"*).
3. **`Tetik` ekranı:** 45+ sn yabancı görüşme bitince çıkan ekran ve *"Tanıdığımdı, Bir Daha Sorma"* beyaz liste seçeneği vurgulanır.

### 1:15 – 2:25 | Canlı Çevrimdışı Yapay Zekâ Demosu *(Canlı Çevrimdışı Sistem — `python -m demo.app`)*
1. **İnternet kapalı (Uçak modu / Wi-Fi kapalı göstergesi)** ekranda gösterilir.
2. **Senaryo 1 — Kaçamak / Yarım Ağız (Kurye + Altın):** Tıklanır veya mikrofondan bizzat okunur:
   - *"yok uşağum bi şey yok da devlet işidir dediler ağız açma dediler az sonra bi arkadaş uğrayacakmış emanetleri poşete koyuverdim"*
   - **Vurgu:** Sağ panelde **Anahtar Kelime (Regex) → YEŞİL (kaçırdı!)**, **Uyanık BERT → KIRMIZI (yakaladı!)**. Solda tam ekran Kırmızı uyarı + **"AHMET'İ HEMEN ARA"** + **"YAKINIMA MESAJ GÖNDER"** düğmesi (tek dokunuşla hazır SMS; otomatik bildirim Faz 2).
3. **Senaryo 2 — Zor Negatif (Gerçek Banka):**
   - *"bankadan aradılar yenilenen maaş kartım şubeye gelmiş şifre falan sormadılar"*
   - **Vurgu:** Regex *"şifre"* kelimesine takılıp yanlış alarm verirken Uyanık BERT olumsuz bağlamı anlayıp **YEŞİL** verir.
4. **Canlı Mikrofon Konuşması:** Ekip üyesi mikrofona *"savcıyım dedi parayı güvenli hesaba aktar kimseye söyleme"* diye konuşur → gerçek `seda-v0.2` yazıya döker → gerçek ONNX model milisaniyeler içinde KIRMIZI karar verir.

### 2:25 – 3:00 | Sonuçlar, Dürüst Sınırlar & Turkcell Vizyonu
- `01_bert_vs_regex.svg` ve `02_model_gelisimi.svg` gösterilir (`clf4` ONNX, ASR: `test` %94,2 / `test_model` %96,1 dolandırıcı yakalama; yanlış alarm %6,3 / %0,0; 0 KB internet).
- **Kapanış:** *"Uyanık bugün cihaz içinde çalışan, yarın Turkcell Ailem ve BiP ile milyonlarca aileye 0 TL bulut maliyetiyle ulaşabilecek bir dijital kalkan."*
