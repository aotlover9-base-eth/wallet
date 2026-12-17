# Wallet (Android)

Non-custodial multichain Android wallet for EVM networks and Solana. See [ROADMAP.md](ROADMAP.md) for the full specification and development phases.

**Current state:** Phase 1 CI proof skeleton (`P1-T1` partial, `P1-T3`, `P1-T5` CI). No wallet, key generation, vault, or transaction signing functionality is implemented yet.

## Testnet-only lock

- `BuildConfig.MAINNET_SIGNING` is hardcoded to `false` in every build variant.
- Do not send real funds to or from any build of this application until Phase 15 release gates pass and `MAINNET_SIGNING` is explicitly enabled in a reviewed release commit.

## Setup

### Requirements

- JDK 17 (Temurin recommended)
- Android SDK `platforms;android-36` and `build-tools;36.0.0`
- Gradle 8.13 via the included wrapper (`./gradlew`)

### Flavors & Build Types

Flavor dimension `audience`:

- `dev` (`applicationIdSuffix = ".dev"`): intended for internal testnet builds and developer tooling.
- `user`: intended for end-user builds.

Build types:

- `debug`: minification disabled.
- `release`: R8 minification and resource shrinking enabled (`isMinifyEnabled = true`, `isShrinkResources = true`). No signing config or keystore secrets are stored in the repository.

### Useful Gradle Commands

```bash
./gradlew testDevDebugUnitTest
./gradlew lintDevDebug
./gradlew assembleDevDebug assembleUserDebug
```

## CI

GitHub Actions workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs on `push` to `main`, `pull_request`, and `workflow_dispatch`:

1. Checks out the repository and sets up JDK 17 (`temurin`).
2. Installs Android SDK `platform-tools`, `platforms;android-36`, and `build-tools;36.0.0` via `sdkmanager`.
3. Runs `./gradlew testDevDebugUnitTest lintDevDebug assembleDevDebug assembleUserDebug --stacktrace`.
4. Uploads debug APK artifacts and test/lint reports.

## Recovery facts

> **Not yet implemented.** Wallet creation, mnemonic backup, and key recovery are not present in this skeleton build.

When implemented in later phases (see [ROADMAP.md](ROADMAP.md) §10.4), recovery will follow:

- BIP-39 English wordlist, 12 words default (24 optional), optional passphrase.
- EVM default derivation path: `m/44'/60'/0'/0/i` (import also supports `m/44'/60'/i'/0/0`).
- Solana default derivation path: `m/44'/501'/i'/0'` via SLIP-0010 (import also supports `m/44'/501'/i'` and `m/44'/501'`).
