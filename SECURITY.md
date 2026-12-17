# Security Policy

## Real-Funds Lock (`MAINNET_SIGNING`)

- `BuildConfig.MAINNET_SIGNING` is a compile-time constant set to `false` across all build variants (`dev` and `user`, `debug` and `release`).
- `SigningPolicy` (`blockchain/signing/src/main/kotlin/app/wallet/blockchain/signing/SigningPolicy.kt`) runs inside `BouncyCastleSigningEngine.sign(...)`:
  - EVM transactions without `chainId` (pre-EIP-155) are refused.
  - EVM typed data without `domain.chainId` are refused.
  - EVM chain IDs must be in `TestnetAllowlist.evmChainIds` while `MAINNET_SIGNING=false`.
  - Solana transactions require a verified devnet/testnet genesis hash and verified cluster blockhash/nonce.
  - Solana off-chain messages that parse as a transaction message (`0x80`, `0x81`, or legacy header) are refused.
  - User-added chains are treated as real-value and blocked while `MAINNET_SIGNING=false`.
- `MainnetSigningLockTest` and `SigningPolicyTest` enforce these invariants on every CI run.

## Vault Format (`:core:security`, `P5-T1`–`P5-T4`)

- **Storage location:** `noBackupFilesDir/vault/<walletId>.vault`, written atomically (temp file + `fd.sync()` + atomic move).
- **Encryption:** Random 256-bit DEK (`SecureRandom`), AES-256-GCM with a fresh random 96-bit nonce per encryption and associated data `v<version>:<walletId>:<recordType>`.
- **Passcode slot:** Argon2id via Bouncy Castle (`64 MiB` memory, `3` iterations, `4` lanes in `Argon2Params.PRODUCTION_DEFAULT`; calibration on slowest target device pending `P0-T6`) -> KEK -> AES-GCM wrap of DEK; KEK also wrapped by a non-exportable Android Keystore AES-256-GCM key.
- **Biometric slot:** Non-exportable Android Keystore AES-256-GCM key with `setUserAuthenticationRequired(true)`, `setInvalidatedByBiometricEnrollment(true)`, StrongBox requested with TEE fallback recorded (`KeySecurityLevel`), and `KeyPermanentlyInvalidatedException` fallback to passcode.
- **Passcode backoff:** Persisted exponential backoff (`PasscodeBackoff`) using both monotonic and wall clocks.
- **Public metadata (`P5-T9`):** `LocalWalletMetadataStore` stores only non-secret flags (`walletId`, `backupVerified`, `backupPendingWarning`). No plaintext secret is ever stored in Room, DataStore, SharedPreferences, logs, or saved state.

## Secrets & Repository Hygiene

- No signing keystores, upload keys, API keys, provider tokens, `.env` files, or real recovery phrases may be committed to this repository.
- `.gitignore` excludes `local.properties`, `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `.env`, `.env.*`, `secrets/`, and `*.secret`.
- `SafeLog` redacts 64-hex keys, labeled secrets/passcodes/tokens, Bearer tokens, and 12/15/18/21/24-word mnemonic phrases. Direct `android.util.Log` calls are banned in CI.

## Manifest Hardening (`P1-T3`)

- `android:allowBackup="false"`, `android:dataExtractionRules="@xml/data_extraction_rules"` excluding all domains, `android:usesCleartextTraffic="false"`, `INTERNET`-only permission, single exported `.MainActivity`.

## Screen & Lifecycle Controls (`P5-T5`, `P5-T8`)

- `SecureScreen` applies `FLAG_SECURE` (and `setHideOverlayWindows(true)` on API 31+) on lock, onboarding secret/passcode, view-phrase, and change-passcode screens.
- `AppLockController` locks on background/foreground using monotonic elapsed time (`Immediate`, `1m` default, `5m`, `15m`) with zero cached keys.
- `ViewPhraseScreen` requires fresh passcode re-auth, auto-hides and wipes after 60 seconds, and provides no copy button.

## Threat Model Summary (`ROADMAP.md` §10.1)

| Threat | Mitigation | Residual Risk |
|---|---|---|
| Lost or stolen locked phone | Keystore-bound vault, auth, exponential backoff | Strong attacker with OS exploit |
| Offline copy of app data | Device-bound wrapping key; no cloud backup/extraction | Low |
| Root / compromised OS | Minimal in-memory key lifetime (`finally` wipes) | Cannot be fully defended on rooted OS |
| Malicious overlay / screen capture | `FLAG_SECURE`, `HIDE_OVERLAY_WINDOWS` | Malicious accessibility service on older devices |
| Clipboard theft | In-app `SeedWordKeyboard`, no seed copy, clear after paste | User ignores review |
| MITM | HTTPS/WSS only; cleartext disabled | — |

## Review Status

- Independent security review: **Not started** (required before Phase 15 / mainnet enablement).
