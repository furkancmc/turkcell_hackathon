# M3.4.2 — Independent EVREN Specialist Reviews

**Date:** 2026-12-17  
**Milestone:** Phase 3.4.2 — Academy Intelligence  
**Invocation Mode:** Sequential `evren_chat` MCP calls (no fabricated verdicts; timeouts recorded honestly).

## Summary Matrix

| Specialist | Model | Role | Initial Verdict | Follow-Up / Disposition |
|---|---|---|---|---|
| **Gemma** | `gemma-4-31b` | Architecture & Elderly UX | `APPROVE` (11s) | No blocking findings. |
| **DeepSeek** | `deepseek-v4.1-flash` | Implementation & Concurrency | Attempt 1: timeout; Attempt 2: `CONDITIONAL` (28s) | Both blocking conditions (Dispatchers.IO reset + banner dismiss lifecycle) + minor self-healing route note were **implemented in `AcademyScreen.kt`**. Re-check follow-up timed out (not fabricated). |
| **GLM** | `glm-5.3` | Security & Privacy | Attempt 1: timeout; Attempt 2: `APPROVE` (13s) | No blocking findings. |
| **Qwen** | `qwen3.8-flash-next` | Independent QA & Regression | Initial: `CONDITIONAL` (no rationale returned); Post-fix: `APPROVE` | Note: Qwen's post-fix bullet slightly paraphrased "three specialized reviewers (Architecture, Security, Data)"; actual verdicts are recorded verbatim below. |

---

## 1. Gemma (`gemma-4-31b`) — `VERDICT: APPROVE`

- **Duration:** 11s
- **Key points:**
  - **Boundary Integrity:** Scope strictly maintained; zero leakage into core ML, Keystore, or manifests.
  - **Domain Logic Separation:** Computed fractions/percentages in `CategoryProgressSummary` keep the UI declarative and maintain a single source of truth.
  - **State Restoration:** `rememberSaveable` via `AcademyRouteCodec` stores only static IDs with safe fallback on malformed state.
  - **Elderly UX & Accessibility:** Reasoned `recommendNext` reduces cognitive load; `LinearProgressIndicator` paired with explicit Turkish status text avoids color-only reliance; `>= 48dp` touch targets; non-absolute safety disclaimer; `LiveRegionMode.Polite` feedback; zero locale-free `.uppercase()`.

## 2. DeepSeek (`deepseek-v4.1-flash`) — `VERDICT: CONDITIONAL` (Conditions Resolved in Code; Follow-Up Timed Out)

- **Attempt 1:** Timeout (`The operation was aborted due to timeout`).
- **Attempt 2 (28s):** `VERDICT: CONDITIONAL`
  - **Condition 1 (Blocking):** `resetProgress()` called `commit()` synchronously on the Main thread from the `AlertDialog` confirm button.  
    - **Resolution:** Dispatched `withContext(Dispatchers.IO) { progressStore.resetProgress() }` inside `coroutineScope.launch` with an `isResetting` guard disabling confirm/dismiss buttons and `onDismissRequest` during the write.
  - **Condition 2 (Blocking):** `LiveRegionMode.Polite` feedback banner had no explicit dismiss/clear policy.  
    - **Resolution:** Added an explicit `"Kapat"` `TextButton` (`48dp` min height) inside the banner, plus clearing `resetFeedback = null` when navigating away from Home or reopening the reset dialog.
  - **Note 5 (Minor):** Silent fallback to Home on unknown saved route IDs does not overwrite corrupted saved strings.  
    - **Resolution:** Added `LaunchedEffect` to reset `savedRouteKind` / IDs back to `KIND_HOME` / `null` when decoding falls back to `Home`.
  - **Other notes (Non-blocking):** `@Synchronized` on `AcademyProgressStore` is sound for the 2-key prefs file; single-writer contract preserved (`AcademyScreen` is the only writer to `uyanik_academy_progress`); `completedCount > totalCount` clamped cleanly and `isComplete` aligns with `totalCount > 0 && completedCount >= totalCount`.
- **Follow-Up Attempt:** Timeout (`The operation was aborted due to timeout`). The verdict is recorded honestly as **CONDITIONAL (fixes implemented & verified via tests/E2E; DeepSeek re-check timed out)**.

## 3. GLM (`glm-5.3`) — `VERDICT: APPROVE`

- **Attempt 1:** Timeout (`The operation was aborted due to timeout`).
- **Attempt 2 (13s):** `VERDICT: APPROVE`
  - **Scope containment verified:** `uyanik_academy_progress` (`MODE_PRIVATE`, `allowBackup=false`) is isolated; unit tests confirm `uyanik_yakin` and all protected stores remain untouched.
  - **No PII or sensitive state persisted:** Only static lesson/catalog IDs from 7 offline lessons; `rememberSaveable` holds 4 static IDs with safe fallback to Home.
  - **Reset flow is safe and deliberate:** `@Synchronized` + `commit()` on `Dispatchers.IO` avoids races and Main-thread blocking; explicit `AlertDialog` confirmation guards the action.
  - **Attack surface unchanged:** Zero new permissions, network egress, logging, or coupling to `clf4`/SMS/URL.
  - **Minor (non-blocking):** Keep the non-absolute safety disclaimer bundled locally (confirmed: static string literal in `AcademyScreen.kt`).

## 4. Qwen (`qwen3.8-flash-next`) — `VERDICT: APPROVE`

- **Initial Call:** Returned bare `VERDICT: CONDITIONAL` without bullets (follow-up prompt asking "why" without context confirmed `evren_chat` is stateless).
- **Post-Fix Call:** `VERDICT: APPROVE`
  - Confirmed prior conditional items (reset concurrency/IO and feedback banner lifecycle) are resolved in code.
  - Noted comprehensive automated coverage (`132` unit tests including `AcademyLogicTest 9/9`, `SafetyIntelligenceTest 9/9`, `Phase33HardeningTest 4/4`, `ManifestSecurityTest 3/3`) and emulator E2E flows.
  - Confirmed deferred physical ARM64 validation remains explicitly tracked under Phase 2.1.
