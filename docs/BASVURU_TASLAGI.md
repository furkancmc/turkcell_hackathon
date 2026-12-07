# Uyanık — Turkcell "Yarının Teknoloji Liderleri" 2026–2027 Başvuru Taslağı ve Jüri Dosyası

> **Not:** Bu belge, `basvuru-dokumani.docx` resmi şablonuna aktarılmak üzere yarışmanın 5 temel değerlendirme kriterine (*teknik yeterlilik, uygulanabilirlik/ölçeklenebilirlik, özgünlük, sosyal etki, proje/zaman yönetimi*) göre hazırlanmıştır. Tüm metrikler doğrudan [eval/sonuc/](../eval/sonuc/) JSON kayıtlarından alınmıştır.

---

## 1. Yönetici Özeti

**Uyanık**, 65 yaş ve üzeri bireyleri polis, savcı, banka, telekom ve e-Devlet/SGK kılığındaki telefon dolandırıcılıklarına karşı koruyan, **internetsiz, ses kaydetmeyen ve tamamen cihaz üzerinde çalışan** 3 katmanlı Türkçe yapay zekâ asistanıdır.

- **Tema:** Yapay Zekâ, Veri Bilimi ve Akıllı Sistemler *(ikincil uyum: Siber Güvenlik ve Dijital Güven)*
- **Temel Fark:** Android 10+ işletim sisteminin çağrı sesi kaydını yasaklamasını erişilebilirlik hileleriyle aşmaya çalışmaz; bunun yerine **%100 yasal, KVKK uyumlu, sıfır bulut maliyetli 3 katmanlı koruma** sunar.
- **Teknik Çekirdek:** Akışlı Türkçe ASR (`seda-v0.2`, sherpa-onnx CPU) + çok etiketli Türkçe sinyal sınıflandırıcı (`turkish-small-bert-uncased`, ONNX `fp32`, ~2 ms/örnek) + iki kademeli karar motoru (`Yeşil / Sarı / Kırmızı`).

---

## 2. Problem ve Sosyal Etki

Türkiye'de telefon dolandırıcılığı (kendini polis/savcı/jandarma/banka güvenlik birimi olarak tanıtma, *"kimliğiniz terör/kara para soruşturmasında kullanıldı"*, *"altınları kapıdaki görevliye teslim edin"*, *"telefona gelen 6 haneli kodu okuyun"*) özellikle dijital okuryazarlığı sınırlı ve sosyal destek ağı zayıf **65+ yaş grubunda** büyük maddi ve psikolojik yıkıma yol açmaktadır.

Mevcut çözümlerin 3 yapısal boşluğu vardır:
1. **Numara kara listeleri geç kalır:** Dolandırıcılar tek kullanımlık veya taklit (spoofed) numaralarla arar; numara kara listeye girmeden kurban zarar görür.
2. **Çağrı dinleyen uygulamalar sürdürülemez:** Android 10+ çağrı içi ses akışını 3. parti uygulamalara kapatır; erişilebilirlik suistimali Google Play'den kaldırılır ve KVKK/haberleşmenin gizliliği açısından ağır hukuki risk taşır.
3. **Bulut tabanlı ses/LLM servisleri uygun değildir:** Yaşlıların ev içi/kişisel konuşmalarını buluta göndermek gizlilik sorunu doğurur, internet kesildiğinde çalışmaz ve ölçeklendikçe operatör/kullanıcı başına yüksek API maliyeti yaratır.

**Uyanık'ın sosyal etkisi:**
- Yaşlı bireyin **özerkliğini zedelemeden** (telefonunu kısıtlamadan veya gizlice dinlemeden) panik anında sakinleştirici, yüksek kontrastlı (WCAG AAA) ve sesli yönlendirme sunar.
- Yalnız yüksek riskli (**Kırmızı**) durumlarda güvenilir yakına bildirim göndererek aile içi gereksiz alarm yorgunluğunu önler.

---

## 3. Özgünlük — 3 Katmanlı "Çağrı Dinlemeden Koruma" Mimarisi

Uyanık, kullanıcıyı her aramada rahatsız etmeyen ve gerçek dolandırıcılık psikolojisine (*"hattı kapatma"*, *"kimseye söyleme"*) doğrudan karşılık veren **3 katmanlı** bir koruma sunar:

