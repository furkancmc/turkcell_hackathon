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
Uyanık: 65+ Yaş İçin Cihaz Üzerinde Çalışan Türkçe Telefon Dolandırıcılığı Koruması

## proje_sahibi
[DOLDURULACAK: Ad Soyad (Takım Kaptanı), Ad Soyad, Ad Soyad]

## ekip
- [DOLDURULACAK: Üye 1 — ad-soyad, üniversite/bölüm/sınıf. Görev: yapay zekâ ve veri hattı (sentetik veri, konuşma tanıma, sınıflandırıcı eğitimi ve değerlendirme)]
- [DOLDURULACAK: Üye 2 — ad-soyad, üniversite/bölüm/sınıf. Görev: Android uygulaması ve 65+ erişilebilir arayüz]
- [DOLDURULACAK: Üye 3 — ad-soyad, üniversite/bölüm/sınıf. Görev: ürün, kullanıcı araştırması, iş geliştirme ve proje yönetimi]

Akademik danışman: [DOLDURULACAK: ad-soyad, unvan, bölüm, destek kapsamı]. Projeye ayrılan süre: [DOLDURULACAK: kişi başı haftalık saat].

Mevcut yetkinlikler: Python (PyTorch, ONNX Runtime, sherpa-onnx), Türkçe doğal dil işleme, ses işleme, Kotlin/Jetpack Compose ve GitHub Actions ile sürekli entegrasyon. Uçtan uca çalışan prototip ve ölçüm altyapısı bu yetkinliklerle kuruldu.

Eksik yetkinlikler: yaşlı kullanıcılarla saha araştırması, KVKK/hukuk danışmanlığı, operatör ve banka tarafında iş geliştirme. Bunları akademik danışman, rızalı kullanıcı görüşmeleri ve program mentorluğuyla kapatmayı hedefliyoruz. Geliştirmede yapay zekâ kodlama asistanından yararlanıldı; tasarım kararlarını ve deneyleri ekip yürüttü.

## kisa_ozet
Uyanık, 65 yaş üstü bireyleri kendini polis, savcı, banka ya da operatör görevlisi olarak tanıtan telefon dolandırıcılarına karşı koruyan bir Android uygulamasıdır. Android canlı çağrı sesini 3. parti uygulamalara kapattığı için Uyanık çağrıyı dinlemez; üç katmanla çalışır: rehber dışı görüşme 4 dakikayı geçince sakin hatırlatma, istenen an "Biri aradı" danışmanı ve uzun yabancı aramadan sonra sesli kontrol sorusu.

Yaşlının sesli anlatımı telefonda Türkçe konuşma tanımayla yazıya dökülür; Türkçe BERT tabanlı sınıflandırıcı 6 dolandırıcılık sinyalini arar ve sonucu Yeşil/Sarı/Kırmızı gösterir. Kırmızıda yakın tek dokunuşla aranır ya da hazır SMS gönderilir. Ses kaydedilmez, uygulamanın internet izni yoktur.

Aşama: çalışan masaüstü demo ve CI'da derlenip test edilen Android prototipi. Metrikler sentetik veride ölçüldü; gerçek kullanıcı testi sırada.

## problem
Problem: Dolandırıcılar kendini polis, savcı, jandarma, banka ya da operatör görevlisi olarak tanıtıp "hesabınız soruşturmada", "altınları kapıdaki görevliye verin", "gelen kodu okuyun" diyerek özellikle yaşlıları hedefliyor. Görüşme çoğu zaman uzun sürer, yaşlı "kimseye söyleme" telkiniyle yalnız bırakılır ve para çoğunlukla aynı gün el değiştirir.

