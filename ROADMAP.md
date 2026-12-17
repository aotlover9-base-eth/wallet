# ROADMAP.md — Android Non-Custodial Multichain Wallet

**Status:** Blueprint v1.0 · **Research date:** 17 December 2026 · **Platform:** Android only
**Codename in code:** `wallet` (placeholder namespace `app.wallet`; the final name and logo are intentionally undecided)

This file is the **source of truth** for implementation. If code and this file disagree, stop and resolve the disagreement before continuing.

### Evidence labels

| Label | Meaning |
|---|---|
| **[V]** | Checked against a source during research on the date above |
| **[A]** | Background knowledge or engineering judgement, not re-checked. Confirm before relying on it |
| **[PoC]** | Must be proven by running code in Phase 0 before the design depends on it |

Versions change. Every version number here is a starting point to re-check at project creation.

### Contents

1. Product overview · 2. Goals and non-goals · 3. Functional requirements · 4. Non-functional requirements · 5. Technology decisions · 6. Dependency research · 7. System architecture · 8. Module breakdown · 9. Database design · 10. Security architecture · 11. Blockchain integration · 12. UI/UX specification · 13. Development roadmap · 14. Testing strategy · 15. Release strategy · 16. Risks · 17. Acceptance criteria · 18. Future expansion · 19. References · Appendix A: AI agent rules

**AI agent: read Appendix A before writing any code.**

---

## 1. Product overview

A premium, dark-first, non-custodial Android wallet for EVM networks and Solana. Keys are generated, stored, and used only on the user's device. There is no account system and no developer-held secret that can move funds.

**Users:** people who hold assets on several chains and want one clear, safe wallet.

**Differentiators to build toward** (original to this product, not copied):

- One asset view across chains, with the chain always visible on every amount.
- A confirmation screen rendered from the bytes actually being signed, with plain-language effects and risk flags.
- Explicit data honesty: the UI says when a price, history item, or balance is stale or unavailable.

## 2. Goals and non-goals

### Goals
- G1: Create, import, back up, and recover wallets using published standards.
- G2: Hold, view, send, and receive native coins and tokens on EVM and Solana.
- G3: Add an EVM network by adding one registry entry (plus a fee-strategy class only if the chain has unusual fees).
- G4: Add a new chain family by adding a module that implements the family interfaces, without rewriting features.
- G5: Keep signing impossible on real-value networks until the release gates in §15 pass.

### Non-goals (v1)
- iOS, desktop, web, or browser extension.
- Custody, fiat on/off ramp, KYC, lending, staking UI, cross-chain bridging UI.
- Hardware wallets, smart accounts (ERC-4337), multisig (see §18).
- Signing EIP-7702 authorizations. The wallet **refuses** them in v1.
- Solana compressed-NFT transfers.
- An embedded DApp browser. DApp connectivity is WalletConnect only.
- Token launching, trading terminal, social features.

## 3. Functional requirements

Priority: **P0** required for first public release · **P1** shortly after · **P2** later.

| ID | Requirement | Pri | External dependency |
|---|---|---|---|
| F01 | Onboarding with risk education | P0 | none |
| F02 | Create wallet (12 words default, 24 optional) | P0 | none |
| F03 | Import recovery phrase (12/15/18/21/24 words) | P0 | RPC for account discovery |
| F04 | Import single private key; watch-only address | P1 | none |
| F05 | Backup reveal and verification quiz | P0 | none |
| F06 | App lock: passcode + optional biometrics | P0 | none |
| F07 | Multiple wallets and accounts; naming, switching, removal | P0 | none |
| F08 | Network management and custom EVM RPC | P0 (custom chain P1) | RPC providers |
| F09 | Native and token balances | P0 | RPC; **EVM token discovery needs an indexer** |
| F10 | Portfolio dashboard with fiat value | P0 | **price API** |
| F11 | Send native, ERC-20, SPL, Token-2022 | P0 | RPC |
| F12 | Receive with QR and address copy | P0 | none |
| F13 | QR scanner | P0 | camera |
| F14 | Transaction history | P0 | **indexer / explorer API** |
| F15 | Transaction details and status tracking | P0 | RPC |
| F16 | Token details | P0 | price/metadata API |
| F17 | Settings and security settings | P0 | none |
| F18 | Token search and custom token add | P1 | token list |
| F19 | NFT gallery and NFT send | P1 | **NFT indexer, IPFS/media gateway** |
| F20 | Price charts, portfolio analytics | P2 | **market data API** |
| F21 | Address book | P1 | none |
| F22 | WalletConnect (DApp connectivity) | P1 | **Reown relay, project ID, license** |
| F23 | Swaps | P2 | **aggregator API, commercial terms** |

A basic RPC endpoint **cannot** provide prices, complete history, EVM token discovery, NFT metadata, or swap quotes. Every such feature must have a provider interface, an "unavailable" UI state, and no hard dependency from core send/receive.

## 4. Non-functional requirements

| Area | Requirement |
|---|---|
| Security | No plaintext secret in Room, DataStore, SharedPreferences, logs, analytics, crash reports, saved instance state, or files |
| Privacy | No analytics SDK in v1. Crash reporting off by default and scrubbed. Disclose that RPC/indexers see IP + addresses |
| Performance | Cold start < 2 s on a mid-range device; cached dashboard < 500 ms after unlock; no main-thread I/O or crypto |
| Reliability | Submitted transactions survive process death and are reconciled on next launch |
| Offline | Cached data readable with an "offline / last updated" marker; signing and sending disabled |
| Accessibility | 48 dp targets, TalkBack labels, font scale 200 %, never color alone for risk, WCAG AA contrast |
| Localization | All strings in resources; locale-aware number formatting; English first |
| Compatibility | `minSdk 28`; phones first; adaptive layouts (large screens cannot opt out when targeting API 37) |
| Maintainability | Module boundaries enforced by build checks; public APIs documented |

## 5. Technology decisions

| Concern | Decision | Notes |
|---|---|---|
| Language | Kotlin **2.4.x** | [V] 2.5.0 appeared 2 Dec 2026. Move only after KSP, Hilt, Compose tooling all support it |
| Build | AGP **9.5.x**, Gradle **9.9.2+**, JDK 17, version catalog | [V] AGP 9 has built-in Kotlin; do not add `org.jetbrains.kotlin.android` [A] |
| SDK | `compileSdk 37`, `targetSdk 37`, `minSdk 28` | [V] Play requires target 36+ now, and 37 is expected from Aug 2027 |
| UI | Compose BOM **2026.12.00** (Compose 1.13, Material 3 1.5) | [V] |
| Pattern | Clean Architecture + MVVM with unidirectional state (`UiState`, `UiEvent`) | |
| Navigation | **Navigation 3** (`androidx.navigation3`, 1.2.x stable) | [V] Deliberate change from "Navigation Compose": it is the newer Compose-first library with a developer-owned back stack, which suits lock-screen gating |
| Database | **Room 3** (`androidx.room3`, 3.0.x), KSP only | [V] Room 2.x is in maintenance mode |
| Preferences | DataStore (Proto or Preferences) for non-secrets only | |
| Secrets | Own vault: Android Keystore + AES-256-GCM + Argon2id | §10. Do **not** use `androidx.security:security-crypto` (deprecated) [V] |
| DI | Hilt | Latest stable compatible with the Kotlin version |
| HTTP | OkHttp for everything; Retrofit for REST providers only | JSON-RPC uses a small OkHttp client; Retrofit interfaces fit it poorly |
| JSON | kotlinx.serialization | Strict parsing for security-relevant fields |
| Signing/derivation | **Trust Wallet Core** behind our own `SigningEngine` interface | §6; confirmed or replaced by Phase 0 |
| QR | CameraX + ZXing core | Avoids a Play Services dependency |
| Images | Coil | SVG and remote NFT media are sandboxed (§10.9) |
| Testing | JUnit, Turbine, MockWebServer, Compose UI test, Foundry Anvil, `solana-test-validator` | |

## 6. Dependency research

### 6.1 Signing and derivation