| Katman | Tetikleme Koşulu | Ne Yapar? | Çözdüğü Gerçek Hayat Sorunu |
|---|---|---|---|
| **Katman 1: Görüşme İçi "Hatta Tutma" Koruması** | Rehber dışı gelen arama **4 dk**'yı geçerse (sesi dinlemeden) | Ekranda sakin hatırlatma bildirimi (*"Polis/savcı para veya şifre istemez"*); **6 dk**'da güvenilir yakına sessiz bilgi | Dolandırıcının telefonu kapatmadan yaşlıyı ATM/bankaya yürütmesi |
| **Katman 2: Tek Tuş "Biri Aradı / Şüphelendim" Danışmanı** | Kullanıcı ana ekrandaki büyük tuşa istediği an basar | 10 sn sesli anlatım → 2 sn'de 6 dolandırıcılık sinyali analizi → Yeşil/Sarı/Kırmızı + tek tuşla yakını arama | Zorlama olmadan, şüphe anında güvenilir sesli yardımcı |
| **Katman 3: Akıllı Çağrı Sonrası Kontrol** | Yalnızca **gelen + rehber dışı + güvenli listede olmayan + ≥45 sn** (30/45/60 sn ayarlanabilir) çağrı bitince | Sesli soru sorar; *"Tanıdığımdı, Bir Daha Sorma"* butonu numarayı tuzlu hash ile yerel beyaz listeye ekler | Kargo/yanlış numara gibi kısa aramalarda kullanıcıyı hiç yormadan nadir uzun yabancı aramaları yakalama |

### İki Kademeli Karar Kuralı
- **6 Sinyal:** `resmi_kimlik_iddiasi` *(güçlü)*, `para_altin_talebi` *(güçlü)*, `tehdit_aciliyet` *(güçlü)*, `sifre_bilgi_talebi` *(güçlü)*, `gizlilik_telkini` *(destekleyici)*, `kurye_teslim` *(destekleyici)*.
- **YEŞİL:** Sinyal yok → sakin onay.
- **SARI:** En az 1 sinyal (Kırmızı koşulu sağlanmadan) → yalnız kullanıcıya hatırlatma (yakını telaşlandırmaz).
- **KIRMIZI:** `≥2 güçlü sinyal` **VEYA** `(1 güçlü sinyal + gizlilik_telkini)` → tam ekran kırmızı uyarı + sesli yönlendirme + **"HEMEN ARA: <YAKIN>"** butonu + yakına bildirim.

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
- **Anahtar kelime (regex) neden yetmiyor?** Meşru banka/sigorta/kargo görüşmelerinde de *banka, para, kart, şifre sormadı* ifadeleri geçtiği için `keywords.py` normal aramaların **%66,7–79,6'sında yanlış alarm** (%36,5–42,6 Kırmızı panik bildirimi) üretir. Uyanık BERT bağlam ve olumsuzluğu anlayarak yanlış alarmı **%1–5** aralığına indirir.
- **ASR-destekli çok tohumlu eğitim (`clf3`, 3 seed: `42, 123, 2026`):**
  - `test` (görülmemiş aile, ASR): Dolandırıcı recall **%92,3 ± 2,4**, Kırmızı recall **%85,3 ± 2,5**, Yanlış alarm **%4,2 ± 0,7**, Makro F1 **0,759**.
  - `test_model` (`gemma`, ASR): Dolandırıcı recall **%94,8 ± 3,3**, Kırmızı recall **%82,9 ± 2,3**, Yanlış alarm **%1,1 ± 1,5**, Makro F1 **0,697**.
- **Kaçamak ("yarım ağız") cevap dayanıklılığı:** Yaşlı kullanıcı açık cevap verdiğinde `test` ASR dolandırıcı recall **%93,8** (Kırmızı **%92,1**, FA **%2,2**); dolandırıcının telkiniyle bilgi saklamaya çalıştığında (*yarım ağız*) dahi `test` ASR'de **%75,0**, `test_model`'de **%90,9** yakalama sağlanır.

### 4.3. Cihaz İçi Optimizasyon Kararı (ONNX `fp32` vs. Dinamik `int8`)
Gerçek test verisinde dinamik `int8` MatMul nicemlemesi (79,8 MB) yalnızca 38 MB yer kazandırırken (embedding tablosu 65,5 MB sabit kaldığı için) logit sapmasını `1,28`'e çıkardı, `test` makro F1'ini **7,2 puan düşürdü** ve Kırmızı yanlış alarmı **4 katına** (`%1,6 → %6,3`) çıkardı. Buna karşılık **`fp32` ONNX (`model.onnx`, 118,2 MB)** CPU'da **5,7 ms / batch(3)** (~1,9 ms/örnek) hızla ve **0,0000 logit sapmasıyla** çalıştığı için üretimde `fp32` tercih edildi.

