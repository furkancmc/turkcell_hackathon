# Uyanık — Android

Kotlin + Jetpack Compose. Tüm işlem cihazda; internet izni YOK, ses kaydedilmez.

## Akış (3 Katmanlı Koruma)
1. `UyanikScreeningService` (CallScreeningService): gelen aramayı engellemeden, rehberde (`READ_CONTACTS`) ve yerel güvenli listede (`CallTracker.isSafeHash`) olup olmadığına bakar. Rehber dışıysa yerelde işaretler (numara yalnızca Keystore HMAC-SHA256 özeti olarak).
2. `CallStateReceiver` + `OngoingCallGuardReceiver` (`PHONE_STATE`):
   - **Görüşme içi ("hatta tutma" koruması):** `OFFHOOK` anında zamanlayıcı kurar; yabancı görüşme **4 dk**'yı geçerse sakin hatırlatma, **6 dk**'yı geçerse *"Yakınına haber ver"* eylemli bildirim gösterir (sesi dinlemeden; SMS'i kullanıcı gönderir).
   - **Çağrı sonrası akıllı kontrol:** `IDLE` anında zamanlayıcıyı iptal eder; yalnızca rehber dışı + güvenli listede olmayan + süre ≥ eşik (varsayılan **45 sn**, 30/45/60 sn seçilebilir) ise tam ekran bildirimle `QuestionActivity`'yi açar.
3. **Tek tuş danışman + Soru ekranı (`MainActivity` / `QuestionActivity`):** Ana ekrandaki *"Biri Aradı / Şüphelendim"* butonuyla istenen her an açılabilir; çağrı sonrası modda *"Tanıdığımdı, Bir Daha Sorma"* butonu numarayı yerel güvenli hash listesine ekler.
4. `QuestionActivity`: Android TTS soruyu okur → mikrofon → sherpa-onnx (`seda-v0.2`) akışlı ASR → ONNX Runtime Mobile BERT (`clf4` `model.onnx` fp32) → `Decision` → yeşil/sarı/kırmızı ekran (büyük yazı + sesli okuma + tek tuşla `ACTION_DIAL` güvenilir yakın araması).
5. Yakına haber: `FamilyNotifier` arayüzünün üretim uygulaması `IntentFamilyNotifier`. Kırmızı ekrandaki *"YAKINIMA MESAJ GÖNDER"* düğmesi `ACTION_SENDTO` + `smsto:` ile kullanıcının SMS uygulamasını hazır mesajla açar; 6. dakikada aynı intent bir bildirim eylemi olarak sunulur. `SEND_SMS`/`INTERNET` izni yoktur, otomatik gönderim yoktur. Numara biçimleme ve mesaj metni saf Kotlin `FamilyMessage` içinde, `FamilyMessageTest` ile test edilir. `LocalPlaceholderNotifier` yalnızca testlerde kullanılır. Otomatik arka plan bildirimi (FCM / BiP) Faz 2'dedir.

Bilerek kullanılmayanlar: `READ_CALL_LOG`, `AccessibilityService`.

> Not: Android 10+ arka plandan doğrudan Activity başlatmaya izin vermez; bu yüzden tam ekran bildirim kullanılır. Bazı üreticilerde kullanıcı "Tam ekran bildirim" iznini elle vermelidir.

## Kurulum
```
python -m asr.download_models --models seda-v0.2
python -m classifier.train ... && python -m classifier.export_onnx   # outputs/clf/onnx
python android/fetch_assets.py        # AAR + model dosyalarını assets/ ve libs/ altına koyar
```
Sonra `cd android && ./gradlew testDebugUnitTest assembleDebug` (JDK 17 + Android SDK) ya da Android Studio ile `android/` klasörünü açıp telefonda çalıştırın. Aynı derleme her push'ta GitHub Actions'ta (`.github/workflows/android.yml`) çalışır ve debug APK'yı iş akışı çıktısı olarak yükler.

## Önemli teknik notlar
- `sherpa-onnx-static-link-onnxruntime` AAR'ı kullanılır: normal AAR kendi `libonnxruntime.so`'sunu getirir ve `onnxruntime-android` ile "duplicate native library" hatası verir.
- `WordPieceTokenizer.kt`, `classifier/wordpiece_ref.py` ile aynı algoritmadır (HF BertTokenizer ile doğrulandı). `wordpiece_fixture.json` ile birim test edilir.
- `Decision.kt` ile `classifier/common.py: iki_kademeli_karar` AYNI kuralı taşır; birlikte güncelleyin.
- Lisans: seda-v0.2 CC-BY-SA-4.0 (atıf + aynı lisans şartı), sherpa-onnx Apache-2.0.
