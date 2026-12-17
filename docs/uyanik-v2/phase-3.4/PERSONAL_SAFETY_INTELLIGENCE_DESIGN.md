# Uyanık V2 — Domain A: Personal Safety Intelligence Design

**Date:** 2026-12-17  
**Proposed Package:** `com.uyanik.app.safety` (pure, stateless Kotlin; zero I/O, zero `android.util.Log`, zero permissions).

---

## 1. Objective

Provide a minimal, controlled intelligence layer connecting **Protect**, **Assistant**, **Academy**, and **Family** using explicit, typed, non-PII contracts — without introducing a global event bus or a central PII store.

## 2. Core Components

1. **`SafetyContextSnapshot`** (transient, strictly non-PII, `remember`-only in `ProtectPrototypeScreen`):
   - `highestCategory: UnifiedRiskCategory?`
   - `eventCount: Int`
   - `lastSource: ProtectionSource?`
   - `lastIndicatorCodes: Set<String>` (bounded static enum/code strings only, e.g., `CARGO_FEE`, `IBAN_PAYMENT`, `BRAND_IMPERSONATION`)
   - *Explicitly excluded:* raw SMS body, raw URLs, normalized hostnames, phone numbers, sender strings, transcripts, timestamps.
2. **`GuidanceOrigin`**:
   - `MODEL_CLASSIFIER` (*"Model sınıflandırması (clf4)"*)
   - `DETERMINISTIC_RULE` (*"Deterministik kural sonucu"*)
   - `EDUCATIONAL_GUIDE` (*"Genel eğitim rehberi"*)
   - `UNVERIFIED` (*"Değerlendirilemedi"*)
3. **`SafetyGuidanceCard`**:
   - `titleTr: String`, `explanationTr: String`, `origin: GuidanceOrigin`, `stepsTr: List<String>`, `recommendedLessonId: String?`, `suggestedAction: SafetyHandoffAction?`.
4. **`SafetyGuidanceEngine`** (pure, stateless):
   - Maps `UnifiedProtectionResult` or `SafetyContextSnapshot` to a calm, plain-Turkish `SafetyGuidanceCard` using deterministic templates (never hallucinated prose).
   - Maps indicator codes to the relevant offline `AcademyCatalog` lesson ID (e.g., `CARGO_FEE → sms_kargo`, `PRIZE_SCAM → sms_odul`, `IBAN_PAYMENT → banka_iban`, `BRAND_IMPERSONATION` / `HOMOGRAPH_SCRIPT → internet_site`, `CREDENTIAL_ASK` / `CREDENTIAL_LURE → gunluk_sifre`, `resmi_kimlik_iddiasi → telefon_polis_savci`, `BANK_BLOCK → telefon_banka`).
5. **Family Handoff Constraint:**
   - `SafetyHandoffAction.OpenFamilyHelp(redactedCategory, redactedSource)` opens the `Aile` tab with **only** the coarse category and source channel — **never** raw SMS text, URLs, or phone numbers — and requires explicit user confirmation before launching `IntentFamilyNotifier` (`ACTION_SENDTO`).
