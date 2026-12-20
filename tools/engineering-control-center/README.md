# UYANIK V2 — Engineering Control Center

A **local, developer-only** static engineering dashboard for inspecting real build, test, lint, artifact, Git, security-boundary, hardware-validation, and EVREN specialist review evidence for UYANIK V2.

## Design Boundaries
- **Completely separate** from the consumer Android application (`android/`).
- **Zero external services, zero cloud backends, zero network calls.**
- **Zero user data, zero PII, zero runtime telemetry.**
- **Truthful status semantics:** Every section distinguishes `PASS`, `FAIL`, `NOT RUN`, `BLOCKED`, and `HISTORICAL`. Missing values are shown as `—` / `NOT RUN`, never fabricated as `0`.

## Quick Start (Windows PowerShell)

1. Collect the latest local metrics into `data/dashboard.json`:
   ```powershell
   .\.venv\Scripts\python.exe tools\engineering-control-center\collect_metrics.py
   ```
   *(Pass `--no-hash` to skip SHA-256 hashing of large APK/AAB files for faster refresh.)*

2. Serve the dashboard locally (required so `fetch("data/dashboard.json")` works without browser `file://` CORS restrictions):
   ```powershell
   .\.venv\Scripts\python.exe -m http.server 8765 --directory tools\engineering-control-center
   ```

3. Open in your browser:
   `http://127.0.0.1:8765/`

## Files
- `collect_metrics.py` — Local Python collector reading Gradle JUnit XML, Lint XML, APK/AAB outputs, `AndroidManifest.xml`, `build.gradle.kts`, Git CLI, optional live ADB props, and `data/evren_reviews.json`.
- `data/dashboard.json` — Generated structured snapshot consumed by the dashboard UI.
- `data/evren_reviews.json` — Recorded EVREN specialist verdicts for the current release.
- `index.html`, `styles.css`, `app.js` — Zero-dependency static web UI.
- `SCHEMA.md` — JSON schema contract for `data/dashboard.json`.
- `DECISION_LOG.md` — Engineering architecture decisions for the Control Center.
