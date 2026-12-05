# Uyanık — Android

Kotlin + Jetpack Compose. Tüm işlem cihazda; internet izni YOK, ses kaydedilmez.

## Akış
1. `UyanikScreeningService` (CallScreeningService): gelen aramayı engellemeden, rehberde (READ_CONTACTS) olup olmadığına bakar. Rehber dışıysa yerelde işaretler (numara yalnızca tuzlu hash olarak).
2. `CallStateReceiver` (PHONE_STATE): OFFHOOK→IDLE süresini ölçer. Rehber dışı + süre ≥ eşik (varsayılan 30 sn) ise tam ekran bildirimle `QuestionActivity`'yi açar.
3. `QuestionActivity`: Android TTS soruyu okur → mikrofon → sherpa-onnx (seda-v0.2) akışlı ASR → ONNX Runtime Mobile BERT sınıflandırıcı → `Decision` → yeşil/sarı/kırmızı ekran (büyük yazı + sesli okuma).
4. Kırmızıda `FamilyNotifier` çağrılır. Şu an `LocalPlaceholderNotifier` (yalnızca yerel log). Firebase kurulunca yeni bir uygulama yazın.

Bilerek kullanılmayanlar: `READ_CALL_LOG`, `AccessibilityService`.

> Not: Android 10+ arka plandan doğrudan Activity başlatmaya izin vermez; bu yüzden tam ekran bildirim kullanılır. Bazı üreticilerde kullanıcı "Tam ekran bildirim" iznini elle vermelidir.

## Kurulum
```
python -m asr.download_models --models seda-v0.2
python -m classifier.train ... && python -m classifier.export_onnx   # outputs/clf/onnx
python android/fetch_assets.py        # AAR + model dosyalarını assets/ ve libs/ altına koyar
```
Sonra Android Studio ile `android/` klasörünü açın (Gradle wrapper jar'ı Studio üretir; JDK 17 gerekir) ve telefonda çalıştırın.

## Önemli teknik notlar
- `sherpa-onnx-static-link-onnxruntime` AAR'ı kullanılır: normal AAR kendi `libonnxruntime.so`'sunu getirir ve `onnxruntime-android` ile "duplicate native library" hatası verir.
- `WordPieceTokenizer.kt`, `classifier/wordpiece_ref.py` ile aynı algoritmadır (HF BertTokenizer ile doğrulandı). `wordpiece_fixture.json` ile birim test edilir.
- `Decision.kt` ile `classifier/common.py: iki_kademeli_karar` AYNI kuralı taşır; birlikte güncelleyin.
- Lisans: seda-v0.2 CC-BY-SA-4.0 (atıf + aynı lisans şartı), sherpa-onnx Apache-2.0.
