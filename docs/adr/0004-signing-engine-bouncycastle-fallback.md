# ADR-0004: Signing Engine Fallback — Bouncy Castle on Maven Central

**Status:** Accepted (Lead-approved 2026-12-17)  
**Date:** 2026-12-17  
**Tasks:** `P0-T1` (deferred), `P4-T1`–`P4-T6`

## Question

Which cryptographic library should `:blockchain:signing` use for BIP-39, BIP-32 (`secp256k1`), SLIP-0010 (`Ed25519`), Keccak-256, and PBKDF2-HMAC-SHA512 while Trust Wallet Core is blocked on a GitHub Packages `read:packages` token and physical 16 KB page-size device verification?

## Evidence

1. **Trust Wallet Core (`ROADMAP.md` §6.1):** Android artifacts are hosted on GitHub Packages, which requires an authentication token even for public repositories, plus physical arm64/x86_64 16 KB page-size native library verification (`P0-T1`).
2. **Roadmap Fallback (`ROADMAP.md` §6.1):** Specifies keeping all cryptography behind our own `SigningEngine` / `MnemonicService` interfaces in `:blockchain:signing`, with Bouncy Castle as a maintained Maven Central provider for Ed25519, PBKDF2, HMAC-SHA512, Keccak-256, and secp256k1 curve operations.
3. **Bouncy Castle (`org.bouncycastle:bcprov-jdk18on:1.87`):** Hosted on Maven Central (no token required), MIT-style Bouncy Castle License, pure JVM + Android compatible, and provides `PKCS5S2ParametersGenerator`, `HMac(SHA512Digest)`, `SHA256Digest`, `KeccakDigest(256)`, `SECNamedCurves("secp256k1")`, and `Ed25519PrivateKeyParameters`.

## Decision

Implement `Bip39Codec`, `HdKeyDerivation`, `AddressEncoder`, and `RealMnemonicService` inside `:blockchain:signing` using `org.bouncycastle:bcprov-jdk18on:1.87` from Maven Central, behind `:domain` (`MnemonicService`) and `:blockchain:core` (`SigningEngine`, `DerivationProfile`) interfaces.

Only `:blockchain:signing` may import `org.bouncycastle.*`.

## Fallback / Reversibility

Once `P0-T1` (GitHub Packages token + 16 KB device check) passes, Trust Wallet Core can be swapped in behind `MnemonicService` and `SigningEngine` inside `:blockchain:signing` without changing `:domain`, `:data`, or `:feature:*`.
