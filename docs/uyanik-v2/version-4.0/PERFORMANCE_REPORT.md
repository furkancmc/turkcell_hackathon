# Version 4.0 — Performance & Resource Report

**Date:** 2026-12-18  
**Measurement Environment:** Pixel 6 AVD (`emulator-5554`, `sdk_gphone16k_x86_64`, Android 15 / SDK 35).  
> **Limitation:** These are **emulator** measurements on `x86_64`, **not** physical ARM64 measurements (especially not the planned 3 GB RAM Samsung Galaxy Tab A8).

## 1. Idle App Memory (`dumpsys meminfo com.uyanik.app`, no ML model loaded)
- `TOTAL PSS`: **76,991 KB (~75.2 MB)**
- `TOTAL RSS`: **207,604 KB (~202.7 MB)**
- `Native Heap PSS`: **14,434 KB (~14.1 MB)**
- `TOTAL SWAP`: **0 KB**

## 2. ML Residency & Low-RAM Controls
- `LocalAiEngine.shared` (`ModelSlot.kt`) enforces **LRU = 1** non-simultaneous residency between `SEDA` ASR and `clf4` ONNX (previously measured at 381.1 MB peak emulator VmRSS in Phase 2.2 Increment 1).
- `UyanikApplication.onTrimMemory` / `onLowMemory` trigger deferred idle eviction (`releaseIdleAsync`) without interrupting active inference.
- Version 3.6 added user-accessible `"Bellekteki Modeli Serbest Bırak"` in `AssistantScreen` (`LocalAiEngine.shared.releaseIdle()`), guarded by `isReleasingModel` and `slotMutex`.
- `ProtectionHandoffBar` memoizes `lessonIdForIndicators` in `remember(unified)`.
