# Uyanık V2 — Phase 3.2.2 URL Privacy & KVKK Review

**Date:** 2026-12-17  

---

## 1. Data Handling Summary

- **No network access:** `INTERNET` and `ACCESS_NETWORK_STATE` remain absent (`ManifestSecurityTest` 3/3). Analyzed URLs (which may contain sensitive session tokens, order IDs, or personal identifiers) never leave the device.
- **No persistence:** `UrlProtectionScreen` stores `urlText`, `pasteNotice`, and `result` strictly in transient in-memory Compose `remember` state (not `rememberSaveable`), avoiding SavedState serialization to disk. No `SharedPreferences`, Room/SQLite, or file writes occur.
- **No logging:** Zero `android.util.Log` imports or calls across `com.uyanik.app.url.*` and `UrlProtectionScreen.kt`, enforced automatically by `UrlProtectionTest.noAutomaticUrlOpeningOrLoggingOrClf4CouplingInSource`.
- **Explicit clipboard access:** `ClipboardManager.getPrimaryClip()` is invoked **only** when the user explicitly taps `"Panodan Yapıştır"`.
- **No automatic redirect / prefetch:** Because the engine never fetches the URL, no tracking pixel, DNS lookup, IP address, or user-agent is leaked to the attacker's server (critical for preventing "active target confirmation" in phishing campaigns).
