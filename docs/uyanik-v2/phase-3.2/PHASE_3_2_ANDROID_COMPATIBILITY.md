# Uyanık V2 — Phase 3.2 Android Compatibility Matrix

**Date:** 2026-12-17  
**Supported Range:** `minSdk = 29` (Android 10) through `compileSdk = 35` / `targetSdk = 35` (Android 15).

---

## 1. API-Level Behavior Matrix

| Android Version | API | `ACTION_SEND` (`text/plain`) | `ClipboardManager.getPrimaryClip()` | `Normalizer.Form.NFKC` | `READ_SMS` Sideload Restriction | Notes / Mitigations |
|---|---|---|---|---|---|---|
| Android 10 | 29 | Supported | Foreground-only (no toast) | Standard `java.text.Normalizer` | Not restricted (still Play-gated) | Uyanık never requests `READ_SMS`; reads clipboard only on explicit tap |
| Android 11 | 30 | Supported | Foreground-only (no toast) | Supported | Not restricted | Package visibility does not affect receiving `ACTION_SEND` |
| Android 12 / 12L | 31–32 | Supported | Foreground-only; system toast shown | Supported | Not restricted | `MainActivity` already declares `android:exported="true"` |
| Android 13 | 33 | Supported | Foreground-only; system toast shown | Supported | Hard-restricted for sideloaded APKs | UI explains that tapping `"Panodan Yapıştır"` triggers Android's paste notice |
| Android 14 | 34 | Supported | Foreground-only; system toast shown | Supported | Hard-restricted for sideloaded APKs | `launchMode="singleTop"` + `onNewIntent` handles repeated shares cleanly |
| Android 15 | 35 | Supported | Foreground-only; system toast shown | Supported | Enhanced hard-restriction (sideload) | Zero new permissions; 16 KB page-size & edge-to-edge unaffected |

---

## 2. Intent Filter & Lifecycle Details

- `MainActivity` declares `android:launchMode="singleTop"` and adds:
  ```xml
  <intent-filter>
      <action android:name="android.intent.action.SEND" />
      <category android:name="android.intent.category.DEFAULT" />
      <data android:mimeType="text/plain" />
  </intent-filter>
  ```
- **Why `singleTop`?** If the user shares a second suspicious SMS while Uyanık is already open, Android routes it to `onNewIntent(intent)` instead of spawning duplicate `MainActivity` tasks or recreating the native audio/ML stack.
- **Configuration Change / Recreation:** Shared intent text is consumed once via an incrementing nonce (`sharedSmsNonce`) and stored in Compose state (`rememberSaveable` is intentionally avoided for raw SMS text so raw messages are not serialized into SavedState `Bundle` / disk snapshots across process death — minimizing persistence!).
- **Lock Screen:** `MainActivity` does **not** declare `showWhenLocked="true"`; it requires normal unlock before viewing or pasting SMS content.
- **No `text/*` wildcard or `SEND_MULTIPLE`:** Restricted strictly to `ACTION_SEND` with `text/plain` to avoid receiving binary/attachment/URI streams that are out of scope.

---

## 3. Accessibility & Locale Compatibility

- **Turkish Locale (`tr-TR`) vs. JVM Default Locale (`en-US` in Robolectric):** `SmsNormalizer` explicitly maps `'İ' -> 'i'` and `'I' -> 'ı'` before `lowercase(Locale.forLanguageTag("tr-TR"))` so normalization is 100% deterministic across both Turkish devices and English-locale CI/Robolectric JVMs.
- **Font Scaling (100%, 150%, 200%):** All buttons use `heightIn(min = 48.dp)` (no fixed height clipping), flexible `Column`/`Row` wrapping, and scrollable `verticalScroll` containers.
- **TalkBack:** Result cards use `semantics(mergeDescendants = true)` with `liveRegion = LiveRegionMode.Polite` and explicit `stateDescription`. Status is conveyed via icon + heading + label, never color alone.
