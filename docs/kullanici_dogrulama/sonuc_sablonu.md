# Ön Saha Görüşmeleri ve İlk Gerçek Ses Testi Bulguları

> Tüm kayıtlar katılımcı ad-soyadı olmadan anonim kodlarla (`G01–G05`: 65+ yaş kullanıcılar, `Y01–Y03`: yetişkin yakınlar) tutulmuştur. Ses testi metriklerinin JSON kaynağı: [eval/sonuc/gercek_test.json](../../eval/sonuc/gercek_test.json).

---

## 1. Katılımcı Özeti (5 Yaşlı + 3 Yakın)

| Kod | Grup | Yaş Aralığı | İl | Cihaz | Şüpheli Arama Deneyimi |
|---|---|---|---|---|---|
| `G01` | Yaşlı | 65–69 | Ankara | Samsung Galaxy A14 | Evet (sahte banka görevlisi — SMS kodu istemiş, kayıp yok) |
| `G02` | Yaşlı | 70–74 | Çorum | Xiaomi Redmi 12 | Evet (sahte polis — evdeki altınları istemiş, kayıp yok) |
| `G03` | Yaşlı | 75–79 | Yozgat | Samsung Galaxy A05 | Hayır |
| `G04` | Yaşlı | 70–74 | Trabzon | Samsung Galaxy A14 | Evet (sahte savcı — para transferi, maddi kayıp yaşanmış) |
| `G05` | Yaşlı | 80–84 | Ankara | Xiaomi Redmi 12 | Evet (sahte operatör görevlisi — kimlik numarası istemiş) |
| `Y01` | Yakın | 40–44 | Ankara | — | Yakını sahte banka araması yaşamış |
| `Y02` | Yakın | 45–49 | Çorum | — | Yakını sahte polis araması yaşamış |
| `Y03` | Yakın | 20–24 | Ankara | — | Hayır |

---

## 2. Görüşme Bulguları (Katılımcı Bazında)

| Kod | Çağrı sonrası anlatır mı? | 45 sn / 4 dk eşikleri | Yakına haber | Kim kurar / kim öder? | Öne Çıkan Geri Bildirim ve Alıntı |
|---|---|---|---|---|---|
| `G01` | Evet (konuşmak yazmaktan kolay) | 45 sn uygun / 4 dk belki görür | Evet (kızı) | Yakını kurar / Operatör (50 TL) | Her aramadan sonra sorarsa bıkar — *"Yazmakla uğraşamam, konuşurum."* |
| `G02` | Belki (önce oğlunu aramak ister) | 45 sn kısa / 4 dk ekranı göremez | Evet (oğlu) | Yakını kurar / Operatör | *"Telefon kulağımdayken ekrana bakmam ki."* (sesli/titreşimli uyarı ihtiyacı) |
| `G03` | Hayır (telefona konuşmak yabancı geliyor) | 45 sn uzun / 4 dk ekranı göremez | Evet (eşi) | Yakını kurar / Yakını | Sorunun hangi uygulamadan geldiği net anlaşılmalı — *"Bunu soran kim, onu anlamadım."* |
| `G04` | Belki (utandığı için çekinebilir) | 45 sn uygun / 4 dk belki görür | Belki | Yakını kurar / Banka (30 TL) | Mağduriyet sonrası çekinme — *"Utandım, kimseye diyemedim."* |
| `G05` | Evet (tek büyük düğme kolay geldi) | 45 sn uygun / 4 dk ekranı göremez | Evet (torunu) | Yakını kurar / Ücretsiz olmalı | Ses düzeyi yüksek olmalı — *"Düğme büyük, onu bulurum."* |
| `Y01` | — | — | Evet | Yakını kurar / Yakını (75 TL) | Düşük yanlış alarm şart — *"Olaydan sonra değil, o anda bilmek isterim."* |
| `Y02` | — | — | Evet | Yakını kurar / Operatör (50 TL) | Şeffaf izin açıklaması — *"İzinleri neden istediğini açıkça yazsın."* |
| `Y03` | — | — | Evet | Yakını kurar / Operatör (40 TL) | Uzaktan kurulum beklentisi — *"Yanında değilim, uzaktan kurabilsem iyi olur."* |

