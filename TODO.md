# Senin yapman gerekenler

## Hemen
- [ ] **ElevenLabs anahtarını yenile.** Anahtar sohbette düz metin olarak paylaşıldı. Panelden iptal edip yenisini yalnızca `.env` içine yaz.
- [ ] `.env` doldur: `LLM_API_KEY`, `LLM_BASE_URL`, `LLM_MODEL` (OpenAI uyumlu uç nokta). Sonra `python -m data.generate --n 60`.
- [ ] `data/generate.py` çıktısını oku; ağız/üslup gerçekçi mi bak. Beğenmezsen `istem_olustur()`'u düzelt.

## Veri ve model
- [ ] Gerçek LLM verisiyle `data.validate` → `data.split` → `classifier.train` → `classifier.predict` çalıştır. (Şu ana kadarki metrikler MOCK veride; anlamsızdır.)
- [ ] int8 nicemleme doğruluğu düşürdü (mock'ta makro F1 0.92 → 0.86). Gerçek veride kontrol et; kötüyse fp32 ya da dinamik olmayan (statik, kalibrasyonlu) nicemleme.
- [ ] `classifier/common.py` içindeki kırmızı/sarı kuralını gözden geçir (GUCLU kümesi + eşik). Android `Decision.kt` ile aynı kalmalı.
- [ ] **Gerçek ses kaydı:** yaşlı gönüllü, telefon kalitesi, `eval/asr_test.csv` (dosya,metin) + `eval/audio/`. Sonra `python -m asr.asr_eval --lm`. (Kayıtlar için rıza al.)
- [ ] `tts/voices/` için referans ses kayıtları (5–15 sn, temiz, izinli) — Chatterbox klonlama kullanılacaksa.
- [ ] TTS için ayrı ortam: `python -m venv .venv-tts` + `pip install -r requirements-tts.txt`.
- [ ] `teacher/compare_llms.py` ile modelleri karşılaştır, kazanan açık modeli `teacher/lora_train.py --base <model>` ile eğit (GPU'lu makine/Colab).

## Android
- [ ] **Android Studio + JDK 17 kur, projeyi aç, derle.** Derleme bu makinede yapılamadı (Java/SDK yok); Compose/Telecom/AudioRecord kodu hiç derlenmedi, küçük derleme hataları çıkabilir. Gradle wrapper jar'ını Studio üretir.
- [ ] `python android/fetch_assets.py` (AAR + seda + sınıflandırıcıyı assets'e koyar).
- [ ] **Gerçek telefonda test:** rol izni, tam ekran bildirim izni, rehber dışı arama → 30 sn+ → soru ekranı → TTS (Türkçe ses paketi yüklü mü) → mikrofon → uyarı. Üreticiye göre (Xiaomi/Samsung) arka plan kısıtları çıkabilir.
- [ ] **Firebase:** `FamilyNotifier` arayüzü hazır; `LocalPlaceholderNotifier` yerine FCM uygulaması yaz. `google-services.json` .gitignore'da.
- [ ] Soru eşiği (30 sn) ve uyarı metinlerini yaşlı kullanıcılarla dene.

## Lisans
- [ ] seda-v0.2 **CC-BY-SA-4.0**: atıf ve aynı lisans şartı. Uygulamada/README'de atıf göster; ticari kullanım için hukuki görüş al.
- [ ] Chatterbox MIT ama çıktıya Perth filigranı ekler.
- [ ] ElevenLabs/edge-tts çıktılarını model eğitiminde kullanma şartlarını kontrol et.
