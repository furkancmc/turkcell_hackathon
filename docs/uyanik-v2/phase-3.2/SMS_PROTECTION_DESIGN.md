# Uyanık V2 — Phase 3.2.1 SMS Protection Design

**Date:** 2026-12-17  
**Package:** `com.uyanik.app.sms` & `com.uyanik.app.ui.prototype.SmsProtectionScreen`

---

## 1. Data Models (`SmsModels.kt`)

- `SmsInput(sender: String = "", body: String = "", fromExternalShare: Boolean = false)`
- `SmsRiskLevel`:
  - `SAFE` → Displayed as **"Bilinen Bir Tehdit Bulunamadı"** (never `"Güvenli"`).
  - `SUSPICIOUS` → Displayed as **"Dikkat Gerektiren İşaretler"**.
  - `HIGH_RISK` → Displayed as **"Yüksek Riskli Mesaj"**.
  - `UNKNOWN` → Displayed as **"Değerlendirilemedi"**.
- `SmsReason(code: String, title: String, detail: String, weight: Int)`
- `ExtractedUrl(raw: String, host: String, isHttps: Boolean, flags: List<String>, riskScore: Int)`
- `SmsAnalysisResult(risk: SmsRiskLevel, score: Int, confidenceLabel: String, reasons: List<SmsReason>, extractedUrls: List<ExtractedUrl>, recommendedActions: List<String>, limitations: String, wasTruncated: Boolean)`

---

## 2. Deterministic Scoring & Thresholds (`SmsAnalyzer.kt`)

### Step 1 — `SmsNormalizer`
- Constant `MAX_LENGTH = 4096`.
- `safeTruncate(text, 4096)` (avoids cutting in the middle of a UTF-16 surrogate pair).
- `Normalizer.normalize(pre, Normalizer.Form.NFKC)`.
- Filter characters: replace `\r`, `\n`, `\t` with space; drop `Character.CONTROL` (`Cc`), `Character.FORMAT` (`Cf`), and any unpaired surrogate (`Character.isSurrogate(c)` where neighbor is not matching pair).
- `safeTruncate(cleaned, 4096)` again (blocks NFKC expansion bombs such as `ﷺ`).
- Turkish lowercase: map `'İ' -> 'i'`, `'I' -> 'ı'`, then `lowercase(Locale.forLanguageTag("tr-TR"))`.
- Collapse consecutive whitespace to a single space and trim.

### Step 2 — `SmsUrlExtractor`
- Splits the **normalized** (and also original case-preserving pre-lowercase for display, cleaned of `Cc`/`Cf`) text on whitespace.
- Strips trailing punctuation (`.,;:!?)"]'>`).
- Matches either explicit `http://` / `https://` / `www.` prefixes or linear `host.tld(/path)?` tokens (no nested quantifiers, no catastrophic backtracking).
- Inspects `host` and `raw` for:
  - `IPV4_HOST` (+35): e.g. `http://192.0.2.1/login`
  - `AT_USERINFO` (+35): `@` inside authority (e.g. `https://edevlet.gov.tr@evil.xyz`)
  - `PUNYCODE` (+30): `xn--` label
  - `IDN_HOMOGRAPH` (+25): non-ASCII characters in host
  - `URL_SHORTENER` (+20): `bit.ly`, `tinyurl.com`, `t.co`, `cutt.ly`, `is.gd`, `rb.gy`, `shorturl.at`
  - `RISKY_TLD` (+20): `.xyz`, `.top`, `.cc`, `.click`, `.info`, `.online`, `.shop`, `.link`, `.icu`, `.vip`
  - `BRAND_LOOKALIKE` (+35): contains Turkish institutional token (`edevlet`, `e-devlet`, `turkiye-gov`, `hgs`, `ogs`, `ptt`, `kargo`, `yurtici`, `aras`, `mng`, `ziraat`, `garanti`, `isbank`, `vakif`, `halkbank`, `akbank`, `yapikredi`, `banka`) while **not** ending with an official allowlisted suffix (e.g. `turkiye.gov.tr`, `ptt.gov.tr`, `ziraatbank.com.tr`, `garantibbva.com.tr`, `isbank.com.tr`, `vakifbank.com.tr`, `halkbank.com.tr`, `akbank.com`, `yapikredi.com.tr`, `kgm.gov.tr`, `turkcell.com.tr`, `turktelekom.com.tr`, `vodafone.com.tr`, `yurticikargo.com`, `araskargo.com.tr`, `mngkargo.com.tr`).
  - Plain non-allowlisted URL with no specific indicator gets a baseline `+10` (`EXTERNAL_LINK`) only when combined with other cues, or `+5` on its own so a benign `"haber için ornek.com"` doesn't falsely spike to `HIGH_RISK`.

### Step 3 — `SmsSenderAnalyzer`
- Optional `sender` (normalized, capped at 64 chars).
- Foreign prefix: starts with `+` or `00` and is **not** Turkish `+90` / `0090` → `+15` (`FOREIGN_SENDER`).
- Premium line: digits starting with `0900` or `0888` → `+25` (`PREMIUM_SENDER`).
- Alphanumeric official brand spoof: sender matches a known Turkish brand/institution keyword **AND** (`hasSuspiciousUrl || hasSmishingCue`) → `+20` (`SENDER_BRAND_MISMATCH`). Never triggered in isolation.

