# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added
- **P1-T1 (partial):** Initial single-module `:app` Android skeleton with Gradle version catalog (`gradle/libs.versions.toml`), `audience` flavors (`dev`, `user`), `debug`/`release` build types, `BuildConfig.MAINNET_SIGNING = false`, dark-first Compose status screen in `MainActivity`, and `MainnetSigningLockTest`.
- **P1-T3:** Hardened `AndroidManifest.xml` (`allowBackup=false`, `dataExtractionRules` excluding all domains, `usesCleartextTraffic=false`, `INTERNET`-only permission, single exported `MainActivity`).
- **P1-T5 (CI part only):** GitHub Actions workflow `.github/workflows/ci.yml` running `testDevDebugUnitTest`, `lintDevDebug`, `assembleDevDebug`, and `assembleUserDebug` with JDK 17 and Android SDK 36.
- Initial living documentation: `README.md`, `ARCHITECTURE.md`, `SECURITY.md`, `docs/TASKS.md`, and `docs/reports/P1-T1.md`.
