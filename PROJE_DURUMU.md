# Uyanık — Proje Durumu ve Devir Belgesi

> **Yeni bir sohbet ya da başka bir yapay zekâ bu dosyayı ilk okumalı.** Proje ne, neredeyiz, nasıl çalıştırılır, nelere dikkat edilir; hepsi burada.
> Son güncelleme: **2026-12-06**. Aşağıdaki "Şu anki durum" bölümü bu tarihe aittir; çalışmadan önce `git log` ve `git status` ile doğrula.

---

## 1. Proje nedir?

**Uyanık**: yaşlıları telefon dolandırıcılığına karşı koruyan, **internetsiz ve cihaz üzerinde çalışan Türkçe yapay zekâ**.

Şüpheli bir görüşme bittiğinde Android uygulaması yaşlıya sesli sorar:
*"Arayan kendini polis, savcı ya da banka görevlisi olarak tanıttı mı? Sizden para, altın ya da bilgi istedi mi?"*
Cevap yerelde işlenir, ses kaydedilmez, internete gitmez.

**Hat:** VAD → akışlı Türkçe ASR (`seda-v0.2`, sherpa-onnx) → çok etiketli sinyal sınıflandırıcı (`ytu-ce-cosmos/turkish-small-bert-uncased`, ONNX int8) → iki kademeli uyarı.

**6 sinyal etiketi:** `resmi_kimlik_iddiasi`, `para_altin_talebi`, `gizlilik_telkini`, `tehdit_aciliyet`, `sifre_bilgi_talebi`, `kurye_teslim`.

**Uyarı kuralı** (`classifier/common.py: iki_kademeli_karar`, Android `Decision.kt` ile AYNI kalmalı):
- Yeşil: sinyal yok. Sarı: en az bir sinyal (yalnız kullanıcıya hatırlatma).
- Kırmızı: ≥2 güçlü sinyal VEYA (1 güçlü + `gizlilik_telkini`) → yakına bildirim.
- Güçlü sinyaller: `resmi_kimlik_iddiasi`, `para_altin_talebi`, `tehdit_aciliyet`, `sifre_bilgi_talebi`.

## 2. Bağlam: yarışma

**Turkcell "Yarının Teknoloji Liderleri" 2026–2027** (hackathon değil, proje yarışması). Kaynak: turkcell.com.tr/yarininteknolojiliderleri
- Başvuru: 8 Ekim 2026 – **15 Ocak 2027 23:59**. Değerlendirme 15 Ocak–3 Mayıs 2027. Final 3–7 Mayıs 2027.
- Tema: "Yapay Zekâ, Veri Bilimi ve Akıllı Sistemler" (ayrıca "Siber Güvenlik ve Dijital Güven" uyar).
- Lisans öğrencisi, bireysel ya da en fazla 3 kişi. Ödül havuzu 3,5 M TL, 6 proje; bu sezon yatırım modeli.
- Kullanıcıya göre geçen sene ~800 başvurudan 15 finalist seçildi (doğrulanmadı).
- Değerlendirme kriterleri bu sezon yayımlanmamış. Geçen sezon: teknik yeterlilik, uygulanabilirlik/ölçeklenebilirlik, özgünlük, çevresel/sosyal etki, proje ve zaman yönetimi.
- **Kararımız:** GitHub reposu ve akademik danışman başvuruda opsiyonel; ikisini de **tam dolduracağız**. Rapor kusursuz olacak. Danışman bulmak kullanıcının işi (erken başlamalı).
- `basvuru-dokumani.docx` (rapor formatı burada) **henüz okunmadı**.

## 3. Çalışma tercihleri (kullanıcıdan, uyulmalı)

- Dil: **Türkçe**, samimi ("kanka") ama net. Gerçek sonuçları dürüstçe bildir; çalışmayan şeyi çalışıyor gibi gösterme.
- **Her değişiklikten sonra commit + push.** Veri/ses/model dosyaları gitignore'da, sadece kod ve ayar gider.
- **Commit/PR'lara Claude imzası ekleme** (`Co-Authored-By`, "Generated with Claude Code" yok). GitHub'da Claude contributor görünmemeli.
- Gizli anahtarlar yalnızca `.env`'de. Anahtar hiçbir dosyaya, loga, commit'e girmez.
- Uzun işleri arka planda çalıştır, ilerlemeyi sorulunca sayıyla söyle.

