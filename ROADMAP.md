# Uyanık — Yol Haritası

Bu belge projenin tamamlanan doğrulama adımlarını ve Mayıs 2027 finaline uzanan açık iş paketlerini özetler. Ayrıntılı ölçüm tabloları için [README.md](README.md) ve [docs/ANDROID_VE_CIHAZ_DOGRULAMA.md](docs/ANDROID_VE_CIHAZ_DOGRULAMA.md) belgelerine bakın.

## Tamamlanan Temel Kilometre Taşları
- [x] **Sentetik veri ve telefon kanalı ASR hattı:** 3 üretici LLM (`deepseek`, `gemma`, `qwen`) ile 1.099 kayıt, 4,58 saat telefon kanalı sesi, sızıntısız `test` (görülmemiş senaryo) ve `test_model` (görülmemiş LLM) bölmeleri.
- [x] **Cihaz içi sınıflandırıcı (`clf4 ONNX fp32`):** Çok tohumlu eğitim, `fp32` vs `int8` nicemleme analizi ve çevrimdışı masaüstü canlı demo.
- [x] **Android V4.1 uygulaması ve modüller:** 3 katmanlı çağrı koruması, sıfır izinli SMS ve URL kalkanı, AES-256-GCM şifreli Aile modülü, Uyanık Akademi ve **149 / 149** birim testi.
- [x] **Fiziksel ARM64 tablet doğrulaması:** Samsung Galaxy Tab A8 (`SM-X207`, Android 14) üzerinde `ModelSlot` (LRU=1) ile ~372 MB tepe RSS bellek ve sıfır çökme doğrulaması ([eval/cihaz_olcum/](eval/cihaz_olcum/)).
- [x] **Kullanıcı doğrulama kiti:** Görüşme rehberi, onam formu, 12 kartlık ses testi protokolü ve değerlendirme betiği ([docs/kullanici_dogrulama/](docs/kullanici_dogrulama/)). Testin kendisi henüz yapılmadı.

## Sıradaki İş Paketleri (Ocak – Eylül 2027)

### 1. Gerçek Dünya Çağrı ve Genişletilmiş Ses Testi (Ocak – Şubat 2027)
- [ ] **SIM kartlı fiziksel telefonlarda canlı çağrı testi:** Samsung, Xiaomi ve Pixel telefonlarda aktif SIM hattıyla `CALL_SCREENING` rolü, 4. dakika görüşme içi uyarısı, tam ekran bildirim izni ve üretici arka plan kısıtlarının doğrulanması.
- [ ] **İlk 65+ gerçek ses testi:** Onamlı 10 yaşlı katılımcıdan 120 ses örneği alınması ve sonucun `eval/sonuc/gercek_test.json` olarak raporlanması.
- [ ] **Kullanıcı görüşmeleri:** Yaşlılar ve yakınlarıyla kurulum, çağrı sonrası soru, bildirim ve fiyat varsayımlarının sınanması.

### 2. Model Küçültme ve Arayüz İyileştirme (Şubat – Mart 2027)
- [ ] Gerçek yaşlı sesleriyle eşik kalibrasyonu ve `"yarım ağız"` / kısa günlük cümlelerde yanlış alarm azaltma (`classifier/common.py` ≡ `Decision.kt`).
- [ ] Statik kalibrasyonlu nicemleme ve ABI bazlı paketlemeyle uygulama boyutunun (R8 APK: 255,2 MB, AAB: 193,8 MB) daha da küçültülmesi.
- [ ] Telefon kulaktayken ekran görülmeyeceği için görüşme içi uyarıya titreşim eklenmesi.

### 3. Saha Pilotu ve Faz 2 Bildirim (Mart – Nisan 2027)
- [ ] **20 aileyle 4 haftalık saha pilotu:** Çağrı sonrası soruya yanıt oranı, memnuniyet ve 49 TL/ay fiyat kabulünün ölçümü.
- [ ] **Otomatik yakın bildirimi (Faz 2):** Mevcut tek dokunuşlu arama/SMS akışına ek olarak açık rızalı BiP / push bildirim entegrasyonu.

### 4. Final ve Pazara Çıkış (Mayıs – Eylül 2027)
- [ ] **Ticari lisans geçişi:** `seda-v0.2` (CC-BY-SA-4.0) yerine ticari dağıtıma uygun Apache-2.0 lisanslı Türkçe konuşma tanıma modeline geçiş ve uzman KVKK metin denetimi.
- [ ] **Mayıs 2027 Final & Kapalı Test:** Pilot sonuçları, operatör iş birliği teknik dosyası (Faz 3 ağ kenarı mimarisi) ve Google Play kapalı testi.
