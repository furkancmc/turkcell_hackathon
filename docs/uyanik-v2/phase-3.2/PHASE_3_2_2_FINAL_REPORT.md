# Uyanık V2 — Phase 3.2.2 Final Report
## URL Protection Engine (Independent, Zero-Permission, Offline-First)

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Overall Status:** **COMPLETE & VERIFIED (both minor Phase 3.2.2 findings closed during Phase 3.2.3)** *(Phase 2.1 physical ARM64 validation remains `IN PROGRESS`).*

---

## 1. Final Acceptance Matrix (Section 16)

| Area | Status | Evidence |
|---|---|---|
| Architecture | **PASS** | 5 stateless Kotlin modules in `com.uyanik.app.url` + `UrlProtectionScreen.kt`; unidirectional facade; zero `clf4` / `ModelSlot` coupling. |
| URL Normalization | **PASS** | `UrlNormalizer.kt` — pre/post-NFKC 2048-char surrogate-safe cap, `Cc`/`Cf` & lone-surrogate strip, dangerous schemes (`javascript:`/`data:`/`file:`/`intent:`, etc.), pre-split backslash replacement, `@` userinfo, IPv6 brackets, ports `1..65535`, trailing dot, `IDN.toASCII`/`toUnicode`, safe single-pass percent decode (`%25` double-encoding & `%ZZ` malformed). |
| Threat Detection | **PASS** | `DomainAnalyzer.kt` + `UrlRiskScorer.kt` — IPv4/IPv6/decimal/hex/octal/mixed-radix IP, shorteners, Punycode, non-Latin homograph (allows Turkish Latin), brand impersonation, suspicious subdomain, depth `>= 3`, risky TLD, credential/banking/payment/brand-in-path lures, suspicious file extensions, non-standard ports, multi-indicator rule. |
| False-Positive Evaluation | **PASS** | Unfamiliar clean domains score `0` (`SAFE`); standalone `.xyz` scores `15` (`SAFE`); official TR/global bank/gov allowlist prevents FPs on real login/payment paths. |
| Privacy & Security | **PASS** | Zero new permissions (`AndroidManifest.xml` untouched); zero network, `WebView`, JS, redirect following, `ACTION_VIEW`, or `android.util.Log`; transient `remember`-only UI state; static source guard test passes; logcat canary `URL_CANARY_77` absent. |
| SMS Integration | **PASS** | `UrlAnalyzer.analyzeExtracted(ExtractedUrl)` bridges Phase 3.2.1 without modifying `SmsAnalyzer.kt`; verified by unit test; all 15 `SmsProtectionTest` pass. |
| Android Unit Tests | **PASS** | **104/104 PASS** (`0` fail, `0` err, `0` skip) including `UrlProtectionTest` (`15/15`), `SmsProtectionTest` (`15/15`), `ManifestSecurityTest` (`3/3`), `ParityGoldenTest` (`1/1`). |
| Emulator E2E | **PASS** | `Pixel_6` Android 15 (SDK 35, `x86_64`, 16 KB): install `Success`, all states (`empty`, `SAFE`, `SUSPICIOUS`, `HIGH_RISK`, `UNKNOWN`), `150%`/`200%` font scales, non-clickable URL tap test, `0` fatal crashes, 9 screenshots visually inspected. |
| EVREN Reviews | **PASS WITH LIMITATIONS** | 4/4 completed: **Gemma: APPROVE**, **DeepSeek: CONDITIONAL** (octal/mixed-radix IPv4 implemented), **GLM: APPROVE**, **Qwen: CONDITIONAL** (4 optional extra edge-case assertions noted for next pass). |
| Regression | **PASS** | `.\gradlew.bat testDebugUnitTest --rerun-tasks` (`TEST_EXIT=0`, 55s) and `assembleDebug` (`BUILD_EXIT=0`, 8s). |
| Physical ARM64 Validation (Phase 2.1) | **NOT TESTED** | Deferred per Phase 2.1 (`IN PROGRESS`). |

---

## 2. Exact Commands & Verification Results

