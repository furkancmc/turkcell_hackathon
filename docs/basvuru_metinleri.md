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
Emocanlar, Gazi Üniversitesi Yönetim Bilişim Sistemleri 3. sınıfta okuyan üç kişilik bir ekiptir. Bölümümüz yazılım ile işletmeyi birlikte öğrettiği için ürünü teknik ve ticari yönüyle ele alıyoruz.

- Furkan Camcıoğlu (Takım Kaptanı): Türkçe veri seti, yapay zekâ modelinin eğitimi ve ölçümü, proje yönetimi.
- Cemal Yasa: Android uygulaması, çağrı koruması, güvenlik ve cihaz testleri.
- Özkan Şimşek: 65+ kullanıcıya uygun arayüz tasarımı, pazar araştırması ve iş geliştirme.

Yetkinlikler: Python, PyTorch, ONNX, Türkçe doğal dil işleme, Kotlin/Jetpack Compose, otomatik test ve arayüz tasarımı. Bunlarla çalışan bir masaüstü demo ve Android prototipi geliştirdik. Kodlamada yapay zekâ asistanlarından da yararlandık.

Zaman: Kişi başı haftada 6 saat, toplam 18 saat. İşleri haftalık hedeflerle takip ediyoruz.

Eksiklerimiz: KVKK hukuku, yaşlılarla saha araştırması ve operatör satış deneyimi. Şu an danışmanımız yok. Bu alanlarda üniversitemizden ve yarışma sürecindeki uzmanlardan destek almayı hedefliyoruz.

## kisa_ozet
Telefon dolandırıcıları kendini polis, savcı veya bankacı olarak tanıtıyor, "kimseye söyleme" diyerek yaşlıyı yalnız bırakıyor. Numara engelleme sistemleri, sıradan bir yerli hattan arayan dolandırıcıyı durduramıyor.

Uyanık, 65 yaş üstü kişileri bu anda koruyan bir Android uygulamasıdır. Çağrıyı dinlemez. Yabancı bir görüşme uzayınca uyarır, görüşme bitince "Sizden para ya da bilgi istedi mi?" diye sorar. Yaşlı olanı kendi sesiyle anlatır; telefondaki Türkçe yapay zekâ dolandırıcılık işaretlerini bulur ve Yeşil, Sarı ya da Kırmızı sonuç verir. Kırmızıda yakınını tek dokunuşla arar.

Ses kaydedilmez, internete hiçbir veri gitmez.

Aşama: Masaüstü demo ve Android prototipi çalışıyor. Sentetik testte görülmemiş senaryolarda dolandırıcılık anlatımlarının %94,2'si yakalandı; ilk küçük gerçek ses testinde (4 kayıt) de 2 dolandırıcılık anlatımı yakalandı, yanlış alarm çıkmadı.

Temel fayda: Yaşlı, parasını vermeden önce durur ve güvendiği birine ulaşır.

## problem
Problem: Arayan kişi "Adınız terör soruşturmasına karıştı, altınları görevliye teslim edin, kimseye söylemeyin" der. Yaşlı korkar, telefonu kapatamaz ve kimseye danışamadan parasını verir.

Kanıt: Emniyet Genel Müdürlüğü verisine göre 2020-2023 arasında 63.021 kişi telefonla dolandırıldı. Yıllık mağdur sayısı 11.048'den 20.166'ya çıkarak %82,5 arttı. Mağdurların 5.844'ü 65 yaş üstüydü; 2023'te 52 yaş üstü 4.664 mağdur vardı (Çalışkan, 2025, Adli Bilimler ve Suç Araştırmaları Dergisi). Bunlar yalnız bildirilen olaylardır.

Neden yaşlılar? Aynı çalışma, ileri yaşta birikimin, yalnızlığın ve çevreden uyarı gelmemesinin riski artırdığını; mağdurların olayı çevresine anlatmadığını belirtiyor. Türkiye'de 65+ nüfus 9,58 milyona ulaştı ve beş yılda %20,5 arttı (TÜİK, 2025).

Kullanıcı: Akıllı telefon kullanan, sık sık yalnız kalan 65+ birey. Örnek: 72 yaşında, tek yaşayan, çocukları başka şehirde olan emekli.

Müşteri: Kullanıcıdan farklıdır. Hizmeti, anne babasını korumak isteyen yetişkin çocuk seçer ve öder; satış kanalı operatördür.

