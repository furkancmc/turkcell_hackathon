# Uyanık V2 — Security & Privacy Assessment

**Audit Date:** 2026-12-15  
**Auditor Note:** The assigned EVREN security specialist (`glm-5.3`) **timed out on two independent attempts** (`max_tokens=2048` and `max_tokens=1500`; documented in `UYANIK_V2_EVREN_MODEL_REVIEWS.md`). No GLM output was fabricated. All findings below are **independently verified directly from repository source files** by the Lead Orchestrator, cross-checked against relevant security observations raised by GEMMA, DEEPSEEK, and QWEN.

---

## 1. Mandatory Privacy & Least-Privilege Constraints Audit

| Mandatory Constraint | Status | Verified Evidence |
|---|---|---|
| No `READ_SMS` | **PASS** | Absent from `android/app/src/main/AndroidManifest.xml` and `src/debug/AndroidManifest.xml`. |
| No `AccessibilityService` | **PASS** | No `BIND_ACCESSIBILITY_SERVICE` permission or service declared. |
| No `READ_CALL_LOG` | **PASS** | Absent from manifest; incoming numbers are read transiently via `CallScreeningService` (`Call.Details.handle`). |
| No `INTERNET` permission | **PASS** | Absent from manifest. Zero network calls in Android code. |
| No `SEND_SMS` (no silent SMS) | **PASS** | Uses `Intent.ACTION_SENDTO` + `smsto:` so the user explicitly reviews and sends via their own SMS app. |
| No external transmission of real call/SMS content | **PASS** | All ASR (`seda-v0.2`) and classification (`clf4`) execute locally on-device. PCM audio stays in RAM only (`MicRecognizer.kt`). |
| No exposed API keys or credentials | **PASS** | `.env` is in `.gitignore`; `.env.example` has blank values; `scripts/elevenlabs_client.py` masks keys in errors. |
| Deny-by-default & minimal PII storage | **PARTIAL** | Raw caller numbers are not stored, but salt + 64-bit hashes and trusted contact PII are stored in plaintext `SharedPreferences` (see findings below). |

---

## 2. Security & Privacy Findings by Severity

### HIGH Severity

#### [SEC-H1] Weak Phone Number Hashing with Co-Located Plaintext Salt (`CallTracker.kt`, `CallPolicy.kt`)
- **Evidence:** `CallTracker.kt:96-102` stores the random UUID salt (`tuz`) in the **exact same plaintext `SharedPreferences("uyanik_calls")`** file as `son_hash` and `guvenli_hashler`. `CallPolicy.kt:35-39` computes a single-round SHA-256 truncated to 16 hex chars (64 bits) of `salt + number.trim()`.
- **Risk:** Turkish mobile phone numbers have a tiny keyspace (~10^8–10^9 numbers). Anyone with local filesystem/root/forensic access to `uyanik_calls.xml` can brute-force all whitelisted phone numbers in seconds using the co-located `tuz`.
- **Remediation:** Normalize numbers to E.164 first, use **HMAC-SHA256** (full 256-bit) with a key stored in **Android Keystore** (`KeyGenParameterSpec` / `HmacSHA256`), and migrate storage to Android Keystore-backed encrypted preferences/DataStore.

#### [SEC-H2] Exported `CallStateReceiver` Without Permission Guard (`AndroidManifest.xml:42-46`)
- **Evidence:** `<receiver android:name=".call.CallStateReceiver" android:exported="true">` has no `android:permission` attribute.
- **Risk:** While `ACTION_PHONE_STATE_CHANGED` is a system-protected broadcast when sent implicitly, an exported receiver without a permission guard can still be invoked via an **explicit component Intent** by any malicious app on the device — allowing spoofing of `OFFHOOK`/`IDLE` transitions, triggering fake full-screen `QuestionActivity` popups (DoS / phishing overlay confusion for elderly users), or cancelling `OngoingCallGuardReceiver` alarms.
- **Remediation:** Guard the receiver or validate state transitions against `TelephonyManager` / `CallScreeningService` state, or migrate active-call state observation to a scoped `TelephonyCallback` where feasible. At minimum, verify whether `android:permission="android.permission.MODIFY_PHONE_STATE"` or system-broadcast checks can restrict spoofed explicit intents without breaking OS delivery on Android 10–15 (test on physical devices).