Kanıt: Türkiye'de 65+ nüfus 2025'te 9,58 milyona ulaştı (toplam nüfusun %11,1'i; 5 yılda %20,5 artış, TÜİK İstatistiklerle Yaşlılar 2025). Açılan dolandırıcılık dosyası 2023'te yaklaşık 119,9 bin iken 2024'te yaklaşık 169 bine çıktı (%41 artış, Adalet Bakanlığı Adalet İstatistikleri 2024; tüm dolandırıcılık türleri). EGM tüm abonelere sahte polis/savcı uyarısı gönderdi; 2026'da 20 ilde bu yöntemle çalışan bir şebekede 66 tutuklama yapıldı. Yöntem ve yaş kırılımlı resmî veri bulunamadı. [DOLDURULACAK: kullanıcı görüşmelerinden doğrulanmış bulgular, katılımcı sayısı]

Kullanıcı ve müşteri: Kullanıcı 65+ yaştaki kişidir. Uygulamayı çoğunlukla bir yakın kurar ve ödemeye karar verir; kurumsal müşteri operatör ya da bankadır. Bu varsayım görüşmelerde sınanacak.

Alternatifler ve eksikleri: Numara kara listeleri ve spam uygulamaları yeni ya da taklit numaraları geç yakalar. Bankaların "bu arama bizden" doğrulaması yalnız o bankanın aramasını doğrular. Operatörlerin numara taklidi engellemesi yurt dışı kaynaklı sahte numarayı keser, yerli hatla yapılan aramayı kesmez. Google Pixel'deki görüşme içi dolandırıcılık tespiti Türkiye'de ve Türkçede yok. Çağrıyı dinlemeye çalışan 3. parti uygulamalar Android 10+ kısıtı, mağaza politikaları ve KVKK nedeniyle sürdürülemez.

Kaynak linkleri: github.com/furkancmc/turkcell_hackathon/blob/main/docs/PAZAR_VE_REKABET.md

## cozum
Ne yapar: Uyanık, çağrı sesine erişmeden üç katmanlı koruma sunar.
- Katman 1, görüşme içi: Rehber dışı bir görüşme 4 dakikayı geçince ekranda "Polis, savcı, banka para ya da şifre istemez" hatırlatması; 6 dakikada "Yakınına haber ver" düğmeli bildirim.
- Katman 2, "Biri aradı" danışmanı: Ana ekrandaki büyük düğmeye basan yaşlı, olanı 10 saniye sesli anlatır.
- Katman 3, çağrı sonrası: Yalnız gelen, rehber dışı, güvenli listede olmayan ve 45 saniyeyi geçen aramalardan sonra sesli soru sorulur. "Tanıdığımdı" diyen numara bir daha sorulmaz.

Anlatım telefonda yazıya dökülür ve 6 sinyal aranır: resmî kimlik iddiası, para/altın talebi, şifre/bilgi talebi, tehdit/aciliyet, gizlilik telkini, kurye teslimi. Sinyal yoksa Yeşil, sinyal varsa Sarı (yalnız yaşlıya hatırlatma), en az iki güçlü sinyal ya da bir güçlü sinyal artı gizlilik telkini varsa Kırmızı. Kırmızıda tam ekran sesli uyarı ile "Hemen ara" ve "Yakınıma mesaj gönder" düğmeleri çıkar.

Somut fayda: Yaşlı, parayı vermeden önce güvendiği birine ulaşır. Yakın yalnız Kırmızıda devreye girer, alarm yorgunluğu oluşmaz.

En önemli 3 özgün yön:
- Çağrıyı dinlemeden koruma: Android'in 3. parti kısıtına takılmayan, yaşlının kendi anlatımına dayanan tasarım.
- Tamamen cihaz üzerinde Türkçe yapay zekâ: Ses buluta gitmez, internet gerekmez, kullanıcı başına bulut çıkarım maliyeti yoktur.
- Bağlamı anlayan karar: Meşru banka ve kargo aramalarında anahtar kelime yöntemi normal aramaların {{y1:regex_test_fa}}'inde yanlış alarm verirken modelimizde bu oran {{y1:fp32_test_fa}} (görülmemiş senaryo testi).

Taklit edilmesini zorlaştıranlar: 60–85 yaş, 14 yöre ağzı ve "yarım ağız" (kaçamak) anlatımları içeren Türkçe sentetik veri hattı; telefon kanalı ve konuşma tanıma hatalarıyla eğitilmiş sınıflandırıcı; ölçüme dayalı model seçimi ve yaşlıya özel arayüz akışı. Patent/fikrî mülkiyet: [DOLDURULACAK: danışmanla değerlendirilecek].

## teknik
Akış (girdi–işlem–çıktı):
- Girdi: çağrı durumu (süre, yön, rehberde olup olmadığı; ses değil) ve yaşlının çağrı sonrası sesli anlatımı.
- İşlem: (1) Akışlı Türkçe konuşma tanıma: seda-v0.2 Zipformer, sherpa-onnx, CPU. (2) Çok etiketli sinyal sınıflandırıcı: turkish-small-bert-uncased ince ayarı, ONNX fp32 ({{o1:fp32_mb}} MB). (3) Kural tabanlı, açıklanabilir iki kademeli karar.
- Çıktı: Yeşil/Sarı/Kırmızı ekran, sesli yönlendirme, yakını arama ya da hazır SMS.

Platform: Kotlin, Jetpack Compose (Android 10+), ONNX Runtime Android; Python ile veri ve eğitim hattı; internetsiz masaüstü demo (Python yerel web sunucusu). Dış API entegrasyonu yoktur.

Model ve sonuçlar (sentetik veri, telefon kanalı, konuşma tanıma çıktısı üzerinde): 1099 kayıtlık veri, eğitimde görülmemiş senaryo ailesi (test) ve görülmemiş metin üretici (test_model) bölmeleriyle sızıntısız ayrıldı. Sentetik seslerde konuşma tanıma hata oranı (WER) ortalama {{y1:wer_ort}}. 3 tohumlu sonuçlar, görülmemiş senaryo testinde: dolandırıcı yakalama {{ms:ms_test_dolrec}}, Kırmızı yakalama {{ms:ms_test_kirmrec}}; görülmemiş üreticide yanlış alarm {{ms:ms_tm_fa}}. Yaşlı bilgi saklamaya çalıştığında (yarım ağız) yakalama {{y1:yarim_test_dolrec}}'e düşüyor; zayıf nokta olarak izleniyor. int8 nicemleme {{o1:int8_kazanc_mb}} MB kazandırırken F1'i {{o1:int8_f1_kaybi_puan}} puan düşürdüğü için fp32 seçildi. Geliştirme bilgisayarında çıkarım ~{{o1:fp32_ms_ornek}} ms/örnek; telefon ölçümü sırada.

İnsan kontrolü ve hatalı çıktı: Model karar vermez, öneri sunar; son adımı (arama, SMS) yaşlı atar. Sarı yalnız yaşlıya hatırlatır. Kırmızı kuralı açık ve denetlenebilir. Yanlış alarm "Tanıdığımdı" düğmesiyle kapatılır.

KVKK ve güvenlik: Uygulamanın internet, arama kaydı okuma ve erişilebilirlik izni yoktur. Ses yalnız bellekte işlenir, diske yazılmaz. Numaralar cihaza özel tuzla SHA-256 özeti olarak tutulur. SMS'i kullanıcı kendisi gönderir.

Ölçeklenebilirlik: Çıkarım telefonda yapıldığı için kullanıcı sayısı arttıkça bulut maliyeti artmaz.

Riskler ve önlemler: Gerçek yaşlı sesinde başarı düşebilir (rızalı gerçek ses testi kiti hazır). Debug APK büyük ({{o1:apk_debug_mb}} MB; mimari bölme ve model küçültme planlı). seda-v0.2 CC-BY-SA lisanslı (ticari aşamada Apache-2.0 alternatif).

Kod ve belgeler: github.com/furkancmc/turkcell_hackathon (Apache-2.0; README, metrik kayıtları, CI, mimari).

## pazar
Hedef: Türkiye; 65+ yaş kullanıcı, karar veren ve ödeyen yakın, kurumsal müşteri olarak operatör ve banka.

Pazar büyüklüğü (kaba, varsayımları açık):
- TAM: Türkiye'deki 65+ nüfus, 9,58 milyon (TÜİK 2025).
- SAM: 65–74 yaşta (%62,9), internet kullanan (%53,2; bültenden teyit edilecek) ve Android kullanan (~%76,8, StatCounter Ekim 2026) kişiler, yaklaşık 2,5 milyon. 75+ yaş dahil edilmediği için alt sınırdır.
- SOM: [DOLDURULACAK: pilot ve kanal ortaklığı verisiyle hesaplanacak; dönüşüm oranı uydurulmadı]

Rakipler ve konumlanma:
- Google Pixel dolandırıcılık tespiti: görüşmeyi cihazda analiz eder, ancak yalnız Pixel'de ve Türkiye listede yok.
- Samsung sesli oltalama uyarısı: ilk sürüm yalnız Güney Kore'de.
- Truecaller: Türkiye'de spam numara engeller, içeriğe bakmaz; yapay ses tespiti Türkiye'de yok.
- Banka arama doğrulaması (Garanti BBVA, İş Bankası): yalnız kendi aramasını doğrular.
- Operatör numara taklidi engeli (Turkcell, BTK destekli): taklit numarayı keser, konuşma içeriğine bakmaz.
Uyanık bunların yerine geçmez, eksik katmanı tamamlar: her Android'de, Türkçe, içerik odaklı, buluta ses göndermeyen ve yaşlıya özel. Bu niteliklerde bir tüketici çözümüne rastlamadık.

Gelir modeli:
- Operatör ek hizmeti: Turkcell paketine "yaşlı koruma" eklentisi, faturaya yansır. Faz 3'te ağ tarafında açık rızalı canlı analiz.
- Banka ve sigorta ortaklığı: banka, müşterisine ücretsiz sunar; dolandırıcılık zararını ve itibar riskini azaltır.
- Aile aboneliği: temel koruma ücretsiz; çoklu yakın, bildirim ve aylık özet ücretli.
- Kamu ve belediye sosyal hizmetleri.
Fiyat: [DOLDURULACAK: görüşmelerde "makul" bulunan aralık].

Maliyetler: Çıkarım cihazda olduğu için ana maliyetler geliştirme, destek ve kullanıcı edinme.

İlk müşteriler ve kanal: Turkcell ile pilot; belediye yaşlı hizmetleri ve huzurevleri üzerinden kurulum günleri; yakınlara yönelik "annenin telefonuna kur" iletişimi.

Kaynak linkleri: github.com/furkancmc/turkcell_hackathon/blob/main/docs/PAZAR_VE_REKABET.md

## gelisim
Mevcut aşama (çalışan prototip):
- Sentetik veri ve ses hattı ({{o2:ses_toplam_saat}} saat telefon kanalı sesi), eğitilmiş ve çok tohumlu doğrulanmış sınıflandırıcı, ONNX dönüşümü.
- İnternetsiz masaüstü canlı demo.
- Android uygulaması: 3 katman, Yeşil/Sarı/Kırmızı ekranlar, yakını arama ve hazır SMS. GitHub Actions'ta derleniyor, birim testleri geçiyor, debug APK üretiliyor.
- Metriklerin tek kaynağı JSON kayıtları; belgelerdeki her sayı otomatik denetleniyor.

Tamamlanmayanlar: fiziksel telefonda test ve süre/bellek ölçümü (ölçüm ekranı hazır), otomatik arka plan yakın bildirimi (Faz 2), gerçek kullanıcı testi.

Testler ve sonuçlar (sentetik): görülmemiş senaryo testinde dolandırıcı yakalama {{ms:ms_test_dolrec}}, yanlış alarm {{y1:fp32_test_fa}} (anahtar kelime yöntemi {{y1:regex_test_fa}}). Yeni senaryo holdout'unda (telekom, e-Devlet, icra) dolandırıcı yakalama {{y0:yeni_dolrec}}, yanlış alarm {{y0:yeni_fa}}.

Kullanıcı görüşmeleri ve gerçek ses testi: KVKK onam formu, görüşme rehberi, ses testi protokolü ve değerlendirme betiği hazır. Sonuçlar: [DOLDURULACAK: katılımcı sayısı, gerçek seste WER, yakalama, yanlış alarm, ana bulgular].

KPI ve hedefler:
- Gerçek seste dolandırıcı yakalama: mevcut [DOLDURULACAK], hedef [DOLDURULACAK].
- Normal aramada yanlış alarm: mevcut [DOLDURULACAK], hedef [DOLDURULACAK].
- Çağrı sonrası soruya yanıt verme oranı (temel varsayım): [DOLDURULACAK].
- Telefonda karar süresi ve bellek: [DOLDURULACAK: eval/cihaz_olcum].
- Pilotta yaşlı ve yakın memnuniyeti: [DOLDURULACAK].

## yol_haritasi
İş paketleri ve kilometre taşları:
- İP1, 15 Ocak 2027'ye kadar: rızalı gerçek ses testi ve görüşmeler, fiziksel cihaz ölçümü, danışman onayı. Sorumlu: [DOLDURULACAK]
- İP2, Şubat–Mart 2027: gerçek veriyle ince ayar, APK küçültme, Apache-2.0 lisanslı konuşma tanıma modeline geçiş. Sorumlu: [DOLDURULACAK]
- İP3, Mart–Nisan 2027: 65+ pilot grubuyla kullanılabilirlik testi, otomatik yakın bildirimi (Faz 2). Sorumlu: [DOLDURULACAK]
- İP4, Mayıs 2027 final: canlı demo ve iş modeli sunumu.

Dönem sonu hedefi: pilotla doğrulanmış, Play Store'a hazır sürüm ve operatör pilotu için teknik dosya.

Riskler ve önlemler:
- Gerçek seste başarı düşük çıkabilir → gerçek veriyle ince ayar, karar eşiklerinin yeniden ayarı.
- Yaşlı çağrı sonrası soruya yanıt vermeyebilir → görüşmeyle erken sınama, eşik ve metin uyarlaması.
- Lisans → Apache-2.0 alternatif model.
- APK boyutu ve eski cihaz performansı → mimariye göre bölme, model küçültme, ölçüm ekranı.
- Ekip zamanı → iş paketlerine net sorumlu ve haftalık takip.
- Pazar ve iş birliği → operatör, banka ve belediye kanallarıyla paralel görüşme.
