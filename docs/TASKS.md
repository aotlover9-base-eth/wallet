# Task Tracker

Status values: **Pending** · **In progress** · **Blocked** · **Done**

**Developer ADR approval:** ADRs `0001`, `0002`, and `0003` approved by the developer on `2026-12-17`.

## Phase 0 — Research and Technical Validation

| ID | Task | Status | Notes |
|---|---|---|---|
| P0-T1 | Wallet Core integration spike | Blocked | Needs GitHub Packages `read:packages` token + arm64/x86_64 16 KB emulator/device |
| P0-T2 | Derivation vectors (`docs/test-vectors.md`) | In progress | Index 0 EVM (`0x9858...da94`) and Solana (`HAgk...pqk`) verified in CI; indexes 1–4 CLI cross-check (`cast`/`solana-keygen`) pending |
| P0-T3 | EVM signing spike (Sepolia, EIP-191/712) | Blocked | Needs Sepolia faucet/RPC + signing library from P0-T1 |
| P0-T4 | Solana spike (devnet, v1 transaction parse) | Blocked | `docs/adr/0003-solana-v1-protocol-baseline.md` approved 2026-12-17; needs devnet + library spike |
| P0-T5 | L2 fee prediction vs actual spike | Blocked | Needs testnet faucets/RPCs |
| P0-T6 | Vault spike (Keystore, StrongBox, Argon2id timing) | Blocked | Needs physical Android device / emulator |
| P0-T7 | Data provider evaluation | Pending | Needs developer decision on provider terms/keys |
| P0-T8 | Publication and legal (Play org account, D-U-N-S) | Blocked | `docs/adr/0002-play-organization-and-distribution.md` approved 2026-12-17; needs Play org/D-U-N-S action |
| P0-T9 | Toolchain version check | Done | `docs/adr/0001-toolchain-and-target-sdk.md` approved 2026-12-17; verified in CI (`50076453346`) |

## Phase 1 — Project Initialization

| ID | Task | Status | Notes |
|---|---|---|---|
| P1-T1 | Create project, version catalog, convention plugins | Done | 27 modules, `gradle/libs.versions.toml`, and `build-logic/convention` plugins (`wallet.kotlin.jvm`, `wallet.android.library`, `wallet.android.compose`) |
| P1-T2 | Create multi-module structure (`§8`) & `checkModuleBoundaries` | Done | All 27 modules created; `checkModuleBoundaries` task + `ModuleBoundaryRulesTest` unit tests wired into CI |
| P1-T3 | Manifest hardening | Done | Verified in CI lint (`50076453346`): `allowBackup=false`, `dataExtractionRules`, `usesCleartextTraffic=false`, `INTERNET` only, single exported `MainActivity` |
| P1-T4 | `:core:common` (`AppResult`, `AppError`, `DispatcherProvider`, `SafeLog`, ban `android.util.Log`) | Done | Implemented with `AppResultTest` & `SafeLogTest`; `android.util.Log` banned via CI grep step |
| P1-T5 | Hilt wiring & CI workflow | Done | CI workflow `.github/workflows/ci.yml` complete; Hilt `2.57.1` + KSP `2.2.10-2.0.2` wired in `:app` |
| P1-T6+ | Gradle dependency verification (`verification-metadata.xml`) | Pending | Deferred until Phase 0 external dependencies are added |

## Phase 2 — Design System and Navigation

| ID | Task | Status | Notes |
|---|---|---|---|
| P2-T1 | UI direction approval (`docs/reports/P2-T1.md`) | Done | Lead-approved 2026-12-17 |
| P2-T2 | Design tokens & `WalletTheme` (`:core:designsystem`) | Done | Dark-first near-black surfaces, teal/mint accent, fixed semantics, `CompositionLocal` tokens, CI hex-color ban |
| P2-T3 | Shared components & `SecureScreen` (`:core:ui`) | Done | `AmountText`, `AddressText`, `ChainBadge`, `AssetRow`, `TxRow`, `WarningBanner`, `PrimaryButton`, `SkeletonList`, `SecureScreen` |
| P2-T4 | Navigation 3 shell (`:app`) | Done | `Splash` -> `Onboarding` / `LockGate` / `Main` bottom bar (`Home`, `Activity`, `NFTs`, `Settings`), per-tab stack, `NavigationSanitizer` |
| P2-T5 | `StateContainer` & `AppErrorMessageMapper` | Done | Typed error mapping & `UiContentState` (`Loading`/`Content`/`Empty`/`Error`) with unit tests |
| P2-T6 | Developer panel (`dev` flavor only) | Done | `app/src/dev/` token & state previewer; absent from `user` flavor |

