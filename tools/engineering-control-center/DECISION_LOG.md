# Engineering Control Center — Decision Log

## DEC-001: Zero-Dependency Local Static Architecture
- **Decision:** Implement the Engineering Control Center as a zero-dependency local Python collector (`collect_metrics.py`) + static HTML/CSS/JS dashboard under `tools/engineering-control-center/`.
- **Rationale:** Avoids introducing Node/npm toolchains, background servers, cloud dependencies, or modifications to the consumer Android app. Works offline on Windows PowerShell with the existing `.venv` Python interpreter.

## DEC-002: Strict Data Provenance & No-Fabrication Rule
- **Decision:** Every metric block includes `source`, `timestamp`, `context`, and `status` (`PASS`, `FAIL`, `NOT RUN`, `BLOCKED`, `HISTORICAL`). Missing artifacts emit `null` + `NOT RUN`, never `0`.
- **Rationale:** Prevents historical V4.0 benchmarks or hardware-blocked checks from being misrepresented as current V4.1 passes.

## DEC-003: Complete Separation from Consumer App & Zero Telemetry
- **Decision:** No Android app code reads or writes to the Control Center, and no user data or PII is ever ingested.
- **Rationale:** Preserves UYANIK V2's privacy-first, offline-first, zero-telemetry architecture and KVKK compliance.
