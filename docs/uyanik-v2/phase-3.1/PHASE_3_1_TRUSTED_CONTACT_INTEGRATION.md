# UYANIK V2 — PHASE 3.1: TRUSTED CONTACT & NOTIFICATION INTEGRATION

**Files Created / Modified:**
- `android/app/src/main/java/com/uyanik/app/ui/prototype/FamilyScreen.kt` *(Created)*
- `android/app/src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt` *(Modified — replaced Aile placeholder & wired Protect's `"Yardım İstiyorum"` to `PrototypeTab.AILE`)*
- `android/app/src/test/java/com/uyanik/app/FamilyScreenLogicTest.kt` *(Created)*

---

## 1. Exact Existing APIs Reused (Zero Rewrites)

| Existing Component | Exact Public APIs Used | Modified? |
|---|---|---|
| `TrustedContactStore` | `loadWithStatus()`, `save(name, phone)`, `clear()`, `recoverAndReset()` | **NO (Untouched)** |
| `SecurePrefsCipher` | Used transitively by `TrustedContactStore` (Android Keystore AES-256-GCM + field-bound AAD) | **NO (Untouched)** |
| `LocalDataCleaner` | Accessible via `"Ayarlar"` → preserved Phase 2.2 KVKK deletion screen | **NO (Untouched)** |
| `FamilyMessage` | `normalizePhone(raw)` for Turkish E.164 validation & masking | **NO (Untouched)** |
| `IntentFamilyNotifier` | `notifyRedAlert(emptySet())` (`ACTION_SENDTO` + `smsto:`, catches `ActivityNotFoundException`) | **NO (Untouched)** |

---

## 2. Architecture & Scope Notes

- **Single Encrypted Contact Store:** `TrustedContactStore` persists a single primary encrypted trusted contact (`yakin_ad_enc` / `yakin_tel_enc` under `uyanik_contact_aes_v1`). Per Phase 3.1 restrictions, no second contact database or plaintext SharedPreferences was created. `FamilyContactValidator` enforces duplicate detection against the stored contact on Add while permitting Edit of the existing contact.
- **Privacy & Masking:** Phone numbers are masked in UI display and confirmation dialogs (`+90 532 ••• 00 01`) to avoid unnecessary PII exposure. Zero names or phone numbers are logged.
- **User-Controlled Help Notification:** `"Yardım İste"` never sends SMS silently and adds neither `SEND_SMS` nor `INTERNET`. It opens the device's own SMS app with a prepared Turkish help message only after contact selection + explicit user confirmation, and displays a clear error banner if no SMS app is installed (`ActivityNotFoundException`).
