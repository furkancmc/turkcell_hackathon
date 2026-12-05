# Sentetik ses pipeline'ı (scripts/)

ChatGPT'den üretilmiş `data/raw/*.jsonl` metinlerini → sentetik ses → telefon kanalı → ASR → `data/processed/asr_*.jsonl`.
Referans ses kaydı gerekmez, **klonlama yok**. Gerçek test sesleri (`data/test_real/`) pipeline'a hiç girmez (betikler o yolu reddeder).

## Kurulum
```
python -m venv .venv && .venv\Scripts\activate        # Linux/macOS: source .venv/bin/activate
pip install -r requirements.txt
```
**ffmpeg** gerekir (telefon kanalı + mp3→wav). Sistemde yoksa `imageio-ffmpeg` paketi taşınabilir bir kopya getirir (Opus dahil). Elle kurulum:
- Windows: `winget install Gyan.FFmpeg` · macOS: `brew install ffmpeg` · Linux/Colab: `apt-get install -y ffmpeg`

**Chatterbox (isteğe bağlı, yalnızca GPU):** `torch`/`numpy`'ı sabitlediği için **ayrı ortamda** kurun (`requirements-tts.txt`). Kurulu değilse ya da GPU yoksa otomatik atlanır ve log'a yazılır; yalnızca edge-tts kullanılır. Colab T4'te çalışır (`pip install chatterbox-tts`).

Girdi alanları: `metin, etiket, senaryo, sinyaller, yas, cinsiyet, bolge, supheli_mi, kacamak`. Betikler **orijinal alanlara ve `metin`'e dokunmaz**; kayıt `id`'si = `dosya_adı_L<satır>` (örn. `chatgpt1_L17`).

## Kullanım
```
python scripts/run_pipeline.py --limit 5               # 1) önce 5 kayıt; tabloyu (metin / asr_text / wer) inceleyin
python scripts/run_pipeline.py --confirm-full          # 2) onaydan SONRA tüm veri (--limit yoksa --confirm-full zorunlu)
python scripts/run_pipeline.py --confirm-full --resume # 3) yarıda kalırsa devam
```
Seçenekler: `--seed N`, `--variants 2` (her kayıt için 2 bozulma: `_v1`, `_v2`), `--noise-level none|low|mid`, `--no-chatterbox`, `--lm`, `--batch 50`.
Her 50 kayıtta çıktı diske yazılır. Bozuk kayıt `data/errors.log`'a yazılır, süreç devam eder.

Betikler tek tek de çalışır (tekrar çalıştırılabilir, mevcut kayıtları atlar):
```
python scripts/synthesize.py     --in data/raw/x.jsonl       --out data/work/x.synth.jsonl
python scripts/phone_channel.py  --in data/work/x.synth.jsonl --out data/work/x.phone.jsonl
python scripts/asr_transcribe.py --in data/work/x.phone.jsonl --out data/processed/asr_x.jsonl
```

## Eklenen alanlar
| Alan | Kaynak |
|---|---|
| `tts_kaynak` | `edge-tts:<ses>:<hız>` / `chatterbox:tr:varsayilan` |
| `ses_raw`, `ses_phone` | `data/audio/raw/`, `data/audio/phone/` |
| `telefon` | `{perde, snr_db, varyant}` |
| `asr_text`, `wer`, `asr_model` | seda çıktısı; WER `jiwer` + Türkçe normalizasyon (`asr/normalize.py`) |

## Model seçimi ve lisans
- **seda-v0.2** (`atasoglu/seda-v0.2`): Hub'dan lisans sorgulanır, **CC BY-SA 4.0** ise kullanılır (log'a yazılır). Şart: **atıf + aynı lisansla paylaşım**. Kaynak: sherpa-onnx için int8 Zipformer, FLEURS-TR WER ≈ %6–9.
- Olmazsa **seda-v0.1** (Apache-2.0). `zipformer-asr-turkish-v1` Hub'da aranır ama dosya yapısı doğrulanmadan otomatik kullanılmaz; hiçbiri olmazsa betik durur (uydurma model yok).
- edge-tts, Microsoft'un çevrimiçi servisini kullanır (internet gerekir); çıktılarının model eğitiminde kullanımı için hizmet şartları kontrol edilmeli. Chatterbox MIT lisanslıdır, çıktıya Perth filigranı ekler.
- **Sentetik ses ≠ gerçek ses.** Burada ölçülen WER, temiz sentetik sesin telefon kanalına düşürülmüş halidir; gerçek yaşlı konuşmasını yansıtmaz.
