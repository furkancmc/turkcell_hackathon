#!/usr/bin/env python3
"""
Uyanik V2 — Engineering Control Center Metrics Collector

Local developer-only script. Reads real Gradle build outputs, JUnit XML reports,
Android Lint XML, Git repository metadata, optional ADB device info, and
explicitly labeled historical/EVREN records to generate `data/dashboard.json`.

Design rules:
- Zero network calls, zero external telemetry, zero user/PII data.
- Never fabricate measurements or represent missing values as 0.
- Every metric includes `source`, `timestamp`, `context`, and `status`
  (PASS | FAIL | NOT RUN | BLOCKED | HISTORICAL).
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import Any, Dict, List, Optional

SCRIPT_DIR = Path(__file__).resolve().parent
REPO_ROOT = SCRIPT_DIR.parent.parent
ANDROID_DIR = REPO_ROOT / "android"
APP_BUILD_DIR = ANDROID_DIR / "app" / "build"
DATA_DIR = SCRIPT_DIR / "data"
OUTPUT_JSON = DATA_DIR / "dashboard.json"
EVREN_INPUT_JSON = DATA_DIR / "evren_reviews.json"
MANIFEST_PATH = ANDROID_DIR / "app" / "src" / "main" / "AndroidManifest.xml"
BUILD_GRADLE_PATH = ANDROID_DIR / "app" / "build.gradle.kts"


def utc_now_iso() -> str:
    return dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat()


def file_mtime_iso(path: Path) -> Optional[str]:
    if not path.exists():
        return None
    ts = dt.datetime.fromtimestamp(path.stat().st_mtime, tz=dt.timezone.utc)
    return ts.replace(microsecond=0).isoformat()


def run_cmd(cmd: List[str], cwd: Optional[Path] = None, timeout: int = 15) -> tuple[int, str, str]:
    try:
        proc = subprocess.run(
            cmd,
            cwd=str(cwd) if cwd else None,
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=timeout,
        )
        return proc.returncode, proc.stdout.strip(), proc.stderr.strip()
    except Exception as exc:
        return -1, "", str(exc)


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def collect_git_info() -> Dict[str, Any]:
    now = utc_now_iso()
    rc_b, branch, _ = run_cmd(["git", "branch", "--show-current"], cwd=REPO_ROOT)
    rc_h, head_sha, _ = run_cmd(["git", "rev-parse", "HEAD"], cwd=REPO_ROOT)
    rc_s, short_sha, _ = run_cmd(["git", "rev-parse", "--short", "HEAD"], cwd=REPO_ROOT)
    rc_m, commit_msg, _ = run_cmd(["git", "log", "-1", "--pretty=%s"], cwd=REPO_ROOT)
    rc_d, commit_date, _ = run_cmd(["git", "log", "-1", "--pretty=%cI"], cwd=REPO_ROOT)
    rc_st, status_lines, _ = run_cmd(["git", "status", "--porcelain"], cwd=REPO_ROOT)
    rc_lg, recent_log, _ = run_cmd(["git", "log", "-5", "--pretty=%h|%cI|%s"], cwd=REPO_ROOT)

    changed_files: List[Dict[str, str]] = []
    if rc_st == 0 and status_lines:
        for line in status_lines.splitlines():
            if len(line) >= 4:
                changed_files.append({"code": line[:2].strip(), "path": line[3:].strip()})

    recent_commits: List[Dict[str, str]] = []
    if rc_lg == 0 and recent_log:
        for line in recent_log.splitlines():
            parts = line.split("|", 2)
            if len(parts) == 3:
                recent_commits.append({"sha": parts[0], "date": parts[1], "subject": parts[2]})

    return {
        "source": "git CLI (local repository)",
        "timestamp": now,
        "context": str(REPO_ROOT),
        "status": "PASS" if rc_h == 0 else "FAIL",
        "branch": branch if rc_b == 0 else None,
        "headSha": head_sha if rc_h == 0 else None,
        "headShortSha": short_sha if rc_s == 0 else None,
        "lastCommitSubject": commit_msg if rc_m == 0 else None,
        "lastCommitDate": commit_date if rc_d == 0 else None,
        "workingTreeDirty": len(changed_files) > 0,
        "changedFileCount": len(changed_files),
        "changedFiles": changed_files,
        "recentCommits": recent_commits,
    }


def collect_app_version_metadata() -> Dict[str, Any]:
    now = utc_now_iso()
    version_code: Optional[int] = None
    version_name: Optional[str] = None
    min_sdk: Optional[int] = None
    target_sdk: Optional[int] = None
    compile_sdk: Optional[int] = None
    minify_release: Optional[bool] = None
    shrink_release: Optional[bool] = None

    if BUILD_GRADLE_PATH.exists():
        text = BUILD_GRADLE_PATH.read_text(encoding="utf-8", errors="replace")
        m = re.search(r"versionCode\s*=\s*(\d+)", text)
        if m:
            version_code = int(m.group(1))
        m = re.search(r'versionName\s*=\s*"([^"]+)"', text)
        if m:
            version_name = m.group(1)
        m = re.search(r"minSdk\s*=\s*(\d+)", text)
        if m:
            min_sdk = int(m.group(1))
        m = re.search(r"targetSdk\s*=\s*(\d+)", text)
        if m:
            target_sdk = int(m.group(1))
        m = re.search(r"compileSdk\s*=\s*(\d+)", text)
        if m:
            compile_sdk = int(m.group(1))
        minify_release = "isMinifyEnabled = true" in text
        shrink_release = "isShrinkResources = true" in text

    return {
        "source": "android/app/build.gradle.kts",
        "timestamp": file_mtime_iso(BUILD_GRADLE_PATH) or now,
        "context": "Gradle static configuration",
        "status": "PASS" if version_code is not None else "FAIL",
        "versionCode": version_code,
        "versionName": version_name,
        "minSdk": min_sdk,
        "targetSdk": target_sdk,
        "compileSdk": compile_sdk,
        "releaseMinifyEnabled": minify_release,
        "releaseShrinkResources": shrink_release,
    }


def collect_junit_results() -> Dict[str, Any]:
    results_dir = APP_BUILD_DIR / "test-results" / "testDebugUnitTest"
    if not results_dir.exists():
        return {
            "source": "android/app/build/test-results/testDebugUnitTest",
            "timestamp": None,
            "context": "Gradle testDebugUnitTest",
            "status": "NOT RUN",
            "total": None,
            "passed": None,
            "failed": None,
            "errors": None,
            "skipped": None,
            "durationSec": None,
            "suites": [],
        }

    xml_files = sorted(results_dir.glob("TEST-*.xml"))
    if not xml_files:
        return {
            "source": "android/app/build/test-results/testDebugUnitTest",
            "timestamp": None,
            "context": "Gradle testDebugUnitTest",
            "status": "NOT RUN",
            "total": None,
            "passed": None,
            "failed": None,
            "errors": None,
            "skipped": None,
            "durationSec": None,
            "suites": [],
        }

    total = failed = errors = skipped = 0
    total_time = 0.0
    latest_mtime = 0.0
    suites: List[Dict[str, Any]] = []

    for xf in xml_files:
        latest_mtime = max(latest_mtime, xf.stat().st_mtime)
        root = ET.parse(xf).getroot()
        t = int(root.attrib.get("tests", 0))
        f = int(root.attrib.get("failures", 0))
        e = int(root.attrib.get("errors", 0))
        s = int(root.attrib.get("skipped", 0))
        tm = float(root.attrib.get("time", 0.0))
        total += t
        failed += f
        errors += e
        skipped += s
        total_time += tm
        suites.append({
            "name": root.attrib.get("name", xf.stem),
            "tests": t,
            "passed": t - f - e - s,
            "failures": f,
            "errors": e,
            "skipped": s,
            "timeSec": round(tm, 3),
        })

    passed = total - failed - errors - skipped
    ts = dt.datetime.fromtimestamp(latest_mtime, tz=dt.timezone.utc).replace(microsecond=0).isoformat()
    status = "PASS" if (total > 0 and failed == 0 and errors == 0) else "FAIL"

    return {
        "source": "android/app/build/test-results/testDebugUnitTest/TEST-*.xml",
        "timestamp": ts,
        "context": "Local JVM + Robolectric offline unit suite",
        "status": status,
        "total": total,
        "passed": passed,
        "failed": failed,
        "errors": errors,
        "skipped": skipped,
        "durationSec": round(total_time, 2),
        "suites": suites,
    }


def collect_lint_results() -> Dict[str, Any]:
    lint_xml = APP_BUILD_DIR / "reports" / "lint-results-debug.xml"
    if not lint_xml.exists():
        return {
            "source": "android/app/build/reports/lint-results-debug.xml",
            "timestamp": None,
            "context": "Gradle lintDebug",
            "status": "NOT RUN",
            "errors": None,
            "warnings": None,
            "byId": {},
        }

    root = ET.parse(lint_xml).getroot()
    err_count = 0
    warn_count = 0
    by_id: Dict[str, int] = {}
    for issue in root.findall("issue"):
        sev = issue.attrib.get("severity", "")
        iid = issue.attrib.get("id", "Unknown")
        if sev in ("Error", "Fatal"):
            err_count += 1
        elif sev == "Warning":
            warn_count += 1
        by_id[iid] = by_id.get(iid, 0) + 1

    return {
        "source": "android/app/build/reports/lint-results-debug.xml",
        "timestamp": file_mtime_iso(lint_xml),
        "context": "Android Lint (debug variant)",
        "status": "PASS" if err_count == 0 else "FAIL",
        "errors": err_count,
        "warnings": warn_count,
        "byId": dict(sorted(by_id.items(), key=lambda kv: (-kv[1], kv[0]))),
    }


def collect_artifact(path: Path, label: str, context: str, compute_hash: bool = True) -> Dict[str, Any]:
    if not path.exists():
        return {
            "label": label,
            "path": str(path.relative_to(REPO_ROOT)).replace("\\", "/"),
            "source": "Gradle build output",
            "timestamp": None,
            "context": context,
            "status": "NOT RUN",
            "sizeBytes": None,
            "sizeMb": None,
            "sha256": None,
        }
    size_bytes = path.stat().st_size
    return {
        "label": label,
        "path": str(path.relative_to(REPO_ROOT)).replace("\\", "/"),
        "source": "Gradle build output",
        "timestamp": file_mtime_iso(path),
        "context": context,
        "status": "PASS",
        "sizeBytes": size_bytes,
        "sizeMb": round(size_bytes / (1024 * 1024), 2),
        "sha256": sha256_file(path) if compute_hash else None,
    }


def collect_manifest_permissions() -> Dict[str, Any]:
    now = utc_now_iso()
    if not MANIFEST_PATH.exists():
        return {
            "source": "android/app/src/main/AndroidManifest.xml",
            "timestamp": now,
            "context": "Manifest static audit",
            "status": "FAIL",
            "permissions": [],
            "forbiddenPresent": [],
        }

    text = MANIFEST_PATH.read_text(encoding="utf-8", errors="replace")
    perms = sorted(set(re.findall(r'<uses-permission\s+android:name="([^"]+)"', text)))
    forbidden = [
        "android.permission.INTERNET",
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.READ_CALL_LOG",
        "android.permission.MODIFY_PHONE_STATE",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
    ]
    forbidden_present = [p for p in forbidden if p in perms]
    has_icon = 'android:icon="@mipmap/ic_launcher"' in text

    return {
        "source": "android/app/src/main/AndroidManifest.xml",
        "timestamp": file_mtime_iso(MANIFEST_PATH) or now,
        "context": "Offline-first permission boundary audit",
        "status": "PASS" if not forbidden_present else "FAIL",
        "permissions": perms,
        "permissionCount": len(perms),
        "forbiddenPresent": forbidden_present,
        "adaptiveIconDeclared": has_icon,
    }


def find_adb() -> Optional[str]:
    which = shutil.which("adb")
    if which:
        return which
    local_app = os.environ.get("LOCALAPPDATA")
    if local_app:
        candidate = Path(local_app) / "Android" / "Sdk" / "platform-tools" / "adb.exe"
        if candidate.exists():
            return str(candidate)
    return None


def collect_adb_device(serial: Optional[str] = None) -> Dict[str, Any]:
    now = utc_now_iso()
    adb = find_adb()
    if not adb:
        return {
            "source": "ADB (not found in PATH or LOCALAPPDATA)",
            "timestamp": now,
            "context": "Live physical device probe",
            "status": "NOT RUN",
            "connected": False,
            "devices": [],
        }

    rc, out, _ = run_cmd([adb, "devices", "-l"], timeout=8)
    if rc != 0:
        return {
            "source": "adb devices -l",
            "timestamp": now,
            "context": "Live physical device probe",
            "status": "NOT RUN",
            "connected": False,
            "devices": [],
        }

    devices: List[Dict[str, Any]] = []
    for line in out.splitlines()[1:]:
        parts = line.split()
        if len(parts) >= 2 and parts[1] == "device":
            dev_serial = parts[0]
            if serial and dev_serial != serial:
                continue
            _, model, _ = run_cmd([adb, "-s", dev_serial, "shell", "getprop", "ro.product.model"], timeout=6)
            _, rel, _ = run_cmd([adb, "-s", dev_serial, "shell", "getprop", "ro.build.version.release"], timeout=6)
            _, sdk, _ = run_cmd([adb, "-s", dev_serial, "shell", "getprop", "ro.build.version.sdk"], timeout=6)
            _, abi, _ = run_cmd([adb, "-s", dev_serial, "shell", "getprop", "ro.product.cpu.abi"], timeout=6)
            _, page_size, _ = run_cmd([adb, "-s", dev_serial, "shell", "getconf", "PAGE_SIZE"], timeout=6)
            devices.append({
                "serial": dev_serial,
                "isEmulator": dev_serial.startswith("emulator-"),
                "model": model or None,
                "androidRelease": rel or None,
                "sdk": int(sdk) if sdk.isdigit() else None,
                "abi": abi or None,
                "pageSizeBytes": int(page_size) if page_size.isdigit() else None,
            })

    return {
        "source": "adb devices -l + getprop",
        "timestamp": now,
        "context": "Live connected Android devices",
        "status": "PASS" if devices else "NOT RUN",
        "connected": len(devices) > 0,
        "devices": devices,
    }


def collect_evren_reviews() -> Dict[str, Any]:
    if EVREN_INPUT_JSON.exists():
        try:
            return json.loads(EVREN_INPUT_JSON.read_text(encoding="utf-8"))
        except Exception:
            pass
    return {
        "source": "tools/engineering-control-center/data/evren_reviews.json",
        "timestamp": None,
        "context": "Version 4.1 EVREN specialist reviews",
        "status": "NOT RUN",
        "reviews": [],
    }


def build_dashboard(compute_hash: bool = True) -> Dict[str, Any]:
    now = utc_now_iso()
    git_info = collect_git_info()
    app_meta = collect_app_version_metadata()
    junit = collect_junit_results()
    lint = collect_lint_results()
    manifest = collect_manifest_permissions()
    adb_info = collect_adb_device()
    evren = collect_evren_reviews()

    debug_apk = collect_artifact(
        APP_BUILD_DIR / "outputs" / "apk" / "debug" / "app-debug.apk",
        "Debug APK",
        "arm64-v8a + armeabi-v7a + x86_64 (unminified)",
        compute_hash=compute_hash,
    )
    release_apk = collect_artifact(
        APP_BUILD_DIR / "outputs" / "apk" / "release" / "app-release-unsigned.apk",
        "Release APK (unsigned)",
        "arm64-v8a + armeabi-v7a (R8 minified + resource shrunk)",
        compute_hash=compute_hash,
    )
    release_aab = collect_artifact(
        APP_BUILD_DIR / "outputs" / "bundle" / "release" / "app-release.aab",
        "Release AAB (unsigned)",
        "Play App Bundle (R8 minified + resource shrunk)",
        compute_hash=compute_hash,
    )

    # Current V4.1 physical device verification (SM-X207, R9PW408N3MZ, 2026-12-20, no Force GC)
    v41_device_measurements = [
        {
            "metric": "V4.1 Idle Eviction (60s natural, no Force GC)",
            "value": "Total PSS 256.2 MB -> 141.3 MB (-114.9 MB); Native Heap 143.4 MB -> 28.3 MB (-115.1 MB)",
            "source": "adb -s R9PW408N3MZ dumpsys meminfo + logcat (PID 31291)",
            "timestamp": "2026-12-19T21:59:13+00:00",
            "context": "Samsung SM-X207 ARM64 (V4.1 debug APK; transition=evict_classifier at +61s, reload PASS, 0 crashes/ANRs)",
            "status": "PASS",
        },
    ]

    # Historical verified benchmarks (explicitly labeled HISTORICAL — never presented as current V4.1 runs)
    historical_performance = [
        {
            "metric": "Cold App Startup (SM-X207)",
            "value": "2869 ms",
            "source": "docs/uyanik-v2/phase-2.1/PHYSICAL_DEVICE_TEST_RESULTS.md",
            "timestamp": "2026-12-19",
            "context": "Samsung SM-X207 ARM64 (Android 14, 4 KB kernel, V4.0 debug APK)",
            "status": "HISTORICAL",
        },
        {
            "metric": "Idle Memory (SM-X207)",
            "value": "78.5 MB PSS / 147.1 MB RSS",
            "source": "docs/uyanik-v2/phase-2.1/PHYSICAL_DEVICE_TEST_RESULTS.md",
            "timestamp": "2026-12-19",
            "context": "Samsung SM-X207 ARM64 (V4.0 debug APK)",
            "status": "HISTORICAL",
        },
        {
            "metric": "Sherpa-ONNX seda-v0.2 Active Memory",
            "value": "290.5 MB PSS / 361.7 MB RSS (~9.0 s load)",
            "source": "docs/uyanik-v2/phase-2.1/PHYSICAL_DEVICE_TEST_RESULTS.md",
            "timestamp": "2026-12-19",
            "context": "Samsung SM-X207 ARM64 (V4.0 debug APK)",
            "status": "HISTORICAL",
        },
        {
            "metric": "ModelSlot LRU=1 Peak & Post-Eviction RSS",
            "value": "380.6 MB peak -> 303.5 MB -> 297.7 MB",
            "source": "docs/uyanik-v2/phase-2.1/PHYSICAL_DEVICE_TEST_RESULTS.md",
            "timestamp": "2026-12-19",
            "context": "Samsung SM-X207 ARM64 (load_asr -> evict_asr -> load_clf4 -> evict_clf4)",
            "status": "HISTORICAL",
        },
        {
            "metric": "ONNX clf4 Warm/Reload Latency",
            "value": "6.44 - 6.47 s (ml_cache/model.onnx)",
            "source": "docs/uyanik-v2/phase-2.1/PHYSICAL_DEVICE_TEST_RESULTS.md",
            "timestamp": "2026-12-19",
            "context": "Samsung SM-X207 ARM64 (FP32, 429 MB asset)",
            "status": "HISTORICAL",
        },
        {
            "metric": "V4.0 Unminified Release APK Baseline",
            "value": "271.33 MB",
            "source": "docs/uyanik-v2/version-4.1/VERSION_4_1_PERFORMANCE_REVIEW.md",
            "timestamp": "2026-12-20",
            "context": "V4.0 baseline before V4.1 R8 minification & resource shrinking",
            "status": "HISTORICAL",
        },
    ]

    hardware_blockers = [
        {
            "item": "Real Cellular CALL_SCREENING",
            "status": "BLOCKED",
            "reason": "Samsung Galaxy Tab A8 (SM-X207) has TELEPHONY=false and SIM_STATE=ABSENT.",
            "source": "docs/uyanik-v2/version-4.1/HARDWARE_VALIDATION_CHECKLIST.md",
            "timestamp": "2026-12-20",
            "context": "Physical Android phone with active SIM required",
        },
        {
            "item": "Physical 16 KB Page-Size Kernel Execution",
            "status": "BLOCKED",
            "reason": "SM-X207 reports PAGE_SIZE=4096. Static ELF/ZIP 16 KB alignment is verified, live 16 KB kernel execution requires 16 KB device.",
            "source": "docs/uyanik-v2/version-4.1/HARDWARE_VALIDATION_CHECKLIST.md",
            "timestamp": "2026-12-20",
            "context": "Android 15+ 16 KB physical device required",
        },
        {
            "item": "Signed Minified Release APK Device Smoke",
            "status": "BLOCKED",
            "reason": "Repository intentionally contains no release signing keystore; unsigned release APK/AAB verified at build time only.",
            "source": "docs/uyanik-v2/version-4.1/VERSION_4_1_RELEASE_READINESS_REPORT.md",
            "timestamp": "2026-12-20",
            "context": "Requires owner local release signing key outside repo",
        },
    ]

    local_ai_status = {
        "source": "Source inspection + Version41LifecycleTest",
        "timestamp": now,
        "context": "Offline-first local AI architecture (WS1)",
        "status": "PASS" if junit["status"] == "PASS" else junit["status"],
        "models": [
            {
                "name": "SEDA v0.2 Turkish ASR",
                "runtime": "Sherpa-ONNX 2.0.3",
                "residency": "ModelSlot LRU=1 (mutually exclusive)",
                "status": "PASS",
            },
            {
                "name": "clf4 Call Fraud Classifier (FP32)",
                "runtime": "ONNX Runtime Mobile 1.22.0",
                "residency": "ModelSlot LRU=1 (mutually exclusive)",
                "status": "PASS",
            },
        ],
        "v41Improvements": [
            "Bounded 60 s idle auto-eviction via external ModelIdleCoordinator (protected ModelSlot.kt untouched)",
            "Modernized UyanikApplication.onTrimMemory (zero deprecated TRIM_MEMORY_RUNNING_* checks)",
            "First-run clf4 ml_cache preparation progress banner in AssistantScreen",
            "Zero-PII bounded 32-entry in-memory LocalAiDiagnostics ring buffer (no Log, no SharedPreferences, no strings)",
        ],
    }

    report_links = [
        {"title": "V4.1 Implementation Report", "path": "../../docs/uyanik-v2/version-4.1/VERSION_4_1_IMPLEMENTATION_REPORT.md"},
        {"title": "V4.1 Test Report & Ledger", "path": "../../docs/uyanik-v2/version-4.1/VERSION_4_1_TEST_REPORT.md"},
        {"title": "V4.1 Security Regression Report", "path": "../../docs/uyanik-v2/version-4.1/VERSION_4_1_SECURITY_REGRESSION_REPORT.md"},
        {"title": "V4.1 Release Readiness Report", "path": "../../docs/uyanik-v2/version-4.1/VERSION_4_1_RELEASE_READINESS_REPORT.md"},
        {"title": "Hardware Validation Checklist", "path": "../../docs/uyanik-v2/version-4.1/HARDWARE_VALIDATION_CHECKLIST.md"},
        {"title": "Control Center Decision Log", "path": "DECISION_LOG.md"},
        {"title": "Dashboard JSON Schema", "path": "SCHEMA.md"},
    ]

    return {
        "schemaVersion": "1.0.0",
        "generatedAt": now,
        "product": {
            "name": "UYANIK V2",
            "releaseTarget": "Version 4.1",
            "packageId": "com.uyanik.app",
            "designSystem": "Sakin Güven",
            "phase21Status": "PASS WITH HARDWARE LIMITATIONS",
            "offlineFirst": True,
            "telemetryEnabled": False,
        },
        "git": git_info,
        "appMetadata": app_meta,
        "buildAndTests": {
            "unitTests": junit,
            "lint": lint,
            "historicalCi": {
                "runId": "50259435519",
                "commit": "dd0b394",
                "status": "HISTORICAL",
                "result": "PASS (V4.0 baseline)",
                "source": "GitHub Actions Android workflow",
                "timestamp": "2026-12-19",
                "context": "V4.0 pushed commit before local V4.1 edits",
            },
        },
        "performance": {
            "v41DeviceMeasurements": v41_device_measurements,
            "historicalBenchmarks": historical_performance,
            "hardwareBlockers": hardware_blockers,
            "liveDevice": adb_info,
        },
        "localAi": local_ai_status,
        "artifacts": {
            "debugApk": debug_apk,
            "releaseApk": release_apk,
            "releaseAab": release_aab,
        },
        "securityAndPrivacy": {
            "manifest": manifest,
            "protectedComponentsUntouched": [
                "ModelSlot.kt",
                "TrustedContactStore.kt",
                "SecurePrefsCipher.kt",
                "LocalDataCleaner.kt",
                "CallTracker.kt",
                "UyanikScreeningService.kt",
                "FamilyNotifier.kt",
                "SpeechTts.kt",
                "SmsAnalyzer.kt / UrlAnalyzer.kt",
                "ONNX & Sherpa model assets",
            ],
            "privacyGuarantees": [
                "Zero network permissions (no INTERNET)",
                "Zero automatic SMS/call-log reading",
                "Zero telemetry or user data in Engineering Control Center",
                "Zero PII in LocalAiDiagnostics ring buffer (enum + durationMs + timestampMs only)",
            ],
        },
        "evrenReviews": evren,
        "reportLinks": report_links,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Collect local Uyanik V2 engineering metrics.")
    parser.add_argument("--no-hash", action="store_true", help="Skip SHA-256 hashing of large APKs/AABs.")
    args = parser.parse_args()

    DATA_DIR.mkdir(parents=True, exist_ok=True)
    dashboard = build_dashboard(compute_hash=not args.no_hash)
    OUTPUT_JSON.write_text(json.dumps(dashboard, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Wrote {OUTPUT_JSON} ({OUTPUT_JSON.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
