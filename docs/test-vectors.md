# Derivation Test Vectors (`P0-T2`, `P4-T4`)

**Public test phrase (BIP-39 128-bit all-zero entropy):**  
`abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about`  
**Passphrase:** `""` (empty)

> **Warning:** This is a well-known public test vector. Never use it for real funds.

## BIP-39 Entropy Vectors

| Entropy (hex) | Word count | Expected mnemonic | Source |
|---|---|---|---|
| `00000000000000000000000000000000` | 12 | `abandon x11 about` | [BIP-39 test vectors](https://github.com/bitcoin/bips/blob/master/bip-0039.mediawiki) |
| `0000000000000000000000000000000000000000000000000000000000000000` | 24 | `abandon x23 art` | [BIP-39 test vectors](https://github.com/bitcoin/bips/blob/master/bip-0039.mediawiki) |

## EVM (`secp256k1`, BIP-32/44, EIP-55)

| Profile | Index | Path | Expected / Verified Address | Verification Status |
|---|---|---|---|---|
| `EVM_STANDARD` | 0 | `m/44'/60'/0'/0/0` | `0x9858EfFD232B4033E47d90003D41EC34EcaEda94` | Verified in `Bip39AndDerivationVectorTest` (matches ROADMAP §13 `P0-T2`) |
| `EVM_STANDARD` | 1–4 | `m/44'/60'/0'/0/{1..4}` | Deterministic, distinct EIP-55 addresses | Determinism verified in `Bip39AndDerivationVectorTest` |
| `EVM_LEDGER_LIVE` | 0–4 | `m/44'/60'/{0..4}'/0/0` | Distinct from `EVM_STANDARD` for `i >= 1` | Determinism verified in `Bip39AndDerivationVectorTest` |

## Solana (`Ed25519`, SLIP-0010 hardened-only, Base58)

| Profile | Index | Path | Expected / Verified Address | Verification Status |
|---|---|---|---|---|
| `SOLANA_STANDARD` | 0 | `m/44'/501'/0'/0'` | `HAgk14JpMQLgt6rVgv7cBQFJWFto5Dqxi472uT3DKpqk` | Verified in `Bip39AndDerivationVectorTest` (cross-checked against published `ed25519-hd-key` / Phantom test vector) |
| `SOLANA_STANDARD` | 1–4 | `m/44'/501'/{1..4}'/0'` | Deterministic, distinct Base58 addresses | Determinism verified in `Bip39AndDerivationVectorTest` |
| `SOLANA_CHANGE_LESS` | 0–4 | `m/44'/501'/{0..4}'` | Distinct from `SOLANA_STANDARD` | Determinism verified in `Bip39AndDerivationVectorTest` |
| `SOLANA_LEGACY` | 0 | `m/44'/501'` | Deterministic Base58 address | Determinism verified via `DerivationProfile` |

## Remaining Cross-Check (`P0-T2`)

Indexes `1..4` exact address strings should be cross-checked once with Foundry `cast` and `solana-keygen` in a local CLI environment before Phase 14.
