# Security Policy

## Real-Funds Lock (`MAINNET_SIGNING`)

- `BuildConfig.MAINNET_SIGNING` is a compile-time constant set to `false` across all build variants (`dev` and `user`, `debug` and `release`).
- There is no remote flag, developer toggle, or runtime override to enable mainnet signing.
- `MainnetSigningLockTest` asserts `BuildConfig.MAINNET_SIGNING == false` on every CI run.
- Enabling `MAINNET_SIGNING` is gated behind Phase 15 release criteria and an independent security review.

## Secrets & Repository Hygiene

- No signing keystores, upload keys, API keys, provider tokens, `.env` files, or real recovery phrases may be committed to this repository.
- `.gitignore` excludes `local.properties`, `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `.env`, `.env.*`, `secrets/`, and `*.secret`.

## Manifest Hardening (P1-T3)

- `android:allowBackup="false"`
- `android:dataExtractionRules="@xml/data_extraction_rules"` excludes all domains (`root`, `file`, `database`, `sharedpref`, `external`) from both cloud backup and device transfer.
- `android:usesCleartextTraffic="false"`
- Permissions: only `android.permission.INTERNET` is declared.
- Exported components: only `.MainActivity` is exported; no other activities, services, receivers, or providers are exported.

## Threat Model Summary (ROADMAP §10.1)

Protected assets (when wallet features are implemented in later phases): recovery entropy, private keys, passphrase, passcode, signed transactions, address book, and provider keys.

| Threat | Planned Mitigation | Residual Risk |
|---|---|---|
| Lost or stolen locked phone | Keystore-bound vault, auth, attempt backoff | Strong attacker with OS exploit |
| Offline copy of app data | Device-bound wrapping key; no cloud backup/extraction | Low |
| Root / compromised OS | Warn user; minimal in-memory key lifetime | Cannot be fully defended on rooted OS |
| Malicious overlay / screen capture | `FLAG_SECURE`, `HIDE_OVERLAY_WINDOWS`, obscured-touch filtering | Malicious accessibility service on older devices |
| Clipboard theft / swapping | No seed copy; sensitive flag; full-address review | User ignores review |
| Lying or compromised RPC | Chain ID / genesis checks, fee sanity caps, second-source checks | RPC can still misreport balances or censor |
| MITM | HTTPS/WSS only; cleartext disabled; no user CAs in release | — |
| Supply chain | Pinned versions, checksum verification, minimal SDKs | Compromised upstream |

## Review Status

- Independent security review: **Not started** (required before Phase 15 / mainnet enablement).
