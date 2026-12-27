# Sentetik Ses ve Telefon Kanalı Hattı (`scripts/`)

Çok modelli sentetik metin kayıtlarını (`deepseek`, `gemma`, `qwen`) → Türkçe TTS → telefon bant/gürültü kanalı → `seda-v0.2` konuşma tanıma adımlarından geçirerek gürültülü `asr_text` ve kelime hata oranı (`wer`) üreten veri işleme hattı.

- Referans ses klonlaması yapılmaz.
- Gerçek katılımcı test kayıtları (`data/test_real/`) eğitim veya sentetik üretim hattına kesinlikle girmez (betikler bu dizini kod düzeyinde reddeder).

## 1. Kurulum

```bash
python -m venv .venv
# Windows: .venv\Scripts\activate | Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
```

- Ses dönüştürme ve telefon kanalı filtreleri için `ffmpeg` kullanılır; sistemde kurulu değilse `imageio-ffmpeg` taşınabilir ikiliyi otomatik sağlar.
- İsteğe bağlı GPU tabanlı `chatterbox-tts` kullanılacaksa bağımlılık çakışmasını önlemek için ayrı ortamda (`requirements-tts.txt`) kurulur.

## 2. Çalıştırma

```bash
# Önce 5 kayıtlık doğrulama koşusu (metin / asr_text / wer tablosunu kontrol edin)
python scripts/run_pipeline.py --limit 5

# Tam veri seti koşusu
python scripts/run_pipeline.py --confirm-full

# Kesinti sonrası kaldığı yerden devam
python scripts/run_pipeline.py --confirm-full --resume
```

Adımlar tekil olarak da çalıştırılabilir:

```bash
python scripts/synthesize.py     --in data/raw/x.jsonl       --out data/work/x.synth.jsonl
python scripts/phone_channel.py  --in data/work/x.synth.jsonl --out data/work/x.phone.jsonl
python scripts/asr_transcribe.py --in data/work/x.phone.jsonl --out data/processed/asr_x.jsonl
```

### Üretilen Alanlar

| Alan | Açıklama |
|---|---|
| `tts_kaynak` | Kullanılan TTS motoru ve ses kimliği |
| `ses_raw`, `ses_phone` | Ham sentetik ses ve telefon kanalından geçirilmiş `.wav` yolu |
| `telefon` | Uygulanan bant filtresi, perde ve SNR (`dB`) parametreleri |
| `asr_text`, `wer`, `asr_model` | `seda-v0.2` çıktısı ve Türkçe normalizasyon (`asr/normalize.py`) sonrası `jiwer` WER değeri |

## 3. İsteğe Bağlı Çoklu TTS Çeşitliliği (`scripts/elevenlabs_client.py`)

Sentetik ses çeşitliliğini artırmak için `.env` dosyasında `ELEVENLABS_API_KEY` tanımlıysa kayıtların belirli bir oranı (`--elevenlabs-ratio`, varsayılan `0.20`) tabakalı örnekleme ile farklı Türkçe seslerden üretilebilir:

- Anahtar yalnızca yerel `.env` dosyasından okunur (`.gitignore` kapsamındadır; log ve hata mesajlarında otomatik maskelenir).
- `data/audio/cache/` önbelleği aynı metin+ses çifti için tekrar istek gönderilmesini önler; `--max-chars` bütçe sınırını korur.

## 4. Lisans ve Yöntem Notları

- **`seda-v0.2` (`atasoglu/seda-v0.2`):** CC-BY-SA-4.0 lisanslıdır (atıf ve aynı lisans koşulu). Ticari dağıtım fazında Apache-2.0 uyumlu modele geçiş planlanmıştır ([ROADMAP.md](ROADMAP.md)).
- **Veri ayrımı:** Sentetik telefon kanalı WER değeri (%9,71) modelin ASR hatalarına dayanıklılığını ölçmek içindir. Gerçek kullanıcı sesiyle test henüz yapılmamıştır; yapıldığında ayrı raporlanacaktır ([protokol](docs/kullanici_dogrulama/ses_testi_protokolu.md)).
