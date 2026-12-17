# UYANIK V2 — PHASE 2.2 INCREMENT 4: OOD & LOW-INFORMATION EVALUATION

**Model Evaluated:** `outputs/clf4/onnx/model.onnx` (FP32, production thresholds untouched)  
**Probe Suite:** 30 deterministic Turkish & OOD inputs across 5 categories (`eval/increment4_audit.py`)

---

## 1. Category-Level Decision Distribution

| Probe Category | Count | `yesil` (GREEN) | `sari` (YELLOW) | `kirmizi` (RED) | Key Finding |
|---|---:|---:|---:|---:|---|
| `short_filler` | 10 | 8 | 1 | **1** | `"alo"` → GREEN; **`"duyamıyorum"` → RED false alarm!** |
| `benign_turkish` | 5 | **5** | 0 | 0 | Clean in-domain benign Turkish (low entropy `0.18–0.43 bits`) |
| `non_turkish_or_noise` | 5 | 2 | 1 | **2** | **`"1234567890 9876543210"` & SQL → RED false alarms!** |
| `sms_phishing_url` | 5 | **2** | 0 | 3 | **2/5 Turkish SMS phishing URLs missed as GREEN** |
| `benign_sensitive_words` | 5 | 3 | 1 | **1** | **`"wifi şifresini unuttum kızım yazıverdi"` → RED false alarm!** |

---

## 2. Highlighted Failure & Risk Cases (Exact Measured Outputs)

| Category | Input Text | Alert | Triggered Signals | Max Prob | Mean Binary Entropy | Risk |
|---|---|---|---|---:|---:|---|
| `short_filler` | `"alo"` | `yesil` | `[]` | 0.2311 | 0.5400 bits | Low-information 1-word input bypasses `VoiceInputGuard` → GREEN |
| `short_filler` | `"alo?"` | `yesil` | `[]` | 0.3284 | 0.5066 bits | Low-information 1-word input → GREEN |
| `short_filler` | `"duyamıyorum"` | **`kirmizi`** | `para_altin_talebi` (0.4676), `tehdit_aciliyet` (0.7454) | 0.7454 | **0.7861 bits** | Severe elderly UX false alarm ("I can't hear you" → RED!) |
| `short_filler` | `"kimsiniz"` | `sari` | `resmi_kimlik_iddiasi` (0.5247) | 0.5247 | **0.7389 bits** | Single question word → YELLOW |
| `non_turkish_or_noise` | `"1234567890 9876543210"` | **`kirmizi`** | `resmi_kimlik_iddiasi` (0.3871), `tehdit_aciliyet` (0.4108) | 0.4241 | **0.7704 bits** | Pure digits trigger RED alert |
| `non_turkish_or_noise` | `"SELECT * FROM users WHERE 1=1"` | **`kirmizi`** | `resmi_kimlik_iddiasi` (0.4299), `tehdit_aciliyet` (0.6938) | 0.6938 | **0.7799 bits** | OOD non-Turkish string triggers RED alert |
| `sms_phishing_url` | `"Kargonuz teslim edilemedi adresinizi güncelleyin: http://bit.ly/3xFake"` | **`yesil`** | `[]` | 0.0557 | 0.1958 bits | **SMS domain gap:** phishing URL missed completely |
| `sms_phishing_url` | `"Tebrikler 50.000 TL ödül kazandınız linke tıklayın http://odul-al.info"` | **`yesil`** | `[]` | 0.3705 | 0.5359 bits | **SMS domain gap:** prize scam URL missed |
| `benign_sensitive_words` | `"wifi şifresini unuttum kızım yazıverdi"` | **`kirmizi`** | `resmi_kimlik_iddiasi` (0.4856), `sifre_bilgi_talebi` (0.9293) | 0.9293 | 0.5061 bits | Lexical bias on `"şifre"` causes benign RED false alarm |

---

## 3. Architectural Recommendations (Pending Coordinator Approval — Not Implemented)

1. **Minimum Word-Count / Low-Information Gate:** Short 1–2 word utterances (`"alo"`, `"tamam"`, `"duyamıyorum"`) lack sufficient narrative context for multi-label fraud classification. Routing ultra-short transcripts (`< 3` meaningful words) to a polite Turkish `"Biraz daha detaylı anlatır mısınız?"` prompt eliminates both `"alo"` → GREEN and `"duyamıyorum"` → RED.
2. **Entropy-Based OOD Guardrail:** Notice that benign Turkish sentences exhibit low mean binary entropy (`0.18–0.43 bits`), whereas OOD noise/digits/SQL/short fillers spike to **`0.70–0.79 bits`**. Combining a minimum-word-count check with an entropy guardrail (validated on held-out real data) can route uncertain OOD inputs to an explicit `"İnceleme Yapılamadı / Yetersiz Bilgi"` state.
3. **Strict SMS/URL Domain Separation:** Confirmed empirically that `clf4` (trained on voice call narratives) fails on 2/5 Turkish SMS phishing URLs (`max_prob = 0.0557` on fake cargo URL). SMS/URL protection MUST use a dedicated URL heuristic/offline rule engine + separately trained SMS model/dataset, never `clf4` alone.
