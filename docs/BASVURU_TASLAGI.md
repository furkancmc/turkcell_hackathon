# Uyanık — Turkcell "Yarının Teknoloji Liderleri" 2026–2027 Başvuru Taslağı ve Jüri Dosyası

> **Not:** Bu belge, `basvuru-dokumani.docx` resmi şablonuna aktarılmak üzere yarışmanın 5 temel değerlendirme kriterine (*teknik yeterlilik, uygulanabilirlik/ölçeklenebilirlik, özgünlük, sosyal etki, proje/zaman yönetimi*) göre hazırlanmıştır. Tüm metrikler [eval/sonuc/](../eval/sonuc/) JSON kayıtlarından gelir; tablolar `python scripts/metrik_tablolari.py` ile üretilir, metindeki sayıların kaynakları [SAYI_DOGRULAMA.md](SAYI_DOGRULAMA.md) dosyasındadır.

---

## 1. Yönetici Özeti

**Uyanık**, 65 yaş ve üzeri bireyleri polis, savcı, banka, telekom ve e-Devlet/SGK kılığındaki telefon dolandırıcılıklarına karşı koruyan, **internetsiz, ses kaydetmeyen ve tamamen cihaz üzerinde çalışan** 3 katmanlı Türkçe yapay zekâ asistanıdır.