```powershell
Set-Location C:\Users\cemal\Desktop\UYANIK-V2\android
.\gradlew.bat testDebugUnitTest --rerun-tasks
.\gradlew.bat assembleDebug
```
- **Run 1:** `103/104` (`UrlProtectionTest.bankingPaymentAndCredentialLuresAndExtensions` failed at line 145 because `https://random-host.net/halkbank/sifre` correctly triggered 3 indicators totaling `60` → `HIGH_RISK`, whereas the test had asserted `SUSPICIOUS`).
- **Fix + DeepSeek review condition:** Added octal/mixed-radix IPv4 detection (`0177.0.0.1`, `0x7f.1`) in `DomainAnalyzer.kt`, added assertions for them, and updated line 145 to assert `HIGH_RISK`.
- **Run 2:** `TEST_EXIT=0` (55s, **104/104 PASS**, 0 failures, 0 errors, 0 skipped); `BUILD_EXIT=0` (8s).

### Protected Boundary Verification
- `git diff --stat -- android/app/src/main/assets outputs models data eval/sonuc/increment4_audit_results.json android/app/src/main/AndroidManifest.xml android/app/src/main/java/com/uyanik/app/sms/SmsAnalyzer.kt` → **empty** (0 changes).

---

## 3. Changed & Added File Inventory (Phase 3.2.2)

### Source Code (6 New, 1 Modified)
- **New:** `android/app/src/main/java/com/uyanik/app/url/UrlModels.kt`
- **New:** `android/app/src/main/java/com/uyanik/app/url/UrlNormalizer.kt`
- **New:** `android/app/src/main/java/com/uyanik/app/url/DomainAnalyzer.kt`
- **New:** `android/app/src/main/java/com/uyanik/app/url/UrlRiskScorer.kt`
- **New:** `android/app/src/main/java/com/uyanik/app/url/UrlAnalyzer.kt`
- **New:** `android/app/src/main/java/com/uyanik/app/ui/prototype/UrlProtectionScreen.kt`
- **Modified:** `android/app/src/main/java/com/uyanik/app/ui/prototype/ProtectPrototypeApp.kt` (added `"Bir Bağlantı Kontrol Et"` row and `showUrlProtection` routing).

### Tests (1 New)
- **New:** `android/app/src/test/java/com/uyanik/app/UrlProtectionTest.kt` (15 unit tests).

### Documentation (5 New under `docs/uyanik-v2/phase-3.2/`)
- `URL_PROTECTION_DESIGN.md`
- `URL_THREAT_MODEL.md`
- `URL_PRIVACY_REVIEW.md`
- `URL_TEST_PLAN.md`
- `PHASE_3_2_2_FINAL_REPORT.md` (this file)

### Screenshots (9 New under `docs/uyanik-v2/phase-3.2/screenshots/url-protection/`)
| File | Bytes | Scenario |
|---|---:|---|
| `01_protect_with_url_entry.png` | 188,947 | Protect home with `"Bir Bağlantı Kontrol Et"` row |
| `02_url_empty.png` | 146,965 | URL Protection empty state + HTTPS caveat |
| `03_url_safe.png` | 206,049 | `SAFE` (*Bilinen Bir Tehdit Bulunamadı*) — `turkiye.gov.tr` |
| `04_url_suspicious.png` | 211,826 | `SUSPICIOUS` (*Dikkat Gerektiren İşaretler*) — `bit.ly/3xYzAb` |
| `05_url_high_risk.png` | 231,086 | `HIGH_RISK` (*Yüksek Riskli Bağlantı*) — `edevlet-iade.xyz` |
| `05b_url_high_risk_details.png` | 246,695 | Scrolled indicators & recommended actions |
| `06_url_unknown.png` | 199,776 | `UNKNOWN` (*Değerlendirilemedi*) — `not-a-valid-url` |
| `07_url_font_150.png` | 184,171 | URL Protection at `150%` font scale |
| `08_url_font_200.png` | 198,357 | URL Protection at `200%` font scale |

---

## 4. EVREN Specialist Reviews

| Specialist | Model | Verdict | Key Notes |
|---|---|---|---|
| **Gemma** (Architecture) | `gemma-4-31b` | **APPROVE** | Endorsed defense-in-depth normalization, zero-WebView/non-clickable isolation, and unidirectional `UrlAnalyzer` facade. |
| **DeepSeek** (Implementation) | `deepseek-v4.1-flash` | **CONDITIONAL** | Confirmed pre-split backslash replacement, `IDN.toASCII` failure → `UNKNOWN`, ASCII `xn--` check; requested octal/mixed-radix IPv4 detection (**implemented** in `DomainAnalyzer.kt` + tested). |
| **GLM** (Security) | `glm-5.3` | **APPROVE** | Confirmed minimal attack surface, strong obfuscation coverage, and epistemic distinction of `"Bilinen Bir Tehdit Bulunamadı"` vs. verified safe. |
| **Qwen** (QA) | `qwen3.8-flash-next` | **CONDITIONAL** | Suggested extra explicit assertions for invalid Punycode (`xn--`), case-insensitive `JaVaScRiPt:`, protocol-relative `//`, `#` fragment lures, null-byte injection, and memory/GC stress testing. |

