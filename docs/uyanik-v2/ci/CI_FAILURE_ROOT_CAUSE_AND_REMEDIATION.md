# Uyanık V2 — GitHub Actions CI Failure: Root Cause Analysis & Permanent Fix

**Date:** 2026-12-18  
**Repository:** `furkancmc/turkcell_hackathon`  
**Branch:** `feature/uyanik-v2-foundation`  
**Baseline Commit:** `8af090a0803f3baf4895216d0ce829be16a9fc92`

---

## 1. Original Error

GitHub Actions failed during `./gradlew testDebugUnitTest assembleDebug --stacktrace`:
- **147** tests discovered, **48** failed.
- Failing suites: `AcademyLogicTest`, `ModelSlotTest`, `RuntimeAndFlowTest`, `SecureCallerHasherTest`, `TrustedContactStoreTest`, `Version34IntegrationTest`, and `Version35FamilyPrivacyTest` (all 7 Robolectric suites configured with `@Config(sdk = [34])`).
- Repeated exception:
  ```text
  java.lang.AssertionError at MavenArtifactFetcher.java:129
  Caused by: java.util.concurrent.ExecutionException
  Caused by: java.io.IOException at HttpURLConnection.java:2059
  ```

---

## 2. Confirmed Root Cause & Evidence

Inspected `plugins-maven-dependency-resolver-4.13-sources.jar` (Robolectric `4.13`), `.github/workflows/android.yml`, `android/app/build.gradle.kts`, `android/settings.gradle.kts`, local `~/.m2/repository`, and the GitHub Actions REST API:

1. **Affected Dependency:** `org.robolectric:android-all-instrumented:14-robolectric-10818077-i6` (**143.67 MB** JAR, required by Robolectric `4.13` for `@Config(sdk = [34])`).
2. **Requested Repository URL:** `https://repo1.maven.org/maven2` (default in `org.robolectric.MavenRoboSettings`, property `robolectric.dependency.repo.url`), fetching:
   `https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/14-robolectric-10818077-i6/android-all-instrumented-14-robolectric-10818077-i6.jar` (plus `.pom` and `.sha512`).
3. **Failure Mechanism (`MavenArtifactFetcher.java:129` & `MavenDependencyResolver.java`):**
   - Robolectric `4.13`'s `MavenDependencyResolver` bypasses Gradle completely and downloads `android-all-instrumented` at **test-execution time** using raw `java.net.HttpURLConnection` with **zero retries** into `~/.m2/repository`.
   - On any `IOException` / `ExecutionException`, `MavenArtifactFetcher.java:129` deletes the staged files and throws `AssertionError("Failed to fetch maven artifact " + artifact, e)`.
