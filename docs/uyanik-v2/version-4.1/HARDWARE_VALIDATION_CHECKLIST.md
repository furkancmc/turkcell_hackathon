# UYANIK V2 — Future Hardware Validation Checklist (WS5)

**Purpose:** Actionable checklist to close the remaining hardware-blocked items from Phase 2.1 (`PASS WITH HARDWARE LIMITATIONS`) and Version 4.1 (`CONDITIONAL READY`) once target hardware is available.

---

## 1. Physical Android Phone with Active SIM (Cellular `CALL_SCREENING`)
- [ ] Verify device identity via ADB (`ro.product.model`, `ro.build.version.release`, `ro.product.cpu.abi`, `gsm.sim.state=READY`).
- [ ] Confirm `com.uyanik.app` is eligible for `android.app.role.CALL_SCREENING` and grant role via Android system UI.
- [ ] Place a controlled incoming call from a known test number (not in trusted contacts) and confirm `UyanikScreeningService.onScreenCall()` executes with `APP_FATAL_COUNT=0`.
- [ ] Place a controlled incoming call from a saved trusted contact and confirm trusted-caller suppression works without leaking contact names on lock screen.
- [ ] Verify `CallStateReceiver` state transitions (`RINGING → OFFHOOK → IDLE`) under normal and Doze conditions.

## 2. Physical Android 15+ 16 KB Page-Size Kernel Device
- [ ] Confirm kernel page size via `adb shell getconf PAGE_SIZE` returns `16384`.
- [ ] Install APK/AAB and confirm zero `dlopen` / `UnsatisfiedLinkError` / alignment linker errors for `libonnxruntime.so`, `libonnxruntime4j_jni.so`, and `libsherpa-onnx-jni.so`.
- [ ] Execute one full `ModelSlot` LRU=1 cycle (`SEDA v0.2` ASR → `clf4` ONNX classifier → idle eviction) and record `dumpsys meminfo` PSS/RSS.

## 3. Owner-Signed Minified Release APK (R8 / JNI Runtime Smoke)
- [ ] Sign `app-release-unsigned.apk` locally outside the repository using the owner's release keystore.
- [ ] Install signed release APK on an ARM64 physical device (`SM-X207` or phone).
- [ ] Run one Turkish voice recognition session (`Sherpa-ONNX 2.0.3`), one `clf4` classification (`ONNX Runtime 1.22.0`), one SMS analysis, and one URL analysis; confirm `APP_FATAL_COUNT=0` and zero `ClassNotFoundException` / `NoSuchMethodError` / `UnsatisfiedLinkError`.