### Step 4 — `SmsContentAnalyzer`
Applies lightweight GSM-7 Turkish diacritic folding (`ç→c, ğ→g, ı→i, ö→o, ş→s, ü→u`) on the lowercased string so both UTF-8/UCS-2 and ASCII-stripped GSM-7 SMS messages are matched consistently. Rule categories:
- `CARGO_FEE` (+20): kargo/teslimat/paket + (ücret/ödeme/gümrük/adres/güncelle/askıda/iade)
- `HGS_LEGAL` (+25): hgs/ogs + (borç/ceza/ödeme/icra/son gün) OR icra takibi/haciz/hakkınızda dava/uzlaşma dosyası/vergi iadesi
- `EDEVLET_AID` (+25): e-devlet/edevlet/sosyal yardım/destek ödemesi/iade tutarı/maliye
- `BANK_BLOCK` (+25): kartınız bloke/hesabınız askıya/şüpheli işlem/güvenlik doğrulaması/limit artırımı/aidat iadesi
- `PRIZE_SCAM` (+20): tebrikler/kazandınız/çekiliş/hediye çeki/büyük ödül
- `CREDENTIAL_ASK` (+25): şifreniz/pin kodu/cvv/kart numarası/kodu paylaş/kodunu gönder/kodunuzu girin
- `URGENCY` (+15): acil/hemen/derhal/son gün/son şans/24 saat/kapatılacaktır/iptal edilecektir
- `IBAN_PAYMENT` (+25): regex `\btr\s*\d{2}[\s\d]{16,30}\b` OR (`iban` + `gönder`/`havale`/`eft`/`yatır`/`ödeme`)
- `BENIGN_OTP_MARKER` (boolean): message contains `doğrulama kodu` / `onay kodu` / `tek kullanımlık` AND a 4–8 digit code AND (`kimseyle paylaşmayın` / `paylaşmayınız` / `siz başlatmadıysanız`).

### Step 5 — `SmsThreatScorer`
1. **UNKNOWN guard:** If `normalizedBody.isBlank()` OR (`meaningfulWordCount < 3 && extractedUrls.isEmpty()`) → return `UNKNOWN`.
2. **FP Suppression (Benign OTP):** If `extractedUrls.isEmpty()` AND `isBenignOtp` AND no pressure/impersonation categories (`HGS_LEGAL`, `EDEVLET_AID`, `PRIZE_SCAM`, `URGENCY`, `IBAN_PAYMENT`, `CARGO_FEE`, `CREDENTIAL_ASK` absent) → return `SAFE` (score `0`).
3. **Total score:** Sum of max URL risk score (capped at 55) + sender weights + content weights + `+15` URL-with-lure synergy bonus (when `hasSuspiciousUrl && content.reasons.isNotEmpty()`), clamped to `0..100`.
4. **Mapping:**
   - `score >= 50` → `HIGH_RISK` (confidence: `"Yüksek belirti"`)
   - `score in 25..49` → `SUSPICIOUS` (confidence: `"Orta belirti"`)
   - `score in 0..24` → `SAFE` (confidence: `"Düşük belirti — bilinen tehdit yok"`)

---

## 3. UI Design (`SmsProtectionScreen.kt`)

- Follows **Sakin Güven** tokens (`WarmCream`, `CardWhite`, `CardBorder`, `DeepInk`, `MutedSlate`, `TrustNavy`, `SafeGreen`, `CautionAmberDark`, `DangerRed`, `UyanikShapes`, `UyanikIcons`).
- Top back row (`UyanikIcons.ArrowBack` + `"Koruma Ekranına Dön"`, `heightIn(min = 48.dp)`).
- Header: `"UYANIK · MESAJ KORUMASI"` / `"Bir Mesaj Geldi"` / concise Turkish subtitle.
- External share banner (when `fromExternalShare == true`): `"Bu metin başka bir uygulamadan paylaşıldı. İncelemeden önce kontrol edin."`
- Optional `Gönderen (İsteğe Bağlı)` `OutlinedTextField`.
- `Mesaj Metni` multi-line `OutlinedTextField` (soft-capped to 4096 chars).
- Action buttons:
  - `"Panodan Yapıştır"` (explicit tap only; reads `ClipboardManager`; shows brief note explaining Android's paste toast).
  - `"Mesajı İncele"` (primary `TrustNavy` button; runs `SmsAnalyzer.analyze` deterministically).
  - `"Temizle"` (clears sender, body, result, and external-share flag from memory).
- Result panel:
  - Icon + heading + status badge + confidence label + `liveRegion = LiveRegionMode.Polite`.
  - `"Neden bu sonuç verildi?"` bulleted list.
  - `"Mesajdaki Bağlantılar"` — rendered as **non-clickable** monospace-like plain text with flag badges and explicit `"Bağlantının https:// ile başlaması güvenli olduğu anlamına gelmez."` notice.
  - `"Ne Yapmalısınız?"` actionable Turkish guidance.
  - `"Sınırlamalar"` honest caveat noting this is an offline rule-based check, not a guarantee.
