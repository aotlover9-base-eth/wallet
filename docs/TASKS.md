# Task Tracker

Status values: **Pending** · **In progress** · **Blocked** · **Done**

## Phase 0 — Research and Technical Validation

| ID | Task | Status | Notes |
|---|---|---|---|
| P0-T1 | Wallet Core integration spike | Blocked | Needs GitHub Packages `read:packages` token + arm64/x86_64 16 KB emulator/device |
| P0-T2 | Derivation vectors (`docs/test-vectors.md`) | Pending | Needs Foundry `cast` / `solana-keygen` or spike verification |
| P0-T3 | EVM signing spike (Sepolia, EIP-191/712) | Blocked | Needs Sepolia faucet/RPC + signing library from P0-T1 |
| P0-T4 | Solana spike (devnet, v1 transaction parse) | Blocked | Protocol baseline recorded in `docs/adr/0003-solana-v1-protocol-baseline.md`; needs devnet + library spike |
| P0-T5 | L2 fee prediction vs actual spike | Blocked | Needs testnet faucets/RPCs |
| P0-T6 | Vault spike (Keystore, StrongBox, Argon2id timing) | Blocked | Needs physical Android device / emulator |
| P0-T7 | Data provider evaluation | Pending | Needs developer decision on provider terms/keys |
| P0-T8 | Publication and legal (Play org account, D-U-N-S) | Blocked | Official requirements recorded in `docs/adr/0002-play-organization-and-distribution.md`; needs developer decision |
| P0-T9 | Toolchain version check | Done | Verified against official docs and CI run `50076453346`; recorded in `docs/adr/0001-toolchain-and-target-sdk.md` |

## Phase 1 — Project Initialization

| ID | Task | Status | Notes |
|---|---|---|---|
| P1-T1 | Create project, version catalog, convention plugins | In progress | Partial: single-module `:app` + `libs.versions.toml` verified in CI (`50076453346`); `build-logic/` convention plugins pending |
| P1-T2 | Create multi-module structure (`§8`) & `checkModuleBoundaries` | Pending | |
| P1-T3 | Manifest hardening | Done | Verified in CI lint (`50076453346`): `allowBackup=false`, `dataExtractionRules`, `usesCleartextTraffic=false`, `INTERNET` only, single exported `MainActivity` |
| P1-T4 | `:core:common` (`AppResult`, `AppError`, `SafeLog`, lint ban on `android.util.Log`) | Pending | |
| P1-T5 | Hilt wiring & CI workflow | In progress | CI workflow `.github/workflows/ci.yml` verified green (`50076453346`); Hilt wiring pending |
| P1-T6+ | Remaining Phase 1 initialization & verification | Pending | Gradle dependency verification (`verification-metadata.xml`), static analysis |
