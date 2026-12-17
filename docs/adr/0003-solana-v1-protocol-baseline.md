# ADR-0003: Solana Transaction v1 Protocol Baseline (`P0-T4` Pre-Spike Record)

**Status:** Approved as Phase 0 protocol baseline (developer-approved 2026-12-17; devnet spike `P0-T4` pending)  
**Date:** 2026-12-17  
**Task:** `P0-T4` (Solana spike — protocol facts)

## Question

What Solana transaction format requirements must the wallet's future `SolanaMessageCodec` and RPC client satisfy?

## Evidence

From official Solana upgrade documentation (SIMD-0296 and SIMD-0385):

1. **v1 Activation:** Solana transaction `v1` (`txv1`) activated on Mainnet at epoch 1035 on **September 15, 2026**, and is active on Devnet and Testnet.
2. **Wire Format:**
   - Maximum transaction size increased from `1,232` bytes to `4,096` bytes.
   - Version byte `0x81` at offset `0`.
   - Signatures are placed at the **tail** of the transaction message; fixed-width `u8` counts replace compact-u16 encodings in headers.
3. **RPC Reading Requirement:** Reading transactions via `getTransaction` or `getBlock` must pass `maxSupportedTransactionVersion: 1`, otherwise `v1` transactions return an RPC error.
4. **Backward Compatibility:** Legacy and `v0` transactions remain valid and supported on all clusters.

## Decision

1. Isolate all Solana serialization, parsing, and version selection behind `SolanaMessageCodec` in `:blockchain:solana`.
2. **Never advertise `v1` support to DApps** until `P0-T4` proves end-to-end parsing, human-readable decoding, and signing on devnet.
3. Refuse to sign any transaction whose version byte is unrecognized.

## Fallback

If the chosen Kotlin/Android Solana library (`sol4k`, `solana-mobile/web3-core`, or Wallet Core) lacks complete `v1` signing support during the `P0-T4` spike, use `v0`/legacy for wallet-initiated transfers and explicitly reject `v1` DApp payloads with an unsupported-version error until a `v1`-capable codec is integrated.