- **Tema:** Yapay Zekâ, Veri Bilimi ve Akıllı Sistemler *(ikincil uyum: Siber Güvenlik ve Dijital Güven)*
- **Temel Fark:** Android 10+ işletim sisteminin canlı çağrı sesine 3. parti uygulamaların erişimini kapatmasını erişilebilirlik hileleriyle aşmaya çalışmaz; bunun yerine **çağrı sesine erişmeden, KVKK ilkelerini gözeten ve bulut çıkarım maliyeti olmayan 3 katmanlı koruma** sunar.
- **Teknik Çekirdek:** Akışlı Türkçe ASR (`seda-v0.2`, sherpa-onnx CPU) + çok etiketli Türkçe sinyal sınıflandırıcı (`turkish-small-bert-uncased`, ONNX `fp32`, geliştirme makinesi CPU'sunda ~3 ms/örnek) + iki kademeli karar motoru (`Yeşil / Sarı / Kırmızı`).

---

## 2. Problem ve Sosyal Etki

Türkiye'de telefon dolandırıcılığı (kendini polis/savcı/jandarma/banka güvenlik birimi olarak tanıtma, *"kimliğiniz terör/kara para soruşturmasında kullanıldı"*, *"altınları kapıdaki görevliye teslim edin"*, *"telefona gelen 6 haneli kodu okuyun"*) büyük maddi ve psikolojik zarara yol açar. Mağdurların çoğunluğu yaşlı değildir; **65+ yaş grubuna** odaklanmamızın nedeni birikim, yalnızlık ve çevreden anlık uyarı gelmemesinin bu yaşta riski artırmasıdır ([kaynaklar](PAZAR_VE_REKABET.md)).

Mevcut çözümlerin 3 yapısal boşluğu vardır:
1. **Numara kara listeleri geç kalır:** Dolandırıcılar tek kullanımlık veya taklit (spoofed) numaralarla arar; numara kara listeye girmeden kurban zarar görür.
2. **Çağrı dinleyen uygulamalar sürdürülemez:** Android 10+ çağrı içi ses akışını 3. parti uygulamalara kapatır; erişilebilirlik suistimali Google Play'den kaldırılır ve KVKK/haberleşmenin gizliliği açısından ağır hukuki risk taşır.
3. **Bulut tabanlı ses/LLM servisleri uygun değildir:** Yaşlıların ev içi/kişisel konuşmalarını buluta göndermek gizlilik sorunu doğurur, internet kesildiğinde çalışmaz ve ölçeklendikçe operatör/kullanıcı başına yüksek API maliyeti yaratır.

**Uyanık'ın sosyal etkisi:**
- Yaşlı bireyin **özerkliğini zedelemeden** (telefonunu kısıtlamadan veya gizlice dinlemeden) panik anında sakinleştirici, yüksek kontrastlı ve sesli yönlendirme sunar.
- Yalnız yüksek riskli (**Kırmızı**) durumlarda yaşlıya yakınını tek dokunuşla arama ya da hazır mesajla haber verme imkânı sunarak aile içi gereksiz alarm yorgunluğunu önler (otomatik arka plan bildirimi Faz 2'de).

---

## 3. Özgünlük — 3 Katmanlı "Çağrı Dinlemeden Koruma" Mimarisi

Uyanık, kullanıcıyı her aramada rahatsız etmeyen ve gerçek dolandırıcılık psikolojisine (*"hattı kapatma"*, *"kimseye söyleme"*) doğrudan karşılık veren **3 katmanlı** bir koruma sunar:

| Katman | Tetikleme Koşulu | Ne Yapar? | Çözdüğü Gerçek Hayat Sorunu |
|---|---|---|---|
| **Katman 1: Görüşme İçi "Hatta Tutma" Koruması** | Rehber dışı gelen arama **4 dk**'yı geçerse (sesi dinlemeden) | Ekranda sakin hatırlatma bildirimi (*"Polis/savcı para veya şifre istemez"*); **6 dk**'da *"Yakınına haber ver"* eylemli bildirim (hazır SMS'i kullanıcı gönderir) | Dolandırıcının telefonu kapatmadan yaşlıyı ATM/bankaya yürütmesi |
| **Katman 2: Tek Tuş "Biri Aradı / Şüphelendim" Danışmanı** | Kullanıcı ana ekrandaki büyük tuşa istediği an basar | 10 sn sesli anlatım → cihaz üzerinde 6 dolandırıcılık sinyali analizi → Yeşil/Sarı/Kırmızı + tek tuşla yakını arama | Zorlama olmadan, şüphe anında güvenilir sesli yardımcı |
| **Katman 3: Akıllı Çağrı Sonrası Kontrol** | Yalnızca **gelen + rehber dışı + güvenli listede olmayan + ≥45 sn** (30/45/60 sn ayarlanabilir) çağrı bitince | Sesli soru sorar; *"Tanıdığımdı, Bir Daha Sorma"* butonu numarayı Keystore HMAC-SHA256 özetiyle yerel beyaz listeye ekler | Kargo/yanlış numara gibi kısa aramalarda kullanıcıyı hiç yormadan nadir uzun yabancı aramaları yakalama |

### İki Kademeli Karar Kuralı
- **6 Sinyal:** `resmi_kimlik_iddiasi` *(güçlü)*, `para_altin_talebi` *(güçlü)*, `tehdit_aciliyet` *(güçlü)*, `sifre_bilgi_talebi` *(güçlü)*, `gizlilik_telkini` *(destekleyici)*, `kurye_teslim` *(destekleyici)*.
- **YEŞİL:** Sinyal yok → sakin onay.
- **SARI:** En az 1 sinyal (Kırmızı koşulu sağlanmadan) → yalnız kullanıcıya hatırlatma (yakını telaşlandırmaz).
- **KIRMIZI:** `≥2 güçlü sinyal` **VEYA** `(1 güçlü sinyal + gizlilik_telkini)` → tam ekran kırmızı uyarı + sesli yönlendirme + **"HEMEN ARA: <YAKIN>"** ve **"YAKINIMA MESAJ GÖNDER"** düğmeleri (tek dokunuşla arama / hazır SMS; otomatik arka plan bildirimi Faz 2'de).

---

## 4. Teknik Yeterlilik ve Bilimsel Değerlendirme

### 4.1. Veri Seti ve Sızıntısız Bölme Tasarımı
- **Ana veri seti:** 1099 sentetik kayıt (646 dolandırıcı, 453 zor normal), 12 senaryo (6 dolandırıcılık + 6 karşıt normal aile), 14 şehir ağzı, 60–85 yaş profili, 5 duygu tonu ve *"yarım ağız / kaçamak cevap"* parametresi.
- **Katı genelleme bölmeleri (sıfır veri sızıntısı):**
  - `train` (718) / `val` (132)
  - **`test` (167):** Eğitimde **hiç görülmemiş** senaryo aileleri (`sahte_yatirim` ve karşıtı `sigorta`) → yeni dolandırıcılık türlerine genelleme ölçümü.
  - **`test_model` (82):** Eğitimde **hiç görülmemiş** üretici LLM (`gemma-4-31b`) → tek model üslubuna aşırı uyum ölçümü.
- **Sentetik telefon kanalı + ASR hattı:** 1099 / 1099 kayıt **0 hata** ile TTS (`edge-tts` + `evren-voxcpm2`) → telefon bant/gürültü kanalı → yerel `seda-v0.2` ASR'dan geçirildi (**4,58 saat** ses, ortalama WER **%9,71**, medyan **%7,14**; 30 sn+ uzun kayıtlarda WER **%6,66**).

### 4.2. Sınıflandırıcı Sonuçları (Gürültülü ASR Metinleri Üzerinde)
- **Anahtar kelime (regex) neden yetmiyor?** Meşru banka/sigorta/kargo görüşmelerinde de *banka, para, kart, şifre sormadı* ifadeleri geçtiği için `keywords.py` ASR metinlerinde normal aramaların `val`'de **%77,8**, `test`'te **%66,7**'sinde yanlış alarm üretir (`test_model`'de %9,7). Aynı kümelerde BERT (`clf4` ONNX `fp32`) yanlış alarm oranı **%0,0–%6,3** aralığındadır (`test`: %6,3, `test_model`: %0,0).
- **ASR-destekli + hedefli çok tohumlu eğitim (`clf4`, 3 seed: `42, 123, 2026`):** Sahte telekom/operatör, sahte e-Devlet/SGK, sahte icra/vergi ve hedefli şifre/kurye + zor normal örnekleri (130 ek eğitim kaydı, sabit `val`/`test`/`test_model` dokunulmadan) ile:
  - `test` (görülmemiş aile, ASR): Dolandırıcı recall **%94,9 ± 0,5**, Kırmızı recall **%85,7 ± 1,0**, Makro F1 **0,778 ± 0,032** (`seed=123` ONNX `fp32`: **F1 0,818**, Kırmızı FA **%1,6**).
  - `test_model` (`gemma`, ASR): Dolandırıcı recall **%96,1 ± 1,6**, Kırmızı recall **%82,9 ± 2,3**, Yanlış alarm **%1,1 ± 1,5** (`seed=123`: **%0,0**), Makro F1 **0,714 ± 0,009**, `kurye_teslim` recall **%82**.
  - `test_yeni` (telekom / e-Devlet / icra holdout, n=12, temiz metin): 7/7 yakalama, 0/5 yanlış alarm, F1 **0,875**. Küme çok küçüktür.
- **Zorlayıcı test: serbest anlatım (n=50, sentetik yazılı metin):** Eğitim verisinden farklı üslupta yazılmış anlatımlarda yakalama **%67,9**'a düşer, yanlış alarm **%22,7**'ye çıkar (regex: **%82,1** ve **%63,6**). Ayrıca *"Bankadan aradılar, şifre sormadılar"* gibi çok kısa cümlelerde model yanlışlıkla Kırmızı verebilir. Bu, gerçek ses verisiyle yapılacak kalibrasyonun ilk hedefidir ([serbest_anlatim.json](../eval/sonuc/serbest_anlatim.json)).
- **Kaçamak ("yarım ağız") cevap dayanıklılığı (`clf4` ONNX `fp32`):** Yaşlı kullanıcı açık cevap verdiğinde `test` ASR dolandırıcı recall **%97,5** (Kırmızı **%92,1**, F1 **0,845**); dolandırıcının telkiniyle bilgi saklamaya çalıştığında (*yarım ağız*) dahi `test` ASR'de **%83,3** (F1 **0,714**), `test_model` ASR'de **%90,9** (FA **%0,0**, F1 **0,565** vs regex **0,377**) yakalama sağlanır.

### 4.3. Cihaz İçi Optimizasyon Kararı (ONNX `fp32` vs. Dinamik `int8`)
Test verisinde dinamik `int8` MatMul nicemlemesi (79,8 MB) yalnızca 38,4 MB yer kazandırırken (embedding tablosu 65,5 MB sabit kaldığı için) `clf4`'te `test` temiz makro F1'ini **12,9 puan** (`0,802 → 0,673`), Kırmızı recall'u **15,5 puan** (`0,833 → 0,679`) düşürdü. **`fp32` ONNX (`model.onnx`, 118,2 MB)** PyTorch'a göre **0,0000 logit farkıyla** çalıştığı için üretimde `fp32` tercih edildi. Geliştirme makinesi CPU'sunda süre 8,9 ms / batch(3) (~3,0 ms/örnek) ölçüldü ([clf4_onnx_olcum.json](../eval/sonuc/clf4_onnx_olcum.json)); fiziksel Samsung Galaxy Tab A8 (`SM-X207`, ARM64) tablette ise `ModelSlot` (LRU=1) ile tepe bellek **371,7 MB** RSS düzeyinde doğrulandı ([eval/cihaz_olcum/](../eval/cihaz_olcum/)).

<!-- METRIK:onnx_kiyas -->
| Biçim | Boyut | CPU süresi (batch=3) | Maks. logit farkı (PyTorch'a göre) | `test` temiz / ASR F1 | `test` temiz KırmRec | `test_model` ASR DolRec |
|---|---:|---:|---:|---:|---:|---:|
| ONNX `fp32` (`model.onnx`) | 118,2 MB | 8,9 ms (3,0 ms/örnek) | 0,0000 | 0,802 / 0,818 | 0,833 | 0,961 |
| ONNX `int8` (`model.int8.onnx`) | 79,8 MB | 6,3 ms (2,1 ms/örnek) | 0,5105 | 0,673 / 0,739 | 0,679 | 0,882 |
<!-- /METRIK -->

### 4.4. Gizlilik ve Güvenlik (Privacy-by-Design)
- Android manifestinde `INTERNET`, `READ_CALL_LOG`, `ACCESSIBILITY_SERVICE` izinleri **bilerek yoktur**.
- Mikrofon sesi yalnızca bellekte (`FloatArray` / RAM) akışlı işlenir, diske asla yazılmaz.
- Numaralar, dışarı aktarılamayan Android Keystore anahtarıyla HMAC-SHA256 özeti olarak tutulur; ham numara saklanmaz.

---

## 5. Uygulanabilirlik, Ölçeklenebilirlik ve Turkcell Yatırım / İş Modeli

### 5.1. Birim Ekonomi (Neden Ölçeklenebilir?)
- **Çıkarım maliyeti = 0 TL / kullanıcı / ay:** ASR ve BERT tamamen kullanıcının telefonunda koşar. 1 milyon aktif yaşlı kullanıcıya çıkıldığında bulut GPU/LLM maliyeti sıfırdır; Faz 2'de yalnızca nadir Kırmızı uyarılarda düşük maliyetli push bildirim (BiP / FCM) iletilecektir.

### 5.2. Turkcell Ekosistem Entegrasyonu (3 Fazlı Büyüme)
1. **Faz 1 — Bağımsız Çevrimdışı Uygulama (Mevcut MVP):** Tüm Android 10+ cihazlarda çalışan ücretsiz/freemium 3 katmanlı koruma.
2. **Faz 2 — Turkcell Ailem & BiP Entegrasyonu (B2C + Abonelik Katma Değeri):**
   - Kırmızı uyarılar ve 6 dk uzun yabancı çağrı bildirimleri **BiP** üzerinden ailenin belirlediği 1–3 yakına anında iletilir.
   - Turkcell operatör düzeyindeki **spam / ilk kez arayan numara risk skoru**, Katman 3 tetikleyicisini besleyerek yalnız gerçekten riskli aramalarda devreye girer.
   - Gelir modeli: *[Turkcell Ailem](https://www.turkcell.com.tr/turkcellailem/)* gruplarına önerilecek katma değerli servis (entegrasyon önerisidir, görüşme yapılmamıştır) (aylık küçük ek paket veya sadakat/churn azaltıcı fark yaratan özellik) + bankalar/sigorta şirketleriyle B2B2C ortaklık (*dolandırıcılık tazmin/itibar kaybı önleme*).
3. **Faz 3 — Açık Rızalı Operatör-Kenarı (VoLTE / IMS Edge) Gerçek Zamanlı Koruma:**
   - Android 3. parti uygulamalarının teknik sınırını aşan stratejik sıçrama: kullanıcının ve vasisinin açık rızasıyla aynı Türkçe `seda + Small-BERT` motoru Turkcell ağ kenarında (edge) çalışarak dolandırıcı hattı kapatmadan canlı uyarı üretebilir.

---

## 6. Proje ve Zaman Yönetimi (15 Ocak 2027 → Mayıs 2027 Final)

| Dönem | Hedef ve Çıktılar | Durum |
|---|---|---|
| **Aralık 2026** | Sentetik veri & 4,58 saat telefon-kanalı ASR hattı, `clf4` çok tohumlu ONNX `fp32` model, canlı demo, Android V4.1 (çağrı + SMS + URL + Akademi + Aile, 149 birim testi), Samsung Galaxy Tab A8 (**371,7 MB** tepe RSS) cihaz ölçümü, kullanıcı doğrulama kiti (görüşme rehberi, onam formu, ses testi protokolü) | **Tamamlandı** |
| **Ocak – Şubat 2027** | SIM kartlı fiziksel telefonlarda (Samsung, Xiaomi, Pixel) canlı hücresel çağrı testi ve 10 yaşlıdan 120 gerçek ses örneğiyle saha raporu | **Sırada** |
| **Şubat – Nisan 2027** | Gerçek seslerle model ince ayarı ve boyut küçültme (R8 APK **255,2 MB**, AAB **193,8 MB**), 20 aileyle 4 haftalık saha pilotu ve Faz 2 BiP/push yakın bildirimi | **Planlandı** |
| **Mayıs – Eylül 2027** | Mayıs final sahne demosu, operatör iş birliği teknik dosyası, Apache-2.0 konuşma modeline geçiş ve Google Play kapalı testi | **Hedef** |

---

## 7. Jüri Soru-Cevap Kalkanı (En Sert 10 Soru ve Hazır Cevaplar)

1. **"Neden telefon görüşmesini canlı dinlemiyorsunuz?"**
   - *Cevap:* Android 10+ canlı çağrı sesine 3. parti uygulamaların erişimini kapatır (işletim sistemine gömülü özellikler bu kısıtın dışındadır); erişilebilirlik hileleri Play Store politikaları ve KVKK açısından sürdürülemez. Uyanık bugün bu sınırlar içinde çalışır (3 katmanlı koruma); canlı çağrı analizi ise ancak Faz 3'te operatör entegrasyonuyla, açık rızayla, ağ tarafında aynı modelle mümkün olur.
2. **"Dolandırıcı telefonu kapatmadan yaşlıyı bankaya götürüyor, çağrı sonrası geç kalmaz mı?"**
   - *Cevap:* Tam bu yüzden **Katman 1 (Görüşme İçi 4 dk / 6 dk Koruma)** var. Sesi dinlemeden, rehber dışı görüşme 4 dk'yı geçince sakin hatırlatma, 6 dk'yı geçince ekranda *"Yakınına haber ver"* düğmeli bildirim çıkıyor; yaşlı tek dokunuşla hazır mesajı gönderiyor. Otomatik arka plan bildirimi (BiP/FCM) Faz 2'de.
3. **"Her aramadan sonra soru çıkarsa yaşlı uygulamayı silmez mi?"**
   - *Cevap:* Her aramada çıkmaz. Yalnızca **gelen + rehber dışı + güvenli listeye eklenmemiş + ≥45 sn** süren nadir aramalarda çıkar; tek dokunuşla *"Tanıdığımdı, bir daha sorma"* deyince o numaranın hash'i bir daha sorulmaz.
4. **"Bunun için BERT'e ne gerek var, basit anahtar kelime (regex) yetmez mi?"**
   - *Cevap:* Ölçtük: görülmemiş aile testinde (`test`, ASR) regex (`keywords.py`) normal aramaların **%66,7**'sinde yanlış alarm (%36,5 Kırmızı) verirken BERT yanlış alarm oranı **%6,3** (Kırmızı %1,6). Çünkü meşru banka aramalarında da *"şifre sormadılar, kart şubede"* gibi kelimeler geçiyor; bağlamı yalnız BERT anlıyor.
5. **"Dolandırıcı 'kimseye söyleme' dediyse yaşlı uygulamaya da saklamaz mı?"**
   - *Cevap:* Bunu veri tasarımında `yarim_agiz` (kaçamak cevap) parametresiyle özellikle modelledik ve ayrı dilim olarak ölçtük. Yaşlı bilgi saklamaya çalışsa bile BERT (ASR) görülmemiş ailelerde **%83,3**, görülmemiş modelde **%90,9** dolandırıcılığı yakalıyor; ancak bu dilimde Kırmızı recall düşüyor (%66,7 / %57,1). Bu, gerçek kullanıcı testinde özellikle izleyeceğimiz zayıf nokta.
6. **"Veriniz sentetik, gerçek yaşlı sesinde çökmez mi?"**
   - *Cevap:* Başarımın düşmesini bekliyoruz ve gerçek yaşlı sesiyle henüz test yapmadık. Metinler LLM, sesler TTS üretimi, telefon kanalı simülasyondur; yalnız konuşma tanıma çıktısı gerçektir (ortalama WER %9,71). Kendi zorlayıcı testimizde, farklı üslupta yazılmış 50 anlatımda yakalama **%67,9**'a indi. Bu yüzden Ocak–Şubat 2027'de 10 yaşlıdan 120 gerçek ses kaydı alıp eşikleri yeniden kalibre edeceğiz; protokol, onam formu ve değerlendirme betiği hazır.
7. **"Neden `int8` değil `fp32` ONNX kullandınız?"**
   - *Cevap:* Ölçerek karar verdik. Dinamik `int8` yalnızca 38,4 MB yer kazandırırken `test` (temiz) makro F1'ini 12,9 puan, Kırmızı recall'u 15,5 puan düşürdü. `fp32` PyTorch ile aynı çıktıyı veriyor (logit farkı 0,0000).
8. **"`seda-v0.2` CC-BY-SA-4.0 lisanslı; ticari ürün/yatırım modelinde sorun olmaz mı?"**
   - *Cevap:* Farkındayız. MVP'de atıf ve aynı lisans şartına uyuyoruz; ticari faza geçerken Apache-2.0 lisanslı `seda-v0.1` veya kendi izinli Türkçe veri setimizle eğiteceğimiz ticari lisanslı Zipformer modeline geçeceğiz.
9. **"Yaşlı kullanıcı bu ekranları gerçekten kullanabilir mi?"**
   - *Cevap:* Gerçek 65+ kullanıcıyla henüz denemedik; Ocak–Şubat testinde ölçeceğiz. Arayüzü bu yaş grubuna göre tasarladık: ana mesajlarda büyük yazı, yüksek kontrast, geniş düğmeler, TalkBack desteği, her adımda sesli okuma (TTS), teknik jargonun aile kurulum ekranına gizlenmesi ve Kırmızı ekranda tek baskın eylem (**"HEMEN ARA"**).
10. **"Turkcell bu projeye neden yatırım yapsın?"**
    - *Cevap:* Sıfır bulut çıkarım maliyetiyle milyonlarca aboneye ölçeklenebilir, ağdaki sahte numara engelini ailenin gördüğü bir güven hizmetiyle tamamlar; ayrıca bankalarla B2B2C dolandırıcılık önleme ortaklığına açıktır.
