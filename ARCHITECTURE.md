# Architecture

This document tracks the implemented module structure, toolchain versions, and dependencies. See [ROADMAP.md](ROADMAP.md) §7 and §8 for the target architecture.

## Current State (Phase 1 Multi-Module Skeleton)

All 27 modules from ROADMAP.md §8 are created with convention plugins in `build-logic/` and enforced by the `checkModuleBoundaries` Gradle task:

- **Build logic (`build-logic/convention`):**
  - `wallet.kotlin.jvm` — pure Kotlin/JVM modules (`:core:common`, `:core:testing`, `:domain`, `:blockchain:core`)
  - `wallet.android.library` — Android library modules (`compileSdk 36`, `minSdk 28`, JDK 17)
  - `wallet.android.compose` — Compose + Material 3 library configuration
  - `wallet.module.boundaries` — `checkModuleBoundaries` task encoding ROADMAP §7.1 and §8 forbidden edges
- **Implemented:**
  - `:app` — `MainActivity` (Navigation 3 shell with Splash/Onboarding/Lock/Main bottom bar, per-tab back stack, `NavigationSanitizer`), hardened `AndroidManifest.xml`, `BuildConfig.MAINNET_SIGNING = false`, `dev`-only `DevPanelProvider`, `MainnetSigningLockTest`, `WalletNavigationStateTest`
  - `:core:common` — `AppResult`, `AppError` taxonomy, `DispatcherProvider`, `SafeLog` with secret/key/mnemonic redaction, and JVM unit tests (`AppResultTest`, `SafeLogTest`)
  - `:core:designsystem` — `WalletColors` (dark/light), `WalletTypography` (with `tnum`), `WalletSpacing`, `WalletShapes`, `WalletMotion`, `WalletTheme` with `CompositionLocal` tokens
  - `:core:ui` — `AmountText`, `AddressText`, `ChainBadge`, `AssetRow`, `TxRow`, `WarningBanner`, `PrimaryButton`, `StateContainer`, `SkeletonList`, `SecureScreen`, `AppErrorMessageMapper`, `WalletFormatters`, and JVM unit tests
  - `:domain` — `MnemonicService`, `VaultService`, `WalletRepository` ports, `SecretPhrase`, and official BIP-39 English wordlist (`2048` words, `Bip39WordlistTest`)
  - `:blockchain:core` — `ChainFamily`, `DerivationProfile` (all §10.4 EVM & Solana paths), `DerivedAccount`, `AccountBalanceChecker`, `SigningEngine`
  - `:core:security` — `VaultManager`, `VaultCrypto` (Argon2id + AES-256-GCM), `VaultFormat`, `AndroidKeystoreWrapper` (StrongBox/TEE + biometric `CryptoObject`), `PasscodeBackoff`, `AppLockController`
  - `:data` — `LocalWalletMetadataStore` (interim public-only `WalletRepository`; Room 3 deferred to Phase 6/8)
  - `:blockchain:signing` — `Bip39Codec`, `HdKeyDerivation`, `AddressEncoder`, `WalletAccountDeriver`, `RealMnemonicService`, `SigningPolicy`, `BouncyCastleSigningEngine`, backed by Bouncy Castle `1.87`
- **Phase 1 skeleton markers (compile-only, no feature logic yet):**
  - `:core:database`, `:core:datastore`, `:core:network`, `:core:testing`
  - `:blockchain:registry`, `:blockchain:evm`, `:blockchain:solana`
  - `:feature:wallet`, `:feature:portfolio`, `:feature:assets`, `:feature:send`, `:feature:receive`, `:feature:scanner`, `:feature:transactions`, `:feature:nft`, `:feature:settings`, `:feature:dapp`

## Toolchain & Version Deviations from ROADMAP §5

| Concern | ROADMAP §5 | Pinned in `gradle/libs.versions.toml` | Reason for Deviation |
|---|---|---|---|
| Gradle Wrapper | 9.9.2+ | 8.13 | Provided wrapper in repo; pairs with AGP 8.13.0 |
| Android Gradle Plugin | 9.5.x | 8.13.0 | CI-verified baseline on `ubuntu-latest` |
| Kotlin | 2.4.x | 2.2.10 | Paired with AGP 8.13.0; requires `org.jetbrains.kotlin.android` |
| SDK (`compileSdk` / `targetSdk`) | 37 / 37 | 36 / 36 | CI-verified baseline (`platforms;android-36`, `build-tools;36.0.0`) |
| `minSdk` | 28 | 28 | Matches ROADMAP §5 |
| Compose BOM | 2026.12.00 | 2026.06.01 | CI-verified baseline |
| JDK | 17 | 17 | Matches ROADMAP §5 |

## Dependencies

| Dependency | Version / Ref | License | Maintenance | Purpose |
|---|---|---|---|---|
| `androidx.core:core-ktx` | `1.16.0` | Apache-2.0 | Active (Google/Jetpack) | Kotlin extensions for Android framework APIs |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `2.9.0` | Apache-2.0 | Active (Google/Jetpack) | Lifecycle-aware coroutine/runtime support |
| `androidx.activity:activity-compose` | `1.10.1` | Apache-2.0 | Active (Google/Jetpack) | `ComponentActivity.setContent` and `enableEdgeToEdge` |
| `androidx.compose:compose-bom` | `2026.06.01` | Apache-2.0 | Active (Google/Jetpack) | Aligns Compose UI, graphics, tooling, and Material 3 |
| `androidx.compose.ui:*` / `material3` | BOM | Apache-2.0 | Active (Google/Jetpack) | Compose UI primitives and Material 3 components |
| `androidx.navigation3:navigation3-runtime` / `navigation3-ui` | `1.2.2` | Apache-2.0 | Active (Google/Jetpack) | Developer-owned back stack Navigation 3 shell in `:app` |
| `com.google.dagger:hilt-android` / `hilt-compiler` (KSP `2.2.10-2.0.2`) | `2.57.1` | Apache-2.0 | Active (Google) | Dependency injection wiring in `:app` (`P1-T5`) |
| `org.bouncycastle:bcprov-jdk18on` | `1.87` | MIT-style (Bouncy Castle) | Active | Argon2id in `:core:security`; BIP-39/32/SLIP-0010/Keccak/signing in `:blockchain:signing` |
| `androidx.biometric:biometric` | `1.1.0` | Apache-2.0 | Active (Google/Jetpack) | `BiometricPrompt.CryptoObject` integration in `:core:security` (`P5-T4`) |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | `1.10.2` | Apache-2.0 | Active (JetBrains) | `CoroutineDispatcher` abstraction in `:core:common` (`DispatcherProvider`) |
| `junit:junit` | `4.13.2` | EPL-1.0 | Stable | JVM unit testing across `:app`, `:core:common`, and `build-logic` |

## ADR Index

- [ADR-0001: Toolchain and Target SDK Baseline](docs/adr/0001-toolchain-and-target-sdk.md) (`P0-T9`, developer-approved 2026-12-17)
- [ADR-0002: Google Play Organization Account & Distribution Requirements](docs/adr/0002-play-organization-and-distribution.md) (`P0-T8` research, developer-approved 2026-12-17)
- [ADR-0003: Solana Transaction v1 Protocol Baseline](docs/adr/0003-solana-v1-protocol-baseline.md) (`P0-T4` pre-spike record, developer-approved 2026-12-17)
- [ADR-0004: Signing Engine Fallback — Bouncy Castle on Maven Central](docs/adr/0004-signing-engine-bouncycastle-fallback.md) (Lead-approved 2026-12-17)
