# Uyanık V2 — Phase 2.2 Increment 1 Implementation Report

**Date:** 2026-12-16  
**Workspace:** `C:\Users\cemal\Desktop\UYANIK-V2`  
**Branch:** `feature/uyanik-v2-foundation`  
**Status:** **IMPLEMENTED & VERIFIED** *(awaiting central coordinator review before Increment 2)*

---

## 1. Objective & Architecture Implemented
Eliminated simultaneous native residency of `seda-v0.2` ASR (`MicRecognizer`) and `clf4` ONNX (`SignalClassifier`) without changing model weights, reducing accuracy, adding permissions, or introducing cloud inference.

### Components Created
1. **`android/app/src/main/java/com/uyanik/app/ml/ModelSlot.kt`** (`LocalAiEngine`, `ActiveModel`):
   - Shared offline-first singleton (`LocalAiEngine.shared`) serving Protect (`QuestionViewModel`) and future Assistant areas.
   - Enforces **LRU capacity = 1** via a single coroutine `Mutex` (`slotMutex`):
     - `runAsr(...)`: acquires `slotMutex` → closes resident `SignalClassifier` if any → initializes `MicRecognizer` on `Dispatchers.IO` → streams recognition.
     - `runClassifier(...)`: short-circuits blank text (preserving parity without unnecessary native churn); otherwise acquires `slotMutex` on `Dispatchers.Default` → closes resident `MicRecognizer` if any → initializes `SignalClassifier` → classifies.
     - `releaseIdle()` / `releaseIdleAsync()`: safely evicts whichever native runtime is currently resident without interrupting an in-flight inference (`tryLock()` on `bgScope` for non-blocking `onTrimMemory`).
     - `dispose()`: deterministically releases all native handles and rejects post-dispose calls.
     - Native `close()` exceptions are caught (`runCatching`) and references cleared before closing so broken handles never poison the slot; init failures leave `activeModel == ActiveModel.NONE`.
2. **`android/app/src/main/java/com/uyanik/app/UyanikApplication.kt`**:
   - Subclasses `Application()`, overrides `onTrimMemory(level)` (`>= TRIM_MEMORY_UI_HIDDEN` / low memory) and `onLowMemory()` to invoke `LocalAiEngine.shared.releaseIdleAsync()`.

### Components Updated
3. **`android/app/src/main/java/com/uyanik/app/ml/ClassifierRuntime.kt`**:
   - Added cache version marker (`model.onnx.meta` storing `v=<longVersionCode>;len=<expectedLen>;name=<modelName>`) in `noBackupFilesDir/ml_cache/classifier/` so future identical-size model swaps refresh the cache cleanly.
4. **`android/app/src/main/java/com/uyanik/app/ml/SignalClassifier.kt`**:
   - Added `setMemoryPatternOptimization(false)` and `setCPUArenaAllocator(false)` to `OrtSession.SessionOptions` so ONNX Runtime releases native memory cleanly on `session.close()`.
5. **`android/app/src/main/java/com/uyanik/app/ui/QuestionViewModel.kt`**:
   - Routed `VoiceSessionCoordinator` `listen` and `classify` calls through `LocalAiEngine.shared` (`runAsr` / `runClassifier`).
6. **`android/app/src/main/AndroidManifest.xml`**:
   - Registered `android:name=".UyanikApplication"` (zero new permissions).
7. **`android/app/src/test/java/com/uyanik/app/ModelSlotTest.kt`** *(New)*:
   - 4 Robolectric/coroutine regression tests verifying LRU=1 mutual exclusion across 5 switches, concurrent serialization without closing in-flight sessions, close-failure & init-failure recovery, `releaseIdle()` eviction, and blank-text short-circuiting.

---

## 2. Preserved Invariants
- `seda-v0.2`, `clf4` ONNX fp32, `sherpa-onnx`, `WordPieceTokenizer`, `Decision.kt`, and all model assets remain **100% untouched**.
- Zero new Android permissions (`ManifestSecurityTest` 3/3 pass).
- Zero commits, pushes, or deployments performed.
