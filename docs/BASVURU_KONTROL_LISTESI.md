# Başvuru Kontrol Listesi

> `python scripts/basvuru_doldur.py` tarafından üretilir; elle düzenlemeyin. Metin kaynağı: [basvuru_metinleri.md](basvuru_metinleri.md). Çıktı: [basvuru-dokumani-dolu.docx](basvuru-dokumani-dolu.docx).

## Karakter sınırları

| Bölüm | Karakter | Sınır | Kalan | [DOLDURULACAK] |
|---|---:|---:|---:|---:|
| Ekip Yapısı ve Yetkinlikler | 1123 | 1200 | 77 | 5 |
| Projenin Kısa Özeti | 859 | 1000 | 141 | 0 |
| Problem, İhtiyaç ve Hedef Kullanıcı | 1718 | 1800 | 82 | 1 |
| Çözüm, Sağladığı Değer ve Özgünlük | 1860 | 2200 | 340 | 1 |
| Ürün Yapısı, Teknik Altyapı ve Uygulanabilirlik | 2234 | 3000 | 766 | 0 |
| Pazar Potansiyeli, Rekabet ve İş Modeli | 1992 | 2400 | 408 | 2 |
| Mevcut Gelişim Durumu, Testler ve Başarı Kriterleri | 1444 | 2000 | 556 | 8 |
| Yol Haritası ve Risk Yönetimi | 1088 | 1500 | 412 | 3 |

Sayım: paragraflar satır sonuyla birleştirilmiş metnin uzunluğu (boşluklar dahil). Başvuru sistemi farklı sayıyorsa kalan paya dikkat edin; jeton/yer tutucu dolunca uzunluk değişir.

## Başvuru bilgileri

- Proje adı: Uyanık: 65+ Yaş İçin Cihaz Üzerinde Çalışan Türkçe Telefon Dolandırıcılığı Koruması
- Tema: Yapay Zeka, Veri Bilimi ve Akıllı Sistemler *(ikinci seçenek: Siber Güvenlik ve Dijital Güven)*
- Odak uygulama alanı: Telekomünikasyon *(Faz 3 operatör argümanı nedeniyle; Finans ve Sigorta da savunulabilir)*
- Proje sahibi / ekip: [DOLDURULACAK: Ad Soyad (Takım Kaptanı), Ad Soyad, Ad Soyad]

## Doldurulacaklar (bölüm bazında)

### Proje Sahibi / Ekip
- [ ] [DOLDURULACAK: Ad Soyad (Takım Kaptanı), Ad Soyad, Ad Soyad]

### Ekip Yapısı ve Yetkinlikler
- [ ] [DOLDURULACAK: Üye 1 — ad-soyad, üniversite/bölüm/sınıf. Görev: yapay zekâ ve veri hattı (sentetik veri, konuşma tanıma, sınıflandırıcı eğitimi ve değerlendirme)]
- [ ] [DOLDURULACAK: Üye 2 — ad-soyad, üniversite/bölüm/sınıf. Görev: Android uygulaması ve 65+ erişilebilir arayüz]
- [ ] [DOLDURULACAK: Üye 3 — ad-soyad, üniversite/bölüm/sınıf. Görev: ürün, kullanıcı araştırması, iş geliştirme ve proje yönetimi]
- [ ] [DOLDURULACAK: ad-soyad, unvan, bölüm, destek kapsamı]
- [ ] [DOLDURULACAK: kişi başı haftalık saat]

### Problem, İhtiyaç ve Hedef Kullanıcı
- [ ] [DOLDURULACAK: kullanıcı görüşmelerinden doğrulanmış bulgular, katılımcı sayısı]

### Çözüm, Sağladığı Değer ve Özgünlük
- [ ] [DOLDURULACAK: danışmanla değerlendirilecek]

### Pazar Potansiyeli, Rekabet ve İş Modeli
- [ ] [DOLDURULACAK: pilot ve kanal ortaklığı verisiyle hesaplanacak; dönüşüm oranı uydurulmadı]
- [ ] [DOLDURULACAK: görüşmelerde "makul" bulunan aralık]

### Mevcut Gelişim Durumu, Testler ve Başarı Kriterleri
- [ ] [DOLDURULACAK: katılımcı sayısı, gerçek seste WER, yakalama, yanlış alarm, ana bulgular]
- [ ] [DOLDURULACAK]
- [ ] [DOLDURULACAK]
- [ ] [DOLDURULACAK]
- [ ] [DOLDURULACAK]
- [ ] [DOLDURULACAK]
- [ ] [DOLDURULACAK: eval/cihaz_olcum]
- [ ] [DOLDURULACAK]

### Yol Haritası ve Risk Yönetimi
- [ ] [DOLDURULACAK]
- [ ] [DOLDURULACAK]
- [ ] [DOLDURULACAK]

## Göndermeden önce

- [ ] Tüm `[DOLDURULACAK]` alanları dolduruldu, `python scripts/basvuru_doldur.py` yeniden çalıştırıldı ve sınırlar geçti.
- [ ] [PAZAR_VE_REKABET.md](PAZAR_VE_REKABET.md) içindeki "Doğrulanacaklar" maddeleri resmî kaynaklardan teyit edildi.
- [ ] Gerçek kullanıcı testi yapıldıysa sonuçlar `eval/sonuc/gercek_test.json`'dan alındı (elle sayı yazılmadı).
- [ ] docx Word'de açılıp göz kontrolü yapıldı (yazı tipi, taşma, açılır listeler).
- [ ] PDF'i Word'den alın. Şablonun yazı tipi (Greycliff TR) bu makinede kurulu değildi; repodaki `basvuru-dokumani-dolu.pdf` LibreOffice ile Times New Roman yedeğiyle üretildi, yalnız düzen kontrolü içindir.
- [ ] Repo bağlantısı açık (public) ve README güncel.
- [ ] Akademik danışman metni okudu.