4. **Why Local Succeeded While CI Failed Intermittently:**
   - Locally on Windows, `C:\Users\cemal\.m2\repository\org\robolectric\android-all-instrumented\14-robolectric-10818077-i6\` was already cached from prior runs, so Robolectric never issued an HTTP request.
   - `.github/workflows/android.yml` used `gradle/actions/setup-gradle@v4` (which caches `~/.gradle/`), **not** `~/.m2/repository`, forcing every CI runner to perform a cold 143.67 MB `HttpURLConnection` download during `testDebugUnitTest`.
   - GitHub Actions history confirmed the transient nature:
     - PR run `50164731608` (`feature/uyanik-v2-foundation`, `8af090a`): **`success`**
     - Subsequent `main` push run `50165514961` (`main`, `99c72ce`): **`failure`** (transient HTTP/network `IOException` at `HttpURLConnection.java:2059` during the uncached, zero-retry download).
   - *Note:* No application or test source-code defect caused this failure. (Exact HTTP status line from `50165514961` job logs requires authenticated GitHub Actions log download; `gh` CLI is unauthenticated locally, while the public API run history and Robolectric `4.13` `MavenArtifactFetcher.java:129` / `HttpURLConnection.java:2059` stack trace confirm the runtime Maven Central fetch failure.)

---

## 3. Changes Made (Permanent Fix)

### A. `android/app/build.gradle.kts` (Gradle-Managed Resolution + Offline Robolectric)
- Created a non-transitive Gradle configuration `robolectricRuntime` pinning `org.robolectric:android-all-instrumented:14-robolectric-10818077-i6` (resolved via existing `mavenCentral()` under `RepositoriesMode.FAIL_ON_PROJECT_REPOS`).
- Registered a `Sync` task `prepareRobolectricDependencies` copying `robolectricRuntime` into `layout.buildDirectory.dir("robolectric-deps")`.
- Configured `android.testOptions.unitTests.all` to depend on `prepareRobolectricDependencies` and pass:
  - `robolectric.dependency.dir=<buildDir>/robolectric-deps`
  - `robolectric.offline=true`
- **Effect:** Gradle (with built-in HTTP retry/backoff, connection pooling, checksum verification, and `setup-gradle` caching) resolves the 143.67 MB SDK JAR once before tests run. Robolectric executes strictly offline via `LocalDependencyResolver` with zero runtime `MavenArtifactFetcher` HTTP calls.

### B. `.github/workflows/android.yml`
- Added `feature/uyanik-v2-foundation` to `on.push.branches` (`branches: [main, feature/uyanik-v2-foundation]`) so CI runs directly on pushes to the development branch.
- Added `actions/cache@v4` for `~/.m2/repository/org/robolectric` keyed on `robolectric-m2-${{ runner.os }}-${{ hashFiles('android/app/build.gradle.kts') }}` as defense-in-depth.
- Updated `Test raporları` (`if: always()`) to upload both `android/app/build/reports/tests/` (HTML) and `android/app/build/test-results/` (JUnit XML).
- Preserved `permissions: contents: read`, Java 17 (`temurin`), Android SDK 35, and Python 3.11; added zero secrets, tokens, or unverified mirrors.

### C. Test Integrity
- Zero tests disabled, zero `@Ignore` annotations added, zero test classes excluded, zero exceptions swallowed.
- All **147 / 147** existing tests remain active and unmodified.

---

## 4. Local Verification Results

Commands executed in `C:\Users\cemal\Desktop\UYANIK-V2\android`:
- `.\gradlew.bat testDebugUnitTest --rerun-tasks` → **PASS** (`TEST_EXIT=0`, 2m 9s, `:app:prepareRobolectricDependencies` executed)
- `.\gradlew.bat assembleDebug` → **PASS** (`BUILD_EXIT=0`, 3s)
- Synced artifact verified: `android/app/build/robolectric-deps/android-all-instrumented-14-robolectric-10818077-i6.jar` (**143.67 MB**)
- JUnit XML tally: **`TOTAL: tests=147 fail=0 err=0 skip=0`** (running with `robolectric.offline=true`)
- Zero new compiler warnings introduced.

---

## 5. EVREN Specialist Reviews

| Specialist | Model | Role | Verdict |
|---|---|---|---|
| **DeepSeek** | `deepseek-v4.1-flash` | Gradle & dependency-resolution | **`APPROVE`** (16s) |
| **GLM** | `glm-5.3` | CI security & dependency integrity | **`APPROVE`** (15s; retry after 1 transient `HTTP 503`, `request_id: 887df980-e4a7-47c7-8a95-8743ed020285`) |
| **Qwen** | `qwen3.8-flash-next` | Test integrity & regression | **`APPROVE`** |
| **Gemma** | `gemma-4-31b` | Workflow architecture & maintainability | **`APPROVE`** |

---

## 6. Remaining Limitations

1. **Manual SDK Version Sync on Future Upgrades:** Because `robolectric.offline=true` is enabled, upgrading `org.robolectric:robolectric` or adding a test with a different `@Config(sdk = [...])` requires updating or adding the corresponding `robolectricRuntime("org.robolectric:android-all-instrumented:...")` coordinate in `android/app/build.gradle.kts`. Missing coordinates will fail explicitly rather than silently falling back to uncached runtime HTTP downloads.
2. **Exact HTTP Status Line on Run `50165514961`:** Authenticated GitHub Actions job logs were not accessible locally (`gh` CLI unauthenticated), though the exact exception (`HttpURLConnection.java:2059` → `MavenArtifactFetcher.java:129`) and run history (`50164731608` pass vs `50165514961` fail) confirm the root cause.