## Phase 3 — Onboarding

| ID | Task | Status | Notes |
|---|---|---|---|
| P3-T1 | Onboarding UI approval (`docs/reports/P3-T1.md`) | Done | Lead-approved 2026-12-17 |
| P3-T2 | Domain ports & BIP-39 wordlist (`:domain`) | Done | `MnemonicService`, `VaultService`, `WalletRepository`, `SecretPhrase`, 2048-word `english.txt` (`Bip39WordlistTest`) |
| P3-T3 | `OnboardingStateMachine` (`:feature:onboarding`) | Done | Transitions, back, skip-backup warning, verify retries, non-secret `UiState` (`OnboardingStateMachineTest`) |
| P3-T4 | Onboarding screens & `SeedWordKeyboard` | Done | Welcome, Create, Import, Passcode, Biometric, Backup (tap-to-reveal, no copy), Verify, `SecureScreen` |
| P3-T5 | `dev` fakes & `user` honest notice | Done | `FakeMnemonicService`/`FakeVaultService`/`FakeWalletRepository` in `app/src/dev/`; `user` flavor blocks fake seeds |
| P3-T6 | Navigation 3 integration | Done | Wired into `RootFlow.ONBOARDING` with backup-pending warning banner |

## Phase 4 — Wallet Generation

| ID | Task | Status | Notes |
|---|---|---|---|
| P4-T1 | BIP-39 entropy, encode/decode, NFKD, PBKDF2-HMAC-SHA512 (`:blockchain:signing`) | Done | `Bip39Codec` + `RealMnemonicService` backed by Bouncy Castle `1.87` (ADR-0004); `withSeed` wipes in `finally` |
| P4-T2 | `DerivationProfile` (`:blockchain:core`) & BIP-32/SLIP-0010 (`:blockchain:signing`) | Done | Explicit paths only for EVM & Solana (`HdKeyDerivation`) |
| P4-T3 | Address encoding (`AddressEncoder`) & `DerivedAccount` | Done | EIP-55 checksum + Solana Base58; duplicate detection & index allocation |
| P4-T4 | Test vectors & `docs/test-vectors.md` | Done | `Bip39AndDerivationVectorTest` (BIP-39 zero vectors, EVM index 0, Solana index 0, determinism, passphrases) |
| P4-T5 | Wire `RealMnemonicService` in `dev` flavor | Done | `user` flavor remains honest Phase 5 notice; zero secret persistence |
| P4-T6 | Import discovery (`discoverAccounts`, gap limit 5, offline index 0) | Done | `WalletAccountDeriverTest` with fake `AccountBalanceChecker` |
| P4-T7 | Private-key / watch-only import parsers | Pending | Deferred to keep Phase 4 focused on HD generation & vectors |

## Phase 5 — Secure Key Management

| ID | Task | Status | Notes |
|---|---|---|---|
| P5-T1 | Versioned vault format & atomic storage (`:core:security`) | Done | `VaultFormat`, `AtomicFileStore` in `noBackupFilesDir`, `VaultManagerTest` |
| P5-T2 | AES-256-GCM DEK encryption & AAD (`:core:security`) | Done | Random 256-bit DEK, 96-bit nonce, tamper rejection tested |
| P5-T3 | Passcode slot (Argon2id 64 MiB/3/4) & exponential backoff | Done | `VaultCrypto`, `PasscodeBackoff` (monotonic + wall clock) |
| P5-T4 | Android Keystore & biometric `CryptoObject` wrapper | Done | `AndroidKeystoreWrapper` (StrongBox/TEE fallback, enrollment invalidation); tested via `FakeKeystoreWrapper` |
| P5-T5 | `AppLockController` (Immediate/1m/5m/15m) | Done | `AppLockControllerTest` + `MainActivity` lifecycle wiring |
| P5-T6 | `SigningPolicy` & `BouncyCastleSigningEngine` (`:blockchain:signing`) | Done | Compiled testnet allowlist, pre-EIP-155/offchain/user-chain refusals (`SigningPolicyTest`) |
| P5-T7 | Wallet removal (`removeWallet`) | Done | Deletes vault file, Keystore aliases, and public metadata |
| P5-T8 | View phrase (re-auth + 60s auto-hide) & Change passcode (re-wrap DEK) | Done | `ViewPhraseScreen`, `ChangePasscodeScreen` with `SecureScreen` |
| P5-T9 | Public wallet/account metadata store & flavor wiring | Done | `LocalWalletMetadataStore` in `:data` (Room 3 deferred to Phase 6/8); wired to `dev` and `user` flavors |
