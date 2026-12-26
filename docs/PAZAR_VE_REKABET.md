# Pazar ve Rekabet Analizi

> **Kapsam:** Türkiye'de 65+ yaş telefon dolandırıcılığı probleminin boyutu, Android işletim sistemi kısıtları, mevcut çözümlerle karşılaştırma, TAM/SAM/SOM hesabı ve gelir modeli. Tüm rakamlar resmî istatistiklere, hakemli çalışmalara veya ön kullanıcı görüşmelerine dayanır.

---

## 1. Problemin Büyüklüğü

### 1.1. Yaşlı Nüfus ve Yalnızlık Riski (TÜİK, *İstatistiklerle Yaşlılar 2025*)

| Gösterge | Değer | Kaynak |
|---|---|---|
| 65+ nüfus (2025) | **9.583.059** kişi (~9,58 milyon) | TÜİK *İstatistiklerle Yaşlılar 2025*, aktaran: [DHA](https://www.dha.com.tr/gundem/tuik-yasli-nufus-5-yilda-yuzde-20-5-artti-2835048), [Alomaliye](https://www.alomaliye.com/2026/03/12/istatistiklerle-yaslilar-2025-turkiye-nufusunun-yas-yapisi-degisti/) |
| Toplam nüfus içindeki payı | **%11,1** (2020: %9,5) | TÜİK 2025 |
| 5 yıllık artış (2020 → 2025) | **%20,5** | TÜİK 2025 |
| 65–74 yaş grubunun 65+ içindeki payı | **%62,9** | TÜİK 2025 |
| En az bir çocuğuyla aynı adreste yaşayan yaşlı | **%37,9** | TÜİK 2025 |
| 65–74 yaşta internet kullanımı | **~%53,2** | TÜİK Hanehalkı BT Kullanım verisi aktarımları |

**Ürün için anlamı:** Yaşlıların yaklaşık üçte ikisi (%62,1) çocuklarıyla aynı evde yaşamıyor. Dolandırıcının yaşlıyı yalnız yakalayıp *"kimseye söyleme"* baskısı kurduğu an tam olarak bu boşluktur.

### 1.2. Telefon Dolandırıcılığı Mağdur Verisi (EGM & Adalet Bakanlığı)

| Gösterge | Değer | Kaynak |
|---|---|---|
| Bildirilen telefon dolandırıcılığı mağduru (2020–2023) | **63.021** kişi | EGM verisi; [Çalışkan (2025), *Adli Bilimler ve Suç Araştırmaları Dergisi*, 7(1)](https://dergipark.org.tr/tr/pub/absad/issue/91068/1608592) |
| Yıllık telefon dolandırıcılığı mağduru artışı | **11.048 → 20.166 (+%82,5)** | Çalışkan (2025), Tablo 1 |
| 65+ yaş bildirilen mağdur (2020–2023) | **5.844** kişi (2023'te 52+ yaş: **4.664**) | Çalışkan (2025) |
| Genel dolandırıcılık dosyaları (TCK 157–158, tüm türler) | **~119.900** (2023) → **~169.000** (2024, **+%41**) | [Adalet Bakanlığı Adalet İstatistikleri 2024](https://adlisicil.adalet.gov.tr/Resimler/SayfaDokuman/7042025092455Adalet_%C4%B0statistikleri_2024%20T%C3%BCrk%C3%A7e_Ingilizce.pdf) |

- Çalışkan (2025), ileri yaşta birikim varlığının, yalnızlığın ve yakın çevreden anlık uyarı gelmemesinin mağduriyet riskini artırdığını; mağdurların önemli kısmının utanç nedeniyle olayı yakınlarına dahi anlatmadığını vurgular. Ön görüşmelerimizde para kaybı yaşayan katılımcımızın (*"Utandım, kimseye diyemedim"*, `G04`) ifadesi bu bulguyu doğrudan doğrulamıştır.
- **Güncel saha vakaları:** EGM tüm abonelere sahte polis/savcı SMS ve sesli uyarısı göndermiş ([24 Saat](https://www.24saatgazetesi.com/egmden-dolandiricilik-uyarisi-kendilerini-polis-ve-savci-olarak-tanitanlara-dikkat)); Nisan 2026'da 20 ilde kendisini polis, hâkim, savcı ve bankacı olarak tanıtan şebekeye yönelik operasyonda 66 şüpheli tutuklanmıştır ([NTV](https://www.ntv.com.tr/turkiye/20-ilde-telefon-dolandiricilarina-operasyon-66-supheli-tutuklandi-1721629)).

---

## 2. Teknik Zemin: Android 10+ Çağrı Kısıtı ve Fırsat Alanı

Android 10 ve sonrası, canlı telefon görüşmesi sesini **3. parti uygulamalara** kapatır (yalnız üreticinin işletim sistemine gömülü sistem uygulamaları erişebilir). Erişilebilirlik servisi üzerinden ses yakalamaya çalışan uygulamalar hem Google Play politikaları hem KVKK açısından sürdürülemezdir.

Uyanık bu kısıtı iki aşamalı bir mimari avantaja dönüştürür:
- **Bugün (Cihaz İçi 3 Katman):** Çağrıyı dinlemez; görüşme süresi + rehber dışı numara bilgisiyle görüşme sürerken hatırlatma verir, çağrı bitince veya şüphe anında yaşlının **kendi sesli anlatımını** cihaz içinde analiz eder.
- **Sonraki Faz (Operatör Ağ Kenarı):** Açık rızayla aynı Türkçe `seda + Small-BERT` motoru operatör VoLTE/IMS altyapısına taşınarak görüşme içi canlı koruma sağlayabilir.

---

## 3. Rekabet Analizi ve Konumlanma

| Çözüm | Ne yapıyor? | Türkiye / Türkçe durumu | Uyanık'tan temel farkı | Kaynak |
|---|---|---|---|---|
| **Turkcell CLI Sahte Arama Engelleme** (BTK destekli) | Yurt dışından gelip yerli numara taklidi yapan çağrıları ağda keser (Aralık 2025'te ~4 milyon çağrı). | **Var** (GSMA örnek uygulaması). | Numara taklidini ağda keser; gerçek yerli hattan yapılan aramada veya konuşma içeriğinde devreye girmez. **Uyanık bu kalkanı içerik katmanıyla tamamlar.** | [GSMA](https://www.gsma.com/solutions-and-impact/technologies/security/scams/gsma_study/turkcell-tackling-cli-spoofing-scams/), [Chip](https://www.chip.com.tr/haber/turkcellin-sahte-arama-engelleme-modeli-gsma-tarafindan-ornek-uygulama-secildi_178284.html) |
| **Turkcell Dijital Güvenlik Plus** | Kimlik/şifre sızıntısı takibi, kurallı çağrı filtresi ve güvenli internet (55 TL/ay). | **Var.** | Sesli dolandırıcılık anlatımı analizi ve 65+ yaşa özel yakın yönlendirme akışı içermez. Fiyat referansımızdır. | [Turkcell](https://turkcell.com.tr/servisler/turkcell-dijital-guvenlik-plus) |
| **Google Pixel — Scam Detection** | Sistem uygulaması olarak görüşmeyi cihazda analiz eder. | **Türkiye ve Türkçe yok**; yalnız seçili ülkelerde Pixel telefonlarda. | Cihaz ve ülke kısıtlı. Uyanık her Android 10+ cihazda ve Türkçedir. | [Google Destek](https://support.google.com/phoneapp/answer/15654065?hl=en) |
| **Sharp Simple Smartphone 8 / Samsung One UI 8** | Yaşlı telefonu (Japonya) ve Kore odaklı sesli oltalama uyarısı. | **Türkiye ve Türkçe yok** (Japonya / Güney Kore). | İhtiyacın küresel ölçekte doğrulandığını gösterir; Türkiye pazarı boştur. | [Samsung ABD](https://www.samsung.com/us/support/answer/ANS10012991/), [TGRT Haber](https://www.tgrthaber.com/teknoloji/yaslilara-ozel-yapay-zekali-telefon-cikti-fiziksel-tuslu-dolandiricilari-aninda-y-3373967) |
| **Truecaller** | Bilinen spam numara kara listesi (yapay ses tespiti Türkiye'de yok). | Spam engelleme var; Türkçe içerik analizi yok. | İlk kez arayan temiz numarayı yakalayamaz. | [Truecaller](https://truecallercare.freshdesk.com/support/solutions/articles/81000413994-ai-call-scanner-faqs) |
| **Banka Arama Doğrulama** (Garanti BBVA, İş Bankası) | Bankanın kendi çağrı merkezi aramasını mobil uygulamada doğrular. | **Var.** | Yalnız o bankanın gerçek aramasını doğrular; sahte polis/savcı aramasında çalışmaz. | [Webrazzi](https://webrazzi.com/2024/06/10/sizi-arayan-gercekten-garanti-bbva-mi-mobilden-kolayca-kontrol-edin/) |

**Pazar boşluğu:** Yaptığımız taramada Türkiye'de yaşlı kullanıcıya özel tasarlanmış, Türkçe konuşma içeriğindeki dolandırıcılık işaretlerini cihaz içinde (internetsiz) değerlendiren benzer bir ürüne rastlamadık.

---

## 4. Pazar Büyüklüğü (TAM / SAM / SOM)

| Katman | Tanım | Hesaplama / Varsayım | Büyüklük |
|---|---|---|---|
| **TAM** | Türkiye'deki tüm 65+ bireyler | TÜİK 2025 resmî verisi | **9,58 milyon** kişi |
| **SAM** | 65–74 yaş, internet ve Android kullanan kitle (alt sınır) | `9,58M × %62,9 (65–74 payı) × %53,2 (internet) × %76,8 (Android payı, StatCounter Ekim 2026)` | **~2,5 milyon** kişi |
| **SOM** | İlk yıl ulaşılabilir abone hedefi | SAM'in **%1**'i (operatör ek paketi + belediye yaşlı merkezleri kurulum günleri) | **25.000** ücretli abone |

> Not: 75+ yaş grubunda akıllı telefon kullananlar internet oranı muhafazakâr tutularak SAM hesabına dahil edilmemiştir; bu nedenle ~2,5 milyon kişi savunulabilir bir alt sınırdır. Ön görüşmelerde tüm katılımcılar (8/8) uygulamayı yaşlının telefonuna **yetişkin yakınının** kuracağını doğrulamıştır.

---

## 5. İş ve Gelir Modeli

1. **Birincil Model — Operatör Faturasına Ek Aile Paketi (B2B2C, Freemium):**
   - **Ücretsiz katman:** Temel çağrı uyarıları ve cihaz içi tek tuş sesli danışman.
   - **Ücretli Aile Paketi (Çalışma fiyatı: 49 TL/ay):** Çoklu güvenilir yakın, uzaktan kurulum desteği, BiP/push üzerinden anlık yakın bilgilendirmesi (Faz 2) ve aylık güvenlik özeti.
   - **Fiyat doğrulaması:** Turkcell *Dijital Güvenlik Plus* (55 TL/ay) referans alınmıştır; ön görüşmelerimizde yetişkin yakınların makul bulduğu aylık bedel **40–75 TL** aralığındadır.
   - **Gelir projeksiyonu:** İlk yıl 25.000 abonede yıllık brüt gelir **~14,7 milyon TL** (operatör gelir paylaşımı düşülmeden önce). Yapay zekâ telefonda çalıştığı için kullanıcı başına bulut çıkarım maliyeti **0 TL**'dir.
2. **İkincil Model — Banka ve Sigorta Lisanslaması (B2B):**
   - Müşterilerini özellikle yüksek tutarlı kredi/havale dolandırıcılığından korumak isteyen banka ve sigorta şirketlerine SDK / kurumsal lisans.
3. **Dağıtım ve İlk Müşteri Edinimi:**
   - 20 ailelik saha pilotu → belediye yaşlı dayanışma merkezlerinde yüz yüze kurulum günleri → operatör mağaza ve dijital kanallarında yetişkin çocuklara yönelik *"Annenin-babanın telefonuna kur"* kampanyası.
