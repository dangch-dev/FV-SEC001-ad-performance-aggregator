# Engineering & AI Collaboration Standards

## 1. Architecture & Design Principles
- **Separation of Concerns**: Organize code cleanly into cohesive layers/modules (e.g., entry/interface, domain/business logic, data/I/O, core processing). Keep business rules decoupled from external frameworks and I/O details.
- **SOLID, KISS & YAGNI**: Prefer simple, direct designs over speculative abstractions or heavy frameworks when standard libraries suffice.
- **Small, Cohesive Units**: Keep files focused (< 250–300 lines) and functions small (< 40 lines) with early returns to minimize deep nesting.
- **Strict Typing & Immutability**: Favor immutable data structures (records, DTOs, value objects) and strong typing across module boundaries; avoid raw types or untyped maps.

## 2. Performance & Data Integrity
- **Memory-Safe I/O**: When processing large files or datasets, prefer streaming or chunked processing over loading entire payloads into memory.
- **Exact Arithmetic**: Avoid binary floating-point drift for financial or high-precision metrics; use fixed-point/scaled integers or arbitrary-precision decimal types during aggregation, rounding only at presentation/output boundaries.
- **Deterministic Behavior**: Define explicit tie-breaking and ordering rules whenever sorting, ranking, or deduplicating records.

## 3. Input Validation & Error Resilience
- **Validate at Boundaries**: Validate all external inputs (CLI flags, file headers, incoming payloads, records) immediately at the system boundary.
- **Graceful Degradation vs. Fail-Fast**:
  - Fail fast with clear messages and proper exit codes on unrecoverable configuration, missing resources, or completely invalid inputs.
  - For batch/stream processing with partial bad records, skip invalid items safely, record structured diagnostics (location + reason), and report summary counts without silent failures.
- **Safe Edge-Case Handling**: Explicitly guard against zero-division, empty inputs, character encoding quirks (e.g., UTF-8 BOM), and boundary values.

## 4. Code Quality, Testing & Observability
- **Self-Documenting Code**: Use clear, explicit naming. Comments should explain *why* (trade-offs, invariants), never *what*. Leave no dead code, unused imports, or commented-out blocks.
- **Deterministic Testing**: Write fast, isolated unit and integration tests covering happy paths, boundary conditions, malformed inputs, and error exit states.
- **Runtime Metrics**: Emit concise execution summaries (processed/skipped counts, elapsed time, memory usage) for batch/CLI workloads to aid profiling and verification.

## 5. AI Collaboration Workflow
- **Plan Before Coding**: Propose module structure, data flow, and edge-case handling for approval before implementing.
- **Incremental Delivery**: Implement and verify (compile, lint, test) one logical slice at a time.
- **Concise Documentation**: Keep `README.md` focused on setup, usage, architectural trade-offs, and verified benchmarks.