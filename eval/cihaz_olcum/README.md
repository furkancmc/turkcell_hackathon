# Cihaz Üzerinde Performans Ölçümü

Bu klasör, Uyanık'ın gerçek Android telefonlarda ölçülen süre ve bellek sonuçlarını tutar. Geliştirme makinesindeki ONNX ölçümü ([../sonuc/clf4_onnx_olcum.json](../sonuc/clf4_onnx_olcum.json)) telefonun yerini **tutmaz**; başvuruda yalnızca bu klasördeki gerçek cihaz sonuçları "cihazda" diye raporlanır.

> **Durum:** Henüz hiçbir cihazda ölçüm alınmadı. Aşağıdaki tablo boştur.

## Ne ölçülür?

Debug APK'daki **"Uyanık Ölçüm"** ekranı (`android/app/src/debug/.../bench/BenchmarkActivity.kt`) şunları ölçer:

| Alan (JSON) | Anlamı |
|---|---|
| `siniflandirici_yukleme_ms` | `clf4` ONNX modeli + tokenizer'ın assets'ten yüklenme süresi |
| `siniflandirici.tokenizer_ms_medyan` / `_p95` | 20 sabit Türkçe cümlede yalnızca WordPiece tokenizer süresi |
| `siniflandirici.tokenizer_onnx_ms_medyan` / `_p95` | Aynı 20 cümlede tokenizer + ONNX çıkarımı + eşikleme (ilk çağrı ısınma, ölçüme girmez) |
| `asr.yukleme_ms` | `seda-v0.2` tanıyıcısının yüklenme süresi |
| `asr.rtf` | Gerçek zaman faktörü = çözme süresi / ses süresi (1'in altı: gerçek zamandan hızlı) |
| `pss_kb_*` | `Debug.getPss()` ile toplam PSS bellek (başlangıç, sınıflandırıcı sonrası, ASR sonrası) |
| `cihaz` | Üretici, model, Android SDK, ABI, çekirdek sayısı |

## Ölçüm nasıl alınır?

1. **Debug APK'yı alın:** GitHub Actions → *Android* iş akışı → son başarılı çalışma → `uyanik-debug-apk` çıktısı. Ya da yerelde `python setup_demo.py --android && cd android && ./gradlew assembleDebug`.
2. **(Önerilen) Sabit ses örneği:** ASR ölçümünün cihazlar arasında karşılaştırılabilir olması için aynı WAV kullanılmalı. 16 kHz, mono, 16 bit PCM bir kayıt (10–20 sn, rızalı) seçip:
   ```bash
   python android/fetch_assets.py --benchmark-wav yol/ornek.wav
   cd android && ./gradlew assembleDebug
   ```
   WAV yalnızca debug APK'ya girer ve `.gitignore` nedeniyle repoya yüklenmez. WAV yoksa ekran 8 saniyelik mikrofon kaydı ister (yalnızca bellekte tutulur). Bu durumda sonuç JSON'unda `ses_kaynagi` alanı bunu belirtir.
3. **Kurun ve çalıştırın:** `adb install -r app-debug.apk`. Telefonu şarjdan çıkarın, diğer uygulamaları kapatın, ekran açık kalsın. **"Uyanık Ölçüm"** simgesini açıp **Ölçümü Başlat**'a basın.
4. **Tekrar:** Uygulamayı kapatıp açarak **3 kez** ölçün; her ölçümü ayrı kaydedin.
5. **Paylaşın:** **Sonucu Paylaş (JSON)** ile kendinize gönderin ve bu klasöre koyun:
   ```
   eval/cihaz_olcum/<uretici>_<model>_<n>.json     # ör. samsung_SM-A145F_1.json
   ```
6. Tabloyu yalnızca bu JSON dosyalarındaki değerlerle doldurun (3 ölçümün medyanı).

## Sonuçlar

| Cihaz | Android | Sınıflandırıcı yükleme (ms) | Tokenizer+ONNX medyan / p95 (ms) | ASR RTF | PSS (MB) | JSON |
|---|---|---|---|---|---|---|
| [DOLDURULACAK: cihaz modeli 1 — düşük segment, ör. 3–4 GB RAM] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] |
| [DOLDURULACAK: cihaz modeli 2 — orta segment] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] |
| [DOLDURULACAK: cihaz modeli 3 — yaşlı kullanıcıların sık kullandığı bir model] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] | [DOLDURULACAK] |

## Notlar

- Hedef kitle düşük/orta segment telefon kullandığı için en az bir **düşük segment** cihaz ölçülmelidir.
- Ölçüm ekranı yalnızca debug yapıda vardır; kullanıcıya giden sürümde bulunmaz.
- APK boyutu CI tarafından ölçülür: [../sonuc/android_apk.json](../sonuc/android_apk.json).
