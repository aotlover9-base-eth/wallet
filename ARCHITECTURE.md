# Architecture

This document tracks the implemented module structure, toolchain versions, and dependencies. See [ROADMAP.md](ROADMAP.md) §7 and §8 for the target architecture.

## Current State (Phase 1 CI Proof)

Currently, only a single `:app` module exists to prove the Android build and GitHub Actions CI loop before expanding into the full multi-module layout:

- `:app` — `MainActivity` (dark-first Compose status screen), hardened `AndroidManifest.xml`, `BuildConfig.MAINNET_SIGNING = false`, and `MainnetSigningLockTest`.

## Toolchain & Version Deviations from ROADMAP §5

| Concern | ROADMAP §5 | Pinned in `gradle/libs.versions.toml` | Reason for Deviation |
|---|---|---|---|
| Gradle Wrapper | 9.9.2+ | 8.13 | Provided wrapper in repo; pairs with AGP 8.13.0 |
| Android Gradle Plugin | 9.5.x | 8.13.0 | Known-good CI-verified baseline on `ubuntu-latest` |
| Kotlin | 2.4.x | 2.2.10 | Paired with AGP 8.13.0; requires `org.jetbrains.kotlin.android` plugin |
| SDK (`compileSdk` / `targetSdk`) | 37 / 37 | 36 / 36 | Known-good CI-verified baseline (`platforms;android-36`, `build-tools;36.0.0`) |
| `minSdk` | 28 | 28 | Matches ROADMAP §5 |
| Compose BOM | 2026.12.00 | 2026.06.01 | Known-good CI-verified baseline |
| JDK | 17 | 17 | Matches ROADMAP §5 |

## Target Modules (ROADMAP §8 — Pending)

All modules below are **Pending** and not yet created:

- `:core:common`, `:core:designsystem`, `:core:ui`, `:core:database`, `:core:datastore`, `:core:network`, `:core:security`, `:core:testing`
- `:domain`, `:data`
- `:blockchain:core`, `:blockchain:registry`, `:blockchain:evm`, `:blockchain:solana`, `:blockchain:signing`
- `:feature:onboarding`, `:feature:wallet`, `:feature:portfolio`, `:feature:assets`, `:feature:send`, `:feature:receive`, `:feature:scanner`, `:feature:transactions`, `:feature:nft`, `:feature:settings`, `:feature:dapp`
- `build-logic/` convention plugins and `checkModuleBoundaries` Gradle check

## Dependencies (Current `:app` Only)

| Dependency | Version / Ref | License | Purpose |
|---|---|---|---|
| `androidx.core:core-ktx` | `1.16.0` | Apache-2.0 | Kotlin extensions for Android framework APIs (`ComponentActivity`, edge-to-edge helpers) |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `2.9.0` | Apache-2.0 | Lifecycle-aware coroutine/runtime support required by Activity Compose |
| `androidx.activity:activity-compose` | `1.10.1` | Apache-2.0 | `ComponentActivity.setContent` and `enableEdgeToEdge` Compose integration |
| `androidx.compose:compose-bom` | `2026.06.01` | Apache-2.0 | Aligns Compose UI, graphics, tooling, and Material 3 versions |
| `androidx.compose.ui:ui` | BOM | Apache-2.0 | Core Jetpack Compose UI runtime and layout primitives |
| `androidx.compose.ui:ui-graphics` | BOM | Apache-2.0 | Compose color and graphics types |
| `androidx.compose.ui:ui-tooling-preview` | BOM | Apache-2.0 | `@Preview` annotation support |
| `androidx.compose.ui:ui-tooling` | BOM (debug only) | Apache-2.0 | Studio/Compose preview inspection in debug builds |
| `androidx.compose.material3:material3` | BOM | Apache-2.0 | Material 3 `Surface`, `Text`, `HorizontalDivider`, `darkColorScheme` |
| `junit:junit` | `4.13.2` | EPL-1.0 | JVM unit testing (`MainnetSigningLockTest`) |

## ADR Index

- [ADR-0001: Toolchain and Target SDK Baseline](docs/adr/0001-toolchain-and-target-sdk.md) (`P0-T9`)
- [ADR-0002: Google Play Organization Account & Distribution Requirements](docs/adr/0002-play-organization-and-distribution.md) (`P0-T8` research)
- [ADR-0003: Solana Transaction v1 Protocol Baseline](docs/adr/0003-solana-v1-protocol-baseline.md) (`P0-T4` pre-spike record)
