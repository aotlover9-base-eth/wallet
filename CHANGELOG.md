# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- **P5-T1–P5-T9 (Secure Key Management):**
  - `:core:security`: Versioned encrypted vault (`VaultFormat`, `AtomicFileStore`, `noBackupFilesDir`), AES-256-GCM with 256-bit DEK + 96-bit nonce + AAD, Argon2id (`64 MiB`, `3` iter, `4` lanes prod default), `PasscodeBackoff` (monotonic + wall clock), `AndroidKeystoreWrapper` (StrongBox/TEE fallback, biometric `CryptoObject`, invalidation fallback), `AppLockController`, and unit tests.
  - `:blockchain:signing`: `SigningPolicy` (`TestnetAllowlist`, pre-EIP-155 refusal, EIP-712 `domain.chainId` check, Solana genesis & `SolanaMessageSniffer` off-chain check, user-added chain block) inside `BouncyCastleSigningEngine.sign()`, with negative unit tests (`SigningPolicyTest`).
  - `:data` & `:app`: `LocalWalletMetadataStore` (public-only, interim before Room 3), `RealVaultService`, `LockGateScreen`, `ViewPhraseScreen` (re-auth + 60s auto-hide + `SecureScreen`), `ChangePasscodeScreen`, `Remove Wallet`, and unified `OnboardingEnvironment` for `dev` and `user` testnet builds.
- **P4-T1–P4-T6 (Wallet Generation):**
  - `docs/adr/0004-signing-engine-bouncycastle-fallback.md`: Approved Bouncy Castle `1.87` (`org.bouncycastle:bcprov-jdk18on`) fallback in `:blockchain:signing` while Wallet Core is blocked on token/device checks.
  - `:blockchain:core`: `ChainFamily`, `DerivationProfile` (all §10.4 EVM & Solana paths), `DerivedAccount`, `AccountBalanceChecker`, `SigningEngine`.
  - `:blockchain:signing`: `Bip39Codec` (`SecureRandom` 128/256-bit, SHA-256 checksum, NFKD, PBKDF2-HMAC-SHA512 2048 rounds, `withSeed` wiping), `HdKeyDerivation` (BIP-32 secp256k1 + SLIP-0010 Ed25519), `AddressEncoder` (EIP-55 + Base58), `WalletAccountDeriver` (gap-limit 5 discovery), `RealMnemonicService`, and vector/discovery tests (`docs/test-vectors.md`).
  - `:app` (`dev` flavor): Wired `RealMnemonicService` into `OnboardingEnvironment` with no secret persistence (`user` flavor remains honest Phase 5 notice).
- **P3-T1–P3-T6 (Onboarding):**
  - `:domain`: `MnemonicService`, `VaultService`, `WalletRepository` ports, `SecretPhrase` (`CharArray` with `wipe()`), official 2048-word BIP-39 English wordlist (`/bip39/english.txt`), and `Bip39WordlistTest`.
  - `:feature:onboarding`: `OnboardingStateMachine` (`OnboardingStateMachineTest`), `OnboardingFlowHost` (screens 2–6 with `SecureScreen`, tap-to-reveal, no copy button), and in-app `SeedWordKeyboard` with paste-and-clear-clipboard.
  - `:app`: Wired `dev`-only `OnboardingEnvironment` fakes (public test phrase only) and `user`-flavor honest Phase 4/5 notice into Navigation 3 `RootFlow.ONBOARDING`.
- **P1-T5 (Hilt wiring):** Wired Dagger Hilt `2.57.1` with KSP `2.2.10-2.0.2` in `:app` (`WalletApplication`, `@AndroidEntryPoint` on `MainActivity`).
- **P2-T1–P2-T6 (Design System & Navigation):**
  - `:core:designsystem`: `WalletColors` (dark-first near-black + teal/mint accent, light theme, fixed semantics), `WalletTypography` (`tnum`), `WalletSpacing` (`48.dp` touch target), `WalletShapes`, `WalletMotion`, and `WalletTheme` `CompositionLocal` tokens; lead-approved direction recorded in `docs/reports/P2-T1.md`.
  - `:core:ui`: `AmountText`, `AddressText`, `ChainBadge`, `AssetRow`, `TxRow`, `WarningBanner`, `PrimaryButton`, `StateContainer`, `SkeletonList`, `SecureScreen`, `AppErrorMessageMapper`, `WalletFormatters`, and unit tests.
  - `:app`: Navigation 3 (`1.2.2`) shell with per-tab back stacks (`Home`, `Activity`, `NFTs`, `Settings`), `LockGate`, `NavigationSanitizer` (never restoring secret/confirmation routes), and `dev`-only `DevPanelProvider` (absent from `user` flavor).
  - CI: added `:core:ui:testDebugUnitTest` and literal hex-color ban outside `:core:designsystem` tokens.
- **P1-T1 / P1-T2:** Created `build-logic/convention` plugins (`wallet.kotlin.jvm`, `wallet.android.library`, `wallet.android.compose`, `wallet.module.boundaries`), all 27 modules from `ROADMAP.md` §8, `checkModuleBoundaries` Gradle task, and `ModuleBoundaryRulesTest` unit tests.
- **P1-T4:** Implemented `:core:common` (`AppResult`, `AppError` taxonomy, `DispatcherProvider`, `SafeLog` with key/mnemonic/token redaction) and unit tests (`AppResultTest`, `SafeLogTest`).
- **P1-T5 (CI):** Expanded `.github/workflows/ci.yml` with `android.util.Log` ban, `MAINNET_SIGNING=false` check, secret scan, `build-logic` tests, `checkModuleBoundaries`, `:core:common:test`, and both `dev`/`user` debug builds.
- **ADR Approval:** Recorded developer approval (2026-12-17) on ADRs `0001`, `0002`, and `0003`.
- **P0-T9 / Phase 0 Research Records:** Verified toolchain baseline against official Android/Play/Solana documentation and added ADRs: `docs/adr/0001-toolchain-and-target-sdk.md`, `docs/adr/0002-play-organization-and-distribution.md`, `docs/adr/0003-solana-v1-protocol-baseline.md`, and `docs/reports/P0-T9.md`.
- **P1-T1 (partial):** Initial single-module `:app` Android skeleton with Gradle version catalog (`gradle/libs.versions.toml`), `audience` flavors (`dev`, `user`), `debug`/`release` build types, `BuildConfig.MAINNET_SIGNING = false`, dark-first Compose status screen in `MainActivity`, and `MainnetSigningLockTest`.
- **P1-T3:** Hardened `AndroidManifest.xml` (`allowBackup=false`, `dataExtractionRules` excluding all domains, `usesCleartextTraffic=false`, `INTERNET`-only permission, single exported `MainActivity`).
- **P1-T5 (CI part only):** GitHub Actions workflow `.github/workflows/ci.yml` running `testDevDebugUnitTest`, `lintDevDebug`, `assembleDevDebug`, and `assembleUserDebug` with JDK 17 and Android SDK 36.
- Initial living documentation: `README.md`, `ARCHITECTURE.md`, `SECURITY.md`, `docs/TASKS.md`, and `docs/reports/P1-T1.md`.
