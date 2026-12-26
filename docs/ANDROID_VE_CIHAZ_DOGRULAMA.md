# Uyanık Android V4.1 — Mimari, Otomatik Testler ve Fiziksel Cihaz Doğrulaması

Bu belge, Uyanık Android uygulamasının güncel mimarisini, otomatik birim testi kapsamını, güvenlik/KVKK denetimlerini ve **Samsung Galaxy Tab A8 (`SM-X207`, ARM64)** fiziksel cihaz ölçümlerini özetler.

---

## 1. Uygulama Modülleri ve Gizlilik Mimarisi

- **3 Katmanlı Çağrı Koruması (`com.uyanik.app.call`, `com.uyanik.app.ml`):**
  1. **Görüşme İçi Hatırlatma (`OngoingCallGuardReceiver`):** Rehber dışı görüşme 4 dakikayı geçtiğinde sesi dinlemeden sakin uyarı, 6. dakikada tek dokunuşla yakına hazır SMS bildirimi sunar.
  2. **Tek Tuş Sesli Danışman (`QuestionActivity` / `AssistantScreen`):** Kullanıcının 10 saniyelik sesli anlatımını yalnızca RAM'de işleyerek `seda-v0.2` (sherpa-onnx) ile yazıya döker, `clf4 ONNX fp32` ile 6 dolandırıcılık sinyalini değerlendirir ve Yeşil / Sarı / Kırmızı karar üretir.
  3. **Çağrı Sonrası Akıllı Kontrol (`CallStateMachine`, `CallPolicy`, `SecureCallerHasher`):** Yalnızca gelen, rehber dışı, güvenli listede olmayan ve ≥45 sn süren aramalardan sonra devreye girer; *"Tanıdığımdı, Bir Daha Sorma"* seçilen numaralar Android Keystore HMAC-SHA256 özetiyle yerel güvenli listeye alınır.
- **Sıfır İzinli SMS ve Bağlantı (URL) Kalkanı (`com.uyanik.app.sms`, `com.uyanik.app.url`, `com.uyanik.app.protection`):**
  - `READ_SMS` veya `RECEIVE_SMS` izni istemeden, panodan kullanıcı onayıyla yapıştırılan veya `ACTION_SEND` ile paylaşılan şüpheli mesaj ve bağlantıları tamamen çevrimdışı analiz eder; bağlantıları tıklanamaz düz metin olarak gösterir.
- **Aile, Akademi ve Erişilebilirlik (`com.uyanik.app.ui.prototype`, `com.uyanik.app.notify`, `com.uyanik.app.safety`):**
  - **Güvenilir Yakın (`TrustedContactStore` + `SecurePrefsCipher`):** Yakın bilgileri Android Keystore tabanlı **AES-256-GCM** ile şifrelenir; `LocalDataCleaner` ile tüm yerel veriler ve anahtarlar tek dokunuşla silinebilir.
  - **Uyanık Akademi:** Tespit edilen sinyallere göre ilgili mini güvenlik dersini önerir (`AcademyRecommendationEngine`).
  - **65+ Yaş Erişilebilirliği (`UyanikTheme`):** Güven Laciverti ve Kehribar renk sistemi (WCAG AAA kontrast), ≥48 dp dokunma hedefleri, TalkBack ekran okuyucu semantikleri ve `%100 / %150 / %200` yazı tipi ölçeği uyumu.
- **İzin Sınırları (`ManifestSecurityTest` ile otomatik denetlenir):**
  - `AndroidManifest.xml` içinde `INTERNET`, `READ_CALL_LOG`, `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS` ve `ACCESSIBILITY_SERVICE` izinleri **bulunmaz**.

---

## 2. Otomatik Birim Testleri ve Derleme Çıktıları (V4.1)

Komut: `cd android && ./gradlew testDebugUnitTest assembleDebug assembleRelease bundleRelease lintDebug`

| Kalite Kapısı | Sonuç | Kanıt / Ayrıntı |
|---|---|---|
| **Android Birim Testleri** | **149 / 149 GEÇTİ** | `0` hata, `0` atlanan (25 test sınıfı: `CallPolicyTest`, `CallStateMachineTest`, `DecisionTest`, `WordPieceTokenizerTest`, `ParityGoldenTest`, `ModelSlotTest`, `ManifestSecurityTest`, `TrustedContactStoreTest`, `SmsProtectionTest`, `UrlProtectionTest`, `UnifiedProtectionTest`, `SafetyIntelligenceTest`, `AcademyLogicTest`, `Version41LifecycleTest` vb.) |
| **Android Lint (`lintDebug`)** | **0 Hata** | İkon, erişilebilirlik ve durum yönetimi kontrolleri temiz |
| **Release APK (R8 küçültülmüş)** | **255,2 MB** | `minifyReleaseWithR8` + `shrinkReleaseRes` etkin (`arm64-v8a` + `armeabi-v7a` + `clf4 fp32` + `seda-v0.2`) |
| **Release App Bundle (AAB)** | **193,8 MB** | Cihaz mimarisine göre tek ABI teslimi için Google Play paketi |
| **CI Debug APK** | **287,8 MB** | GitHub Actions çıktısı (`BenchmarkActivity` cihaz ölçüm ekranı dahil) |

---

## 3. Fiziksel Cihaz Doğrulaması — Samsung Galaxy Tab A8 (`SM-X207`)

Kaynak: [eval/cihaz_olcum/samsung_SM-X207.json](../eval/cihaz_olcum/samsung_SM-X207.json) (`arm64-v8a`, Android 14 / SDK 34, ~2,5 GB kullanılabilir RAM).

- **Belirlenen bellek tavanı:** `ModelSlot` (`LRU = 1`) ve `ModelIdleCoordinator` (60 sn hareketsizlikte otomatik boşaltma) sayesinde `seda-v0.2` ASR ve `clf4 ONNX fp32` modelleri aynı anda bellekte tutulmaz; tepe RSS bellek kullanımı **371,7 MB (~372 MB)** düzeyinde kalır (`0` çökme).
- **Yükleme ve çalışma süreleri:** Soğuk açılış `2,87 sn`, boşta Koruma ekranı `78,5 MB PSS`, `seda-v0.2` ilk yükleme `~9,0 sn`, `clf4` yeniden yükleme + çıkarım `6,47 sn`.
- **Kalan donanım adımı:** `SM-X207` Wi-Fi tablet olduğu için (`TELEPHONY=false`), hücresel `CALL_SCREENING` ve gerçek telefon araması zamanlayıcısı Ocak 2027 iş paketinde SIM kartlı Android telefonlarda (Samsung, Xiaomi, Pixel) ayrıca doğrulanacaktır.

### Fiziksel Tablet (`SM-X207`) ve Android 15 Emülatör Ekran Görüntüleri

| Fiziksel Cihaz (`SM-X207` Dikey — Koruma) | Fiziksel Cihaz (`SM-X207` Yatay — SMS Otomatik Kaydırma) |
|---|---|
| ![SM-X207 Dikey Koruma](gorseller/cihaz_ve_arayuz/05_smx207_cockpit_protect_portrait.png) | ![SM-X207 SMS İnceleme](gorseller/cihaz_ve_arayuz/01_smx207_sms_autoscroll.png) |

| Fiziksel Cihaz (`SM-X207` Yatay — Sesli Asistan) | Android 15 Emülatör — Uyanık Akademi |
|---|---|
| ![SM-X207 Sesli Asistan](gorseller/cihaz_ve_arayuz/03_smx207_cockpit_assistant_landscape.png) | ![Android 15 Akademi](gorseller/cihaz_ve_arayuz/02_v40_academy_home.png) |