### 4.4. Gizlilik ve Güvenlik (Privacy-by-Design)
- Android manifestinde `INTERNET`, `READ_CALL_LOG`, `ACCESSIBILITY_SERVICE` izinleri **bilerek yoktur**.
- Mikrofon sesi yalnızca bellekte (`FloatArray` / RAM) akışlı işlenir, diske asla yazılmaz.
- Bilinmeyen numaralar rastgele cihaz tuzu + SHA-256 ile tek yönlü 16 haneli özet olarak tutulur.

---

## 5. Uygulanabilirlik, Ölçeklenebilirlik ve Turkcell Yatırım / İş Modeli

### 5.1. Birim Ekonomi (Neden Ölçeklenebilir?)
- **Çıkarım maliyeti = 0 TL / kullanıcı / ay:** ASR ve BERT tamamen kullanıcının telefonunda koşar. 1 milyon aktif yaşlı kullanıcıya çıkıldığında bulut GPU/LLM maliyeti sıfırdır; yalnızca nadir Kırmızı uyarılarda düşük maliyetli push bildirim (BiP / FCM) iletilir.

### 5.2. Turkcell Ekosistem Entegrasyonu (3 Fazlı Büyüme)
1. **Faz 1 — Bağımsız Çevrimdışı Uygulama (Mevcut MVP):** Tüm Android 10+ cihazlarda çalışan ücretsiz/freemium 3 katmanlı koruma.
2. **Faz 2 — Turkcell Ailem & BiP Entegrasyonu (B2C + Abonelik Katma Değeri):**
   - Kırmızı uyarılar ve 6 dk uzun yabancı çağrı bildirimleri **BiP** üzerinden ailenin belirlediği 1–3 yakına anında iletilir.
   - Turkcell operatör düzeyindeki **spam / ilk kez arayan numara risk skoru**, Katman 3 tetikleyicisini besleyerek yalnız gerçekten riskli aramalarda devreye girer.
   - Gelir modeli: *Turkcell Ailem / Güvenli Hat* paketine dahil katma değerli servis (aylık küçük ek paket veya sadakat/churn azaltıcı fark yaratan özellik) + bankalar/sigorta şirketleriyle B2B2C ortaklık (*dolandırıcılık tazmin/itibar kaybı önleme*).
3. **Faz 3 — Açık Rızalı Operatör-Kenarı (VoLTE / IMS Edge) Gerçek Zamanlı Koruma:**
   - Android 3. parti uygulamalarının teknik sınırını aşan stratejik sıçrama: kullanıcının ve vasisinin açık rızasıyla aynı 2 ms'lik Türkçe `seda + Small-BERT` motoru Turkcell ağ kenarında (edge) çalışarak dolandırıcı hattı kapatmadan canlı uyarı üretebilir.

---

## 6. Proje ve Zaman Yönetimi (15 Ocak 2027 → Mayıs 2027 Final)

| Dönem | Hedef ve Çıktılar | Durum |
|---|---|---|
| **Aralık 2026** | Sentetik veri & 4,58 saat telefon-kanalı ASR hattı, `clf2`/`clf3`/`clf4` çok tohumlu modeller, ONNX optimizasyonu, çevrimdışı canlı demo, 65+ yaş Android Compose UI + 3 katmanlı koruma | **Tamamlandı** |
| **Aralık sonu – 15 Ocak 2027** | 20–30 rızalı gönüllüyle gerçek ses testi (`eval/asr_test.csv`), Android Studio / fiziksel cihaz testi, akademik danışman onayı, `basvuru-dokumani.docx` ve demo video teslimi | **Sırada** |
| **Şubat – Nisan 2027 (Değerlendirme)** | 65+ yaş pilot kullanıcı grubuyla kullanılabilirlik testi, Firebase/BiP gerçek yakın bildirimi, Apache-2.0 uyumlu akustik model (`seda-v0.1` veya kendi ince ayar) geçişi, sahte SMS koruma modülü | **Planlandı** |
| **3–7 Mayıs 2027 (Final)** | Canlı telefon + yakın bildirimi sahne demosu ve Turkcell yatırım sunumu | **Hedef** |

---

## 7. Jüri Soru-Cevap Kalkanı (En Sert 10 Soru ve Hazır Cevaplar)

1. **"Neden telefon görüşmesini canlı dinlemiyorsunuz?"**
   - *Cevap:* Android 10+ çağrı sesi kaydını 3. parti uygulamalara engeller; erişilebilirlik hileleri Play Store ve KVKK ihlalidir. Uyanık hem bugün %100 yasal çalışır (3 katmanlı koruma), hem de Faz 3'te Turkcell operatör entegrasyonuyla açık rızalı ağ-kenarı canlı korumaya aynı 2 ms'lik modelle doğrudan geçebilir.
