# Uyanık V2 — Domain C: Assistant Evolution Design

**Date:** 2026-12-17  
**Owning Files:** `AssistantScreen.kt`, `com.uyanik.app.safety.SafetyGuidanceEngine`.  
**Protected Components Preserved:** `LocalAiEngine` (`ModelSlot`), `ClassifierRuntime`, `MicRecognizer`, `SpeechTts`, `QuestionActivity` (ASR/TTS untouched), `AssistantInputPolicy`.

---

## 1. Honest Capability Boundary

`LocalAiEngine.shared.runClassifier(context, cleaned)` executes the `clf4` 6-signal multi-label BERT ONNX classifier (`Decision.decide(signals)` → `Alert.GREEN` / `YELLOW` / `RED`). **It is NOT a generative LLM.** Phase 3.4 will **never** fabricate open-ended AI chat capabilities or add cloud APIs.

## 2. Targeted Improvements

1. **Replace Misleading `"YEREL ÖNİZLEME"` Fallback (`AssistantScreen.kt:212–219`):**
   - Currently, if `runClassifier` throws (e.g., missing model asset or transient runtime error), the `catch` block outputs `"YEREL ÖNİZLEME"` with generic reassurance.
   - Replace with an explicit, calm, honest error state (`GuidanceOrigin.UNVERIFIED`, tag `"İNCELEME YAPILAMADI"`, clear message explaining the local model could not run + retry button + voice option).
2. **`GuidanceOrigin` Badge on Every Assistant Reply:**
   - Extend `AssistantMessage` with optional `origin: GuidanceOrigin` (default `GuidanceOrigin.UNVERIFIED`) so the user clearly distinguishes:
     - `MODEL_CLASSIFIER` (*"Model sınıflandırması (clf4)"*) — for valid call-description classifications.
     - `DETERMINISTIC_RULE` (*"Deterministik kural sonucu"*) — for explained SMS/URL results handed off via `OpenAssistantWithContext`.
     - `EDUCATIONAL_GUIDE` (*"Genel eğitim rehberi"*) — for suggested starter guidance or Academy lesson links.
     - `UNVERIFIED` (*"Değerlendirilemedi"*) — for `Unusable`, `TooShort`, `UnsupportedUrlOrSms`, or runtime exceptions.
3. **Structured Result Explanation (`OpenAssistantWithContext`):**
   - Accepts a **strictly redacted** `RedactedProtectionSummary` (allowlisted fields only — no raw SMS body, no raw URL query string, no phone numbers).
   - Generates a structured Turkish `SafetyGuidanceCard` using `SafetyGuidanceEngine` explaining what the category means, why the indicator flags matter, what to do next, and an optional `"İlgili Dersi Aç"` button linking to `AcademyCatalog`.
4. **Loading & Error Polish:**
   - Show a visible `LinearProgressIndicator` or calm `"Cihaz içinde inceliyorum..."` status row with `LiveRegionMode.Polite` while `isAnalyzingText == true`, and keep `AssistantInputPolicy` completely unweakened.
