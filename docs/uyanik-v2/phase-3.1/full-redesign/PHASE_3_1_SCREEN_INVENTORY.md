# UYANIK V2 — PHASE 3.1: SCREEN & NAVIGATION INVENTORY

---

## 1. Complete Screen Inventory

| Screen / Module | File | Key Capabilities & Integrations |
|---|---|---|
| **Root Single-Activity Host** | `MainActivity.kt` (94 lines) | Edge-to-edge light system bars; routes between 4-tab `ProtectPrototypeScreen` and `SettingsPrivacyScreen`; launches real `QuestionActivity`. |
| **1. Koruma (Protect)** | `ProtectPrototypeApp.kt`, `ProtectComponents.kt` | Editorial header, 4-state `SecurityStatusCard` (with preview cycler), unified 3-row action surface (`Bir Aradı` → real `QuestionActivity`, `Bir Mesaj Geldi` → `Asistan`, `Yardım İstiyorum` → `Aile`), quiet `"Son İşlemler"`. |
| **2. Asistan (Uyanık Asistan)** | `AssistantScreen.kt` | Calm helper, `"Sesli Anlat"` → real `QuestionActivity`, 5 quick-start prompts, bottom text bar guarded by `AssistantInputPolicy` (blocks blank, URL/SMS, and `<3`-word inputs before offline `LocalAiEngine.shared.runClassifier()`). |
| **3. Aile (Family)** | `FamilyScreen.kt` | Reuses `TrustedContactStore` (AES-256-GCM) & `IntentFamilyNotifier` (`ACTION_SENDTO` `smsto:`). Masked phone display, fail-closed `NEEDS_RECOVERY` banner, scrollable Add/Edit with pre-save confirm, explicit Delete confirm, 2-step `"Yardım İste"`. |
| **4. Akademi (Academy)** | `AcademyScreen.kt`, `AcademyModels.kt`, `AcademyProgressStore.kt` | Editorial homepage, non-PII local progress strip, featured lesson, 5 categories, 7 offline lessons, segment-based `SpeechTts` play/pause/resume, interactive quizzes, completion feedback. |
| **5. Ayarlar ve Gizlilik (Settings & KVKK)** | `SettingsPrivacyScreen.kt` *(New)* | Replaces legacy `MainActivity` settings: Call-Screening Role, Permissions, Call Stats, Reset Safe Numbers, Keystore recovery, KVKK Notice, confirmed `"Tüm Yerel Verileri Sil"` (exact `LocalDataDeletionResult` error reporting), App Info. |
| **Voice Assistant Activity** | `QuestionActivity.kt`, `AlertScreens.kt` *(Preserved)* | Non-exported (`exported=false`), `LockScreenGuard`, `VoiceSessionCoordinator`, `VoiceInputGuard` false-GREEN prevention, `ModelSlot` LRU=1. |

---

## 2. Navigation Map
- **Primary Tabs (`UyanikBottomNavigation` with `Crossfade`):** `Koruma` *(default)* ↔ `Asistan` ↔ `Aile` ↔ `Akademi` (4-column `<1.5x`, adaptive 2×2 grid `>=1.5x`).
- **Secondary Routes:** `"Ayarlar"` (from `Koruma` or `Aile`) → `SettingsPrivacyScreen` (`"← Koruma Ekranına Dön"`). `"Bir Aradı"` / `"Sesli Anlat"` → `QuestionActivity`. Academy internal sealed routes: `Home` → `Category` → `Lesson`.
