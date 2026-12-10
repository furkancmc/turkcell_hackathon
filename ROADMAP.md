# Uyanık — Yol Haritası

Bu belge projenin açık işlerini ve sonraki fazlarını listeler. Tamamlanan işler ve ölçüm sonuçları için [README.md](README.md) dosyasına bakın.

## Doğrulama (en yüksek öncelik)
- [ ] **Gerçek ses doğrulaması:** Rızası alınmış 65+ yaş gönüllülerle, telefon kalitesinde kayıt; `eval/asr_test.csv` + `python -m asr.asr_eval --lm`. Protokol: [docs/kullanici_dogrulama/](docs/kullanici_dogrulama/).
- [ ] **Kullanıcı görüşmeleri:** 65+ kullanıcılar ve yakınlarıyla yarı yapılandırılmış görüşmeler (temel varsayım: kullanıcı görüşmeyi kapattıktan sonra uygulamaya anlatır mı?).
- [ ] **Fiziksel cihaz testi:** Çağrı tarama rolü, tam ekran bildirim izni, TTS Türkçe ses paketi, mikrofon, üretici arka plan kısıtları (Xiaomi, Samsung vb.).
- [ ] **Cihaz üzerinde performans ölçümü:** Çıkarım süresi, ASR gerçek zaman faktörü, bellek ([eval/cihaz_olcum/](eval/cihaz_olcum/)).

## Model
- [ ] `sifre_bilgi_talebi` sinyali için hedefli ek örnekler (en zayıf sinyal).
- [ ] Statik, kalibrasyonlu `int8` nicemleme denemesi (dinamik `int8` doğruluğu düşürdüğü için üretimde `fp32` kullanılıyor).
- [ ] Gerçek kayıtlarla eşik yeniden kalibrasyonu (`classifier/common.py` ve Android `Decision.kt` aynı kalmalı).

## Ürün
- [ ] **Faz 2 — Otomatik yakın bildirimi:** Şu an kırmızı uyarıda tek dokunuşla SMS/arama var. Arka planda otomatik bildirim (FCM / BiP) Faz 2'de.
- [ ] Soru eşiği (45 sn) ve görüşme içi eşikleri (4 dk / 6 dk) kullanıcı testleriyle ayarlama.
- [ ] APK boyutunu küçültme: ABI'ye göre bölme (App Bundle), model sıkıştırma / statik nicemleme denemesi.
- [ ] Sahte SMS koruma modülü.
- [ ] **Faz 3 — Operatör entegrasyonu:** Açık rızayla ağ tarafı risk sinyali / canlı uyarı.

## Lisans ve uyum
- [ ] Ticari faz için ASR modelini Apache-2.0 uyumlu bir modele (`seda-v0.1` veya kendi ince ayarlı model) taşıma. `seda-v0.2` CC-BY-SA-4.0 lisanslıdır.
- [ ] Sentetik veri üretiminde kullanılan TTS/LLM hizmetlerinin çıktı kullanım şartlarının gözden geçirilmesi.
- [ ] KVKK aydınlatma metni ve Google Play izin beyanlarının hazırlanması.
