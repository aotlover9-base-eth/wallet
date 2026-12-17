package app.wallet.blockchain.signing

import app.wallet.blockchain.core.SigningRequest
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult

/**
 * Compiled testnet allowlist (`ROADMAP.md` §10.6, §11.1).
 */
object TestnetAllowlist {
    val evmChainIds: Set<Long> = setOf(
        11155111L, // Ethereum Sepolia
        84532L,    // Base Sepolia
        11155420L, // Optimism Sepolia
        421614L,   // Arbitrum Sepolia
        80002L,    // Polygon Amoy
        97L,       // BNB Smart Chain Testnet
        43113L,    // Avalanche Fuji
        59141L,    // Linea Sepolia
        300L,      // zkSync Era Sepolia
        534351L,   // Scroll Sepolia
        5003L,     // Mantle Sepolia
    )

    const val SOLANA_DEVNET_GENESIS = "EtWTRABZaYq6iMfeYKouRu166VU2xqa1wcaWoxPkrZBG"
    const val SOLANA_TESTNET_GENESIS = "4uhcVJyU9pJkvQyS88uRDiswHXSCkY3zQawwpjk2NsNY"

    val solanaGenesisHashes: Set<String> = setOf(
        SOLANA_DEVNET_GENESIS,
        SOLANA_TESTNET_GENESIS,
    )
}

object SolanaMessageSniffer {
    private val OFFCHAIN_PREFIX = byteArrayOf(0xFF.toByte()) + "solana offchain".toByteArray(Charsets.US_ASCII)

    /**
     * Returns true if [bytes] looks like a Solana v0 (`0x80`), v1 (`0x81`), or legacy transaction message.
     * Off-chain signing must refuse any bytes that parse as a transaction message (`ROADMAP.md` §10.6).
     */
    fun looksLikeTransactionMessage(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        if (bytes.size >= OFFCHAIN_PREFIX.size &&
            bytes.copyOfRange(0, OFFCHAIN_PREFIX.size).contentEquals(OFFCHAIN_PREFIX)
        ) {
            return false
        }

        val first = bytes[0].toInt() and 0xFF
        // Versioned v0 (0x80) or v1 (0x81) transaction message
        if (first == 0x80 || first == 0x81) {
            return true
        }

        // Legacy transaction message header check:
        // [numRequiredSignatures (1..64), numReadonlySigned (<= req), numReadonlyUnsigned, keyCount (1..64), keys..., recentBlockhash(32)]
        if (bytes.size >= 36 && first in 1..64) {
            val roSigned = bytes[1].toInt() and 0xFF
            val keyCount = bytes[3].toInt() and 0xFF
            if (roSigned <= first && keyCount in first..64) {
                val minExpectedSize = 4 + keyCount * 32 + 32
                if (bytes.size >= minExpectedSize) {
                    return true
                }
            }
        }

        return false
    }
}

/**
 * Enforces `ROADMAP.md` §10.6 inside the signing path so no UI or caller can bypass it.
 */
class SigningPolicy(
    private val mainnetSigningEnabled: Boolean = false,
) {

    fun evaluate(request: SigningRequest): AppResult<Unit> = when (request) {
        is SigningRequest.EvmTransaction -> checkEvm(
            chainId = request.chainId,
            isUserAddedChain = request.isUserAddedChain,
            missingChainMessage = "Pre-EIP-155 EVM transactions without chainId are refused.",
        )

        is SigningRequest.EvmTypedData -> checkEvm(
            chainId = request.domainChainId,
            isUserAddedChain = request.isUserAddedChain,
            missingChainMessage = "EIP-712 typed data without domain.chainId is refused.",
        )

        is SigningRequest.EvmPersonalSign -> checkEvm(
            chainId = request.chainId,
            isUserAddedChain = request.isUserAddedChain,
            missingChainMessage = "EVM personal_sign requires an explicit chainId.",
        )

        is SigningRequest.SolanaTransaction -> checkSolanaCluster(
            genesisHash = request.genesisHash,
            clusterVerified = request.clusterVerified,
            isUserAddedChain = request.isUserAddedChain,
        )

        is SigningRequest.SolanaOffChainMessage -> {
            val clusterCheck = checkSolanaCluster(
                genesisHash = request.genesisHash,
                clusterVerified = request.clusterVerified,
                isUserAddedChain = request.isUserAddedChain,
            )
            if (clusterCheck is AppResult.Failure) {
                clusterCheck
            } else if (SolanaMessageSniffer.looksLikeTransactionMessage(request.messageBytes)) {
                AppResult.Failure(
                    AppError.Policy(
                        message = "Refused off-chain signing: payload parses as a Solana transaction message.",
                        rule = "SOLANA_OFFCHAIN_TX_PAYLOAD",
                    ),
                )
            } else {
                AppResult.Success(Unit)
            }
        }
    }

    private fun checkEvm(
        chainId: Long?,
        isUserAddedChain: Boolean,
        missingChainMessage: String,
    ): AppResult<Unit> {
        if (chainId == null) {
            return AppResult.Failure(
                AppError.Policy(message = missingChainMessage, rule = "EVM_CHAIN_ID_REQUIRED"),
            )
        }
        if (!mainnetSigningEnabled) {
            if (isUserAddedChain) {
                return AppResult.Failure(
                    AppError.Policy(
                        message = "User-added chains are treated as real-value and blocked while MAINNET_SIGNING=false.",
                        rule = "USER_ADDED_CHAIN_BLOCKED",
                    ),
                )
            }
            if (chainId !in TestnetAllowlist.evmChainIds) {
                return AppResult.Failure(
                    AppError.Policy(
                        message = "EVM chainId $chainId is not in the compiled testnet allowlist.",
                        rule = "MAINNET_SIGNING_DISABLED",
                    ),
                )
            }
        }
        return AppResult.Success(Unit)
    }

    private fun checkSolanaCluster(
        genesisHash: String,
        clusterVerified: Boolean,
        isUserAddedChain: Boolean,
    ): AppResult<Unit> {
        if (!clusterVerified) {
            return AppResult.Failure(
                AppError.Policy(
                    message = "Solana blockhash/nonce cluster membership could not be verified.",
                    rule = "SOLANA_CLUSTER_UNVERIFIED",
                ),
            )
        }
        if (!mainnetSigningEnabled) {
            if (isUserAddedChain) {
                return AppResult.Failure(
                    AppError.Policy(
                        message = "User-added Solana clusters are treated as real-value and blocked while MAINNET_SIGNING=false.",
                        rule = "USER_ADDED_CHAIN_BLOCKED",
                    ),
                )
            }
            if (genesisHash !in TestnetAllowlist.solanaGenesisHashes) {
                return AppResult.Failure(
                    AppError.Policy(
                        message = "Solana genesis hash '$genesisHash' is not devnet or testnet.",
                        rule = "MAINNET_SIGNING_DISABLED",
                    ),
                )
            }
        }
        return AppResult.Success(Unit)
    }
}
