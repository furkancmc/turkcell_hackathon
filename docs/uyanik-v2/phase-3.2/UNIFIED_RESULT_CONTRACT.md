# Uyanık V2 — Phase 3.2.3 Unified Result Contract

**Date:** 2026-12-17  
**Source:** `android/app/src/main/java/com/uyanik/app/protection/UnifiedProtectionModels.kt`, `UnifiedProtectionMapper.kt`

---

## 1. Shared Presentation Model (`UnifiedProtectionResult`)

| Field | Type | Description / Privacy Rule |
|---|---|---|
| `source` | `ProtectionSource` | `CALL` (*Çağrı Koruması*), `SMS` (*Mesaj Kontrolü*), `URL` (*Bağlantı Kontrolü*) |
| `provenance` | `ProtectionProvenance` | `VOICE_SESSION`, `MANUAL_INPUT`, `CLIPBOARD_PASTE`, `EXTERNAL_SHARE`, `SMS_EXTRACTED_URL` |
| `inputReference` | `String` | Strictly redacted/display-safe: `"Sesli çağrı incelemesi"`, `"SMS incelemesi (N bağlantı)"`, or URL `normalizedHost` only (no raw SMS body, phone numbers, or query strings) |
| `category` | `UnifiedRiskCategory` | `SAFE` (*Bilinen Bir Tehdit Bulunamadı*), `SUSPICIOUS` (*Dikkat Gerektiren İşaretler*), `HIGH_RISK` (*Yüksek Risk Tespit Edildi*), `UNKNOWN` (*Değerlendirilemedi*) |
| `explanation` | `String` | Plain Turkish explanation preserved from the source engine |
| `indicators` | `List<UnifiedIndicator>` | Each tagged with `IndicatorKind`: `TECHNICAL` (*Teknik belirti*), `HEURISTIC` (*Sezgisel uyarı*), `UNVERIFIED` (*Doğrulanamadı*) |
| `limitations` | `String` | Honest offline/engine limitation text |
| `recommendedActions` | `List<String>` | Actionable Turkish guidance |
| `timestampMs` | `Long` | Epoch milliseconds of evaluation |
| `engineScoreLabel` | `String` | Coarse engine-native band label (e.g., `"Çağrı motoru: Sarı"`, `"Bağlantı motoru: Yüksek belirti"`). **NO universal averaged numerical score.** |
| `sourceOriginNote` | `String?` | Optional provenance origin note formatted strictly from `ProtectionProvenance` enum labels (never free-form untrusted text) |

---

## 2. Deterministic Engine Mapping & Aggregation

- **Call:** `Alert.GREEN → SAFE`, `Alert.YELLOW → SUSPICIOUS`, `Alert.RED → HIGH_RISK`, `null → UNKNOWN`.
- **SMS:** 1:1 from `SmsRiskLevel`.
- **URL:** 1:1 from `UrlRiskLevel`.
- **Cross-Engine Aggregation (`aggregateStatus`):** Highest-severity precedence (**never averaged**):
  `HIGH_RISK > WARNING (SUSPICIOUS) > NO_KNOWN_THREAT (SAFE) > NOT_ANALYZED (empty or all-UNKNOWN)`.
