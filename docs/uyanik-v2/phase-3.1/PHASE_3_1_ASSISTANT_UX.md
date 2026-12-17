# UYANIK V2 — PHASE 3.1: UYANIK ASİSTAN UX & INTEGRATION

**Location:** `android/app/src/main/java/com/uyanik/app/ui/prototype/AssistantScreen.kt`  
**Inspiration:** Jetchat conversation & input-bar composition (`android/compose-samples`, Apache-2.0)  
**Design Principle:** Calm, trustworthy local personal security helper — zero robot avatars, zero AI sparkles, zero gradients, zero cloud APIs.

---

## 1. Screen Structure

1. **Calm Editorial Header:**
   - Quiet eyebrow label `"ÇEVRİMDIŞI YEREL YARDIMCI"`
   - Heading: `"Uyanık Asistan"` (`heading()`)
   - Supporting text: `"Aklınıza takılan bir konuda size yardımcı olayım."`
2. **Voice Interaction Area:**
   - Grounded surface with explicit `AssistantVoiceUiState` (`IDLE`, `LISTENING`, `PROCESSING`, `RETRY`), short Turkish guidance, and a large accessible `"Sesli Anlat"` button (`heightIn(min = 60.dp)`, AAA white text + `Mic` icon on deep navy `#143A5C`).
   - **Real Voice Integration (No Duplicate Mic Engine):** Tapping `"Sesli Anlat"` launches the existing hardened `QuestionActivity` (`EXTRA_POST_CALL = false`), reusing `QuestionViewModel` → `VoiceSessionCoordinator` → `LocalAiEngine.shared` (`ModelSlot` LRU=1) → `Sherpa-ONNX` → `VoiceInputGuard` → `SignalClassifier` → `Decision` → `SpeechTts`. Verified live in `screenshots/assistant_voice.png`.
3. **Suggested Quick-Start Questions (Not Fabricated History):**
   - Clean hairline-divided list of 5 Turkish shortcuts:
     - `"Şüpheli bir telefon aldım."`
     - `"Bana bir mesaj geldi."`
     - `"Benden para istediler."`
     - `"Bankadan aradıklarını söylediler."`
     - `"Yakınımdan yardım istiyorum."`
4. **Offline Local Text Interaction:**
   - Bottom-docked large `OutlinedTextField` (`heightIn(min = 56.dp)`) + `"Gönder"` icon button (`heightIn(min = 56.dp)`).
   - On submission (via keyboard or tapping a suggested question):
     1. Checks `VoiceInputGuard.isUsableTranscript(text)` first (preventing false-GREEN on blank/unusable text).
     2. Invokes `LocalAiEngine.shared.runClassifier(context, text)` off the Main thread (`Dispatchers.Default`).
     3. Renders a calm, structured Turkish local analysis response (`YÜKSEK RİSK — DİKKAT` / `DİKKATLİ OLUN` / `BİLİNEN TEHDİT BULUNAMADI`), listing matched `Decision.DESCRIPTIONS` signals and explicitly stating `"Cihaz içi yerel inceleme • İnternet kullanılmadı"`.
   - Verified live on Pixel 6 API 35 emulator in `screenshots/assistant_text.png` (tapping `"Benden para istediler."` produced a real on-device `YÜKSEK RİSK — DİKKAT` card).
