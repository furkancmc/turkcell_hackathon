# Cihaz Üzerinde Performans Ölçümü

Bu klasör, Uyanık'ın gerçek ARM64 Android donanımında ölçülen bellek, yükleme ve çalışma zamanı sonuçlarını tutar. Geliştirme makinesindeki CPU ölçümü ([../sonuc/clf4_onnx_olcum.json](../sonuc/clf4_onnx_olcum.json)) ile cihaz üzerindeki ölçüm ayrı raporlanır.

## 1. Gerçek Cihaz Ölçüm Özeti — Samsung Galaxy Tab A8 (`SM-X207`)

Kaynak: [samsung_SM-X207.json](samsung_SM-X207.json) (`arm64-v8a`, Android 14 / SDK 34, ~2,5 GB kullanılabilir RAM — hedef kitlenin kullandığı giriş/orta seviye bellek sınıfı).

| Senaryo / Durum | Toplam PSS | Toplam RSS | Not / Süre |
|---|---:|---:|---|
| Soğuk açılış (`MainActivity`) | 103,7 MB | 181,5 MB | İlk açılış: `2869 ms` (`0` çökme) |
| Boşta Koruma Ana Ekranı | **78,5 MB** | 147,1 MB | Yapay zekâ modelleri henüz bellekte değil |
| `seda-v0.2` (sherpa-onnx) ASR aktif | 290,5 MB | 361,7 MB | İlk model yükleme: `~9,0 sn` |
| En yüksek RSS anı (`ModelSlot` LRU=1) | 298,3 MB | **371,7 MB** | Modeller aynı anda bellekte tutulmaz (ölçülen en yüksek RSS ~372 MB; en yüksek PSS alttaki satırda) |
| `clf4` ONNX `fp32` yeniden yükleme + çıkarım | 305,3 MB | 371,1 MB | ASR bellekten boşaltıldıktan sonra `6,47 sn` |
| `releaseIdle()` (bellek serbest bırakma) sonrası | **172,1 MB** | 237,9 MB | 60 sn hareketsizlikte veya tek tuşla otomatik boşaltma |

> **Donanım kapsam notu:** `SM-X207` gerçek düşük bellekli ARM64 donanımda hem `seda-v0.2` hem `clf4 ONNX fp32` modellerinin çökmeden çalıştığını ve `ModelSlot` (LRU=1) tekli model yönetiminin tepe belleği ~372 MB düzeyinde tuttuğunu doğrulamıştır. Tablet üzerinde aktif SIM hattı bulunmadığı için hücresel `CALL_SCREENING` ve gelen çağrı zamanlayıcısı Ocak 2027 iş paketinde SIM kartlı telefonlarda ayrıca ölçülecektir.

---

## 2. Yeni Cihazlarda Ölçüm Nasıl Alınır?

Debug APK'daki **"Uyanık Ölçüm"** ekranı (`android/app/src/debug/.../bench/BenchmarkActivity.kt`) şunları ölçer:

| Alan (JSON) | Anlamı |
|---|---|
| `siniflandirici_yukleme_ms` | `clf4` ONNX modeli + tokenizer'ın assets'ten yüklenme süresi |
| `siniflandirici.tokenizer_onnx_ms_medyan` / `_p95` | 20 sabit Türkçe cümlede tokenizer + ONNX çıkarımı + eşikleme |
| `asr.yukleme_ms` / `asr.rtf` | `seda-v0.2` yüklenme süresi ve gerçek zaman faktörü |
| `pss_kb_*` | `Debug.getPss()` ile toplam PSS bellek |
| `cihaz` | Üretici, model, Android SDK, ABI, çekirdek sayısı |

Adımlar:
1. `python setup_demo.py --android && cd android && ./gradlew assembleDebug` ile veya GitHub Actions `uyanik-debug-apk` çıktısından APK'yı kurun (`adb install -r app-debug.apk`).
2. Telefonu şarjdan çıkarın, arka plan uygulamalarını kapatın ve **"Uyanık Ölçüm"** ekranından 3 tekrarlı ölçüm alıp JSON çıktısını `eval/cihaz_olcum/<uretici>_<model>.json` olarak kaydedin.
