# Uyanık

Telefon dolandırıcılığına karşı Türkçe, cihaz üzerinde çalışan yapay zekâ.

Şüpheli bir görüşme bittiğinde Android uygulaması kullanıcıya sesli olarak
"Arayan kendini polis, savcı ya da banka görevlisi olarak tanıttı mı? Sizden para,
altın ya da bilgi istedi mi?" diye sorar. Cevap internetsiz işlenir ve ses kaydedilmez.

## Hat

VAD → akışlı Türkçe ASR (seda-v0.2, sherpa-onnx) → çok etiketli sinyal sınıflandırıcı
(ytu-ce-cosmos/turkish-small-bert-uncased, ONNX int8) → iki kademeli uyarı
(sarı: kullanıcıya hatırlatma, kırmızı: güçlü sinyallerde yakına bildirim).

## Sinyal etiketleri

`resmi_kimlik_iddiasi`, `para_altin_talebi`, `gizlilik_telkini`, `tehdit_aciliyet`,
`sifre_bilgi_talebi`, `kurye_teslim`

## Dizin yapısı

| Dizin | İçerik |
|---|---|
| `data/` | taxonomy, sentetik veri üretimi, doğrulama, bölme |
| `asr/` | seda modelleri ve WER ölçümü |
| `classifier/` | anahtar kelime tabanı, BERT ince ayar, değerlendirme, ONNX |
| `tts/` | Chatterbox ile seslendirme, gürültü ekleme, geri çevirme |
| `eval/` | değerlendirme dosyaları |
| `teacher/` | LLM karşılaştırma ve LoRA |
| `android/` | Kotlin + Jetpack Compose uygulaması |

## Kurulum

```
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
copy .env.example .env   # ve anahtarı doldurun
```

Gizli anahtarlar yalnızca `.env` içinde durur, repoya girmez.
