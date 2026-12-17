# UYANIK V2 — PHASE 3.1: ACADEMY UX ("UYANIK AKADEMİ")

**Phase:** Phase 3.1 — Academy Experience & Unified Product Design  
**Location:** `android/app/src/main/java/com/uyanik/app/ui/prototype/AcademyScreen.kt`  
**Editorial Reference:** Android Compose Samples — `JetNews` (Apache-2.0 attributed)

---

## 1. Editorial Learning Experience

Rather than a repetitive card dashboard or gamified quiz app, `Uyanık Akademi` uses a calm, magazine-like editorial hierarchy tailored for 65+ readers:

1. **Homepage (`academy_home.png`):**
   - Eyebrow `"ÖĞRENME REHBERİ"`, heading `"Uyanık Akademi"`, subtitle `"Dolandırıcılık yöntemlerini tanıyın, kendinizi korumayı öğrenin."`.
   - Compact **Learning Progress Strip** (`%`, `LinearProgressIndicator`, completed & in-progress counts).
   - **Featured Lesson (`"Telefonla Aradılar, Ne Yapmalıyım?"`):** Distinctive soft-navy editorial block with `"3 dakika • Sesli destekli"`, status badge (`Temel Rehber` / `Devam Ediyor` / `Tamamlandı`), summary, and AAA white-on-navy `"Eğitime Başla"` button.
   - **Five Categories (`"KATEGORİLER"`):** Single hairline-bordered white surface listing all 5 categories with uniform 24dp vector icons, concise descriptions, completion count, and trailing chevron.
2. **Category View (`academy_category.png`):**
   - Back navigation (`"← Akademi"`), category title, and grouped lesson list showing duration and status (`Yeni` / `Devam Ediyor` / `Tamamlandı`).
3. **Lesson Reader (`academy_lesson.png` & `academy_quiz.png`):**
   - **Audio Learning Bar:** Reuses existing `SpeechTts` directly (`"Dinle"` / `"Duraklat"` / `"Devam Et"`, segment progress `1/4..4/4`, `DisposableEffect` cleanup — zero duplicate TTS engine).
   - **Six Structured Sections:** `1. ÖRNEK DURUM` (left-accent quote block), `2. NE OLDU?`, `3. DİKKAT İŞARETLERİ` (`Warning` icons), `4. NE YAPMALISINIZ?` (numbered steps), `5. KISA BİLGİ KONTROLÜ` (accessible quiz options + explanation), and `6. Eğitimi Tamamladınız` completion confirmation.