Bugünkü çözümler:
- Operatör engeli, yurt dışından gelen sahte yerli numarayı keser; gerçek yerli hattan arayanı kesemez.
- Numara engelleme uygulamaları yeni numarayı tanımaz.
- Banka doğrulaması yalnız o bankanın aramasını doğrular.
- Google'ın görüşme içi tespiti yalnız Pixel'de çalışır, Türkiye'de sunulmaz.

Hiçbiri yaşlıya tam o anda "Bu bir tuzak olabilir, önce yakınını ara" demez.

## cozum
Uyanık, dolandırıcının yalnız bıraktığı yaşlının yanına güvenilir bir ses koyar. Üç adımda çalışır:

- Görüşme sürerken: Rehberde olmayan biriyle konuşma 4 dakikayı geçince "Polis, savcı, banka para istemez" uyarısı çıkar. 6. dakikada yakınına haber verme düğmesi gelir.
- Şüphe duyunca: Yaşlı büyük "Biri Aradı" düğmesine basar ve olanı 10 saniyede sesli anlatır.
- Görüşme bitince: 45 saniyeden uzun yabancı aramalardan sonra uygulama sesli soru sorar. "Tanıdığımdı" denilen numara bir daha sorulmaz.

Yapay zekâ anlatımda altı işaret arar: resmî kimlik iddiası, para veya altın talebi, şifre isteme, tehdit, gizlilik telkini ve kurye. Sonucu renkle ve sesle, nedeniyle birlikte açıklar. Kırmızıda "Yakınımı ara" ve "Hazır mesaj gönder" düğmeleri açılır. Şüpheli SMS ve bağlantılar da aynı uygulamada kontrol edilir.

Somut fayda: Dolandırıcının kurduğu "kimseye söyleme" baskısı, para verilmeden önce kırılır.

Üç özgün yönümüz:
- Çağrıyı dinlemeden koruma: Android, görüşme sesini diğer uygulamalara kapatır. Biz sesi değil, yaşlının kendi anlatımını kullanarak bu engeli gizlilik avantajına çevirdik.
- Tamamı telefonda çalışan Türkçe yapay zekâ: İnternet gerekmez, ses dışarı çıkmaz.
- Kelimeyi değil anlamı değerlendirme: "Bankadan aradılar, şifre sormadılar" cümlesinde kelime arayan yöntem alarm verir, Uyanık vermez. Testte yanlış alarm %66,7'den %6,3'e indi.

Taklit edilmesini zorlaştıranlar: 14 yöre ağzı, 60-85 yaş konuşması ve çekinerek anlatma örnekleri içeren Türkçe veri setimiz; telefon sesi ve yazıya dökme hatalarıyla eğitilmiş modelimiz; yaşlıya özel soru ve uyarı akışımız.

Fikrî mülkiyet: Çağrı sesine erişmeden, görüşme bilgisi ile kullanıcı anlatımını birleştiren risk değerlendirme yöntemi için patent ön araştırması yapacağız. Veri seti, yazılım ve marka ayrıca korunabilir.

## teknik
Girdi: Çağrının süresi, yönü ve numaranın rehberde olup olmadığı; yaşlının sesli anlatımı; isterse şüpheli mesaj veya bağlantı.

İşlem:
- Türkçe konuşma tanıma (seda-v0.2, sherpa-onnx) anlatımı telefonda yazıya döker.
- Türkçe BERT modelimiz (ONNX, 118 MB) metinde altı dolandırıcılık işaretini arar.
- Açık kurallar rengi belirler: işaret yoksa Yeşil, varsa Sarı; iki güçlü işaret ya da bir güçlü işaretle gizlilik telkini varsa Kırmızı.

Çıktı: Renkli ve sesli sonuç, bulunan işaretler, yapılacak adım, yakını arama ve hazır mesaj.

Kullanıcı akışı: Uyarı veya düğme, sesli anlatım, sonuç, yakına ulaşma. Arayüzde büyük yazı, 48 dp ve üzeri düğmeler, ekran okuyucu desteği ve renge ek metin var.

Teknoloji: Android 10+, Kotlin, Jetpack Compose, ONNX Runtime; eğitim tarafında Python ve PyTorch. Özel sensör veya donanım gerekmez. Dış API yoktur.

Veri: 1.099 sentetik anlatım ve 4,58 saat telefon kalitesinde ses ürettik. Modeli, eğitimde hiç görmediği senaryolarla sınadık.