## 4. Depo haritası

| Yol | İçerik |
|---|---|
| `data/` | `taxonomy.json` (12 senaryo + parametreler), `generate.py` (LLM ile sentetik cevap üretimi), `validate.py`, `split.py` |
| `scripts/` | Ses pipeline'ı: `synthesize.py` (TTS), `phone_channel.py`, `asr_transcribe.py`, `run_pipeline.py`, ElevenLabs yardımcıları |
| `classifier/` | `train.py`, `predict.py`, `evaluate.py`, `export_onnx.py`, `common.py`, `keywords.py` (anahtar kelime tabanı), `wordpiece_ref.py` |
| `asr/` | seda indirme, Türkçe normalizasyon, WER ölçümü |
| `tts/` | Eski Chatterbox zinciri (GPU, ayrı ortam) |
| `teacher/` | LLM karşılaştırma ve LoRA betikleri (hazır, çalıştırılmadı) |
| `demo/` | Çevrimdışı canlı masaüstü demo (`python -m demo.app`): mikrofon/WAV → `seda-v0.2` → `clf2` + `keywords.py` kıyası + telefon önizleme |
| `android/` | Kotlin + Compose uygulaması (65+ yaş dostu arayüze yenilendi; henüz derlenmedi) |
| `README.md`, `README_pipeline.md`, `android/README.md`, `TODO.md` | İlgili belgeler |

## 5. Neler yapıldı (kronolojik, hepsi 5–6 Aralık 2026)

1. Repo iskeleti, ASR (seda indirme, Türkçe normalizasyon, WER).
2. Veri: taxonomy, `generate.py` (mock destekli), validate, split, testler.
3. Sınıflandırıcı: anahtar kelime tabanı, BERT ince ayar, değerlendirme, ONNX int8.
4. TTS (Chatterbox) + augment + geri çevirme; teacher (LLM karşılaştırma, LoRA) betikleri.
5. Android: Compose projesi, CallScreeningService, TTS + seda ASR + ONNX sınıflandırıcı, uyarı ekranları.
6. `scripts/` ses pipeline'ı: TTS → telefon kanalı → ASR; ElevenLabs kaynağı.
7. **Evren API** (hackathon platformu) bağlandı: gerçek veri üretimi (deepseek, gemma, qwen), `EvrenTTS` (voxcpm2), toplu/paralel üretim, uzun cevaplar.
8. Ses kontrolü: voxcpm2 seviyesi tutarsızdı → çıktı tepesi 0,7'ye normalize edildi.
9. Eğitim çöküşü (F1=0) analiz edilip düzeltildi (bkz. 8).
10. Tüm ses pipeline'ı 1039 kayıt için başlatıldı; sınıflandırıcı yeniden eğitime başlatıldı.
11. Çevrimdışı canlı masaüstü demo (`demo/`, `python -m demo.app`, 20 pytest geçti) ve 65+ yaş dostu Android Compose arayüzü (`UyanikTheme.kt`, `TrustedContactStore.kt`, yenilenen `MainActivity`/`QuestionActivity`/`AlertScreens`) kodlandı.

## 6. Veri

**Üretim:** `python -m data.generate` ile "yaşlının sesli cevabı" metinleri üretilir. Her kayıt için yaş (60–85), 14 şehir ağzı, şüphe düzeyi, ses tonu, cevap uzunluğu (1–12 cümle) ve senaryo **tohumdan** rastgele seçilir (aynı tohum = aynı parametre).

**12 senaryo** (`data/taxonomy.json`): dolandırıcı: `sahte_polis_savci`, `kimlik_kullaniliyor`, `sahte_banka_guvenlik`, `kurye_altin`, `akraba_taklidi`, `sahte_yatirim`. Normal: `gercek_banka`, `kargo`, `hastane`, `sigorta`, `belediye`, `akraba_gercek`.
Olası eklemeler (önerildi, yapılmadı): sahte telekom/operatör, sahte e-Devlet/SGK/emekli maaşı, sahte icra/vergi.

