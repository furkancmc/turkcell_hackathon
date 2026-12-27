# Başvuru Kontrol Listesi

> `python scripts/basvuru_doldur.py` tarafından üretilir; elle düzenlemeyin. Metin kaynağı: [basvuru_metinleri.md](basvuru_metinleri.md). Çıktı: [basvuru-dokumani-dolu.docx](basvuru-dokumani-dolu.docx).

## Karakter sınırları

| Bölüm | Karakter | Sınır | Kalan | [DOLDURULACAK] |
|---|---:|---:|---:|---:|
| Ekip Yapısı ve Yetkinlikler | 1153 | 1200 | 47 | 0 |
| Projenin Kısa Özeti | 980 | 1000 | 20 | 0 |
| Problem, İhtiyaç ve Hedef Kullanıcı | 1630 | 1800 | 170 | 0 |
| Çözüm, Sağladığı Değer ve Özgünlük | 2156 | 2200 | 44 | 0 |
| Ürün Yapısı, Teknik Altyapı ve Uygulanabilirlik | 2729 | 3000 | 271 | 0 |
| Pazar Potansiyeli, Rekabet ve İş Modeli | 2270 | 2400 | 130 | 0 |
| Mevcut Gelişim Durumu, Testler ve Başarı Kriterleri | 1549 | 2000 | 451 | 0 |
| Yol Haritası ve Risk Yönetimi | 1425 | 1500 | 75 | 0 |

Sayım: paragraflar satır sonuyla birleştirilmiş metnin uzunluğu (boşluklar dahil). Başvuru sistemi farklı sayıyorsa kalan paya dikkat edin; jeton/yer tutucu dolunca uzunluk değişir.

## Başvuru bilgileri

- Proje adı: Uyanık: Yaşlılar İçin Çağrıyı Dinlemeyen Dolandırıcılık Koruması
- Tema: Yapay Zeka, Veri Bilimi ve Akıllı Sistemler *(ikinci seçenek: Siber Güvenlik ve Dijital Güven)*
- Odak uygulama alanı: Telekomünikasyon *(Faz 3 operatör argümanı nedeniyle; Finans ve Sigorta da savunulabilir)*
- Proje sahibi / ekip: Emocanlar: Furkan Camcıoğlu (Takım Kaptanı), Cemal Yasa, Özkan Şimşek

## Doldurulacaklar (bölüm bazında)

## Göndermeden önce

- [x] Tüm yanıt alanları dolduruldu, `python scripts/basvuru_doldur.py` ile karakter sınırları doğrulandı.
- [x] [PAZAR_VE_REKABET.md](PAZAR_VE_REKABET.md) kaynakları ve pazar hesapları güncellendi.
- [x] Fiziksel tablet ölçümleri `eval/cihaz_olcum/samsung_SM-X207.json` altında.
- [ ] 65+ gerçek ses testi ve kullanıcı görüşmeleri ([protokol](kullanici_dogrulama/ses_testi_protokolu.md)): yapıldığında sonuç `eval/sonuc/gercek_test.json` dosyasına yazılır ve metin güncellenir.
- [x] Word (`basvuru-dokumani-dolu.docx`) ve resmi PDF (`basvuru-dokumani-dolu.pdf`) sayfa düzeni kontrol edildi.
- [x] Repo bağlantısı açık (public) ve README güncel.