İnsan kontrolü: Model karar vermez, uyarır. Aramayı ve mesajı her zaman kullanıcı başlatır. Boş veya anlaşılmayan ses "güvenli" sayılmaz, tekrar sorulur. Yanlış alarmda "Tanıdığımdı" düğmesi vardır. Yeşil sonuç kesin güvence olarak sunulmaz.

Güvenlik ve KVKK:
- Uygulamanın internet, arama kaydı, SMS okuma ve erişilebilirlik izni yoktur.
- Ses yalnız bellekte işlenir, diske yazılmaz.
- Yakın bilgisi AES-256 ile şifrelenir; numaralar geri döndürülemeyen özet olarak tutulur.
- Kullanıcı tüm verisini tek yerden silebilir.

Ölçeklenebilirlik: Hesaplama telefonda yapıldığı için kullanıcı arttıkça yapay zekâ sunucu maliyeti artmaz. Sonraki aşamada aynı model, açık rızayla operatör altyapısına uyarlanabilir.

Riskler ve önlemler:
- Gerçek yaşlı sesinde başarı düşebilir: Onamlı ses testi yapıp modeli iyileştireceğiz.
- Düşük bellekli cihazda yavaşlık: Modeller aynı anda bellekte tutulmaz; önceden yükleme ve küçültme yapacağız.
- Uygulama boyutu (sıkıştırılmış APK 255 MB): Cihaz tipine göre ayrı paket ve küçük model kullanacağız.
- Üretici farkları: Samsung, Xiaomi ve Pixel telefonlarda çağrı testi yapacağız.
- Konuşma modelinin lisansı (CC-BY-SA): Ticari sürümde Apache-2.0 lisanslı modele geçeceğiz.

Kod, mimari ve test kayıtları: https://github.com/furkancmc/turkcell_hackathon

## pazar
Hedef sektör telekomünikasyon ve dijital güvenlik, ilk coğrafya Türkiye'dir. Kullanıcı 65+ birey, ödeyen çoğunlukla yetişkin çocuğu, satış ortağı operatördür.

Pazar büyüklüğü:
- TAM: Türkiye'deki 9,58 milyon 65+ kişi (TÜİK, 2025).
- SAM: 65-74 yaşında, internet ve Android kullanan yaklaşık 2,5 milyon kişi. TÜİK yaş ve internet oranları ile StatCounter Android payından hesapladık.
- SOM: İlk yıl hedefimiz SAM'in %1'i, yani 25.000 abone.

Rakipler ve farkımız:
- Operatör engelleri numaranın sahte olup olmadığına bakar; biz anlatılan olaya bakarız. Birbirini tamamlar.
- Truecaller benzeri uygulamalar bilinen numarayı işaretler; biz ilk kez arayan numarada da çalışırız.
- Google Pixel ve Japonya'daki Sharp yaşlı telefonu görüşmeyi inceler; belirli cihaz ve ülkelerle sınırlıdır. Uyanık Android 10+ telefonları hedefler ve Türkçedir.
- Dolaylı rakipler banka doğrulaması ve kamu uyarılarıdır; kişiye o anda özel yönlendirme yapmazlar.
Araştırmamızda yaşlıya özel, Türkçe ve telefonda çalışan benzer bir ürüne rastlamadık.

İş modeli: Temel uyarı ücretsiz kalır. Aile paketi (birden çok yakın, uzaktan kurulum desteği, aylık güvenlik özeti) operatör faturasına eklenen aylık abonelik olur. Çalışma fiyatımız 49 TL; Turkcell Dijital Güvenlik Plus'ın 55 TL'lik fiyatını referans aldık (ön görüşmelerde yakınlar 40-75 TL bandını makul buldu) ve pilotta sınayacağız. 25.000 abonede yıllık brüt gelir yaklaşık 14,7 milyon TL olur; operatör payı bu tutardan düşülür. İkinci gelir kapısı, müşterisini korumak isteyen banka ve sigorta şirketlerine lisanstır.

Temel maliyetler: Geliştirme, cihaz testi, kullanıcı desteği, hukuk ve tanıtım. Yapay zekâ telefonda çalıştığı için kullanım başına bulut ücreti yoktur.

İlk müşteriler: 20 aileyle pilot, ardından belediyelerin yaşlı merkezlerinde kurulum günleri. Yetişkin çocuklara "Annenin telefonuna kur" mesajıyla ulaşacağız.

Dağıtım: Google Play, operatör mağazaları ve dijital kanalları. Turkcell için değer: ağdaki sahte numara korumasını yaşlıya ve ailesine ulaşan görünür bir hizmetle tamamlamak.