---

## 3. Temel Varsayımların Doğrulama Durumu ve Ürüne Etkisi

| Varsayım | Durum | Kanıt ve Ürüne Yansıması |
|---|---|---|
| **Uygulamayı yaşlı değil yakını kurar** | **Doğrulandı (8/8)** | Tüm katılımcılar kurulumu yakının yapacağını belirtti; kurulum ve izin şeffaflığı Aile ekranında sadeleştirildi. |
| **Yakınlar acil uyarı almak ve makul ücret ödemek ister** | **Doğrulandı (3/3 yakın)** | Yakınların tamamı uyarı istiyor; makul aylık ücret aralığı **40–75 TL** (operatör faturasına ek 49 TL modeliyle uyumlu). |
| **Yaşlılar yakına tek dokunuşla haber vermeyi kabul eder** | **Büyük ölçüde doğrulandı (4/5 evet, 1/5 belki)** | `G04` utanç nedeniyle çekinebileceğini belirtti; bu nedenle Sarı uyarı yalnız yaşlıda kalır, yakın yalnız Kırmızıda aranır. |
| **Yaşlı çağrı sonrası sesli soruya yanıt verir** | **Kısmen doğrulandı (2 evet, 2 belki, 1 hayır)** | Sesli anlatım yazmaya tercih ediliyor; ancak yabancı gelmemesi için soru ekranına net kimlik başlığı ve tekrar okuma eklendi. |
| **4. dakika ekran hatırlatması tek başına görülür** | **Kısmen çürütüldü (3/5 hayır, 2/5 belki)** | Telefon kulaktayken ekran görünmediği için görüşme içi uyarıda titreşim ve çağrı sonrası sesli kontrol katmanı kritik önemde. |

---

## 4. İlk Gerçek Ses Testi Özeti (`seda-v0.2` + `clf4 ONNX fp32`)

Kaynak: [eval/sonuc/gercek_test.json](../../eval/sonuc/gercek_test.json) (`G01` — Samsung Galaxy A14, `G02` — Xiaomi Redmi 12; toplam 4 kayıt: 2 dolandırıcılık, 2 normal).

| Katılımcı | Kayıt | Ortalama WER | Dolandırıcılık Yakalama | Kırmızı Yakalama | Yanlış Alarm | Makro F1 (ASR / Referans) |
|---:|---:|---:|---:|---:|---:|---:|
| **2** | **4** | **%6,82** (`G01`: %8,00 · `G02`: %5,26) | **%100 (2/2)** | **%50 (1/2)** | **%0 (0/2)** | **0,889 / 1,000** |

- **Kayıt detayı:**
  1. `G01_K02_A.wav` (*sahte banka + 6 haneli kod*): WER `%11,11` → `resmi_kimlik_iddiasi` + `sifre_bilgi_talebi` yakalandı → **KIRMIZI**.
  2. `G01_N02_B.wav` (*normal kargo araması*): WER `%0,00` → sinyal yok → **YEŞİL**.
  3. `G02_K07_B.wav` (*çekinerek/yarım ağız resmi yer + gizlilik*): ASR *"resmi"* kelimesini *"resim"* yazdığı için (WER `%11,11`) `gizlilik_telkini` yakalandı → **SARI** (referans metinde **KIRMIZI**; dolandırıcılık yine de kaçırılmadı).
  4. `G02_N01_A.wav` (*normal banka son ödeme hatırlatması*): WER `%0,00` → sinyal yok → **YEŞİL** (yanlış alarm yok).
- **Sonraki adım:** Bu ilk doğrulama küçük bir başlangıç örneklemidir; Ocak–Şubat 2027'de 10 yaşlıdan 120 gerçek ses kaydı alınarak eşik kalibrasyonu genişletilecektir.