#### [SEC-H3] Unvalidated `trusted.phone` Passed to `ACTION_DIAL` (`QuestionActivity.kt:64-68`, `TrustedContactStore.kt:18-23`)
- **Evidence:** `TrustedContactStore.save()` performs zero validation on `name` or `phone`. `FamilyMessage.normalizePhone()` strictly enforces Turkish `+90` 10-digit mobile/landline numbers (explicitly rejecting `8xx`/`9xx` premium-rate lines and foreign prefixes) for SMS, **but `QuestionActivity.kt:66` bypasses it**, passing raw `trusted.phone` directly into `Uri.parse("tel:" + Uri.encode(trusted.phone))`.
- **Risk:** An accidental typo or malicious/social-engineered input (e.g., premium-rate `0900`/`0888` or USSD-like strings) is accepted by `TrustedContactStore` and dialed on a red alert; also crashes with `ActivityNotFoundException` on devices without a dialer.
- **Remediation:** Validate and E.164-normalize phone numbers at input time in `TrustedContactDialog` / `TrustedContactStore.save()`, enforce `FamilyMessage.normalizePhone()` before `ACTION_DIAL`, and wrap `startActivity` in `try/catch (ActivityNotFoundException)`.

#### [SEC-H4] Lock-Screen Exposure of Sensitive Actions (`AndroidManifest.xml:24-29`, `QuestionActivity.kt`)
- **Evidence:** `QuestionActivity` sets `android:showWhenLocked="true"` and `android:turnScreenOn="true"`, and renders `onMarkSafeCaller` (modifies whitelist), `onCallRelative`, `onMessageRelative` (reveals trusted contact name), and live ASR transcript while the device may still be locked.
- **Risk:** Physical bystander or opportunistic attacker could tap `"Tanıdığımdı, Bir Daha Sorma"` on a locked phone to whitelist a scammer's number, or view the trusted contact's name.
- **Remediation:** Require keyguard dismissal (`KeyguardManager.requestDismissKeyguard`) before mutating the safe-caller whitelist (`markLastCallerSafe`) or launching external dial/SMS intents, while keeping the passive warning visible for emergency legibility.

---

### MEDIUM Severity

#### [SEC-M1] Plaintext Storage of Trusted Contact PII & Call Metadata (`TrustedContactStore.kt`, `CallTracker.kt`)
- **Evidence:** `uyanik_yakin.xml` stores trusted contact name and phone number in plaintext; `uyanik_calls.xml` stores unknown call counts, durations, timestamps, and hashes in plaintext.
- **Remediation:** Encrypt with Android Keystore-backed `EncryptedSharedPreferences` or Tink-encrypted Jetpack DataStore.

#### [SEC-M2] Missing Android 12+ `dataExtractionRules` (`AndroidManifest.xml:12`)
- **Evidence:** `android:allowBackup="false"` is set (good for Android <=11), but `android:dataExtractionRules` is not configured for Android 12+ (`targetSdk = 35`), where device-to-device (D2D) transfers use separate XML rules.
- **Remediation:** Add `android:dataExtractionRules="@xml/data_extraction_rules"` explicitly excluding `uyanik_calls` and `uyanik_yakin` from both cloud backup and device transfer.

#### [SEC-M3] Adversarial Unicode Evasion & Unbounded Input in `WordPieceTokenizer.kt`
- **Evidence:** Unlike Python's `classifier/wordpiece_ref.py:24`, `WordPieceTokenizer.kt:63` does **not** strip Unicode `Cc`/`Cf` control/format characters (e.g., zero-width space `\u200B`, soft hyphen `\u00AD`, RTL override `\u202E`). Additionally, `lowerTr()` runs `Regex("\\s+")` on unbounded input strings.
- **Risk:** For future Android Sharesheet SMS/URL ingestion, attackers routinely inject invisible Unicode characters into keywords (`"p\u200bara"`, `"ş\u200bifre"`) to force `[UNK]` tokens and evade detection. Very large shared text blobs could also cause CPU/memory spikes during regex splitting.
- **Remediation:** Strip `Character.CONTROL` (`Cc`) and `Character.FORMAT` (`Cf`) characters in `WordPieceTokenizer.kt`, normalize NFKC where appropriate for SMS/URLs, and enforce a strict character length cap (e.g., 4,096 chars) before tokenization.

