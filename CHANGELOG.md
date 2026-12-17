# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- **P0-T9 / Phase 0 Research Records:** Verified toolchain baseline against official Android/Play/Solana documentation and added ADRs: `docs/adr/0001-toolchain-and-target-sdk.md`, `docs/adr/0002-play-organization-and-distribution.md`, `docs/adr/0003-solana-v1-protocol-baseline.md`, and `docs/reports/P0-T9.md`.
- **P1-T1 (partial):** Initial single-module `:app` Android skeleton with Gradle version catalog (`gradle/libs.versions.toml`), `audience` flavors (`dev`, `user`), `debug`/`release` build types, `BuildConfig.MAINNET_SIGNING = false`, dark-first Compose status screen in `MainActivity`, and `MainnetSigningLockTest`.
- **P1-T3:** Hardened `AndroidManifest.xml` (`allowBackup=false`, `dataExtractionRules` excluding all domains, `usesCleartextTraffic=false`, `INTERNET`-only permission, single exported `MainActivity`).
- **P1-T5 (CI part only):** GitHub Actions workflow `.github/workflows/ci.yml` running `testDevDebugUnitTest`, `lintDevDebug`, `assembleDevDebug`, and `assembleUserDebug` with JDK 17 and Android SDK 36.
- Initial living documentation: `README.md`, `ARCHITECTURE.md`, `SECURITY.md`, `docs/TASKS.md`, and `docs/reports/P1-T1.md`.
