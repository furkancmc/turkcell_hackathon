# Engineering Control Center — `dashboard.json` Schema (v1.0.0)

Every top-level data block carries explicit provenance fields:
- `source` (`string`): Exact local file path or command that produced the data.
- `timestamp` (`string | null`): UTC ISO-8601 timestamp of the source artifact or collection run (`null` when `NOT RUN`).
- `context` (`string`): Environment or scope description (e.g., `Local JVM + Robolectric offline unit suite`).
- `status` (`"PASS" | "FAIL" | "NOT RUN" | "BLOCKED" | "HISTORICAL"`): Never conflates historical baselines with newly executed runs, and never represents missing values as `0`.

## Top-Level Keys
1. `schemaVersion`: `"1.0.0"`
2. `generatedAt`: UTC ISO-8601 generation timestamp.
3. `product`: `{ name, releaseTarget, packageId, designSystem, phase21Status, offlineFirst, telemetryEnabled }`
4. `git`: `{ source, timestamp, context, status, branch, headSha, headShortSha, lastCommitSubject, lastCommitDate, workingTreeDirty, changedFileCount, changedFiles[], recentCommits[] }`
5. `appMetadata`: `{ source, timestamp, context, status, versionCode, versionName, minSdk, targetSdk, compileSdk, releaseMinifyEnabled, releaseShrinkResources }`
6. `buildAndTests`:
   - `unitTests`: Parsed from `android/app/build/test-results/testDebugUnitTest/TEST-*.xml`.
   - `lint`: Parsed from `android/app/build/reports/lint-results-debug.xml`.
   - `historicalCi`: Explicitly tagged `HISTORICAL` for the last pushed CI run.
7. `performance`:
   - `historicalBenchmarks[]`: Explicitly tagged `HISTORICAL` with source doc and date.
   - `hardwareBlockers[]`: Explicitly tagged `BLOCKED` (cellular `CALL_SCREENING`, physical 16 KB kernel, signed release APK smoke).
   - `liveDevice`: Live `adb devices -l` + `getprop` snapshot (`NOT RUN` when no device is attached).
8. `localAi`: Active on-device models (`SEDA v0.2`, `clf4`) and V4.1 WS1 lifecycle hardening list.
9. `artifacts`: `{ debugApk, releaseApk, releaseAab }` with `sizeBytes`, `sizeMb`, `sha256`, `timestamp`, and `status`.
10. `securityAndPrivacy`: Manifest permission list, forbidden-permission check (`INTERNET`, `READ_SMS`, etc.), untouched protected components, and privacy guarantees.
11. `evrenReviews`: Loaded from `data/evren_reviews.json` (`NOT RUN` if absent).
12. `reportLinks[]`: Relative links to `docs/uyanik-v2/version-4.1/*.md`.