#### [SEC-M4] Release Build Minification Disabled (`android/app/build.gradle.kts:19`)
- **Evidence:** `release { isMinifyEnabled = false }`.
- **Risk:** Leaves full symbols, internal method names, and debuggable-adjacent metadata in release APKs; also bloats APK size.
- **Remediation:** Enable `isMinifyEnabled = true` and `isShrinkResources = true` for `release`, with verified ProGuard rules for `onnxruntime-android` and `sherpa-onnx`.

---

### LOW Severity

#### [SEC-L1] Raw Exception Message Surfaced in UI (`QuestionActivity.kt:150`)
- **Evidence:** `Phase.Failed("Model dosyaları bulunamadı ya da çalışmadı: ${e.message}")`.
- **Risk:** Minor internal information disclosure and confusing technical English stack/exception strings shown to 65+ elderly users.
- **Remediation:** Show a calm, localized Turkish error message to the user and log sanitized error codes only in debug builds.

#### [SEC-L2] Acoustic Feedback Loop During Voice Capture (`QuestionActivity.kt:99`)
- **Evidence:** `onRepeatQuestion` triggers `tts.say(activeQuestion)` while `MicRecognizer.listen()` is active, feeding scam keywords from the app's own prompt into the microphone.
- **Risk:** Self-induced false-positive `RED` alert causing unnecessary panic for an elderly user.
- **Remediation:** Pause/restart microphone capture around `onRepeatQuestion`, or disable repeat while actively recording.

---

## 3. Future Android Sharesheet SMS & URL Attack Surface Analysis

Evaluating user-initiated SMS inspection via Android Sharesheet (`ACTION_SEND`, `text/plain`) without `READ_SMS`:
- **Privacy Advantage:** Zero background SMS access; the app only sees the exact message the user explicitly chooses to share, fully compliant with Google Play's restricted-permissions policy and KVKK data minimization.
- **New Attack Surfaces to Mitigate Before Implementation:**
  1. **Untrusted Intent Payload:** Any app can fire `ACTION_SEND` with huge `EXTRA_TEXT` (megabytes), null extras, or malicious MIME types. *Mitigation:* strict null/length caps (e.g., truncate at 2,000–4,000 chars), never render shared text as HTML/WebView, never auto-open or click links (`Linkify` disabled!).
  2. **URL Parsing Vulnerabilities:** Never issue HTTP/DNS requests (keeps `INTERNET` absent). Parse URLs strictly with hardened regex + `java.net.URI` / RFC 3986 parser, guarding against ReDoS, `@` userinfo spoofing (`https://edevlet.gov.tr@evil.xyz`), Punycode (`xn--`), and Cyrillic/Turkish confusable homoglyphs.
  3. **Unicode Obfuscation:** Mandatory `Cc`/`Cf` stripping and confusable normalization prior to SMS classification.
  4. **Zero Persistence:** Shared SMS text must be analyzed in RAM only and never written to disk, logs, or analytics.

---

## 4. Offline Security Guarantees & Compliance (KVKK / Google Play)

- **Offline Guarantee:** Enforced at the OS sandbox level by omitting `android.permission.INTERNET` from `AndroidManifest.xml`. This is Uyanık's strongest architectural trust property and should be protected by an automated CI manifest-check test.
- **Google Play Sensitive Permissions Readiness:**
  - `ROLE_CALL_SCREENING` + `READ_CONTACTS` + `READ_PHONE_STATE` + `RECORD_AUDIO` + `USE_FULL_SCREEN_INTENT` all require clear, prominent in-app disclosures and Play Console declarations (especially `USE_FULL_SCREEN_INTENT` on Android 14+, which is restricted to calling/alarm apps by default unless granted by user or approved).
- **KVKK Readiness:** Repo includes a draft consent form for user testing (`docs/kullanici_dogrulama/rizaname.md`), but in-app KVKK privacy notice ("Aydınlatma Metni") and explicit onboarding consent screen are not yet implemented in `MainActivity.kt`.
- **Model Licensing:** `seda-v0.2` is `CC-BY-SA-4.0` (attributed in `MainActivity.kt:375`), requiring share-alike compliance for model derivatives if distributed; migrating to an Apache-2.0 ASR model remains a commercial release prerequisite.