## gelisim
Aşama: Çalışan prototip (MVP).

Tamamlananlar:
- Türkçe veri seti, konuşma tanıma hattı ve eğitilmiş yapay zekâ modeli.
- İnternetsiz çalışan masaüstü demo.
- Android uygulaması: çağrı uyarıları, sesli danışman, SMS ve bağlantı kontrolü, güvenilir yakın ve eğitim bölümü.

Test sonuçları (sentetik veri, sesin yazıya dökülmüş hâli, modelin görmediği 167 örnek):
- Dolandırıcılık yakalama: %94,2; yanlış alarm: %6,3 (kelime arayan yöntemde yanlış alarm %66,7, yakalama %97,1).
- Ortalama konuşma tanıma kelime hatası (WER): %9,71.
- Android'de 149 otomatik testin tamamı geçti. Samsung Galaxy Tab A8 tablette en yüksek bellek kullanımı ~372 MB oldu.

İlk gerçek ses testi ve ön görüşmeler (küçük örneklem):
- Ses testi (2 katılımcı, 4 kayıt; Galaxy A14, Redmi 12): ortalama WER %6,82; dolandırıcılık yakalama %100 (2/2; biri Kırmızı, biri "resmi→resim" yazım hatasından Sarı), yanlış alarm %0 (0/2), makro F1 0,889 (referans metinde 1,000).
- Ön görüşmeler (5 yaşlı [65-84 yaş], 3 yakın): tamamı kurulumu yakınının yapacağını belirtti. 4/5 yaşlı şüpheli arama yaşamış; 3/5 telefon kulağındayken 4. dk ekran uyarısını göremeyeceğini söyledi (sesli/titreşimli uyarı ihtiyacı). Yakınların 3/3'ü bildirim istiyor, 40-75 TL/ay bandını makul buluyor ve açık izin bilgisi bekliyor.

Henüz tamamlanmayanlar: SIM kartlı telefonda canlı çağrı testi, genişletilmiş 65+ pilot ve otomatik yakın bildirimi. Küçük başlangıç örneklemini genel saha başarısı olarak sunmuyoruz.

Pilot planı: 10 yaşlıdan 120 ses örneği ve ardından 20 aileyle dört haftalık pilot.

Pilot hedefleri (KPI):
- Gerçek seste yakalama: ≥%85; normal aramada yanlış alarm: ≤%10.
- Çağrı sonrası soruya yanıt: ≥%60; sonuç süresi: ≤5 sn.
- Yardımsız kullanım: ≥%80; 4. hafta devam eden aile: ≥%70.

## yol_haritasi
İş paketleri:
- Ocak-Şubat 2027, gerçek dünya testi: SIM kartlı üç telefonda çağrı denemesi (Cemal), 10 yaşlıyla ses testi ve görüşme (Özkan). Çıktı: ilk saha raporu.
- Şubat-Mart 2027, iyileştirme: Gerçek sonuçlara göre modelin ayarlanması ve küçültülmesi (Furkan), arayüzün sadeleştirilmesi (Özkan).
- Mart-Nisan 2027, pilot: 20 aileyle dört hafta kullanım, fiyat ve memnuniyet ölçümü (Özkan, Cemal).
- Mayıs 2027, final: Canlı demo, pilot sonuçları ve operatör iş birliği dosyası (tüm ekip).
- Haziran-Eylül 2027, pazara çıkış: Google Play kapalı testi, ardından operatör ve belediye kanalı.

Dönem sonu hedefi: Gerçek kullanıcılarla sınanmış, kapalı teste hazır sürüm (THS 6-7).

Riskler ve önlemler:
- Kullanıcı: Yaşlı soruya cevap vermezse görüşme içi uyarı ve yakına ulaşma öne çıkarılır.
- Teknik: Gerçek seste başarı düşerse yeni örnekle eğitim yapılır, eşikler ayarlanır.
- Zaman ve ekip: Haftalık takip yapılır; öncelik çağrı korumasıdır, ek özellikler ertelenir.
- Bütçe: Açık kaynak araçlar ve mevcut cihazlar kullanılır; ödül önce test cihazı ve hukuka ayrılır.
- Yasal: Pilot öncesi KVKK metinleri uzmana inceletilir, onamsız veri alınmaz.
- Pazar: Operatör anlaşması gecikirse Google Play ve belediyelerle ilerlenir.
