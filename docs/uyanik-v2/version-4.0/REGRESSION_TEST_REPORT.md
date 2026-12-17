# Version 4.0 — Regression Test Report

**Date:** 2026-12-18  
**Command:** `.\gradlew.bat testDebugUnitTest --rerun-tasks`  
**Result:** **PASS** (`TEST_EXIT=0`, 1m 0s, **147 / 147 PASS**, `fail=0`, `err=0`, `skip=0`).

| Suite | Passed / Total |
|---|---:|
| `AcademyLogicTest` | 9 / 9 |
| `AssistantInputPolicyTest` | 4 / 4 |
| `BenchUtilTest` | 3 / 3 |
| `CallPolicyTest` | 6 / 6 |
| `CallStateMachineTest` | 5 / 5 |
| `DecisionTest` | 4 / 4 |
| `FamilyMessageTest` | 7 / 7 |
| `FamilyScreenLogicTest` | 4 / 4 |
| `ManifestSecurityTest` | 3 / 3 |
| `ModelSlotTest` | 6 / 6 |
| `ParityGoldenTest` | 1 / 1 |
| `Phase33HardeningTest` | 4 / 4 |
| `RuntimeAndFlowTest` | 7 / 7 |
| `SafetyIntelligenceTest` | 9 / 9 |
| `SecureCallerHasherTest` | 3 / 3 |
| `SmsProtectionTest` | 15 / 15 |
| `TrustedContactStoreTest` | 11 / 11 |
| `UnifiedProtectionTest` | 7 / 7 |
| `UrlProtectionTest` | 16 / 16 |
| `Version34IntegrationTest` | 8 / 8 |
| `Version35FamilyPrivacyTest` | 4 / 4 |
| `Version36ExperienceTest` | 3 / 3 |
| `VoiceUxAndAccessibilityTest` | 5 / 5 |
| `WordPieceTokenizerTest` | 3 / 3 |
| **TOTAL** | **147 / 147** |

## Final Emulator Smoke (`emulator-5554`, Pixel 6, Android 15)
- `OFFLINE_PILL=True` (`01_v40_protect_home_offline_pill.png`)
- `ACADEMY_CAT_COUNT=True` (`02_v40_academy_home.png`)
- Responsive `720.dp` landscape framing verified (`03_v40_academy_landscape_responsive.png`)
- Assistant home verified (`04_v40_assistant_home.png`)
- `APP_FATAL_COUNT=0`
