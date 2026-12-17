# Task Tracker

Status values: **Pending** · **In progress** · **Blocked** · **Done**

## Phase 0 — Research and Technical Validation

| ID | Task | Status | Notes |
|---|---|---|---|
| P0-T1 | Wallet Core integration spike | Pending | |
| P0-T2 | Derivation vectors (`docs/test-vectors.md`) | Pending | |
| P0-T3 | EVM signing spike (Sepolia, EIP-191/712) | Pending | |
| P0-T4 | Solana spike (devnet, v1 transaction parse) | Pending | |
| P0-T5 | L2 fee prediction vs actual spike | Pending | |
| P0-T6 | Vault spike (Keystore, StrongBox, Argon2id timing) | Pending | |
| P0-T7 | Data provider evaluation | Pending | |
| P0-T8 | Publication and legal (Play org account, D-U-N-S) | Pending | |
| P0-T9 | Toolchain version check | Pending | Baseline fallback recorded in `ARCHITECTURE.md` for CI proof |

## Phase 1 — Project Initialization

| ID | Task | Status | Notes |
|---|---|---|---|
| P1-T1 | Create project, version catalog, convention plugins | In progress | Partial: single-module `:app` + `libs.versions.toml` created; `build-logic/` convention plugins pending |
| P1-T2 | Create multi-module structure (`§8`) & `checkModuleBoundaries` | Pending | |
| P1-T3 | Manifest hardening | Done | `allowBackup=false`, `dataExtractionRules`, `usesCleartextTraffic=false`, `INTERNET` only, single exported `MainActivity` (awaiting CI lint verification) |
| P1-T4 | `:core:common` (`AppResult`, `AppError`, `SafeLog`, lint ban on `android.util.Log`) | Pending | |
| P1-T5 | Hilt wiring & CI workflow | In progress | CI workflow `.github/workflows/ci.yml` created (not yet executed); Hilt wiring pending |
| P1-T6+ | Remaining Phase 1 initialization & verification | Pending | Gradle dependency verification (`verification-metadata.xml`), static analysis |