**Dosyalar (`data/raw/`, gitignore'da):**
- `uretim.jsonl` (60, deepseek, tohum 0–59) + `ds.jsonl` (500, deepseek, tohum 100–599, kısa cevaplar)
- `ds_uzun.jsonl` (400, deepseek, tohum 3000–3399, **uzun cevaplar**)
- `gemma.jsonl` (100, gemma-4-31b, tohum 1000+), `qwen.jsonl` (56, qwen3.8-flash-next, tohum 2000+)
- **`hepsi_temiz.jsonl`: 1099 kayıt** (453 normal, 646 dolandırıcı; 17 yakın kopya elendi). Model dağılımı: deepseek 943, gemma 100, qwen 56.

**Bölme (`data/splits/`):** train 718 / val 132 / test 167 / test_model 82. `sahte_yatirim` ve `sigorta` aileleri tamamen teste ayrıldı (genelleme ölçümü); gemma kayıtları `test_model` (tek LLM üslubuna aşırı uyum ölçümü).
Komut: `python -m data.split data/raw/hepsi_temiz.jsonl --holdout-family sahte_yatirim --holdout-model gemma-4-31b --out data/splits`

**Uzunluk:** kısa setlerde medyan ~10 sn, uzun sette ~22 sn, en uzun ~61 sn (tahmin: 15 karakter/sn; gerçek TTS hızıyla ölçüldü). Toplam ses ~4,6 saat. 129 kayıt >30 sn.

**Kalite notları:** deepseek en doğal üslup. Gemma aşırı şiveli, bazı cümleler anlamsız. Qwen yavaş ve kısa. Tüm veri **sentetik**; gerçek yaşlı sesiyle test YOK.

## 7. Ses pipeline'ı

`scripts/run_pipeline.py`: `synthesize` (edge-tts + Evren voxcpm2, rastgele) → `phone_channel` (telefon bandı/gürültü) → `asr_transcribe` (seda-v0.2, yerel CPU). Çıktı `data/processed/asr_*.jsonl` (alanlar: `tts_kaynak`, `ses_raw`, `ses_phone`, `telefon`, `asr_text`, `wer`, `asr_model`).
⚠ Pipeline `id`'yi `dosya_adı_Lsatır` ile ezer; orijinal kimlik `uretici_model` + `tohum`'dur (`{model}-{tohum:06d}` = split dosyalarındaki id).

**Tamamlandı: 1099 kayıt** (ilk 60 `asr_uretim.jsonl`, kalan 1039 `asr_s1..s4.jsonl`; 4 paralel iş, her biri `data/raw_ses/sN` klasöründen). Hata yok. Rapor: `python -m eval.ses_raporu` → `eval/sonuc/ses_raporu.json`.
- Toplam **275 dk (4,6 saat)**; süre medyan 11,7 sn, %90 29,9 sn, max 60,4 sn; 109 kayıt >30 sn.
- Ses seviyesi: tepe medyan 0,70; 6 kayıt çok kısık, 1 kırpılmış (büyük ihtimalle normalizasyondan önceki ilk 60 kayıttan; doğrulanmadı).
- **ASR WER: ortalama %9,7, medyan %7,1** (edge-tts 9,4; voxcpm2 10,0). Kısa kayıtlarda WER daha yüksek (<10 sn: %12,0; >30 sn: %6,7).
- `data/test_real/` (gerçek test sesleri) pipeline'a asla girmez.

## 8. Sınıflandırıcı ve eğitim çöküşü

İlk deneme (381 kayıt, 5 epoch = 60 adım): `eval_f1_makro = 0` (model hiçbir sinyal tahmin etmiyor gibi göründü). Bulunan nedenler (**hipotez, eğitimle doğrulanmadı**):
1. Metrik sabit 0,5 eşiğiydi; seyrek 6 etiketli modelde olasılıklar 0,5 altında kalınca F1=0 görünür (aynı logda eşikler 0,3 çıkmıştı → model öğrenmişti).
2. Çok az adım ve kayıpta sınıf ağırlığı yok. (`warmup_steps=0.1` doğru: transformers 5.x'te float<1 oran demek; `warmup_ratio` bu sürümde YOK.)
3. `MAX_LEN=128` eğitim verisinin %4'ünü (31 kayıt) kesiyordu (en uzun 182 token).

**Yapılan düzeltmeler (commit `9d2c91f`):** sinyal başına ayarlı eşikle F1 ile model seçimi (sabit 0,5 ayrıca raporlanır), `AgirlikliTrainer` (BCE `pos_weight` = sqrt(neg/poz), [1,10]), varsayılan 15 epoch, **`MAX_LEN=192`**.
⚠ `MAX_LEN` Python (`classifier/common.py`) ve Android (`WordPieceTokenizer.kt`) arasında **aynı** olmalı. ONNX'i yeniden dışa aktarmak gerekir.

Eğitim: `python -m classifier.train --out outputs/clf2` (yerel GPU, RTX 4060, ~birkaç dk). Ardından `classifier.predict`/`evaluate`, `export_onnx`.
int8 nicemleme mock veride makro F1'i 0,92→0,86'ya düşürmüştü; gerçek veride **tekrar ölç**.

## 9. Evren API (LLM / TTS / ASR) — kritik öğrenmeler

`.env`: `LLM_API_KEY`, `LLM_BASE_URL=https://evren-llmapi.ssyz.org.tr/v1`, `LLM_MODEL=deepseek-v4.1-flash`, `ELEVENLABS_API_KEY`. (OpenAI uyumlu.)
Modeller: sohbet `deepseek-v4.1-flash`, `gemma-4-31b`, `glm-5.3`, `qwen3.8-flash-next`; TTS `voxcpm2` (sesler: deniz, ece, emre, kaan; `/v1/audio/speech`); ASR `qwen3-asr-1.7b` (30 sn pencere, `/v1/audio/transcriptions`); gömme, rerank, OCR vb.

- **Hız sınırı: hesap genelinde tüm modellerde toplam en fazla 4 eşzamanlı istek** (429). Üç modeli paralel çalıştırmak kazandırmaz.
- İstek başına sabit gecikme **5–55 sn** ve sunucu yüküne göre dalgalanır. Çözüm: **tek istekte N kayıt** (`--batch-size`), `--workers 4`. Bu, ~2 → ~8–15 kayıt/dk sağladı.
- Düşünen modeller `max_tokens`'ı düşünmeye harcar (300 token → boş yanıt). `generate.py` düşünmeyi kapatır (`chat_template_kwargs.enable_thinking=False`, `LLM_THINKING=1` ile açılır) ve `LLM_MAX_TOKENS` (varsayılan 3000) kullanır.
- Üretim komutu örneği:
  `LLM_MAX_TOKENS=9000 python -u -m data.generate --model deepseek-v4.1-flash --n 400 --seed 3000 --batch-size 6 --workers 4 --resume --out data/raw/ds_uzun.jsonl`
  `--resume` var olan tohumları atlar; yeni tohum aralığı kullanırsan çakışmaz. **taxonomy listelerini değiştirmek aynı tohumun parametrelerini değiştirir.**
- voxcpm2: `instructions` ile ses tarifi verilirse aynı konuşmacı garantisi yok (çeşitlilik için ~%30 kullanılıyor). Ses seviyesi tutarsız → normalize ediliyor.

## 10. Ortam ve tuzaklar (Windows + Git Bash)

- Python: `.venv/Scripts/python.exe` (proje kökünden). Konsol çıktısı için `PYTHONIOENCODING=utf-8`.
- `curl` ile Türkçe JSON göndermek "geçersiz UTF-8" hatası verir; Python kullan.
- `pkill` yok; arka plan işleri harness üzerinden (TaskStop) durdurulur. Python işlerini başlatırken `sys.executable` kullan (göreli yol `subprocess`'te bozulur).
- Python betiği dışarıdan `load_dotenv()` çağrılırsa `.env`'i betiğin klasöründen arar; tam yol ver.
- Heredoc içinde Python ile dosya yazarken `\n` kaçışları bozulabilir; kod dosyalarını doğrudan düzenle.
- Testler: `python -m pytest -q demo/test_demo.py scripts/test_scripts.py data classifier/test_classifier.py`.

## 11. Şu anki durum (2026-12-06 akşam)

**İlk gerçek model sonuçları** (`outputs/clf2/final`, 718 kayıtla eğitildi, 15 epoch; ham çıktılar `eval/sonuc/clf2_*.json`; eşikler val'de ayarlı):

| Küme | n | Dolandırıcı recall | Yanlış alarm | Kırmızı recall | Sinyal makro F1 |
|---|---|---|---|---|---|
| val | 132 | 0,91 | 0,00 | 0,90 | 0,77 |
| **test** (görülmemiş aileler: sahte_yatirim, sigorta) | 167 | **0,81** | **0,016** (1/63) | 0,73 | 0,74 |
| **test_model** (gemma üslubu, eğitimde yok) | 82 | **0,88** | 0,00 | 0,71 | 0,70 |

- Zayıf noktalar: `sifre_bilgi_talebi` recall ~0,50–0,56, `kurye_teslim` recall 0,55 (test_model), kırmızı recall ~0,71–0,73.
- Uyarı: tamamen **sentetik** veri, küçük test kümeleri (güven aralığı geniş), eşikler val'de seçildi. Gerçek sese genelleme **ölçülmedi**. Anahtar kelime tabanıyla (`classifier/keywords.py`) karşılaştırma henüz yapılmadı.
- Eğitim çöküşü hipotezi (ölçüm hatası + az adım) **doğrulandı**: aynı veriyle ayarlı eşikle F1 0,76; sabit 0,5 ile 0,72.
- **ASR gürültüsü sınıflandırıcıyı neredeyse hiç bozmuyor** (aynı kayıtlar, temiz metin vs ASR metni): val recall 0,91→0,91; test 0,81→0,83; test_model 0,88→0,84 (sinyal F1 0,70→0,66). ⚠ Bu **sentetik TTS + simüle telefon kanalı** üzerinde; gerçek yaşlı sesi ASR'ı daha çok bozar, bu sayı iyimserdir.
- Android **hiç derlenmedi**. Gerçek ses testi yok. Danışman bulunmadı. Başvuru dokümanı okunmadı.

## 12. Yapılacaklar (öncelik sırası)

1. Sınıflandırıcıyı iyileştir: `sifre_bilgi_talebi` ve `kurye_teslim` recall'u, kırmızı recall. Anahtar kelime tabanıyla karşılaştır. Çok tohumlu çalıştırıp güven aralığı ver. ASR (gürültülü) metniyle de test et.
2. Ses pipeline'ı bitince: toplam süre, uzun kayıtlarda WER, ses seviyesi kontrolü. ASR metniyle sınıflandırıcıyı da test et (gürültüye dayanıklılık).
3. **Masaüstü demo** (konuş → ASR → sınıflandırıcı → yeşil/sarı/kırmızı).
4. `export_onnx` (MAX_LEN=192) + int8 doğruluk kaybını ölç; Android derle ve telefonda dene.
5. **Gerçek ses testi:** gönüllülerle (rıza al), `eval/asr_test.csv` + `eval/audio/`, `python -m asr.asr_eval --lm`.
6. Turkcell hikâyesi ve iş modeli (operatör entegrasyonu, ölçek).
7. README'yi vitrine çevir (problem, mimari, demo, ölçümler, sınırlar, lisans/atıf); `eval/` altına sonuç tabloları.
8. `basvuru-dokumani.docx` oku, rapor iskeletini ona göre kur. Danışman bul (kullanıcı).
9. Demo videosu: Gemini/Veo için sahne sahne prompt hazırlandı (konsept animasyon olarak etiketlenmeli, gerçek demo ekran kaydı ayrıca).

## 13. Riskler ve açık konular

- **Tüm veri sentetik.** Sunumda dürüstçe belirt; gerçek ses testi bu itirazı kapatan tek şey.
- **Lisans:** seda-v0.2 CC-BY-SA-4.0 (atıf + aynı lisans). Chatterbox çıktıya Perth filigranı ekler. ElevenLabs/edge-tts çıktısını eğitimde kullanma şartları kontrol edilmedi. LLM çıktılarıyla veri seti paylaşımı için lisans dikkat gerektirir.
- **Anahtar güvenliği:** ElevenLabs ve Evren API anahtarları sohbette düz metin paylaşıldı → yarışma/hackathon sonrası **yenile**. `.env` yalnızca yerelde.
- Firebase (`FamilyNotifier`) hâlâ yerel yer tutucu.
- Android 10+ arka plandan Activity başlatamaz; tam ekran bildirim iznini kullanıcı elle vermeli (bazı üreticilerde).
