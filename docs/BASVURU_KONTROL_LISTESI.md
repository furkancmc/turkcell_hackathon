# Başvuru Kontrol Listesi

> `python scripts/basvuru_doldur.py` tarafından üretilir; elle düzenlemeyin. Metin kaynağı: [basvuru_metinleri.md](basvuru_metinleri.md). Çıktı: [basvuru-dokumani-dolu.docx](basvuru-dokumani-dolu.docx).

## Karakter sınırları

| Bölüm | Karakter | Sınır | Kalan | [DOLDURULACAK] |
|---|---:|---:|---:|---:|
| Ekip Yapısı ve Yetkinlikler | 1011 | 1200 | 189 | 0 |
| Projenin Kısa Özeti | 957 | 1000 | 43 | 0 |
| Problem, İhtiyaç ve Hedef Kullanıcı | 1429 | 1800 | 371 | 0 |
| Çözüm, Sağladığı Değer ve Özgünlük | 1797 | 2200 | 403 | 0 |
| Ürün Yapısı, Teknik Altyapı ve Uygulanabilirlik | 2259 | 3000 | 741 | 0 |
| Pazar Potansiyeli, Rekabet ve İş Modeli | 2041 | 2400 | 359 | 0 |
| Mevcut Gelişim Durumu, Testler ve Başarı Kriterleri | 1744 | 2000 | 256 | 0 |
| Yol Haritası ve Risk Yönetimi | 1230 | 1500 | 270 | 0 |

Sayım: paragraflar satır sonuyla birleştirilmiş metnin uzunluğu (boşluklar dahil). Başvuru sistemi farklı sayıyorsa kalan paya dikkat edin; jeton/yer tutucu dolunca uzunluk değişir.

## Başvuru bilgileri

- Proje adı: Uyanık: Yaşlılar İçin Çağrıyı Dinlemeyen Dolandırıcılık Koruması
- Tema: Yapay Zeka, Veri Bilimi ve Akıllı Sistemler *(ikinci seçenek: Siber Güvenlik ve Dijital Güven)*
- Odak uygulama alanı: Telekomünikasyon *(Faz 3 operatör argümanı nedeniyle; Finans ve Sigorta da savunulabilir)*
- Proje sahibi / ekip: Emocanlar: Furkan Camcıoğlu (Takım Kaptanı), Cemal Yasa, Özkan Şimşek

## Doldurulacaklar (bölüm bazında)

## Göndermeden önce

- [ ] Tüm `[DOLDURULACAK]` alanları dolduruldu, `python scripts/basvuru_doldur.py` yeniden çalıştırıldı ve sınırlar geçti.
- [ ] [PAZAR_VE_REKABET.md](PAZAR_VE_REKABET.md) içindeki "Doğrulanacaklar" maddeleri resmî kaynaklardan teyit edildi.
- [ ] Gerçek kullanıcı testi yapıldıysa sonuçlar `eval/sonuc/gercek_test.json`'dan alındı (elle sayı yazılmadı).
- [ ] docx Word'de açılıp göz kontrolü yapıldı (yazı tipi, taşma, açılır listeler).
- [ ] PDF'i Word'den alın. Şablonun yazı tipi (Greycliff TR) bu makinede kurulu değildi; repodaki `basvuru-dokumani-dolu.pdf` LibreOffice ile Times New Roman yedeğiyle üretildi, yalnız düzen kontrolü içindir.
- [ ] Repo bağlantısı açık (public) ve README güncel.
- [ ] Akademik danışman metni okudu.