2. **"Dolandırıcı telefonu kapatmadan yaşlıyı bankaya götürüyor, çağrı sonrası geç kalmaz mı?"**
   - *Cevap:* Tam bu yüzden **Katman 1 (Görüşme İçi 4 dk / 6 dk Koruma)** var. Sesi dinlemeden, rehber dışı görüşme 4 dk'yı geçince sakin hatırlatma, 6 dk'yı geçince yakına sessiz bilgi gidiyor.
3. **"Her aramadan sonra soru çıkarsa yaşlı uygulamayı silmez mi?"**
   - *Cevap:* Her aramada çıkmaz. Yalnızca **gelen + rehber dışı + güvenli listeye eklenmemiş + ≥45 sn** süren nadir aramalarda çıkar; tek dokunuşla *"Tanıdığımdı, bir daha sorma"* deyince o numaranın hash'i bir daha sorulmaz.
4. **"Bunun için BERT'e ne gerek var, basit anahtar kelime (regex) yetmez mi?"**
   - *Cevap:* Ölçtük: aynı ASR testinde regex (`keywords.py`) normal aramaların **%67–80'inde yanlış alarm** (%37–43 Kırmızı panik!) verirken BERT yanlış alarmı **%1–4**'e düşürüyor. Çünkü meşru banka aramalarında da *"şifre sormadılar, kart şubede"* gibi kelimeler geçiyor; bağlamı yalnız BERT anlıyor.
5. **"Dolandırıcı 'kimseye söyleme' dediyse yaşlı uygulamaya da saklamaz mı?"**
   - *Cevap:* Bunu veri tasarımında `yarim_agiz` (kaçamak cevap) parametresiyle özellikle modelledik ve ayrı dilim olarak ölçtük. Yaşlı bilgi saklamaya çalışsa bile BERT görülmemiş ailelerde **%75**, görülmemiş modelde **%91** dolandırıcılığı yakalayabiliyor.
6. **"Veriniz tamamen sentetik, gerçek yaşlı sesinde çökmez mi?"**
   - *Cevap:* Dürüstçe belirtiyoruz: mevcut metrikler telefon kanalı + %9,7 WER'li sentetik ASR üstündendir ve gerçek yaşlı sesinde WER daha yüksek olacaktır. Bu yüzden ASR-destekli eğitimle gürültüye dayanıklılık kazandırdık ve başvuru öncesi 20–30 rızalı gönüllüyle gerçek ses doğrulamasını (`eval/asr_test.csv`) tamamlıyoruz.
7. **"Neden `int8` değil `fp32` ONNX kullandınız?"**
   - *Cevap:* Ölçerek karar verdik. Dinamik `int8` yalnızca 38 MB yer kazandırırken `test` F1'ini 7,2 puan düşürdü ve Kırmızı yanlış alarmı 4 katına çıkardı. `fp32` ise ~2 ms/örnek hızında sıfır doğruluk kaybıyla çalışıyor.
8. **"`seda-v0.2` CC-BY-SA-4.0 lisanslı; ticari ürün/yatırım modelinde sorun olmaz mı?"**
   - *Cevap:* Farkındayız. MVP'de atıf ve aynı lisans şartına uyuyoruz; ticari faza geçerken Apache-2.0 lisanslı `seda-v0.1` veya kendi izinli Türkçe veri setimizle eğiteceğimiz ticari lisanslı Zipformer modeline geçeceğiz.
9. **"Yaşlı kullanıcı bu ekranları gerçekten kullanabilir mi?"**
   - *Cevap:* Arayüz 65+ yaş erişilebilirliğiyle sıfırdan tasarlandı: parlama azaltan krem zemin, WCAG AAA kontrast, en az 20–38sp yazı, 68–78dp butonlar, her adımda sesli okuma (TTS), teknik jargonun aile kurulum ekranına gizlenmesi ve Kırmızı ekranda tek baskın eylem (**"HEMEN ARA"**).
10. **"Turkcell bu projeye neden yatırım yapsın?"**
    - *Cevap:* Sıfır bulut çıkarım maliyetiyle milyonlarca aboneye ölçeklenebilir, Turkcell Ailem ve BiP'i rakiplerden ayıran yüksek duygusal/sosyal bağlılık sağlayan bir güvenlik ürünüdür; ayrıca bankalarla B2B2C dolandırıcılık önleme ortaklığına açıktır.
