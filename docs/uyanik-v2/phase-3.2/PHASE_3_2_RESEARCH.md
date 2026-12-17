# Uyanık V2 — Phase 3.2 Research Report
## SMS, URL & Unified Protection

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Scope:** Platform, policy, privacy, and technical research preceding Phase 3.2.1 (SMS Protection), Phase 3.2.2 (URL Protection), and Phase 3.2.3 (Unified Protection).

---

## 1. Executive Summary

To extend Uyanık V2 beyond call screening into SMS and URL protection without violating Google Play policy, Android 14/15 sideloading restrictions, KVKK data-minimization principles, or our offline-first `ManifestSecurityTest` invariants, **Phase 3.2.1 adopts a zero-permission, user-initiated SMS inspection model**:

1. **Manual typing or explicit paste** (`"Panodan Yapıştır"`) inside a dedicated SMS Protection screen.
2. **Android Sharesheet (`ACTION_SEND`, `text/plain`)** on `MainActivity` (`singleTop`), which **only pre-fills** the input box and never auto-scores or auto-opens URLs.

The existing `clf4` ONNX call-classification model is **explicitly excluded** from SMS analysis. Phase 3.2.1 implements an independent, deterministic, offline Turkish smishing pipeline.

---

## 2. Android SMS Access & Google Play Policy Research

| Access Mechanism | Permissions Required | Google Play Policy | Android 14/15 Sideloading | Privacy / KVKK | Verdict |
|---|---|---|---|---|---|
| Default SMS Handler | `READ_SMS`, `RECEIVE_SMS`, `SEND_SMS`, `WRITE_SMS` | Allowed only if app is a complete, primary SMS client | Requires user to replace Google Messages / Samsung Messages | Extremely broad; reads all personal SMS | **Rejected** — out of scope and high friction for 65+ users |
| Background SMS Reader | `READ_SMS`, `RECEIVE_SMS` | Restricted; requires **Anti-SMS Phishing exception** backed by externally audited track record / industry analyst reports | **Hard-restricted** by Android 13–15 restricted settings (greyed out until manually unlocked in App Info) | High exposure (reads bank OTPs, private family messages) | **Rejected** for Phase 3.2.1 |
| `NotificationListenerService` | `BIND_NOTIFICATION_LISTENER_SERVICE` | Sensitive; requires prominent disclosure | Hard-restricted for sideloaded apps on Android 13–15 | Reads notifications from *all* apps | **Rejected** — unnecessary blast radius |
| `AccessibilityService` | `BIND_ACCESSIBILITY_SERVICE` | Strictly prohibited for non-accessibility SMS scraping | Hard-restricted | Severe privacy risk | **Prohibited** by repository security baseline |
| **Manual Paste + `ACTION_SEND` (`text/plain`)** | **None (0 new permissions)** | Fully compliant; standard Android intent & clipboard pattern | **Works out of the box** on API 29–35, including sideloaded APKs | **Strict data minimization** — user selects exact single message | **Selected** |

### Key Platform Findings
- **Google Play Permissions Declaration:** Apps requesting `READ_SMS` or `RECEIVE_SMS` without being the default SMS handler are rejected unless approved under a narrow exception (e.g., Anti-SMS Phishing) requiring independent security audits and documented industry recognition.
- **Android 13–15 Restricted Settings (API 33–35):** Sideloaded APKs have `READ_SMS`, `RECEIVE_SMS`, and `SEND_SMS` disabled in system settings behind a manual *"Allow restricted settings"* toggle—an unacceptable failure mode for 65+ users during testing and rollout.
- **Android 13–15 Clipboard Access Toast:** Calling `ClipboardManager.getPrimaryClip()` displays a system-level notification (*"Uyanık panonuzdan yapıştırdı"*). Therefore, Uyanık **must never** read the clipboard on launch or focus change; it reads the clipboard **only** when the user explicitly taps `"Panodan Yapıştır"`, accompanied by a calm Turkish note explaining the system notification.
- **Android 10+ Background Clipboard Restriction (API 29+):** Background apps cannot read clipboard contents; only the focused foreground activity (or default IME) can read it.

---

## 3. Turkish Smishing Landscape & Detection Patterns

Common Turkish SMS phishing (*smishing*) campaigns targeting elderly users include:

