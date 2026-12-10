# Pazar ve Rekabet Analizi

> **Kural:** Bu belgedeki her rakamın yanında kaynak linki vardır. Kaynağı doğrulanamayan veya kaynaklar arasında çelişen her şey açıkça belirtilmiş ya da `[DOLDURULACAK: ...]` olarak bırakılmıştır. Rakamların bir kısmı resmî bültenin kendisinden değil, bülteni aktaran haberlerden alınmıştır; başvurudan önce resmî tablolardan teyit edilmelidir (bkz. [Doğrulanacaklar](#doğrulanacaklar)).
>
> Erişim tarihi: Aralık 2026.

---

## 1. Problemin büyüklüğü

### 1.1 Yaşlı nüfus (TÜİK, İstatistiklerle Yaşlılar 2025)

| Gösterge | Değer | Kaynak |
|---|---|---|
| 65+ nüfus (2025) | **9.583.059** kişi | TÜİK bülteni, aktaran: [DHA](https://www.dha.com.tr/gundem/tuik-yasli-nufus-5-yilda-yuzde-20-5-artti-2835048), [Alomaliye](https://www.alomaliye.com/2026/03/12/istatistiklerle-yaslilar-2025-turkiye-nufusunun-yas-yapisi-degisti/) |
| Toplam nüfus içindeki payı | **%11,1** (2020: %9,5) | aynı |
| 5 yıllık artış (2020→2025) | **%20,5** | aynı |
| 65–74 yaş grubunun payı | **%62,9** | aynı |
| En az bir çocuğuyla aynı adreste yaşayan yaşlı | **%37,9** | aynı |
| 65–74 yaşta internet kullanımı (2025) | **%53,2** ⚠ | aynı; bir haber "%53", bir başkası "yaşlı nüfus" diye aktarıyor, **bültenden teyit edilmeli** |

**Ürün için anlamı:** Yaşlıların yaklaşık üçte ikisi henüz yalnız ya da eşiyle yaşıyor (%37,9'u çocuğuyla birlikte). Dolandırıcının yaşlıyı yalnız yakaladığı ve "kimseye söyleme" dediği senaryonun zemini bu. Uyanık'ın "yakına tek dokunuşla haber" özelliği tam bu boşluğu hedefliyor.

### 1.2 Dolandırıcılık suçu (Adalet Bakanlığı, Adli Sicil ve İstatistik Genel Müdürlüğü)

| Yıl | Açılan dolandırıcılık dosyası | Kaynak |
|---|---|---|
| 2023 | ~119.900 | [Adalet İstatistikleri 2024 (PDF)](https://adlisicil.adalet.gov.tr/Resimler/SayfaDokuman/7042025092455Adalet_%C4%B0statistikleri_2024%20T%C3%BCrk%C3%A7e_Ingilizce.pdf), aktaran: [Habertürk/Haber Hürriyeti](https://www.haberhurriyeti.com/haber/24598262/2024-adalet-istatistikleri-aciklandi-dolandiricilik-ve-bosanma-dosyalarinda-rekor-artis) |
| 2024 | ~169.000 (**+%41**) | aynı |
| 2025 | [DOLDURULACAK: [Adalet İstatistikleri 2025 kitabından](https://adlisicil.adalet.gov.tr/Resimler/SayfaDokuman/202604060901356772025Adalet%C4%B0statistikleriKitab%C4%B1.pdf) teyit edilecek] | Haberlerde 158.454 geçiyor ([Evrensel](https://www.evrensel.net/yazi/99039/zemini-nesnel-dolandiricilik-yuzde-190-artti)), ancak 2024'ten düşük görünmesi kapsam farkı olabilir. |

⚠ **Sınırlılık:** Bu rakamlar **tüm** dolandırıcılık dosyalarıdır (TCK 157–158: internet, ilan, telefon vb.). Yaşa ve yönteme (telefon, sahte polis/savcı) göre kırılım resmî kaynaklarda bulunamadı: [DOLDURULACAK: EGM / Adalet Bakanlığı'ndan "kendini kamu görevlisi olarak tanıtma" ve mağdur yaşı kırılımı; gerekirse bilgi edinme başvurusu (4982 s. Kanun)].

### 1.3 Yöntemin güncelliği (vaka örnekleri, istatistik değil)

- EGM, kendini **polis, savcı veya kamu görevlisi** olarak tanıtıp para ve ziynet eşyası isteyenlere karşı tüm sabit ve GSM abonelerine sesli ve SMS uyarısı gönderdi ([24 Saat](https://www.24saatgazetesi.com/egmden-dolandiricilik-uyarisi-kendilerini-polis-ve-savci-olarak-tanitanlara-dikkat)).
- Nisan 2026, 20 il: çağrı merkezi kurup kendini polis, hâkim, savcı ve banka görevlisi olarak tanıtan şebekede 66 tutuklama; mağdur zararı yaklaşık 50 milyon TL ([NTV](https://www.ntv.com.tr/turkiye/20-ilde-telefon-dolandiricilarina-operasyon-66-supheli-tutuklandi-1721629)).
- Beşiktaş'ta 78 yaşındaki emekliye "sahte savcı" tuzağı, 6 tutuklama ([24 Saat](https://www.24saatgazetesi.com/besiktasta-78-yasindaki-emekliye-15-milyon-liralik-sahte-savci-tuzagi-6-tutuklama)).

Bu örnekler Uyanık'ın sinyal sınıflarıyla (resmî kimlik iddiası, para/altın talebi, gizlilik telkini, kurye teslim) birebir örtüşüyor.

---

## 2. Teknik zemin: Android neye izin veriyor, neye vermiyor?

**Doğru ifade:** Android 10 ve sonrası, canlı çağrı sesini **3. parti uygulamalara** kapatır. İşletim sistemine gömülü özellikler bu kısıtın dışındadır. Google'ın Pixel'deki *Scam Detection* özelliği, görüşmeyi cihaz üzerinde Gemini Nano ile analiz edebilir; çünkü sistem uygulamasıdır ([Google Destek](https://support.google.com/phoneapp/answer/15654065?hl=en)).

Uyanık bu yüzden üç katmanlı tasarlandı:
- **Bugün:** Çağrı sesine erişmeden çalışır. Görüşme süresi ve rehber dışı numara üzerinden görüşme içi uyarı verir, görüşmeden sonra yaşlının kendi anlatımını dinler.
- **Faz 3:** Canlı çağrı analizinin 3. parti bir uygulama için meşru tek yolu **operatör tarafıdır**. Açık rızayla, ağ tarafında, aynı Türkçe model kullanılır. Turkcell bu tür ağ tarafı önlemleri zaten uyguluyor (bkz. 3.3). Uyanık'ın modeli bu altyapıya eklenebilecek bir Türkçe içerik katmanı olarak konumlanır.

---

## 3. Rekabet

| Çözüm | Ne yapıyor? | Türkiye'de var mı? | Uyanık'tan farkı | Kaynak |
|---|---|---|---|---|
| **Google Pixel – Scam Detection** | Görüşme sırasında cihaz üzerinde konuşma kalıplarını analiz edip uyarır. Varsayılan kapalı; açıkken taraflara bip sesi duyurur. | **Hayır.** ABD (Pixel 6+); Avustralya, Kanada, Fransa, Almanya, Hindistan, İrlanda, İtalya, Japonya, Meksika, Singapur, İspanya, BK (Pixel 9+). Liste resmî sayfada. | Yalnız Pixel, Türkiye ve Türkçe yok. Uyanık her Android'de, Türkçe. | [Google Destek](https://support.google.com/phoneapp/answer/15654065?hl=en), [Google Blog](https://blog.google/security/strengthening-android-lead-in-scam-protection/) |
| **Android in-call protections** | Rehber dışı numarayla görüşürken ekran paylaşımı açıkken bankacılık uygulaması açılırsa tam ekran uyarı gösterir. | Pilot: BK, ABD; katılımcı bankalarla sınırlı. Türkiye'de [DOLDURULACAK: doğrulanmadı]. | Yalnız ekran paylaşımı senaryosu. Sahte polis/altın/kurye senaryosunu kapsamaz. | [Google Blog](https://blog.google/security/android-expands-pilot-in-call-scam-protection-financial-apps/) |
| **Samsung – AI Scam Detection / "Voice Phishing Suspected Call Alert"** | One UI 8'de kayıtsız numarayla görüşmede yapay zekâ ile sesli oltalama uyarısı. | İlk sürüm yalnız **Güney Kore**. Google tabanlı sürüm ABD ve seçili ülkelerde. Türkiye yok. | Cihaz ve ülke kısıtlı, Türkçe yok. | [Samsung ABD Destek](https://www.samsung.com/us/support/answer/ANS10012991/), [GSMArena](https://www.gsmarena.com/samsung_adds_voice_phishing_detection_in_the_one_ui_8_phone_app-news-68943.php) |
| **Truecaller – AI Call Scanner** | Görüşmede yapay zekâ ile üretilmiş ses (deepfake) tespiti. | ABD, Avustralya, Kanada, Güney Afrika, Hindistan (beta). **Türkiye listede yok.** Türkiye'de yalnız spam numara engelleme var. | Numara itibarına ve ses sahteliğine bakar, konuşma içeriğine bakmaz. Gerçek insan dolandırıcıyı yakalamaz. | [Truecaller SSS](https://truecallercare.freshdesk.com/support/solutions/articles/81000413994-ai-call-scanner-faqs), [CNN Türk](https://www.cnnturk.com/teknoloji/turkiye-de-600-bin-istenmeyen-numara-var-497159) |
| **Banka arama doğrulama** (Garanti BBVA, İş Bankası) | Bankanın kendi çağrı merkezi aradığında mobil uygulamada "bu arama bizden" bildirimi gösterir. | Var. | Yalnız **o bankanın** gerçek aramasını doğrular; sahte polis/savcı aramasında hiçbir şey göstermez. Uyanık'ı tamamlar, onun yerini tutmaz. | [Webrazzi](https://webrazzi.com/2024/06/10/sizi-arayan-gercekten-garanti-bbva-mi-mobilden-kolayca-kontrol-edin/), [İş Bankası](https://www.isbank.com.tr/blog/telefon-dolandiriciligi-nasil-anlasilir) |
| **Operatör ağ önlemleri** (Turkcell CLI sahteciliği engelleme, BTK destekli, TT ve Vodafone ortak) | Yurt dışından gelip yerli numara gibi görünen çağrıları ağda keser. | Var. Habere göre yalnız Aralık 2025'te Turkcell ağında ~4 milyon sahte çağrı engellendi. GSMA örnek uygulaması. | Numara **taklidini** keser; dolandırıcı yerli bir hatla aradığında ya da konuşma başladıktan sonra devreye girmez. Uyanık içerik katmanıdır, birbirini tamamlarlar. | [GSMA vaka çalışması](https://www.gsma.com/solutions-and-impact/technologies/security/scams/gsma_study/turkcell-tackling-cli-spoofing-scams/), [Chip](https://www.chip.com.tr/haber/turkcellin-sahte-arama-engelleme-modeli-gsma-tarafindan-ornek-uygulama-secildi_178284.html) |
| **Turkcell Telco Anti Fraud** | Bankalara yönelik, operatör verisiyle dolandırıcılık riski sinyali (kurumsal). | Var. | B2B risk puanı. Yaşlıya ulaşan bir arayüz ya da Türkçe konuşma içeriği analizi değil. Faz 3 için doğal entegrasyon noktası. | [Turkcell](https://www.turkcell.com.tr/kurumsal/dijital-is-servisleri/big-data-ve-analitik/turkcell-telco-anti-fraud) |
| **Kamu bilinçlendirme** (EGM sesli/SMS uyarıları, BTK İhbar) | Genel uyarı, ihbar hattı. | Var. | Pasif ve olaydan bağımsız. Uyanık uyarıyı **tam riskli anda** verir. | [24 Saat](https://www.24saatgazetesi.com/egmden-dolandiricilik-uyarisi-kendilerini-polis-ve-savci-olarak-tanitanlara-dikkat) |

**Boşluk:** Türkiye'de, Türkçe konuşma içeriğine bakan, her Android'de çalışan, sesi buluta göndermeyen ve yaşlıya özel bir tüketici çözümü bulunamadı. Bu bir "yokluk" iddiası olduğu için kesin kanıtı yoktur; Google Play'de "dolandırıcı arama" araması ile periyodik kontrol önerilir. [DOLDURULACAK: Play Store taraması tarihi ve sonucu]

---

## 4. Pazar büyüklüğü (TAM / SAM / SOM)

> Aşağıdaki hesap **kaba ve açık varsayımlıdır.** Her çarpan kaynaklı, ancak çarpanlar farklı evrenlerden geliyor (ör. StatCounter web trafiği ölçer, cihaz sahipliği değil). Sonuç bir büyüklük mertebesi verir, kesin rakam değildir.

| Katman | Tanım | Hesap | Sonuç |
|---|---|---|---|
| **TAM** | Türkiye'deki tüm 65+ bireyler | TÜİK 2025 | **~9,58 milyon** kişi |
| **SAM (alt sınır)** | İnternet kullanan, Android telefonlu 65–74 yaş | 9.583.059 × %62,9 (65–74 payı) × %53,2 (internet kullanımı ⚠) × ~%76,8 (Android payı, [StatCounter Ekim 2026](https://gs.statcounter.com/os-market-share/mobile/turkey)) | **~2,5 milyon** kişi |
| **SOM** | İlk 3 yılda ulaşılabilecek | [DOLDURULACAK: kanal (operatör/banka) ortaklığı ve pilot dönüşüm oranı gerçek veriden gelecek] | [DOLDURULACAK] |

Notlar:
- SAM bilinçli olarak 75+ yaşı dışarıda bırakıyor (internet oranı bilinmediği için). Gerçek SAM bundan büyük olabilir.
- Ürünü yaşlının telefonuna çoğunlukla **yakını** kuracak. Ödeme yapan ve karar veren kitle 35–55 yaş yetişkin çocuklar olabilir (görüşme rehberinde sınanacak, bkz. [kullanici_dogrulama/gorusme_rehberi.md](kullanici_dogrulama/gorusme_rehberi.md)).
- SOM için rakam **yazılmadı**: pilot ve görüşme verisi olmadan dönüşüm oranı uydurmak olur.

---

## 5. Gelir modelleri

| Model | Kim öder? | Neden mantıklı? | Risk | Fiyat |
|---|---|---|---|---|
| **A. Operatör ek hizmeti (B2B2C)**: Turkcell paketine "Yaşlı Koruma" eklentisi | Abone ya da yakını, faturaya eklenir | Faturalama ve güven altyapısı hazır; Faz 3 ağ tarafı analiziyle doğal yol | Operatör iş birliği gerekir | [DOLDURULACAK: görüşmelerden] |
| **B. Banka / sigorta ortaklığı** | Banka (müşterisi için ücretsiz) | Dolandırıcılık zararı ve itibar riski bankada; banka arama doğrulamasını tamamlar | Bankalar arası ölçekleme yavaş | [DOLDURULACAK] |
| **C. Aile aboneliği (freemium)** | Yetişkin çocuk | Temel uyarı ücretsiz; yakına bildirim, çoklu yakın ve aylık rapor ücretli | Tüketici uygulamasında edinme maliyeti | [DOLDURULACAK: görüşmelerde "makul" bulunan aralık] |
| **D. Kamu / belediye** | Belediye sosyal hizmetleri, Aile ve Sosyal Hizmetler | Kamu yararı; EGM bilinçlendirme kampanyalarını tamamlar | İhale süreçleri | [DOLDURULACAK] |

**Önerilen sıra:** A (Turkcell ile pilot) → B → C. Model sesi buluta göndermediği için çıkarım maliyeti cihazdadır; marjinal kullanıcı maliyeti dağıtım ve destekten ibarettir. Bu, A ve B için düşük fiyatlı paketleri mümkün kılar.

---

## 6. Doğrulanacaklar

- [ ] TÜİK *İstatistiklerle Yaşlılar 2025* bülteninin resmî linki ve 65–74 internet kullanım oranının (%53,2) hangi evrene ait olduğu. [DOLDURULACAK: data.tuik.gov.tr bülten linki]
- [ ] Adalet İstatistikleri 2023/2024/2025 kitaplarından dolandırıcılık dosya sayıları (tablo numarasıyla).
- [ ] EGM ya da Adalet Bakanlığı'ndan telefon yoluyla ve "kamu görevlisi" taklidiyle işlenen dolandırıcılığın yıllık sayısı ve mağdur yaş dağılımı.
- [ ] 65+ yaşta akıllı telefon sahipliği oranı (TÜİK Hanehalkı BT Kullanım Araştırması yaş tablosu).
- [ ] Google in-call protections ve Samsung Scam Detection'ın Türkiye durumu (başvuru tarihine yakın tekrar kontrol).
- [ ] Turkcell'in "4 milyon sahte çağrı" rakamının Turkcell'in kendi basın bülteninden teyidi.
