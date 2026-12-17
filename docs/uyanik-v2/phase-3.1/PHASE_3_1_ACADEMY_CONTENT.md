# UYANIK V2 — PHASE 3.1: ACADEMY CONTENT CATALOG

**Location:** `android/app/src/main/java/com/uyanik/app/ui/prototype/AcademyModels.kt`  
**Delivery Mode:** 100% locally bundled offline Turkish content (zero cloud/network dependencies).  
**Tone Governance:** Calm, clear, reassuring Turkish; never frightens elderly users and never makes absolute safety claims (verified by `AcademyLogicTest`).

---

## 1. Learning Categories (5) & Bundled Lessons (7)

| Category | Lesson ID | Title | Duration | Featured? |
|---|---|---|---:|---|
| **1. Telefon Dolandırıcılığı** | `telefon_polis_savci` | Telefonla Aradılar, Ne Yapmalıyım? *(Sahte polis ve savcı aramaları)* | 3 dk | **YES** |
| **1. Telefon Dolandırıcılığı** | `telefon_banka` | Banka Görevlisi Taklidi | 3 dk | No |
| **2. Sahte SMS ve Mesajlar** | `sms_kargo` | Sahte Kargo Mesajları | 2 dk | No |
| **2. Sahte SMS ve Mesajlar** | `sms_odul` | Ödül ve Hediye Dolandırıcılığı | 2 dk | No |
| **3. İnternet Güvenliği** | `internet_site` | Sahte İnternet Siteleri | 3 dk | No |
| **4. Para ve Bankacılık Güvenliği** | `banka_iban` | IBAN Üzerinden Para İsteme | 3 dk | No |
| **5. Günlük Hayatta Dolandırıcılık** | `gunluk_sifre` | Şifre ve Doğrulama Kodu Talepleri | 2 dk | No |

---

## 2. Standard Pedagogical Structure (Every Lesson)
1. **Örnek Durum (Realistic Scenario)**
2. **Ne Oldu? (Calm Explanation)**
3. **Dikkat İşaretleri (3 Concrete Warning Signs)**
4. **Ne Yapmalısınız? (3 Actionable Steps)**
5. **Kısa Bilgi Kontrolü (3-Option Knowledge Check + Explanation)**
6. **Tamamlama Geri Bildirimi (Completion Feedback + Progress Update)**

Every lesson also exposes `audioSegments(): List<String>` (4 spoken Turkish segments) consumed by `SpeechTts` for elderly-friendly (`0.85x` speed) play/pause/resume listening.
