# ADR-0001: Toolchain and Target SDK Baseline (`P0-T9`)

**Status:** Accepted (CI-verified baseline; developer-approved 2026-12-17)  
**Date:** 2026-12-17  
**Task:** `P0-T9` (Toolchain check)

## Question

Which Gradle, Android Gradle Plugin (AGP), Kotlin, Android SDK, and Jetpack library versions should the project pin for Phase 1, given that `ROADMAP.md` §5 lists `AGP 9.5.x`, `Kotlin 2.4.x`, `Gradle 9.9.2+`, `compileSdk 37`, and `Compose BOM 2026.12.00` as starting points?

## Evidence

1. **Google Play Target API Requirements (official Android docs):**
   - Since August 31, 2026, new apps and app updates on Google Play must target **Android 16 (API level 36)** or higher.
   - **Android 17 (API level 37)** enforcement is anticipated for August 31, 2027 (introducing stricter `RemoteViews` memory limits and default Certificate Transparency enforcement).
2. **AGP 8.13 vs AGP 9.x (official Android docs):**
   - AGP 9.0+ introduces built-in Kotlin support and removes the `org.jetbrains.kotlin.android` plugin, requiring KSP instead of KAPT.
   - The repository includes the **Gradle 8.13** wrapper, which pairs with **AGP 8.13.0** and **Kotlin 2.2.10** (requiring `org.jetbrains.kotlin.android` and `org.jetbrains.kotlin.plugin.compose`).
3. **Jetpack Libraries (official AndroidX releases):**
   - **Compose BOM:** `2026.06.01` is a stable BOM; `2026.08.00` (Compose 1.12) and `2026.11.01` (Compose 1.13) exist on newer tracks.
   - **Navigation 3 (`androidx.navigation3`):** `1.2.x` stable is available with developer-owned back stack state.
   - **Room 3 (`androidx.room3`):** `3.0.x` stable is available, KSP-only, using `androidx.sqlite` driver mechanics.
4. **CI Verification:**
   - GitHub Actions run `50076453346` (`ubuntu-latest`, JDK 17 Temurin, Android SDK `platforms;android-36`, `build-tools;36.0.0`) passed `testDevDebugUnitTest`, `lintDevDebug`, `assembleDevDebug`, and `assembleUserDebug` with `AGP 8.13.0`, `Kotlin 2.2.10`, `Compose BOM 2026.06.01`, `compileSdk 36`, `targetSdk 36`, `minSdk 28`.

## Decision

Standardize Phase 1 on the CI-verified baseline in `gradle/libs.versions.toml`:

- Gradle Wrapper: `8.13`
- Android Gradle Plugin: `8.13.0`
- Kotlin: `2.2.10` (with `org.jetbrains.kotlin.android` and `org.jetbrains.kotlin.plugin.compose`)
- JDK: `17`
- `compileSdk = 36`, `targetSdk = 36`, `minSdk = 28`
- Compose BOM: `2026.06.01`

When adding Navigation 3 (`1.2.x`), Room 3 (`3.0.x`), KSP, and Hilt in later Phase 1 / Phase 2 tasks, verify each dependency's compatibility with `Kotlin 2.2.10` and `AGP 8.13.0` via CI.

## Fallback

Upgrade to `AGP 9.x`, `Gradle 9.x`, `Kotlin 2.4+`, `compileSdk 37`, and `targetSdk 37` in a dedicated dependency-upgrade PR (separate from feature work, per Appendix A.2) before the August 2027 Play Store API 37 deadline.