1. **Kargo / Teslimat (Cargo & Delivery):** Fake PTT, Yurtiçi, Aras, MNG, or Sürat messages claiming an address update or small fee (*gümrük ücreti*, *teslimat ücreti*, *adresiniz eksik*).
2. **HGS / OGS / İcra / Vergi:** Fake unpaid toll or enforcement notices (*HGS borcunuz*, *icra takibi*, *haciz*, *hakkınızda dava*, *vergi iadesi*, *son gün*).
3. **e-Devlet / Sosyal Destek / İade:** Fake government assistance, aid-package, or refund links (*e-Devlet*, *sosyal yardım*, *destek ödemesi*, *iade tutarı*).
4. **Banka / Kart Bloke / Doğrulama:** Claims of blocked cards, suspicious transactions, or mandatory verification (*kartınız bloke*, *hesabınız askıya*, *şüpheli işlem*, *güvenlik doğrulaması*).
5. **Ödül / Çekiliş / Hediye:** Unsolicited prize claims (*tebrikler*, *kazandınız*, *çekiliş*, *hediye çeki*).
6. **Şifre / OTP / Doğrulama Kodu:** Requests to share or enter a 6-digit code, PIN, or CVV (*şifreniz*, *onay kodu*, *doğrulama kodunu paylaş*, *CVV*).
7. **Aciliyet / Baskı (Urgency):** Artificial time pressure (*acil*, *hemen*, *derhal*, *24 saat içinde*, *son şans*, *kapatılacaktır*).
8. **IBAN / Ön Ödeme:** Direct money-transfer pressure (`TR` + 24 digits or explicit `IBAN` request combined with transfer language).

### False-Positive Risk Analysis
Legitimate Turkish institutions (banks, PTT, Turkcell, Türk Telekom, Vodafone, e-Devlet) routinely send:
- **Alphanumeric sender headers** (e.g., `ZIRAAT`, `GARANTI`, `PTT`, `TURKCELL`, `E-DEVLET`).
- **Informational OTP messages** (e.g., *"Doğrulama kodunuz: 123456. Bu kodu kimseyle paylaşmayın."*).
- **Legitimate delivery notices** without suspicious URLs or fee pressure.

Therefore:
- Plain alphanumeric sender names **must not** be penalized in isolation—only when paired with suspicious URLs or smishing cues.
- Plain OTP messages containing **no URL** and **no urgency/impersonation/payment pressure** (especially when saying *"kimseyle paylaşmayın"*) must be suppressed from false-positive `SUSPICIOUS`/`HIGH_RISK` alerts and classified as `SAFE` (*"Bilinen Bir Tehdit Bulunamadı"*).

---

## 4. Why `clf4` Is Isolated from SMS

Per the Central Coordinator directive and Phase 2.2 Increment 4 audit findings:
- `clf4` (BERT ONNX FP32) was trained exclusively on **spoken phone-call transcripts** (`data/`), not SMS text containing URLs, alphanumeric headers, abbreviations, or OTP codes.
- Reusing `clf4` on SMS would introduce severe domain-shift errors, uncalibrated confidences, and unnecessary ~380 MB `ModelSlot` residency for a simple text check.
- SMS protection remains completely independent in package `com.uyanik.app.sms`, leaving `ClassifierRuntime`, `ModelSlot`, `esikler.json`, and `clf4` untouched.

---

## 5. URL & Unified Protection Research Preview (Deferred to 3.2.2 & 3.2.3)

- **Phase 3.2.1 (Current):** Lightweight, offline, ReDoS-safe URL extraction and indicator detection embedded inside the SMS analyzer (IPv4 literals, shorteners, risky TLDs, `xn--` punycode, `@` userinfo obfuscation, non-ASCII IDN homographs, Turkish brand lookalikes). URLs are displayed as **non-clickable** text with an explicit `"HTTPS güvenli olduğu anlamına gelmez"` notice.
- **Phase 3.2.2 (Deferred):** Standalone URL Protection module with full normalization, deeper lookalike/edit-distance analysis, redirect-chain caveat, safe preview, and optional user-consented privacy-preserving reputation lookup (only if explicitly approved).
- **Phase 3.2.3 (Deferred):** Unified Protection contract combining Call, SMS, and URL results under a single explainable presentation and local-only audit model.
