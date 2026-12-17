# Uyanık V2 — Phase 2.1 Native Runtime Validation

**Date:** 2026-12-17  
**Static ELF64/Packaging Status:** **PASS**  
**Live Physical ARM64 Runtime Status:** **BLOCKED — PHYSICAL DEVICE REQUIRED**

---

## 1. Static Native Runtime Audit (Completed)

- **ONNX Runtime Mobile:** `com.microsoft.onnxruntime:onnxruntime-android:1.22.0`
  - `lib/arm64-v8a/libonnxruntime.so` (`18,214,224` bytes, `EM_AARCH64`, stored uncompressed, 16 KB ZIP-offset aligned, `PT_LOAD p_align = 16384`).
  - `lib/arm64-v8a/libonnxruntime4j_jni.so` (`100,600` bytes, `EM_AARCH64`, stored uncompressed, 16 KB ZIP-offset aligned, `PT_LOAD p_align = 16384`).
- **Sherpa-ONNX:** `sherpa-onnx-static-link-onnxruntime-2.0.3.aar` (`39,999,115` bytes)
  - `lib/arm64-v8a/libsherpa-onnx-jni.so` (`24,914,464` bytes, `EM_AARCH64`, stored uncompressed, 16 KB ZIP-offset aligned, `PT_LOAD p_align = 16384`). Statically links ONNX Runtime; zero duplicate `libonnxruntime.so` conflict with `onnxruntime-android:1.22.0`.
- **AndroidX Graphics Path:** `lib/arm64-v8a/libandroidx.graphics.path.so` (`10,096` bytes, `EM_AARCH64`, stored uncompressed, 16 KB aligned, `PT_LOAD p_align = 16384`).
- **ABI Filters (`build.gradle.kts`):** `debug` = `arm64-v8a`, `armeabi-v7a`, `x86_64`; `release` = `arm64-v8a`, `armeabi-v7a`; `excludes` = `lib/x86/**`.
- **Orchestration:** `ModelSlot` (LRU=1) ensures `MicRecognizerRuntime` (ASR) and `ClassifierRuntime` (`clf4`) do not reside simultaneously.

## 2. Live Physical ARM64 Runtime Checks (Blocked)

| Check | Status |
|---|---|
| `dlopen` of `libsherpa-onnx-jni.so` on real ARM64 CPU (no Berberis) | **NOT TESTED (BLOCKED)** |
| `OrtEnvironment` & `clf4` `OrtSession` init on real ARM64 CPU | **NOT TESTED (BLOCKED)** |
| `ModelSlot` ASR → Classifier → ASR residency & `VmRSS` (`< 400 MB`) | **NOT TESTED (BLOCKED)** |
| Real-Time Factor (RTF `< 0.7`) & ONNX P95 latency (`< 150 ms`) | **NOT TESTED (BLOCKED)** |
| Linker errors / `SIGSEGV` / `ANR` across 5–10 consecutive sessions | **NOT TESTED (BLOCKED)** |