| Candidate | What is known | Verdict |
|---|---|---|
| [Trust Wallet Core](https://github.com/trustwallet/wallet-core) | [V] C++ core with Kotlin/Java bindings; Apache-2.0 per repository; audit reports in `audit/`; packages published Oct 2026. [V] Android artifacts are on **GitHub Packages, which needs an access token even though public** | **Primary.** One engine for BIP-39, derivation, EVM and Solana signing [PoC] |
| [ACINQ secp256k1-kmp](https://github.com/ACINQ/secp256k1-kmp) | [V] JNI bindings to Bitcoin Core's libsecp256k1; Apache-2.0; Maven Central | Fallback for EVM signing |
| Bouncy Castle | [A] Mature JVM provider with Ed25519 and Argon2id | Use for Argon2id; fallback for Ed25519 |
| [web3j](https://github.com/LFDT-web3j/web3j) | [V] JVM line 6.1.0 is compiled for Java 21; the Android artifact seen is `4.12.3-android`, far behind. Pulls RxJava, Jackson, OkHttp, Bouncy Castle | **Not** a core dependency. Usable as a test oracle |

Rules for Wallet Core:

- Put the GitHub token (`read:packages` only) in the user-level `~/.gradle/gradle.properties`. Never commit it.
- Pin an exact version and enable Gradle dependency verification (SHA-256).
- Only `:blockchain:signing` may import `wallet.core.*`.
- Verify 16 KB page-size alignment of its native libraries (Play requirement for native code) [A][PoC].

**If Phase 0 rejects Wallet Core:** use secp256k1-kmp (EVM) + Bouncy Castle Ed25519 (Solana), with BIP-39/BIP-32/SLIP-10 from a maintained library. This means composing serialization and derivation yourself, which raises review cost substantially. Record the decision in an ADR.

### 6.2 Solana client

| Candidate | What is known | Verdict |
|---|---|---|
| [sol4k](https://github.com/sol4k/sol4k) | [V] Kotlin/Java/Android, Apache-2.0, versioned (v0) transactions, latest release 0.7.0 (30 Dec 2025), repo updated Oct 2026. v1 support **not confirmed** | Candidate for RPC and message building [PoC] |
| [Solana Mobile `web3-core`](https://github.com/solana-mobile/web3-core) + `rpc-core` | [V] Docs list `web3-solana:0.2.5`, `rpc-core:0.2.7`. The repo calls itself experimental. v1 support was merged 25 Sep 2026; **publication in a release not confirmed** | Candidate [PoC] |
| Wallet Core Solana | Signing and some message building. v1 support **not confirmed** | Signer [PoC] |

**Decision rule:** choose in Phase 0 by a spike that must build, sign, simulate, and confirm on devnet: SOL transfer, SPL transfer with ATA creation, Token-2022 transfer, and **parse** a v1 transaction. Keep the library behind `SolanaMessageCodec` so it can be replaced.

### 6.3 DApp connectivity

[Reown WalletKit](https://github.com/reown-com/reown-kotlin) (`com.reown:walletkit`) is the WalletConnect wallet SDK. [V] 1.6.x releases exist on Maven. **[V] WalletConnect/Reown changed their license** to a community license with commercial conditions, although Maven metadata may still say Apache-2.0. Before Phase 12: read the current `LICENSE` in the repository, confirm free-tier limits and fees, and record the decision. Also verify its transitive native dependencies.

### 6.4 Data providers (all behind interfaces)

| Need | Options [A] unless marked | Caveats |
|---|---|---|
| EVM RPC | Public RPCs (dev only); Alchemy, Infura, QuickNode, others | Rate limits; keys inside an APK are extractable |
| Solana RPC | Public clusters (dev only); Helius, Triton, QuickNode | Public mainnet RPC is not for production |
| EVM history | [Blockscout API](https://docs.blockscout.com/devs/migrate-from-etherscan), Alchemy Transfers, Etherscan V2 | [V] Etherscan's free tier excludes or restricts several chains (Base, BNB, Optimism, Avalanche have been paid) and limits keep changing |
| EVM token discovery | Alchemy, Blockscout, other indexers | Not possible from standard RPC |
| Solana history | `getSignaturesForAddress` per wallet **and per token account**, or an enhanced API | Querying only the owner misses some incoming token transfers |
| Prices | CoinGecko, DefiLlama | Attribution, rate limits, terms |
| NFTs | Alchemy NFT API (EVM), Helius DAS (Solana) | SimpleHash and Reservoir NFT APIs were discontinued in 2025 |
| Token lists | Uniswap-format token lists; Jupiter token API | A list is not proof of safety |
| Swaps | 0x, 1inch, LI.FI (EVM); Jupiter (Solana) | Commercial terms, fee disclosure |

**Key handling for providers:** development uses restricted keys from `local.properties`. Before public release, choose one: (a) a small stateless proxy that holds keys and applies rate limits, or (b) restricted keys in the app with quotas and rotation, accepting they will be extracted. The proxy never receives any secret, and it does see addresses, so disclose it.

### 6.5 Store and platform constraints (decide in Phase 0)

- **[V] Google Play requires an organization developer account for cryptocurrency software wallets** ([Play Console requirements](https://support.google.com/googleplay/android-developer/answer/10788890)). That needs a D-U-N-S number, which can take up to 30 days. A personal account cannot publish this app.
- [V] Google states non-custodial wallets are outside its custodial-wallet licensing policy. Local laws still apply; get legal advice for each target country, including India if relevant.
- [V] New apps and updates must target API 36+ since 31 Aug 2026.
- [A] Sideloaded distribution is increasingly subject to Android developer verification. Check the rollout for your countries.

## 7. System architecture

```
┌────────────────────────────── :app ──────────────────────────────┐
│ Single Activity · Navigation 3 · lock gate · Hilt wiring         │
└──────────────┬───────────────────────────────────────────────────┘
               ▼
        :feature:*  (Compose screens + ViewModels)
               ▼
        :domain     (pure Kotlin: models, use cases, ports)
               ▲                    ▲                  ▲
        :data (repositories)   :blockchain:*     :core:security
          │        │             evm / solana      (vault, auth)
   :core:database  :core:network      │                 │
                                 :blockchain:signing ◄──┘
                                 (only Wallet Core user)
```

### 7.1 Boundaries

| Layer | May | Must not |
|---|---|---|
| Presentation | Render state, send events, call use cases | See secrets except the dedicated backup/import screens; call RPC; touch Room |
| Domain | Define models, ports, rules | Import Android, Retrofit, Room, Wallet Core |
| Data | Implement repositories, cache, map provider DTOs | Access secrets or sign |
| Blockchain | Build, decode, simulate, broadcast, track | Persist secrets; hold keys |
| Cryptography (`signing`) | Derive and sign inside a short-lived scope | Do network I/O; return private keys |
| Secure storage (`security`) | Encrypt/decrypt the vault, gate with auth | Know about chains or UI navigation |

### 7.2 Family abstraction (deliberately small)

Shared: `ChainId`, `Address`, `AssetId`, `Amount` (BigInteger base units + decimals), balance reading, status tracking, explorer links.

**Not shared:** transaction construction, fees, nonce vs blockhash, signing payloads. These are sealed family types:

```
ChainAdapter            { family; validateAddress; getBalances; getStatus; explorerUrl }
EvmTransactionService   { prepare(EvmIntent): EvmPreparedTx; broadcast; replace }
SolanaTransactionService{ prepare(SolanaIntent): SolanaPreparedTx; broadcast; rebroadcast }
SigningEngine           { sign(SigningRequest.Evm | SigningRequest.Solana): SignedPayload }
```

These are interface shapes for design, not code to paste. A third family adds `:blockchain:<family>`, a sealed subtype, a derivation profile, and UI for its fee model.

### 7.3 Core send flow

```
Input → validate → Intent → prepare (fees, nonce/blockhash)
      → simulate → decode the exact unsigned bytes → ReviewModel + risk flags
      → user confirms → SigningPolicy check → biometric/passcode (CryptoObject)
      → decrypt → derive → sign → wipe → persist signed tx as SIGNED
      → broadcast → PENDING → CONFIRMED | FAILED | DROPPED/EXPIRED
```

The payload signed must be byte-identical to the payload reviewed. Any change (fee refresh, new blockhash, new nonce) returns to review.

## 8. Module breakdown

This refines the suggested tree: `domain` and `data` stay single modules for solo development, while security-sensitive code is isolated.

| Module | Responsibility |
|---|---|
| `:app` | Application, activity, navigation host, DI graph, flavors, manifest hardening |
| `:core:common` | Result/error types, dispatchers, redacting logger, formatting |
| `:core:designsystem` | Tokens, theme, typography, primitive components |
| `:core:ui` | Wallet-aware components (amount, address, asset row, state views) |
| `:core:database` | Room 3 database, DAOs, migrations, exported schemas |
| `:core:datastore` | Non-secret preferences |
| `:core:network` | OkHttp setup, JSON-RPC client, retry, failover, redaction |
| `:core:security` | Keystore keys, vault, Argon2id, BiometricPrompt, auth session, secure window |
| `:core:testing` | Fakes, vectors, test rules (test-only) |
| `:domain` | Pure Kotlin models, repository ports, use cases |
| `:data` | Repository implementations, provider clients, sync |
| `:blockchain:core` | Shared chain types and family interfaces |
| `:blockchain:registry` | Chain definitions, validation, compiled testnet allowlist |
| `:blockchain:evm` | EVM RPC, fees, nonce, ABI reads, decoding, simulation |
| `:blockchain:solana` | Solana RPC, messages, ATAs, token programs, decoding |
| `:blockchain:signing` | Mnemonic, derivation, signing, `SigningPolicy` |
| `:feature:onboarding` | Welcome, create, import, backup, verify, lock setup |
| `:feature:wallet` | Wallet and account management |
| `:feature:portfolio` | Home dashboard |
| `:feature:assets` | Asset list and details |
| `:feature:send` | Send and confirmation |
| `:feature:receive` | Receive and QR |
| `:feature:scanner` | Camera QR scanner |
| `:feature:transactions` | History and details |
| `:feature:nft` | Gallery |
| `:feature:settings` | Settings, security, networks |
| `:feature:dapp` | WalletConnect (Phase 12) |

Rules: features never depend on other features (navigate through keys defined in a small `navigation` package or per-feature API). A Gradle check fails the build on forbidden edges.

## 9. Database design

Room holds **public and cached data only**. The encrypted vault is a separate file (§10.3). Amounts are **decimal strings of integer base units** (uint256 does not fit `Long`). Never use `Float` or `Double` for money.

| Table | Key columns | Notes |
|---|---|---|
| `wallet` | id, name, type (HD, PRIVATE_KEY, WATCH), vaultRef?, backupVerified, sortOrder | No secrets |
| `account` | id, walletId, index, name, hidden | One logical account |
| `account_address` | accountId, family, address, publicKey, derivationPath, derivationProfile | One EVM + one Solana per HD account |
| `chain` | chainKey (CAIP-2 style), family, evmChainId?, name, nativeSymbol, decimals, explorer, isTestnet, isCustom, enabled, feeStrategy | Seeded from bundled registry |
| `rpc_endpoint` | id, chainKey, url, priority, isUser, lastHealthy | Never store URLs containing bundled keys |
| `asset` | assetId (CAIP-19 style), chainKey, type, contractOrMint?, symbol, name, decimals, logoUrl, verification, spam, userAdded | Unique (chainKey, contract) |
| `balance` | accountId, assetId, raw, updatedAt | |
| `price` | assetId, fiat, value, change24h, updatedAt | TTL enforced |
| `tx` | id, accountId, chainKey, hash, status, direction, type, fee, timestamp, nonce?, lastValidBlockHeight?, replacesTxId?, source (LOCAL/INDEXER), signedPayload? | `signedPayload` only until terminal state; it is broadcastable, so delete it afterwards |
| `tx_transfer` | txId, assetId?, from, to, rawAmount, tokenId? | |
| `nft` | accountId, chainKey, contractOrMint, tokenId, standard, name, mediaUrl, spam, updatedAt | |
| `contact` | id, name, family, address, note | |
| `dapp_session` | topic, name, url, verifyStatus, accounts, chains, expiry | Session keys stay in the SDK's store; audit it |

Indexes: `tx(accountId, timestamp DESC)`, `tx(chainKey, hash)` unique per account, `balance(accountId)`. Export schemas and test every migration. Destructive migration is forbidden. Cache tables may be rebuilt; `wallet`, `account`, `account_address`, `contact`, and user-added rows may not.

## 10. Security architecture

### 10.1 Threat model

**Assets:** recovery entropy, private keys, passphrase, passcode, signed transactions, address book, provider keys.

| Threat | Mitigation | Residual risk |
|---|---|---|
| Lost or stolen locked phone | Keystore-bound vault, auth, attempt backoff | Strong attacker with OS exploit |
| Offline copy of app data | Device-bound wrapping key; no cloud backup | Low |
| Root / compromised OS | Warn; minimal key lifetime | **Cannot be fully defended**; say so |
| Malicious app: overlay, accessibility, screen capture | Hide overlays, obscured-touch filtering, `FLAG_SECURE`, accessibility-sensitive flags | Malicious accessibility service on old devices |
| Clipboard theft or swapping | No seed copy; sensitive flag; full-address review | User ignores review |
| Keyboard logging seed words | In-app BIP-39 word keyboard | |
| Address poisoning | Lookalike warnings; hide zero/dust transfers; no "copy" shortcut from spam | |
| Malicious token or NFT metadata | Treat as untrusted text/media; no auto-links | |
| Malicious DApp / phishing | Verified-origin status, decoding, simulation, approval warnings | Novel contract tricks |
| Lying or compromised RPC | Chain ID/genesis checks, sanity caps on fees, second-source checks for high value | RPC can still show wrong balances or censor |
| MITM | HTTPS only; no cleartext; no user CAs in release | |
| Supply chain | Pinned versions, checksum verification, minimal SDKs, review on upgrade | Compromised upstream |
| Developer error or insider | No remote code, no remote config that can change signing, review, reproducible release notes | |

### 10.2 What Android Keystore does and does not do

Keystore keeps **its own** keys non-exportable and can require user authentication for their use. It is **not** a general store for blockchain keys, and it does not sign with secp256k1. Therefore: Keystore protects the **encryption key**; the recovery entropy is stored **encrypted**; signing happens in app memory using the audited library. During signing, plaintext key material exists in the process. That is the honest limit of a software wallet.

### 10.3 Vault design (established primitives only)

- Secret stored: BIP-39 **entropy** (and optional passphrase only if the user chooses to store it), or an imported private key. One record per wallet.
- A random 256-bit **data key (DEK)** encrypts records with AES-256-GCM, random 96-bit nonce per encryption, with associated data = format version + wallet id + record type.
- The DEK is wrapped in two independent slots:
  - **Passcode slot (required):** Argon2id(passcode, random salt) → key-encryption key → AES-GCM wrap; the result is wrapped again with a non-exportable Keystore AES key, so guessing requires this device.
  - **Biometric slot (optional):** Keystore AES key, `setUserAuthenticationRequired(true)`, strong biometrics, per-use via `BiometricPrompt.CryptoObject`, invalidated on new biometric enrollment.
- Argon2id starting parameters: the RFC 9106 memory-constrained option (64 MiB, 3 iterations, 4 lanes), calibrated in Phase 0 on the slowest target device. Store parameters in the vault header for upgrades.
- Passcode: minimum 6 digits, alphanumeric offered; persisted exponential backoff. Backoff is UI-level protection, not a cryptographic guarantee against a rooted device.
- StrongBox: request when available; fall back to TEE and record which was used.
- Keystore key invalidated (biometric change) → use passcode and re-enroll. Keystore entirely lost → vault is unrecoverable **by design**; restore from the recovery phrase.
- Vault file lives in `noBackupFilesDir`, written atomically (temp file, fsync, rename). Manifest: `allowBackup=false` plus data-extraction rules excluding everything.

### 10.4 Entropy, mnemonic, derivation

- Entropy from the platform CSPRNG (`SecureRandom`, or Wallet Core's generator after verifying its source). No user-supplied or time-based entropy.
- BIP-39 English wordlist, checksum validation, NFKD normalization, PBKDF2-HMAC-SHA512 2048 rounds as specified. The optional passphrase creates a **different wallet**; warn strongly.

| Family | Curve / standard | Default path | Also offered on import |
|---|---|---|---|
| EVM | secp256k1, BIP-32/44, coin type 60 | `m/44'/60'/0'/0/i` | `m/44'/60'/i'/0/0` (Ledger Live style) |
| Solana | Ed25519, **SLIP-0010** (hardened only), coin type 501 | `m/44'/501'/i'/0'` | `m/44'/501'/i'`, `m/44'/501'` (legacy) |

The Solana path is an ecosystem convention, not a protocol standard. **Always pass the path explicitly**; a library's default Solana path may differ from the one above [PoC]. Solana CLI keypair files may not use any path; import them as private keys.

Recovery documentation shown in-app and in `README.md` must state: word count, wordlist, passphrase use, and both paths. Imported single keys are **not** recoverable from any phrase and must be backed up separately.

### 10.5 Memory handling

- Secrets in `ByteArray`/`CharArray`, wiped in `finally`. Never `data class` (generated `toString`).
- Never in ViewModel saved state, navigation keys, Bundles, `StateFlow` history, or string resources.
- JVM/Kotlin `String`, garbage collection, and some library APIs (mnemonic strings) **cannot guarantee wiping**. Minimize copies and lifetime; do not claim otherwise.
- No "unlocked" cache of keys. Unlock shows data (public addresses); each signature decrypts again with fresh authentication.

### 10.6 SigningPolicy and the real-funds lock

`SigningPolicy` lives in `:blockchain:signing` and runs inside `sign()`, so no UI path can skip it. While `MAINNET_SIGNING = false` (compile-time constant, **no** remote or developer-panel override):

- EVM transactions: chain ID must be in the **compiled testnet allowlist**. Refuse pre-EIP-155 transactions.
- EVM typed data: `domain.chainId` must be present and allowlisted. **A signature made in a test build can still move mainnet funds (for example a token permit)**, so this check is mandatory.
- Solana: the RPC genesis hash must match devnet/testnet, and the transaction's blockhash or durable nonce must be verified as belonging to that cluster before signing.
- Solana off-chain messages: refuse bytes that parse as a transaction message.
- User-added chains are always treated as real-value.
- Test builds show a persistent "TESTNET BUILD — do not send real funds" banner, including on Receive.

### 10.7 Screen, clipboard, logging

- `FLAG_SECURE` on seed, key, passcode, and confirmation screens (user setting may extend to whole app; default on for secret screens, not removable).
- Disable recents screenshots where supported; hide overlay windows (API 31+, `HIDE_OVERLAY_WINDOWS`); filter obscured touches on confirm buttons.
- Clipboard: no copying recovery phrases. Private-key export is P2 and off. Address copies are fine; secrets pasted on import trigger a clipboard clear. Use the sensitive-content flag on API 33+ for anything private.
- One logging facade. Release builds strip debug logs; HTTP logging never includes bodies or URLs with keys. A test greps logcat after full flows for the test mnemonic, keys, and passcode.

### 10.8 Transaction and phishing protection

- Addresses: EIP-55 checksum (reject bad mixed-case; warn on all-lowercase); Solana base58 32-byte, on-curve check, warn when the recipient is off-curve (a program address) or is a token account or mint.
- Warnings: first-time recipient, lookalike of a known address, sending a token to its own contract/mint, recipient is a contract, fee above a threshold, sending entire native balance, unlimited ERC-20 approval, `setApprovalForAll`, permit signatures, Solana owner/authority changes.
- Reject `eth_sign`. Show `personal_sign` as decoded text where possible. Refuse EIP-7702 authorization lists. Detect and warn if an account already has a delegation designator (code starting `0xef0100`).
- Simulation reduces risk; it **does not guarantee** execution results. Say "estimated".
- Unverified tokens are labelled; spam is hidden by default, not deleted.

### 10.9 Network and content security

- HTTPS/WSS only; release `networkSecurityConfig` blocks cleartext and user CAs. Certificate pinning only for your own proxy, with backup pins.
- Custom RPC: require HTTPS, verify `eth_chainId` before saving and before each signing session, warn that the operator sees activity.
- NFT media: size limits, content-type checks, no script execution, no WebView; SVG rasterized with external references disabled. Offer "do not load remote media".

### 10.10 Dependency security

Version catalog with exact versions; Gradle dependency verification; OSV-Scanner or equivalent in CI; automated update PRs reviewed by hand; license report; no dependency added without an entry in `ARCHITECTURE.md` saying why.

## 11. Blockchain integration architecture

### 11.1 Chain registry

A bundled, versioned JSON asset validated by a schema test. Fields: `key`, `family`, `chainId`, names, native currency, `rpcUrls`, `explorer` (address and tx templates), `isTestnet`, `feeStrategy`, `supports` (eip1559, multicall3 address), `indexerIds`. No chain constant appears anywhere else.

| Network | Chain ID | Testnet (ID) | Fee strategy [A][PoC per chain] |
|---|---|---|---|
| Ethereum | 1 | Sepolia 11155111 | EIP-1559 |
| Base | 8453 | 84532 | EIP-1559 + OP-stack L1 data fee |
| Optimism | 10 | 11155420 | EIP-1559 + OP-stack L1 data fee |
| Arbitrum One | 42161 | 421614 | EIP-1559; L1 cost is inside the gas estimate |
| Polygon PoS | 137 (POL) | Amoy 80002 | EIP-1559 with minimum priority fee |
| BNB Smart Chain | 56 | 97 | Gas-price model |
| Avalanche C | 43114 | Fuji 43113 | EIP-1559 |
| Linea | 59144 | 59141 | Chain-specific estimate method |
| zkSync Era | 324 | 300 | `zks_estimateFee` |
| Scroll | 534352 | 534351 | EIP-1559 + L1 data fee |
| Mantle | 5000 (MNT) | 5003 | L2 with L1 cost component; prove behaviour |

Verify every ID against the chain's official docs before committing.

### 11.2 EVM

- **Fees:** `eth_feeHistory` for slow/standard/fast; `eth_estimateGas` with a small margin. **Never hardcode gas values, including 21000.** [V] Ethereum's Glamsterdam upgrade reprices state gas; it is live on Sepolia and has no confirmed mainnet date, so Sepolia estimates may differ from mainnet. Respect the per-transaction gas cap introduced by Fusaka [A].
- **Fee display:** expected and maximum, including any separate L1 fee.
- **Nonce:** `max(rpc pending count, highest local pending + 1)` per (account, chain), under a mutex. Detect externally replaced transactions.
- **Replacement:** speed up or cancel reuses the nonce with both fee fields raised by at least 10 % (more if the node rejects).
- **Tokens:** ERC-20 `balanceOf/transfer/approve/allowance`, decimals and symbol read defensively (some return `bytes32` or revert). ERC-721 `safeTransferFrom`; ERC-1155 `safeTransferFrom` with amount. Batch reads through Multicall3 where deployed.
- **Receipts:** `status` 0 is FAILED even though mined. Track confirmations; handle reorgs.

### 11.3 Solana

- Clusters: mainnet-beta, devnet, testnet, identified by **genesis hash**.
- **[V] Transaction v1 is active on all clusters** (mainnet since 15 Sep 2026; [official upgrade page](https://solana.com/upgrades/larger-transaction-sizes)): size limit 4096 bytes; version byte `0x81`; signatures at the end; compute limits and priority fee in a header config (ComputeBudget instructions do nothing); priority fee is a total in lamports; unset limits are zero and the transaction fails; no address lookup tables; base64 needed above 1232 bytes.
- **Reading** must pass `maxSupportedTransactionVersion: 1` to `getTransaction` and `getBlock`, or v1 transactions error.
- Legacy and v0 still work. [V, secondary source] v0 removal has been announced as coming, so keep version selection in one strategy class.
- **Never advertise v1 support to DApps** until parse, review, and sign all work.
- Fees: base fee per signature plus priority fee from recent samples; simulate to size compute units.
- Blockhash lifetime: store `lastValidBlockHeight`; rebroadcast the **same signed bytes**; re-sign only after expiry is confirmed, so a user is never double-charged.
- Tokens: query both Token and Token-2022 programs; use checked transfers; create the recipient's associated token account idempotently and show the rent cost; read rent minimums from RPC.
- Token-2022 extensions: handle transfer fees and non-transferable mints; transfer hooks need extra accounts; show an "unsupported token feature" state rather than guessing.
- NFTs: Metaplex Token Metadata; Core and compressed assets need a DAS-capable provider and are **view-only** in v1.
- Do not hardcode slot or finality timings (consensus changes are in progress). Use commitment levels.

## 12. UI/UX specification

### 12.1 Design language

- Dark-first, light theme supported. Near-black neutral surfaces, one accent, semantic success/warning/danger. No decorative gradients or glassmorphism.
- **All color, shape, spacing, type, and motion values are design tokens** in `:core:designsystem`. No hex values or corner radii in feature code. Optional Material You dynamic color may recolor neutrals and accent, never danger/warning semantics.
- Flat lists with dividers instead of card stacks. Modest corner radius. Tabular figures for amounts.
- Motion: 150–250 ms, functional only; respect reduced-motion.
- **UI approval gate:** before implementing any screen, the agent presents a layout description or wireframe plus states, and waits for the developer's approval.

### 12.2 Navigation

```
Root: Splash → (no wallet) Onboarding graph
             → (locked)    Lock screen
             → (unlocked)  Main: bottom bar [Home] [Activity] [NFTs] [Settings]
Home actions: Send · Receive · Scan
Sheets: Account selector · Network filter
```

- One back stack per tab. The lock gate sits above all content; after unlock, restore the stack, but **never** restore a confirmation or secret screen (return to the step before).
- Auto-lock: immediately, 1, 5, or 15 minutes in background (default 1).
- Deep links (`wc:`, `ethereum:`, `solana:`) only **pre-fill** review screens; they never sign or send.
- Navigation keys carry IDs only, never secrets.

### 12.3 Screens

| # | Screen | Content and primary action | Special states |
|---|---|---|---|
| 1 | Splash | System splash API, no artificial delay | Vault corrupt → recovery screen |
| 2 | Welcome | Value statement; Create / Import | |
| 3 | Create / Import | Create explains responsibility; import has word keyboard, per-word validation, advanced passphrase/path | Invalid checksum; duplicate wallet |
| 4 | Seed backup | Tap-to-reveal numbered words; no copy | Screenshot blocked; skip → persistent warning |
| 5 | Seed verify | Choose 3–4 random positions | Wrong word, retry without revealing |
| 6 | Lock / biometric setup | Passcode, then optional biometrics | No hardware / none enrolled |
| 7 | Home | Total value, 24 h change, Send/Receive/Scan, top assets | Partial total labelled when a price is missing |
| 8 | Asset list | Search, sort, chain filter, hidden/spam section | Empty |
| 9 | Asset details | Balance, price, chain, contract (copy), activity, Send/Receive | Chart unavailable |
| 10 | Send | Asset → recipient → amount (max, fiat toggle) | Invalid address; insufficient balance or gas |
| 11 | Receive | Network name prominent, QR, full address, copy, share | Testnet banner |
| 12 | QR scanner | Camera, torch, gallery image | Permission denied with manual entry |
| 13 | Confirmation | From, to (full), network, amount, fee, total, effects, warnings; "Confirm" then auth | Simulation failed; fee changed; policy blocked |
| 14 | History | Grouped by date; filter chain/type | Provider unavailable → local transactions only, stated |
| 15 | Tx details | Status timeline, hash, fee, explorer, speed up/cancel | Pending, dropped, expired, failed |
| 16 | Network selector | "All networks" + list; testnet group | RPC unhealthy |
| 17 | Account selector | Wallets → accounts, add, rename, watch badge | |
| 18 | NFT gallery | Grid, chain filter, hide | Media failed placeholder |
| 19 | Settings | Currency, networks, contacts, about, licenses | |
| 20 | Security settings | Auto-lock, biometrics, change passcode, view phrase (re-auth), connected apps, delete wallet | |

### 12.4 Components and state

Components: `AmountText`, `AddressText` (full / middle-ellipsis with checksum), `ChainBadge`, `AssetRow`, `TxRow`, `WarningBanner` (info/caution/danger), `PrimaryButton` with in-progress lock, `AuthGate`, `SecureScreen`, `StateContainer`, `SeedWordKeyboard`, `SkeletonList`.

State per screen: one immutable `UiState` exposed as `StateFlow`, events in, one-off effects through a channel. Data wrapper: `Loading · Content(data, freshness) · Empty · Error(typed, retryable)`; `offline` and `txPending` are orthogonal flags. Never show `0` for "failed to load". Disable double submission at both UI and use-case level.

---
## 13. Development roadmap

Each phase has ten parts. Task IDs (`P5-T3`) go in commits, reports, and the changelog. A phase is **Done** only when its acceptance criteria pass and its checklist is complete.

| Phase | Name | Depends on | Gate |
|---|---|---|---|
| 0 | Research and validation | — | Developer approves ADRs |
| 1 | Project initialization | 0 | Clean build and CI |
| 2 | Design system and navigation | 1 | UI approval |
| 3 | Onboarding | 2 | UI approval |
| 4 | Wallet generation | 1, 0 | Vectors pass |
| 5 | Secure key management | 4 | **Human security checkpoint** |
| 6 | EVM integration | 5 | Testnet proof |
| 7 | Solana integration | 5 | Testnet proof |
| 8 | Portfolio and balances | 6, 7 | |
| 9 | Send and receive | 8 | **Human security checkpoint** |
| 10 | Transaction management | 9 | |
| 11 | NFTs | 10 | |
| 12 | Advanced features | 10 | Checkpoint before WalletConnect |
| 13 | Security hardening | 0–12 | Independent review |
| 14 | Testing | 13 | All release gates |
| 15 | Release | 14 | Developer sign-off |

Testing happens in **every** phase. Phase 14 is the final system campaign, not the first test.

---

### PHASE 0 — Research and technical validation

**1. Objective.** Remove technical and legal unknowns before building.

**2. Features.** None. Throwaway spikes and decision records.

**3. Technical explanation.** Spikes live in `spikes/` (excluded from the main build). Each ends in an ADR in `docs/adr/` with: question, evidence, decision, fallback.

**4. Files and modules.** `spikes/signing`, `spikes/solana`, `spikes/evm-fees`, `spikes/vault`, `docs/adr/0001…`, initial `SECURITY.md` (threat model from §10.1).

**5. Dependencies.** Wallet Core, sol4k, web3-core/rpc-core, Bouncy Castle, Foundry Anvil, devnet and Sepolia faucets.

**6. Implementation sequence.**

- **P0-T1 Wallet Core integration.** Minimal Android app resolves the artifact from GitHub Packages; record version, size per ABI, 16 KB alignment, license file. *Verify:* runs on an arm64 device and an x86_64 emulator with 16 KB pages.
- **P0-T2 Derivation vectors.** For the public test phrase `abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about`, derive EVM and Solana addresses for indexes 0–4 and all profiles in §10.4. Cross-check with **two independent** references (for example Foundry `cast` for EVM, `solana-keygen` with explicit paths for Solana). Expected EVM index 0: `0x9858EfFD232B4033E47d90003D41EC34EcaEda94` [A, confirm]. *Verify:* table committed as `docs/test-vectors.md`.
- **P0-T3 EVM signing.** Sign and broadcast EIP-1559 native and ERC-20 transfers on Sepolia; sign EIP-191 and EIP-712 examples and check recovered signer.
- **P0-T4 Solana spike.** Run the four operations in §6.2 on devnet with each candidate. Record who can parse and sign v1. Choose the codec.
- **P0-T5 L2 fees.** On each target testnet, compare the predicted total fee with the actual charge. Note chain-specific methods.
- **P0-T6 Vault spike.** Keystore per-use biometric key, StrongBox fallback, Argon2id timing on the slowest available device (target 0.5–1.5 s).
- **P0-T7 Providers.** For history, token discovery, prices, NFTs: list chain coverage, quotas, price, terms, attribution. Pick primary and fallback.
- **P0-T8 Publication and legal.** Decide Play organization account vs other distribution; **start the D-U-N-S application early**; list target countries; record legal questions.
- **P0-T9 Toolchain check.** Re-verify every version in §5.

**7. Acceptance criteria.** Every [PoC] item has an ADR; vectors match two references; Solana codec chosen; distribution path decided.

**8. Testing.** Spike scripts are repeatable; testnet hashes recorded in ADRs.

**9. Potential problems.** GitHub Packages auth fails in CI (use a CI secret); Solana library lacks v1 (parse with another codec, or treat v1 as "unsupported, refuse to sign"); faucets rate-limited (use local validators).

**10. Completion checklist.**
- [ ] T1–T9 done
- [ ] ADRs approved by developer
- [ ] Section 5/6 updated with real versions

---

### PHASE 1 — Project initialization

**1. Objective.** A clean, enforceable multi-module skeleton.

**2. Features.** Buildable empty app; flavors; CI; documentation files.

**3. Technical explanation.** Flavor dimension `audience`: `dev` (testnets, developer panel, `.dev` application ID suffix) and `user`. Build types `debug`, `release` (R8 on). `MAINNET_SIGNING=false` in **all** variants. Convention plugins in `build-logic/`.

**4. Files and modules.** `settings.gradle.kts`, `gradle/libs.versions.toml`, `gradle/verification-metadata.xml`, `build-logic/`, all modules in §8 (empty), `.github/workflows/ci.yml`, `.gitignore`, `README.md`, `ARCHITECTURE.md`, `CHANGELOG.md`, `SECURITY.md`, `docs/reports/`, `docs/TASKS.md`.

**5. Dependencies.** Phase 0 ADRs.

**6. Implementation sequence.**

- **P1-T1** Create project, version catalog, convention plugins.
- **P1-T2** Create modules; add `checkModuleBoundaries` task encoding §7.1 and failing on forbidden edges.
- **P1-T3** Manifest hardening: `allowBackup=false`, extraction rules, cleartext off, only `INTERNET` for now, one exported activity.
- **P1-T4** `:core:common`: `AppResult`, `AppError` taxonomy (Network, Rpc, Validation, Auth, Policy, Storage, Provider, Unknown), dispatchers, `SafeLog` with redaction. Ban `android.util.Log` elsewhere with a lint check.
- **P1-T5** Hilt wiring; CI: build both flavors, unit tests, lint, static analysis, boundary check, secret scan, dependency scan.

**7. Acceptance criteria.** `./gradlew build` passes from a clean clone (with token configured); a deliberately forbidden dependency fails; CI green.

**8. Testing.** Unit tests for redaction and error mapping; boundary-check negative test.

**9. Potential problems.** AGP 9 plugin incompatibilities; KSP and Kotlin version mismatch; secrets committed by accident.

**10. Completion checklist.**
- [ ] T1–T5 done
- [ ] Docs files exist
- [ ] No secrets in history

---

### PHASE 2 — Design system and navigation

**1. Objective.** Consistent UI foundation and app shell.

**2. Features.** Tokens, theme, components, navigation, state containers, developer panel (`dev` only).

**3. Technical explanation.** Tokens are Kotlin objects provided through `CompositionLocal`. The developer panel edits theme/spacing/shape tokens and mock data states live, persists them, and offers reset. It **must not** expose any security setting, signing policy, or secret, and its code is absent from `user` builds.

**4. Files and modules.** `:core:designsystem` (`tokens/`, `theme/`, `components/`), `:core:ui`, `:app` (`navigation/`), `dev` source set for the panel.

**5. Dependencies.** Compose BOM, Material 3, Navigation 3.

**6. Implementation sequence.**

- **P2-T1** Propose palette, type scale, spacing, shapes, and three key screen wireframes. **Wait for approval.**
- **P2-T2** Implement tokens and theme (dark, light).
- **P2-T3** Build components in §12.4 with previews for every state.
- **P2-T4** Navigation graph with empty destinations, per-tab back stacks, lock-gate slot, process-death restoration.
- **P2-T5** `StateContainer` and error-to-message mapping.
- **P2-T6** Developer panel with persistence and reset.

**7. Acceptance criteria.** No literal colors or radii outside the token package (lint/grep check); all destinations reachable; 200 % font scale does not clip.

**8. Testing.** Compose tests for navigation and state containers; screenshot tests for components; TalkBack pass.

**9. Potential problems.** Back-stack restoration bugs; dynamic color lowering contrast (test with several wallpapers).

**10. Completion checklist.**
- [ ] UI approved
- [ ] Components and previews complete
- [ ] Panel absent from `user` APK (inspect it)

---

### PHASE 3 — Onboarding

**1. Objective.** The complete create/import/backup flow as a tested state machine.

**2. Features.** Welcome, create, import, backup, verify, passcode and biometric setup screens.

**3. Technical explanation.** Define ports in `:domain` (`MnemonicService`, `VaultService`, `WalletRepository`). UI uses fakes from `:core:testing`, wired only in `dev` debug, until Phases 4–5 replace them. These screens are **not "complete"** until then.

**4. Files and modules.** `:feature:onboarding`, `:domain/onboarding`.

**5. Dependencies.** Phase 2.

**6. Implementation sequence.**

- **P3-T1** UI proposal for screens 2–6; approval.
- **P3-T2** `OnboardingState` machine: Welcome → Create|Import → Passcode → Biometric → Backup → Verify → Done. Passcode precedes backup so the secret can be persisted encrypted before display.
- **P3-T3** In-app BIP-39 word keyboard with prefix suggestions, paste handling (parse, then clear clipboard), no system learning.
- **P3-T4** Backup reveal (hidden by default) and verification with random positions.
- **P3-T5** `SecureScreen` wrapper (`FLAG_SECURE`) on secret screens.
- **P3-T6** Interruption handling: process death never stores words in saved state; resume by re-authenticating and re-reading the vault.

**7. Acceptance criteria.** All transitions tested including back and process death; skipping backup sets a persistent warning; screenshots blocked.

**8. Testing.** State-machine unit tests; UI tests; manual "don't keep activities" run.

**9. Potential problems.** Words leaking via `rememberSaveable`, accessibility text, or previews using real phrases.

**10. Completion checklist.**
- [ ] T1–T6 done
- [ ] No secret in saved state (test)

---

### PHASE 4 — Wallet generation

**1. Objective.** Correct mnemonic, derivation, and account model for both families.

**2. Features.** Generate, validate, import, derive accounts, discover used accounts, add account.

**3. Technical explanation.** All secret operations are in `:blockchain:signing`, exposed as scoped functions such as `withSeed(entropy) { … }` that wipe on exit. Callers receive public data only. Nothing is persisted in this phase.

**4. Files and modules.** `:blockchain:signing` (`MnemonicService`, `DerivationProfile`, `AddressDeriver`), `:domain/wallet`.

**5. Dependencies.** Wallet Core; vectors from P0-T2.

**6. Implementation sequence.**

- **P4-T1** Entropy and mnemonic generation (128/256 bit); statistical sanity tests are not proof, so also review the library's entropy source.
- **P4-T2** Validation with precise errors: unknown word (index), length, checksum.
- **P4-T3** `DerivationProfile` enum for every path in §10.4; explicit paths only.
- **P4-T4** Public-key and address derivation; EIP-55 formatting.
- **P4-T5** Account index allocation; one EVM and one Solana address per account.
- **P4-T6** Import discovery: scan indexes until a gap of 5 unused across enabled networks, per profile; let the user choose. Offline: derive index 0 and offer later scan.
- **P4-T7** Private-key and watch-only import parsers (P1; strict length and format checks).

**7. Acceptance criteria.** All vectors pass; BIP-39 official test vectors pass; same phrase produces the same addresses in at least two popular third-party wallets (test phrase only).

**8. Testing.** Vector tests; property tests (generate → validate → derive determinism); malformed-input fuzzing.

**9. Potential problems.** Wrong Solana default path; Unicode normalization of passphrase; duplicate import of the same wallet (detect by first addresses).

**10. Completion checklist.**
- [ ] T1–T7 done
- [ ] `docs/test-vectors.md` covered by tests
- [ ] No secret type has a revealing `toString`

---

### PHASE 5 — Secure key management

**1. Objective.** Implement §10.3–10.7 and replace all fakes.

**2. Features.** Vault, passcode, biometrics, app lock, auto-lock, re-auth, wallet removal, signing policy.

**3. Technical explanation.** `VaultService` stores ciphertext only. `SigningEngine.sign(request, authResult)` decrypts, derives, checks policy, signs, wipes. No method returns a private key.

**4. Files and modules.** `:core:security` (`KeystoreKeys`, `VaultFile`, `Kdf`, `BiometricAuthenticator`, `AuthSession`, `LockController`), `:blockchain:signing` (`SigningPolicy`, `SigningEngine`), `:core:database` (wallet/account tables).

**5. Dependencies.** `androidx.biometric`, Bouncy Castle (Argon2id), Room 3, Phase 4.

**6. Implementation sequence.**

- **P5-T1** Versioned vault file format with header (version, KDF params, slots) documented in `SECURITY.md`.
- **P5-T2** AES-GCM record encryption with associated data; atomic writes.
- **P5-T3** Passcode slot with Argon2id + Keystore wrap; persisted backoff using monotonic time plus wall-clock checks.
- **P5-T4** Biometric slot with `CryptoObject`; handle cancel, lockout, no enrollment, `KeyPermanentlyInvalidatedException`.
- **P5-T5** Lock controller tied to process lifecycle; auto-lock options.
- **P5-T6** `SigningPolicy` exactly as §10.6 with negative tests for every rule.
- **P5-T7** Wallet removal: warn about backup, re-auth, type-to-confirm, delete vault record, Keystore entries when last, related rows, and DApp sessions.
- **P5-T8** View recovery phrase (re-auth, secure screen, auto-hide after 60 s); change passcode (re-wrap the DEK only).
- **P5-T9** Persist wallets/accounts; connect onboarding; delete production fakes.

**7. Acceptance criteria.** Filesystem and database dump contain no plaintext secret; a copied data directory cannot be decrypted on another device; tampered ciphertext is rejected; biometric change falls back to passcode; policy tests all pass.

**8. Testing.** Instrumented tests on real hardware (with and without StrongBox); crash-during-write test; logcat and heap inspection with a marker phrase (heap results are informational).

**9. Potential problems.** OEM Keystore quirks; `BiometricPrompt` behaviour differences on API 28–29; locking the user out after a bad migration.

**10. Completion checklist.**
- [ ] T1–T9 done
- [ ] `SECURITY.md` updated
- [ ] **Human review of `:core:security` and `:blockchain:signing` recorded**

---

### PHASE 6 — EVM blockchain integration

**1. Objective.** Registry-driven EVM reading, preparation, signing, and broadcasting on testnets.

**2. Features.** Registry, RPC client, balances, fees, nonce, native and ERC-20 transactions, custom RPC.

**3. Technical explanation.** §11.1–11.2. `FeeStrategy` implementations: `Eip1559`, `Legacy`, `OpStack`, `Scroll`, `ZkSync`, `Linea` (and others only if Phase 0 showed a need).

**4. Files and modules.** `:blockchain:core`, `:blockchain:registry` (`chains.json`), `:blockchain:evm`, `:core:network` (`JsonRpcClient`).

**5. Dependencies.** OkHttp, kotlinx.serialization, Wallet Core signer, Anvil.

**6. Implementation sequence.**

- **P6-T1** JSON-RPC client: ids, batching, typed errors, timeouts, bounded retry for **reads only**, endpoint failover.
- **P6-T2** Registry schema, loader, validation tests (unique IDs, HTTPS URLs, testnet flags match the compiled allowlist).
- **P6-T3** `eth_chainId` verification on endpoint selection; mismatch disables the endpoint.
- **P6-T4** Balance and ERC-20 metadata reads with Multicall3.
- **P6-T5** Fee strategies returning expected and maximum total.
- **P6-T6** Nonce manager with persistence and mutex.
- **P6-T7** Transaction builder, `eth_call` simulation, decoder that reads the **unsigned payload** into effects (native transfer, ERC-20 transfer/approve, unknown).
- **P6-T8** Sign and broadcast; treat "already known" as success; after a timeout, check by hash before any retry.
- **P6-T9** Network management and custom RPC use cases.

**7. Acceptance criteria.** Native and ERC-20 transfers confirmed on Sepolia and at least three other testnets including one OP-stack chain; adding a plain EIP-1559 testnet needs only a JSON entry.

**8. Testing.** MockWebServer for every error class; Anvil integration tests (revert, underpriced, nonce too low, replacement); decoder round-trip tests.

**9. Potential problems.** Non-standard tokens; public RPC limits; zkSync and Mantle quirks; stale nonce from load-balanced RPC nodes.

**10. Completion checklist.**
- [ ] T1–T9 done
- [ ] Per-chain fee results recorded

---

### PHASE 7 — Solana integration

**1. Objective.** Devnet/testnet parity for SOL and tokens.

**2. Features.** RPC, balances, token accounts, message building, simulation, signing, broadcast, confirmation.

**3. Technical explanation.** §11.3. `SolanaMessageCodec` (chosen library) for build/parse; signing only through `SigningEngine`.

**4. Files and modules.** `:blockchain:solana` (`SolanaRpc`, `SolanaMessageCodec`, `AtaResolver`, `TokenProgramAdapter`, `SolanaDecoder`), registry cluster entries.

**5. Dependencies.** Phase 0 codec, Wallet Core, `solana-test-validator`.

**6. Implementation sequence.**

- **P7-T1** RPC methods with commitment levels and genesis-hash check.
- **P7-T2** SOL balance; token accounts for **both** token programs.
- **P7-T3** ATA derivation (test against CLI output) and existence check.
- **P7-T4** SOL transfer with compute limit and priority fee, simulation first.
- **P7-T5** Checked token transfer with idempotent ATA creation; Token-2022 fee display.
- **P7-T6** Decoder for legacy, v0 (resolve lookup tables), and v1 into effects and warnings; unknown instructions are labelled, never hidden.
- **P7-T7** Broadcast, rebroadcast loop, expiry handling.

**7. Acceptance criteria.** SOL, SPL, and Token-2022 transfers confirmed on devnet; expired blockhash handled without duplicate send; v1 transactions read without errors.

**8. Testing.** Local validator integration tests; golden byte fixtures per message version; dropped-transaction simulation.

**9. Potential problems.** Library lag on v1; rent and fee-payer balance shortfalls; devnet resets; recipient given as a token account.

**10. Completion checklist.**
- [ ] T1–T7 done
- [ ] Codec version pinned and recorded

---

### PHASE 8 — Portfolio and token balances

**1. Objective.** One accurate, cache-first view across chains.

**2. Features.** Home, asset list, asset details, discovery, prices, currency choice, custom/spam handling.

**3. Technical explanation.** Room is the UI's single source; sync writes into it. Each chain syncs independently with `supervisorScope`, so one failure does not blank the portfolio.

**4. Files and modules.** `:data` (`BalanceRepository`, `AssetRepository`, `PriceRepository`, `provider/`), `:feature:portfolio`, `:feature:assets`.

**5. Dependencies.** Indexer and price providers; Coil.

**6. Implementation sequence.**

- **P8-T1** UI approval for screens 7–9.
- **P8-T2** Asset and balance tables, sync orchestration with throttling and backoff.
- **P8-T3** `TokenDiscoveryProvider` (EVM) with fallback to registry list + user-added tokens; Solana from RPC.
- **P8-T4** Metadata and verification status; spam heuristics that hide, never delete.
- **P8-T5** `PriceProvider` with TTL, attribution, and "no price" handling; testnet assets have **no fiat value**.
- **P8-T6** Aggregation with `BigDecimal`; partial totals labelled.
- **P8-T7** Screens with all states, pull to refresh, last-updated time.

**7. Acceptance criteria.** Cached view works offline; one dead chain shows a per-chain notice; totals match a hand calculation fixture.

**8. Testing.** Aggregation and decimal tests (0, 6, 9, 18, huge values); provider failure and schema-change tests; UI tests per state.

**9. Potential problems.** Decimals errors, duplicate symbols across chains (identify by AssetId, never symbol), rate limits, malicious token names.

**10. Completion checklist.**
- [ ] T1–T7 done
- [ ] Provider terms and attribution satisfied

---

### PHASE 9 — Send and receive

**1. Objective.** Safe end-to-end transfers on testnets.

**2. Features.** Send flow, confirmation, receive, QR generation and scanning, URI parsing.

**3. Technical explanation.** Follows §7.3. `ReviewModel` is produced by the decoder from unsigned bytes and carries a hash of them; signing fails if the hash differs.

**4. Files and modules.** `:feature:send`, `:feature:receive`, `:feature:scanner`, `:domain/send` (`PrepareTransfer`, `AssessRisk`, `ConfirmAndSubmit`).

**5. Dependencies.** CameraX, ZXing; Phases 6–8.

**6. Implementation sequence.**

- **P9-T1** UI approval for screens 10–13.
- **P9-T2** Recipient validation per selected chain, contacts and recents, lookalike detection.
- **P9-T3** Amount entry: locale-safe parsing, fiat toggle, max = balance minus worst-case fee (and Solana rent where relevant).
- **P9-T4** Confirmation screen and every warning in §10.8; blocked state for policy refusals.
- **P9-T5** Submit: authenticate, sign, store, broadcast; idempotent against double taps and process death.
- **P9-T6** Receive screen with QR; address shown in full.
- **P9-T7** Scanner: plain addresses, EIP-681, Solana Pay transfer URLs; unsupported requests are refused clearly; scanned data only pre-fills.

**7. Acceptance criteria.** Testnet sends of every asset type succeed; changing fee or blockhash forces re-review; killing the app after signing never loses or duplicates a transaction.

**8. Testing.** Full UI tests against local chains; malicious URI corpus; wrong-network address cases; rapid-tap test.

**9. Potential problems.** Comma/dot locales; scientific notation; chain mismatch in QR; camera permission denial.

**10. Completion checklist.**
- [ ] T1–T7 done
- [ ] **Human security checkpoint: compare confirmation screen with explorer results for 20 varied testnet transactions**

---

### PHASE 10 — Transaction management

**1. Objective.** Reliable status and history.

**2. Features.** Pending tracking, history, details, speed up, cancel, expiry, explorer links.

**3. Technical explanation.** A state machine: `SIGNED → SUBMITTED → PENDING → CONFIRMED | FAILED | REPLACED | DROPPED | EXPIRED`. Local records are authoritative for pending items; indexer data enriches and is de-duplicated by (chain, hash). Foreground polling with backoff; WorkManager for occasional background reconciliation (no real-time guarantee).

**4. Files and modules.** `:data` (`TxRepository`, `TxTracker`, `HistoryProvider`), `:feature:transactions`.

**5. Dependencies.** Indexer providers, WorkManager.

**6. Implementation sequence.**

- **P10-T1** State machine with persisted transitions.
- **P10-T2** EVM tracker: receipt, confirmations, replacement by same nonce, reorg.
- **P10-T3** Solana tracker: signature status, block height expiry.
- **P10-T4** History providers with pagination, per-token-account Solana coverage.
- **P10-T5** List and detail screens; speed up/cancel through the full review+auth flow.
- **P10-T6** Spam and zero-value filtering; poisoned addresses never suggested.
- **P10-T7** Optional in-app notification on completion (runtime permission; no amounts on lock screen by default).

**7. Acceptance criteria.** Pending items resolve after restart; replaced transactions never show twice; history outage leaves local records visible with a notice.

**8. Testing.** Deterministic state-machine tests; Anvil with automine off; reorg via snapshot/revert; pagination fixtures.

**9. Potential problems.** Indexer lag, contradictory sources, RPC pruning old Solana history.

**10. Completion checklist.**
- [ ] T1–T7 done
- [ ] Terminal states purge `signedPayload`

---

### PHASE 11 — NFT support

**1. Objective.** Safe gallery, then safe transfer.

**2. Features.** Gallery, detail, hide/spam, send ERC-721, ERC-1155, standard Solana NFT.

**3. Technical explanation.** `NftProvider` supplies ownership and metadata; ownership is **rechecked on-chain** before transfer. Media is untrusted (§10.9).

**4. Files and modules.** `:feature:nft`, `:data` (`NftRepository`), decoders in both chain modules.

**5. Dependencies.** NFT indexer, DAS provider, IPFS gateway, Coil.

**6. Implementation sequence.**

- **P11-T1** UI approval.
- **P11-T2** Provider, cache, pagination.
- **P11-T3** Hardened media loading with limits and placeholders.
- **P11-T4** Gallery and detail screens.
- **P11-T5** Transfers through the standard review flow; compressed and Core assets shown as view-only.

**7. Acceptance criteria.** 1,000-item fixture scrolls smoothly; hostile metadata (huge file, script SVG, deceptive links) is harmless; testnet transfers succeed.

**8. Testing.** Fixture corpus; standard-specific transfer tests.

**9. Potential problems.** Dead media links, spam airdrops, indexer gaps on testnets (deploy own test contracts).

**10. Completion checklist.**
- [ ] T1–T5 done
- [ ] No WebView used

---

### PHASE 12 — Advanced features

**1. Objective.** Add P1/P2 features one at a time, each behind a feature flag.

**2. Features.** Token search and custom tokens, custom networks, address book, charts and analytics, WalletConnect, swaps.

**3. Technical explanation.** Order: 12A tokens/networks/contacts → 12B charts → 12C WalletConnect → 12D swaps. 12D may ship after v1.0; skipping it does not block Phase 13.

**4. Files and modules.** `:feature:dapp`, `:feature:swap` (new), extensions in assets and settings.

**5. Dependencies.** Reown WalletKit (license ADR first), chart library or Compose Canvas, swap aggregators.

**6. Implementation sequence.**

- **P12-T1** Token search and add-by-contract/mint with on-chain verification and "unverified" label.
- **P12-T2** Custom EVM network: chain ID check, duplicate and impersonation detection, always real-value.
- **P12-T3** Address book with family-specific validation.
- **P12-T4** Price charts with provider attribution. Analytics are labelled estimates; no cost-basis or tax claims.
- **P12-T5** Review Reown license and pricing; write ADR. **Stop for developer decision.**
- **P12-T6** WalletConnect pairing and session proposals: show origin and verify status, chains, accounts; user chooses accounts.
- **P12-T7** Methods allowlist only: `eth_sendTransaction`, `eth_signTransaction`, `personal_sign`, `eth_signTypedData_v4`, chain switch for known chains; Solana `solana_signTransaction`, `solana_signAllTransactions`, `solana_signAndSendTransaction`, `solana_signMessage`. Everything passes decoder, simulation, `SigningPolicy`, and per-request auth.
- **P12-T8** Session list, disconnect, expiry; request queue; reject on lock or timeout.
- **P12-T9 (swap)** Quote, verify that the returned transaction matches the quote (router allowlist, minimum received, recipient is the user), exact-amount approval by default, slippage and fees shown.

**7. Acceptance criteria.** Each sub-feature meets the standard review flow; unknown methods rejected; phishing test site flagged; no request is ever auto-approved.

**8. Testing.** Reown sample DApps on testnets; hostile payload corpus; swap response tampering tests.

**9. Potential problems.** SDK size and background behaviour; license terms; typed data with missing chain ID; batch Solana signing hiding one bad transaction (review each).

**10. Completion checklist.**
- [ ] Flags default off until each passes
- [ ] WalletConnect security checkpoint recorded

---

### PHASE 13 — Security hardening

**1. Objective.** Verify and strengthen everything before real value.

**2. Features.** Hardening, warnings, audits, independent review.

**3. Technical explanation.** Test against [OWASP MASVS](https://mas.owasp.org/MASVS/) and MASTG. Root/debugger detection is advisory and bypassable.

**4. Files and modules.** `SECURITY.md`, `proguard-rules`, CI security jobs, `docs/security/`.

**5. Dependencies.** External reviewer, scanners.

**6. Implementation sequence.**

- **P13-T1** Refresh threat model against the built system.
- **P13-T2** MASVS checklist with evidence per item.
- **P13-T3** Overlay, tapjacking, screenshot, accessibility, clipboard tests on several devices.
- **P13-T4** Release build inspection: no debuggable flag, no dev code, no unexpected permissions or exported components, no keys or test phrases in APK strings.
- **P13-T5** Fuzz URI, QR, RPC, typed-data, and Solana message parsers.
- **P13-T6** Dependency, license, and SBOM audit.
- **P13-T7** **Independent security review** by a qualified person or firm: vault, derivation, signing, policy, decoders, DApp surface. AI review does not count. Budget for it.
- **P13-T8** Fix findings, add regression tests, obtain re-check.

**7. Acceptance criteria.** No open critical or high findings; medium findings fixed or accepted in writing.

**8. Testing.** Everything above, repeated on release builds.

**9. Potential problems.** R8 breaking native/JNI or serialization; review cost and lead time; fixes changing the vault format (need migration tests).

**10. Completion checklist.**
- [ ] T1–T8 done
- [ ] Review report stored

---

### PHASE 14 — Testing

**1. Objective.** Prove the whole system against §14 and §17.

**2. Features.** No new features; feature freeze.

**3. Technical explanation.** Run the full matrix on the exact release candidate.

**4. Files and modules.** `docs/testing/` (matrix, results), test source sets.

**5. Dependencies.** Device matrix: API 28, 31, 34, 36, 37; at least two OEMs; one low-RAM device; a 16 KB-page environment.

**6. Implementation sequence.**

- **P14-T1** Full automated suite on the RC.
- **P14-T2** Recovery drills: create → record → wipe → restore on a second device; restore the same test phrase in third-party wallets and the reverse.
- **P14-T3** Upgrade tests from every earlier beta's vault and database.
- **P14-T4** Network chaos: offline, slow, timeouts, 429, malformed, wrong chain, stale node.
- **P14-T5** Testnet campaign on every supported chain and asset type.
- **P14-T6** Performance and baseline profile.
- **P14-T7** Accessibility pass.
- **P14-T8** Closed testnet beta with real users; triage.

**7. Acceptance criteria.** All release gates G0–G3 (§15) pass.

**8. Testing.** This phase is testing.

**9. Potential problems.** Flaky testnets (separate infrastructure failures from app failures, but never wave through an unexplained one).

**10. Completion checklist.**
- [ ] T1–T8 done
- [ ] Results archived with build hash

---

### PHASE 15 — Release preparation

**1. Objective.** Ship responsibly.

**2. Features.** Signing, store listing, policies, mainnet enablement, support, incident plan.

**3. Technical explanation.** `MAINNET_SIGNING` becomes `true` only in a reviewed commit after gates pass, followed by re-running the policy tests in their mainnet form and a small-value check.

**4. Files and modules.** Release config, `docs/release/`, privacy policy, listing assets (after name and logo are chosen).

**5. Dependencies.** Organization Play account, Play App Signing, legal review.

**6. Implementation sequence.**

- **P15-T1** Upload key stored offline with a backup; never in the repository.
- **P15-T2** Privacy policy (providers, IP and address exposure), terms, non-custodial risk disclosure.
- **P15-T3** Play declarations: financial features, data safety, content rating.
- **P15-T4** Production provider keys or proxy; quota alerts.
- **P15-T5** Mainnet enablement commit; verify with tiny amounts on each chain.
- **P15-T6** Closed → open testing → staged rollout (5 % → 20 % → 100 %).
- **P15-T7** Incident runbook: halt rollout, disable a provider or feature, publish advisory, fix. There is **no** remote mechanism that can sign, move funds, or enable disabled signing.

**7. Acceptance criteria.** Gate G4 passes; store approval; rollback plan rehearsed.

**8. Testing.** Install from Play internal track (not a local APK); upgrade test; small-value mainnet transactions.

**9. Potential problems.** Policy rejection, name/trademark conflicts, fake copies of the app (publish official links), lost upload key.

**10. Completion checklist.**
- [ ] T1–T7 done
- [ ] Developer sign-off recorded in `CHANGELOG.md`

---
## 14. Testing strategy

A working screen is never evidence that a feature works.

| Level | Scope | Tools | When |
|---|---|---|---|
| Unit | Domain, decoders, fees, parsing, state machines | JUnit, Turbine, property tests | Every commit |
| Integration | Repositories, Room migrations, RPC clients | MockWebServer, instrumented tests | Every commit / PR |
| Local chain | Real execution | Anvil (including forks), `solana-test-validator` | Every PR touching chains |
| UI | Flows and states | Compose UI test, screenshot tests | PR |
| Testnet | Real networks | Manual + scripted | Phase exit |
| Recovery | Restore and cross-wallet compatibility | Scripted checklist | Phases 4, 5, 14 |
| Signing | Byte-exact golden vectors | Unit + independent verifier | Any signing or library change |
| Failure | Offline, timeout, 429, 5xx, bad JSON, wrong chain, partial batch | Fault-injecting interceptor | PR |
| Security | §10 controls, leak checks, fuzzing | Custom tests, MASTG, scanners | Phase 5, 9, 12, 13 |
| Dependencies | CVEs, checksums, licenses | OSV-Scanner, Gradle verification | CI and weekly |

**Coverage targets:** `:blockchain:signing` and `:core:security` ≥ 90 % branch; `:domain` and chain modules ≥ 80 %. Coverage does not replace vectors and negative tests.

**Rules:** test phrases and testnets only; never put a real recovery phrase into a test, log, issue, or AI prompt; fixtures contain no provider keys.

**Recovery matrix:** {12, 24 words} × {passphrase yes/no} × {every derivation profile} × {create here → restore elsewhere, create elsewhere → restore here} × {reinstall, new device, biometric re-enrolled, forgotten passcode}. Forgotten passcode has exactly one path: erase and restore from the phrase.

## 15. Release strategy

| Gate | Allows | Requirements |
|---|---|---|
| **G0** | Internal `dev` builds | CI green; testnet signing only |
| **G1** | Personal dogfooding, testnet | Phases 0–10 accepted; recovery matrix passes |
| **G2** | Closed testnet beta | Phase 13 T1–T6 done; no known critical issues |
| **G3** | Release candidate | Independent review closed; full Phase 14 matrix; upgrade tests |
| **G4** | **Mainnet signing enabled** | G3 + developer written sign-off + legal and policy check + incident runbook |

No gate can be skipped for a deadline. Versioning: semantic `versionName`, monotonic `versionCode`, annotated git tags, changelog per release. Rollout is staged with a halt criterion (any fund-safety report stops it).

## 16. Risks and mitigation

| Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|
| Key loss or theft through implementation error | Medium | Catastrophic | Isolated modules, vectors, review, mainnet lock |
| Wallet Core integration or publishing problems | Medium | High | Phase 0 spike, `SigningEngine` interface, fallback |
| Solana protocol change outpaces libraries | High | High | Codec interface, refuse-to-sign on unknown versions, monthly check |
| Ethereum gas repricing breaks estimates | Medium | Medium | No hardcoded gas; re-test when mainnet date is announced |
| Provider price or free-tier changes | High | Medium | Interfaces, fallback, graceful "unavailable" |
| WalletConnect license or fees | Medium | Medium | ADR; feature is optional |
| No organization account / D-U-N-S delay | Medium | High | Decide in Phase 0 |
| Regulatory change | Medium | High | Legal advice; country-limited rollout |
| Solo developer bandwidth | High | High | Strict scope; swaps after v1.0 |
| AI agent produces plausible but wrong crypto code | High | Catastrophic | Appendix A, golden vectors, human checkpoints |
| Phishing and fake apps | Medium | High | Warnings, official channels |
| Independent review unaffordable | Medium | High | Budget early. Without it, **mainnet stays off** |

## 17. Acceptance criteria (product level)

v1.0 is acceptable only if all are true:

- [ ] Create, back up, verify, lock, and restore work on a second device
- [ ] Addresses match published vectors and at least two third-party wallets
- [ ] No plaintext secret in storage, logs, backups, or saved state
- [ ] Native and token transfers succeed on every listed chain family and supported network
- [ ] Confirmation screen effects match on-chain results
- [ ] Policy refuses every disallowed signing case
- [ ] Offline, error, empty, loading, and pending states exist on every data screen
- [ ] Pending transactions survive process death
- [ ] Adding a standard EIP-1559 chain needs only a registry entry
- [ ] No open critical/high security findings
- [ ] Documentation matches the code

**Definition of Done for any task:** implemented in the right module; tests for success and failure; build, lint, and boundary checks pass; no TODO or stub in the delivered path; verified on a device or emulator; docs, changelog, and task list updated; report written.

## 18. Future expansion possibilities

In rough order: Ledger/Keystone hardware support; ERC-4337 and reviewed EIP-7702 delegation support; multisig (Safe); ENS and SNS name resolution; ERC-7730 clear-signing metadata; approval review and revocation; bridging; staking; more chain families (Bitcoin, Sui, Tron) as new `:blockchain:*` modules; encrypted optional backup (needs its own threat model); home-screen price widget (never balances by default).

## 19. Official references

**Android**
- Architecture: https://developer.android.com/topic/architecture
- Keystore: https://developer.android.com/privacy-and-security/keystore
- Biometric auth: https://developer.android.com/identity/sign-in/biometric-auth
- Cryptography guidance: https://developer.android.com/privacy-and-security/cryptography
- security-crypto deprecation: https://developer.android.com/reference/androidx/security/crypto/package-summary
- Compose releases: https://developer.android.com/jetpack/androidx/releases/compose
- Navigation 3: https://developer.android.com/jetpack/androidx/releases/navigation3
- Room 3: https://developer.android.com/jetpack/androidx/releases/room3
- Target API requirement: https://developer.android.com/google/play/requirements/target-sdk
- Kotlin: https://kotlinlang.org/docs/home.html

**Google Play**
- Organization account requirement: https://support.google.com/googleplay/android-developer/answer/10788890
- Account types: https://support.google.com/googleplay/android-developer/answer/13634885

**Standards**
- BIP-32: https://github.com/bitcoin/bips/blob/master/bip-0032.mediawiki
- BIP-39: https://github.com/bitcoin/bips/blob/master/bip-0039.mediawiki
- BIP-44: https://github.com/bitcoin/bips/blob/master/bip-0044.mediawiki
- SLIP-0010: https://github.com/satoshilabs/slips/blob/master/slip-0010.md
- SLIP-0044: https://github.com/satoshilabs/slips/blob/master/slip-0044.md
- RFC 9106 (Argon2): https://www.rfc-editor.org/rfc/rfc9106

**Ethereum**
- JSON-RPC: https://ethereum.org/en/developers/docs/apis/json-rpc/
- EIPs: https://eips.ethereum.org — 55, 155, 191, 712, 1193, 1559, 681, 2930, 7702
- Token standards: ERC-20, ERC-721, ERC-1155 at https://eips.ethereum.org/erc

**Solana**
- Documentation: https://solana.com/docs
- Larger transactions / v1: https://solana.com/upgrades/larger-transaction-sizes
- Solana Mobile Kotlin: https://docs.solanamobile.com/get-started/kotlin/installation

**Libraries and services**
- Wallet Core: https://github.com/trustwallet/wallet-core
- sol4k: https://github.com/sol4k/sol4k
- web3-core: https://github.com/solana-mobile/web3-core
- secp256k1-kmp: https://github.com/ACINQ/secp256k1-kmp
- web3j: https://github.com/LFDT-web3j/web3j
- Reown Kotlin: https://github.com/reown-com/reown-kotlin
- Etherscan changelog: https://docs.etherscan.io/changelog/
- Blockscout API: https://docs.blockscout.com/devs/migrate-from-etherscan
- OWASP MASVS: https://mas.owasp.org/MASVS/

---

## Appendix A — Rules for the AI coding agent (Antigravity)

### A.1 Before any change
1. Read `ROADMAP.md`, `ARCHITECTURE.md`, `SECURITY.md`, `docs/TASKS.md`, and the latest report.
2. Inspect the existing code. State which task IDs you will do and which files you expect to touch.
3. Confirm the previous phase's acceptance criteria are met. If not, stop.

### A.2 While working
- Never implement the whole application, or more than one phase, in one run.
- You may run several tasks of the **current phase** back to back, writing a report after each. Stop at phase gates, UI approval gates, and human security checkpoints.
- Do not overwrite working code you have not understood. No unrelated refactors.
- Follow the module boundaries. No duplicate implementations: search first.
- No placeholder, stub, mock, or hardcoded result in a path reported as complete. Fakes live only in test or `dev` sources and are named `Fake…`.
- Never swallow errors. Every failure maps to a typed `AppError` and a visible or logged outcome.
- Do not invent APIs. Check the library's source or official docs for the pinned version. If unsure, write a spike and say so.
- Never write custom cryptography, change a derivation path, weaken `SigningPolicy`, disable a security test, or set `MAINNET_SIGNING=true` (only the developer does that, in Phase 15).
- Never add a dependency without stating purpose, license, maintenance status, and alternatives. Keep dependencies current but upgrade them in separate commits, never mixed with features.
- Never print or commit secrets, tokens, or real recovery phrases.

### A.3 Multi-agent mode
- One lead agent owns the plan and merges; at most five workers.
- Parallel work only on independent modules with agreed interfaces.
- `:core:security`, `:blockchain:signing`, decoders, and `SigningPolicy` are written by **one** agent at a time and reviewed by another, then by the developer.

### A.4 After each task
1. Build both flavors; run tests, lint, and boundary checks.
2. Run it on a device or emulator where behaviour is visible.
3. Write `docs/reports/P<phase>-T<n>.md`: done, files changed, test output, what was **not** verified, open problems.
4. Update `docs/TASKS.md` (Pending / In progress / Blocked / Done) and `CHANGELOG.md`.
5. Never say "complete" without evidence.

### A.5 Living documents

| File | Contains | Update when |
|---|---|---|
| `ROADMAP.md` | Plan and criteria | Developer-approved scope or design change only |
| `ARCHITECTURE.md` | Modules, data flow, dependencies, ADR index | Any structural or dependency change |
| `SECURITY.md` | Threat model, vault format, derivation, reporting contact, review status | Any security-relevant change |
| `CHANGELOG.md` | Keep a Changelog format with task IDs | Every task |
| `README.md` | Setup, flavors, token configuration, recovery facts | Setup changes |

If reality contradicts this roadmap, record it, propose the change, and wait for approval.

### A.6 Starting prompt for each session

```
Read ROADMAP.md, ARCHITECTURE.md, SECURITY.md and docs/TASKS.md.
Current phase: <N>. Work only on: <task IDs>.
Follow Appendix A. Show your plan and the files you will touch first.
Stop at any approval gate or security checkpoint.
```