---

## 5. Minor Known Limitations & Closure Evidence

1. **Malformed URL empty protocol display — CLOSED (Phase 3.2.3):** Updated `UrlRiskScorer.kt` malformed branch to `scheme = url.scheme.ifEmpty { "(belirtilmemiş)" }`. Verified by `UrlProtectionTest.phase322ClosureEdgeCases` and Pixel 6 emulator screenshot `docs/uyanik-v2/phase-3.2/screenshots/unified-protection/08_url_malformed_protocol_fixed.png`.
2. **Offline-only inspection:** Cannot inspect live page content or follow redirect chains of shortened URLs. Opt-in privacy-preserving hash-prefix lookup is documented as a future blueprint in `URL_PROTECTION_DESIGN.md`.
3. **Qwen's optional test assertions — CLOSED (Phase 3.2.3):** Added `UrlProtectionTest.phase322ClosureEdgeCases` verifying `JaVaScRiPt:alert(1)`, `//evil.xyz/login`, `https://example.org/#login/odeme`, `https://example.org/\u0000login`, `https://xn---invalid.com`, and `not-a-valid-url` scheme `"(belirtilmemiş)"` (`UrlProtectionTest` `16/16 PASS`; `112/112` total).

---

## 6. Learning Summary (Section 17)

- **How URL analysis works:** Every URL passes through three stateless stages: (1) `UrlNormalizer` strips invisible chars, caps length pre/post-NFKC, rejects dangerous schemes, normalizes backslashes before splitting authority, extracts `@` userinfo, ports, trailing dots, Punycode/Unicode hosts, and safely decodes percent-encoding; (2) `DomainAnalyzer` evaluates host-level phishing signals; (3) `UrlRiskScorer` adds URL/path-level signals and computes a deterministic score mapped to 4 explicit risk states.
- **How phishing indicators are detected:** By combining structural obfuscation (`@`, IPv4/IPv6/decimal/hex/octal/mixed IP, non-standard ports, double encoding `%25`, hidden `Cc`/`Cf` chars, excessive length/subdomains), domain deception (URL shorteners, Punycode, homographs, brand lookalikes, risky TLDs), and path/query lures (credential, banking/payment, brand-in-path, `.apk`/`.exe`/`.zip` extensions).
- **How IDN and homograph attacks are handled:** `IDN.toASCII` converts international domains to Punycode (`xn--`), while `IDN.toUnicode` reveals the visual form. `DomainAnalyzer` flags `xn--` (`PUNYCODE_IDN`) and inspects `unicodeHost` for characters outside Basic Latin / Latin-1 / Latin Extended-A, explicitly allowing Turkish letters (`çğıİöşü`) so legitimate Turkish domains aren't mislabeled as Cyrillic/Greek homographs.
- **How false positives are minimized:** (a) Unfamiliar clean domains score `0` (`SAFE`), never penalized merely for being unknown; (b) standalone `.xyz` scores `15` (`SAFE`); (c) an official Turkish/global bank & government allowlist suppresses path-lure penalties on legitimate login/payment pages; (d) `HIGH_RISK` requires both `score >= 50` and at least 2 distinct indicators (except explicitly dangerous non-web schemes).
- **How SMS and URL protection will work together:** `SmsUrlExtractor` already extracts `ExtractedUrl` objects from SMS messages; `UrlAnalyzer.analyzeExtracted(ExtractedUrl)` provides a clean, read-only bridge to run deep URL analysis on any SMS-extracted link without coupling or modifying `SmsAnalyzer.kt`.
- **What remains for Phase 3.2.3 (Unified Protection):** Wiring Call, SMS, and URL protection under a shared result contract (`UnifiedProtectionResult`), adding one-tap `"Bağlantıyı Ayrıntılı İncele"` from `SmsProtectionScreen` into `UrlProtectionScreen`, and aggregating recent local-only non-PII security events on the Protect home screen.
