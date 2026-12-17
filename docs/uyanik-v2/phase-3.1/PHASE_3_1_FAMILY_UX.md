# UYANIK V2 — PHASE 3.1: FAMILY UX ("AİLEM")

**Phase:** Phase 3.1 — Family & Trusted Contacts Experience  
**Location:** `android/app/src/main/java/com/uyanik/app/ui/prototype/FamilyScreen.kt`  
**Visual Identity:** Modern Personal Security (warm alabaster `#F7F5F0`, deep navy `#122338`, restrained sage green `#1E5631`/`#EDF5EF`, 1dp hairline borders, uniform 24dp vector icons)

---

## 1. Screen Architecture & Information Hierarchy

1. **Header:** Eyebrow `"GÜVENİLİR ÇEVRE"`, heading `"Ailem"`, subtitle `"Yardıma ihtiyaç duyduğunuzda güvendiğiniz kişiler yanınızda."`, and minimal `"Ayarlar"` button routing to the preserved Phase 2.2 KVKK/setup view.
2. **Fail-Closed Recovery Panel (Conditional):** Shown automatically if `TrustedContactStore.loadWithStatus().status == ContactStorageStatus.NEEDS_RECOVERY`, explaining key invalidation in plain Turkish and offering `"Sıfırla ve Yeniden Ekle"`.
3. **Trusted Contacts (`"GÜVENDİĞİM KİŞİLER"`):**
   - **Empty State (`family_empty.png`):** Human-centered vector family icon, `"Henüz bir yakın eklemediniz."`, clear explanation, and primary `"Yakın Ekle"` button.
   - **Populated State (`family_contact_list.png`):** Clean compact hairline-bordered surface showing Name, **masked phone number** (`+90 532 ••• 00 01`), `"Cihaz içinde şifreli (AES-256-GCM)"` trust badge, and clear `"Düzenle"` and `"Sil"` actions.
4. **Add & Edit Forms (`family_add_contact.png`):**
   - Scrollable dialog with `"Ad Soyad"` and `"Telefon Numarası"` (`KeyboardType.Phone`), inline Turkish validation (blank name, invalid/premium/non-TR phone, duplicate check), followed by an **explicit `"Kaydetmeden Önce Onaylayın"` confirmation step** before persisting.
5. **Explicit Delete Confirmation:**
   - Explains clearly that the selected person will no longer be available as a trusted contact before calling `TrustedContactStore.clear()`.
6. **Restrained `"Yardım İste"` Flow (`family_help_request.png`):**
   - Supporting text: `"Bir yakınınızla iletişim kurun."` + `"Otomatik mesaj gönderilmez; onayınızdan sonra telefonunuzun mesaj ekranı açılır."`
   - 2-step user-controlled flow: **Select Contact** → **Explicit Confirmation (`"Yardım İsteğini Onaylayın"`)** → opens user's SMS app via `IntentFamilyNotifier.notifyRedAlert(emptySet())` (`ACTION_SENDTO` + `smsto:`).
