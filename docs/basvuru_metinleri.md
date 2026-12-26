<!--
Başvuru formunun (docs/basvuru-dokumani.docx) yanıt alanlarına girecek metinlerin TEK kaynağı.
`python scripts/basvuru_doldur.py` bu dosyayı okur, jetonları çözer, karakter sınırlarını denetler ve
docs/basvuru-dokumani-dolu.docx dosyasını üretir.

Jetonlar (sayıları elle yazmayın; hepsi eval/sonuc/*.json'dan gelir, bkz. scripts/metrik_tablolari.py KILIT_YOLLAR):
  {{y1:ad}}   -> yüzde, 1 basamak      (0.0635 -> %6,3)
  {{y0:ad}}   -> yüzde, 0 basamak
  {{o3:ad}}   -> ondalık, 3 basamak    (0.8182 -> 0,818)
  {{o2:ad}}   -> ondalık, 2 basamak
  {{o1:ad}}   -> ondalık, 1 basamak    (118.2 -> 118,2)
  {{ms:ad}}   -> çok tohumlu yüzde ort ± std (ad_ort / ad_std)  -> %94,9 ± 0,5
Bölüm başlıkları (## anahtar) scripts/basvuru_doldur.py içindeki BOLUMLER ile eşleşmelidir.
Boş satır = yeni paragraf. "- " ile başlayan satır = madde.
-->

## proje_adi
Uyanık: Yaşlılar İçin Çağrıyı Dinlemeyen Dolandırıcılık Koruması

## proje_sahibi
Emocanlar: Furkan Camcıoğlu (Takım Kaptanı), Cemal Yasa, Özkan Şimşek

## ekip
Emocanlar, Gazi Üniversitesi Yönetim Bilişim Sistemleri 3. sınıfta okuyan üç kişilik bir ekiptir. Bölümümüz yazılım ile işletmeyi birlikte öğrettiği için ürünü hem teknik hem ticari yönüyle geliştiriyoruz.

- Furkan Camcıoğlu (Takım Kaptanı): Türkçe veri hattı, konuşma tanıma ve BERT modelinin eğitimi, bilimsel ölçüm ve proje yönetimi.
- Cemal Yasa: Android V4.1 uygulaması, çağrı/SMS/bağlantı koruması, cihaz içi güvenlik ve otomatik testler.
- Özkan Şimşek: 65+ yaş erişilebilir arayüz tasarımı, kullanıcı görüşmeleri, pazar araştırması ve iş geliştirme.

Yetkinlikler: Python, PyTorch, ONNX Runtime, sherpa-onnx, Türkçe doğal dil işleme, Kotlin/Jetpack Compose ve GitHub Actions CI (149 otomatik birim testi). Çalışan masaüstü demo ve Android uygulamasını bu altyapıyla kurduk; kodlamada yapay zekâ asistanlarından da yararlandık, mimari ve deneyleri ekip yürüttü.

Zaman ve destek: Kişi başı haftada 6 saat (toplam 18 saat) ayırıyor, haftalık hedeflerle ilerliyoruz. Resmî akademik danışman atamamız henüz yok; bölüm hocalarımızdan görüş alıyor, KVKK hukuku, saha araştırması ve operatör satışı eksiklerimizi program mentorluğuyla kapatmayı hedefliyoruz.

## kisa_ozet
Telefon dolandırıcıları kendini polis, savcı veya bankacı olarak tanıtıp "kimseye söyleme" diyerek yaşlıyı yalnız bırakıyor. Numara engelleme sistemleri sıradan yerli hattan arayan dolandırıcıyı durduramıyor.

Uyanık, 65+ bireyleri bu anda koruyan internetsiz bir Android uygulamasıdır. Çağrıyı dinlemez: yabancı görüşme uzayınca uyarır, bitince "Sizden para ya da bilgi istedi mi?" diye sesli sorar. Yaşlı olanı kendi sesiyle anlatır; telefondaki Türkçe yapay zekâ 6 dolandırıcılık işaretini arar ve Yeşil, Sarı ya da Kırmızı sonuç verir. Kırmızıda yakın tek dokunuşla aranır veya hazır SMS gönderilir. Ses kaydedilmez, internet izni yoktur.

Aşama: Masaüstü demo ve Android uygulaması (Samsung Galaxy Tab A8'de doğrulandı) çalışıyor. Görülmemiş sentetik senaryolarda dolandırıcılıkların %94,2'si, ilk gerçek ses testinde (4 kayıt) 2 dolandırıcılığın tamamı sıfır yanlış alarmla yakalandı.

Temel fayda: Yaşlı, parasını vermeden önce durur ve güvendiği yakınına ulaşır.

## problem
Problem: Arayan kişi "Adınız terör soruşturmasına karıştı, altınları görevliye verin, kimseye söylemeyin" der. Yaşlı paniğe kapılır, telefonu kapatamaz ve kimseye danışamadan birikimini kaybeder.

Kanıt: Emniyet Genel Müdürlüğü verisine göre 2020-2023 arasında 63.021 kişi telefonla dolandırıldı; yıllık mağdur sayısı 11.048'den 20.166'ya çıkarak %82,5 arttı. Mağdurların 5.844'ü 65+, 2023'te 4.664'ü 52+ yaştaydı (Çalışkan, 2025, Adli Bilimler ve Suç Araştırmaları Dergisi). Türkiye'de 65+ nüfus beş yılda %20,5 artışla 9,58 milyona ulaştı ve %62,1'i çocuklarıyla aynı evde yaşamıyor (TÜİK, 2025). Çalışkan (2025), ileri yaşta birikim, yalnızlık ve anlık uyarı eksikliğinin riski büyüttüğünü, mağdurların utançtan olayı gizlediğini belirtir.

Saha doğrulaması: 5 yaşlı (65-84) ve 3 yakınla yaptığımız ön görüşmelerde 4 yaşlı şüpheli arama yaşadığını, para kaybeden katılımcı ise utandığı için kimseye söyleyemediğini aktardı.

Kullanıcı ve müşteri: Kullanıcı akıllı telefonlu 65+ bireydir; müşteri ise anne babasını korumak isteyen yetişkin çocuktur (görüşmelerde 8/8 katılımcı kurulumu yakının yapacağını doğruladı). Satış kanalı operatördür.

Bugünkü çözümlerin eksiği:
- Operatör ağ engeli yurt dışı numara taklidini keser; gerçek yerli hattan arayanı kesemez.
- Numara kara listeleri ilk kez arayan numarayı tanımaz; banka doğrulaması yalnız kendi aramasını doğrular.
- Google Pixel görüşme içi tespiti Türkiye'de ve Türkçede sunulmaz.
Hiçbiri yaşlıya tam o anda Türkçe olarak "Bu bir tuzak olabilir, önce yakınını ara" demez.

## cozum
Uyanık, dolandırıcının yalnız bıraktığı yaşlının yanına güvenilir bir ses koyar ve üç katmanda çalışır:

- Görüşme sürerken (Katman 1): Rehber dışı konuşma 4 dakikayı geçince titreşimli "Polis, savcı, banka para istemez" uyarısı çıkar; 6. dakikada yakına hazır mesaj bildirimi gelir.
- Şüphe duyunca (Katman 2): Yaşlı ana ekrandaki büyük "Sesli Anlat" düğmesine basıp olanı 10 saniyede anlatır.
- Görüşme bitince (Katman 3): Yalnız 45 saniyeyi geçen rehber dışı aramalardan sonra uygulama sesli soru sorar. "Tanıdığımdı, bir daha sorma" seçilen numara tekrar sorulmaz.

Cihaz içi yapay zekâ anlatımda 6 işaret arar: resmî kimlik iddiası, para/altın talebi, şifre/bilgi isteme, tehdit/aciliyet, gizlilik telkini ve kurye teslimi. İşaret yoksa Yeşil, tek işaret varsa yalnız yaşlıyı uyaran Sarı, en az iki güçlü işaret ya da bir güçlü işaretle gizlilik telkini varsa Kırmızı verir. Kırmızıda tam ekran sesli uyarıyla "Güvenilir Yakınımı Ara" ve "Hazır Mesaj Gönder" açılır; yakın yalnız Kırmızıda devreye girdiği için alarm yorgunluğu oluşmaz ve yaşlının özerkliği korunur. Şüpheli SMS ve bağlantılar da uygulama içinde sıfır izinle denetlenir.

Somut fayda: "Kimseye söyleme" baskısı para el değiştirmeden önce kırılır; operatörün ağdaki sahte numara engeli, cihaz içi içerik kalkanıyla tamamlanır.

Üç özgün yönümüz:
- Çağrıyı dinlemeden koruma: Android 10+ görüşme sesini 3. parti uygulamalara kapatır; biz yaşlının kendi anlatımını işleyerek bu kısıtı KVKK ve gizlilik avantajına çevirdik.
- Tamamı telefonda çalışan Türkçe yapay zekâ: İnternet gerekmez, ses dışarı çıkmaz, bulut maliyeti sıfırdır.
- Kelimeyi değil bağlamı anlama: "Bankadan aradılar, şifre sormadılar" cümlesinde kelime arayan yöntem alarm verirken Uyanık vermez; görülmemiş senaryo testinde yanlış alarm %66,7'den %6,3'e indi.

Taklit bariyeri ve fikrî mülkiyet: 14 yöre ağzı, 60-85 yaş üslubu ve çekinerek ("yarım ağız") anlatımlarla telefon kanalında eğitilmiş Türkçe veri/model hattımız ile yaşlıya özel akışımız taklidi zorlaştırır. Çağrı sesine erişmeden görüşme bilgisi ile kullanıcı anlatımını birleştiren risk yöntemi için patent ön araştırması yapılacaktır.

## teknik
Girdi–İşlem–Çıktı:
- Girdi: Çağrının süresi, yönü, rehber/güvenli liste durumu (ses değil); yaşlının çağrı sonrası sesli anlatımı; isteğe bağlı şüpheli SMS veya bağlantı metni.
- İşlem: (1) Akışlı Türkçe konuşma tanıma (seda-v0.2 Zipformer, sherpa-onnx, CPU) anlatımı bellekte yazıya döker. (2) Çok etiketli Türkçe BERT sınıflandırıcımız (turkish-small-bert-uncased ince ayarı, ONNX fp32, 118,2 MB) 6 dolandırıcılık işaretini puanlar. (3) Açıklanabilir iki kademeli kural motoru Yeşil/Sarı/Kırmızı kararı üretir.
- Çıktı: Yüksek kontrastlı (WCAG AAA) renkli ve sesli uyarı, tespit edilen işaretler, tek dokunuşla yakını arama/hazır SMS ve ilgili mini güvenlik dersi önerisi.

Mühendislik kararları ve teknoloji: Android 10+, Kotlin, Jetpack Compose, ONNX Runtime 1.22 (16 KB sayfa uyumlu); veri ve eğitimde Python/PyTorch; dış API yoktur. Veri hattında 3 üretici LLM ile 1.099 sentetik anlatım ve 4,58 saat telefon kalitesinde ses üretilmiş, sızıntısız görülmemiş senaryo (test) ve görülmemiş üretici (test_model) bölmeleriyle doğrulanmıştır. Dinamik int8 nicemleme yalnız 38,4 MB yer kazandırırken F1 skorunu 12,9 puan düşürdüğü için doğruluk kaybı olmayan fp32 (~3,0 ms/örnek masaüstü CPU) seçilmiştir. ModelSlot (LRU=1) ve 60 sn hareketsizlik boşaltması sayesinde konuşma ve sınıflandırma modelleri aynı anda RAM'de tutulmaz; Samsung Galaxy Tab A8 (ARM64, ~2,5 GB RAM) üzerinde tepe bellek ~372 MB (371,7 MB RSS) ölçülmüştür.

İnsan kontrolü: Model karar vermez, uyarır; aramayı ve SMS'i kullanıcı başlatır. Boş veya anlaşılmayan ses "güvenli" sayılmaz, tekrar sorulur (VoiceInputGuard). Yanlış alarm "Tanıdığımdı" ile kapatılır.

Güvenlik ve KVKK:
- Manifestte INTERNET, READ_CALL_LOG, READ_SMS, SEND_SMS ve ACCESSIBILITY_SERVICE izni yoktur (ManifestSecurityTest ile denetlenir).
- Ses yalnız RAM'de işlenir, diske yazılmaz.
- Yakın bilgisi Android Keystore AES-256-GCM ile şifrelenir; numaralar HMAC-SHA256 özetiyle tutulur ve tek dokunuşla silinebilir.

Ölçeklenebilirlik ve riskler: Çıkarım telefonda yapıldığı için abone arttıkça bulut sunucu maliyeti sıfırdır; Faz 3'te aynı model açık rızayla operatör VoLTE/IMS ağ kenarına uyarlanabilir. Risk önlemlerimiz: (1) Gerçek yaşlı sesinde lehçe farkı → 120 kayıtlık geniş ses testiyle yeniden kalibrasyon; (2) Paket boyutu (R8 Release APK 255,2 MB, Google Play AAB 193,8 MB, CI Debug APK 287,8 MB) → ABI bölme ve statik nicemleme; (3) SIM kartlı telefon OEM kısıtları → Samsung/Xiaomi/Pixel canlı çağrı testi; (4) seda-v0.2 CC-BY-SA lisansı → ticari sürümde Apache-2.0 modele geçiş.

Açık kaynak depo: https://github.com/furkancmc/turkcell_hackathon

## pazar
Hedef sektör telekomünikasyon ve bireysel dijital güvenlik, ilk pazar Türkiye'dir. Kullanıcı 65+ birey, karar verip ödeyen çoğunlukla yetişkin çocuğu, ana dağıtım ve faturalama ortağı operatördür.

Pazar büyüklüğü:
- TAM: Türkiye'deki 9,58 milyon 65+ birey (TÜİK, 2025).
- SAM: 65-74 yaşta (%62,9), internet (%53,2) ve Android (~%76,8, StatCounter Ekim 2026) kullanan yaklaşık 2,5 milyon kişi (75+ dahil edilmediği için muhafazakâr alt sınır).
- SOM: İlk yıl SAM'in %1'i, yani 25.000 ücretli aile abonesi.

Rakipler ve konumlanma:
- Operatör ağ engelleri (Turkcell CLI sahte numara engelleme) numara taklidini ağda keser; Uyanık yerli hattan geçen konuşmanın içeriğindeki tuzağı yakalar. İkisi doğrudan birbirini tamamlar.
- Truecaller bilinen spam numarayı işaretler; Uyanık ilk kez arayan numarada da çalışır.
- Google Pixel Scam Detection ve Japonya'daki Sharp yaşlı telefonu belirli cihaz ve ülkelerle sınırlıdır, Türkçe desteklemez; Uyanık tüm Android 10+ cihazları hedefler ve Türkçedir.
- Banka arama doğrulaması yalnız kendi çağrısını doğrular; sahte polis/savcı tuzağında devreye girmez.
Araştırmamızda Türkiye'de yaşlıya özel, Türkçe ve cihaz içinde çalışan benzer bir ürüne rastlamadık.

İş ve gelir modeli: Temel koruma ücretsizdir. Aile Paketi (çoklu yakın, uzaktan kurulum desteği, Faz 2 BiP/anlık yakın bildirimi ve aylık özet) operatör faturasına eklenen aylık abonelik olarak sunulur. Çalışma fiyatımız 49 TL/ay'dır; Turkcell Dijital Güvenlik Plus (55 TL/ay) referans alınmış, ön görüşmelerde yakınların makul bulduğu 40-75 TL/ay aralığıyla doğrulanmıştır. 25.000 abonede yıllık brüt gelir yaklaşık 14,7 milyon TL'dir (operatör payı düşülmeden). İkinci gelir kanalı, müşterisini yüksek tutarlı havale/kredi dolandırıcılığından korumak isteyen banka ve sigorta şirketlerine kurumsal lisanstır.

Maliyet ve pazara giriş: Yapay zekâ telefonda çalıştığı için kullanıcı başına bulut çıkarım maliyeti 0 TL'dir; ana maliyetler geliştirme, cihaz testi, hukuk ve tanıtımdır. İlk müşterilere 20 ailelik pilot, belediye yaşlı merkezlerinde yüz yüze kurulum günleri ve operatör kanallarında yetişkin çocuklara yönelik "Annenin telefonuna kur" iletişimiyle ulaşılacaktır. Turkcell için stratejik değer: şebekedeki sahte numara korumasını ailelerin doğrudan dokunduğu görünür bir güven hizmetiyle tamamlamaktır.

## gelisim
Aşama: Doğrulanmış çalışan prototip (MVP — Android V4.1 ve çevrimdışı masaüstü demo).

Tamamlananlar:
- Çok modelli Türkçe veri hattı (1.099 kayıt, 4,58 saat telefon kanalı sesi), eğitilmiş clf4 ONNX fp32 modeli ve %100 çevrimdışı canlı masaüstü demo.
- Android V4.1 uygulaması: 3 katmanlı çağrı koruması, sıfır izinli SMS ve bağlantı kalkanı, AES-256-GCM şifreli Aile modülü ve Uyanık Akademi.

Gerçekleştirilen testler ve ölçülebilir sonuçlar:
- Sentetik sızıntısız testler (ASR çıktısı): Görülmemiş senaryolarda (test, n=167) dolandırıcılık yakalama %94,2, yanlış alarm %6,3 (kelime yönteminde %66,7); görülmemiş üreticide (test_model, n=82) yakalama %96,1, yanlış alarm %0,0; yeni telekom/e-Devlet/icra kümesinde (test_yeni, n=12) %100 yakalama, %0 yanlış alarm; ortalama ASR WER %9,71.
- Otomatik test ve fiziksel cihaz: Android'de 149/149 birim testi, Python'da 29/29 test geçti. Samsung Galaxy Tab A8 (SM-X207, ARM64, Android 14) fiziksel tablette boşta 78,5 MB PSS, modellerle tepe 371,7 MB (~372 MB) RSS bellek ve sıfır çökme doğrulandı.
- İlk gerçek ses testi ve ön görüşmeler: 2 katılımcıdan alınan 4 gerçek kayıtta (Galaxy A14, Redmi 12) ortalama WER %6,82, dolandırıcılık yakalama %100 (2/2; biri Kırmızı, biri "resmi→resim" ASR farkıyla Sarı), yanlış alarm %0 (0/2), makro F1 0,889 (referans metinde 1,000) ölçüldü. 5 yaşlı (65-84) ve 3 yakınla yapılan görüşmelerde yakının kurulum rolü (8/8), 40-75 TL/ay ödeme kabulü ve telefon kulaktayken sesli/titreşimli uyarı ihtiyacı doğrulandı.

Tamamlanmayanlar: Tab A8 Wi-Fi tablet olduğu için SIM kartlı telefonda canlı hücresel çağrı testi, geniş ölçekli 65+ saha pilotu ve Faz 2 otomatik yakın bildirimi (küçük başlangıç örneklemini genel saha başarısı saymıyoruz).

Pilot hedefleri (KPI — 10 yaşlı/120 ses kaydı ve 20 aile/4 hafta pilot): Gerçek seste yakalama ≥%85, yanlış alarm ≤%10, çağrı sonrası soruya yanıt ≥%60, sonuç süresi ≤5 sn, yardımsız kullanım ≥%80, 4. hafta devam ≥%70.

## yol_haritasi
İş paketleri ve kilometre taşları:
- Ocak-Şubat 2027 (Çağrı ve Ses Testi): SIM kartlı üç telefonda (Samsung, Xiaomi, Pixel) canlı çağrı tarama testi (Cemal); onamlı 10 yaşlıdan 120 ses kaydı (Özkan, Furkan). Çıktı: saha raporu.
- Şubat-Mart 2027 (İyileştirme ve Küçültme): Gerçek seslerle eşik kalibrasyonu, statik nicemleme/ABI bölmeyle paket küçültme ve Apache-2.0 konuşma modeline geçiş (Furkan); görüşme içi sesli/titreşimli uyarı iyileştirmesi (Özkan).
- Mart-Nisan 2027 (Pilot ve Faz 2): 20 aileyle 4 haftalık pilot, yanıt oranı ve 49 TL/ay fiyat ölçümü (Özkan); açık rızalı Faz 2 yakın bildirimi (Cemal).
- Mayıs 2027 (Final): Canlı telefon demosu, pilot sonuçları ve Turkcell entegrasyon dosyası (tüm ekip).
- Haziran-Eylül 2027 (Pazara Çıkış): Google Play kapalı testi, operatör ek paketi pilotu ve belediye yaşlı merkezlerinde kurulum günleri.

Dönem sonu hedefi: Gerçek kullanıcılarla ve SIM kartlı telefonlarda doğrulanmış, kapalı teste hazır ürün (THS 6-7).

Riskler ve önlemler:
- Kullanıcı soruya yanıt vermezse → görüşme içi titreşimli uyarı ve tek tuş danışman öne çıkarılır.
- Gerçek yaşlı sesinde başarı düşerse → 120 kayıtla ince ayar ve eşik kalibrasyonu yapılır.
- Üretici kısıtları → 3 markada pil/bildirim rehberi kuruluma eklenir.
- Zaman/bütçe/yasal → haftalık takip ve mevcut cihazlar kullanılır; pilot öncesi KVKK metni uzmana inceletilir; operatör süreci uzarsa Play Store ve belediyelerle ilerlenir.
