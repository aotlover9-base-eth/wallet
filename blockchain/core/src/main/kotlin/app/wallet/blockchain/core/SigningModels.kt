package app.wallet.blockchain.core

import app.wallet.core.common.AppResult

sealed interface SigningRequest {
    val accountIndex: Int
    val profile: DerivationProfile
    val isUserAddedChain: Boolean

    data class EvmTransaction(
        val chainId: Long?,
        override val isUserAddedChain: Boolean = false,
        val unsignedPayload: ByteArray,
        override val accountIndex: Int = 0,
        override val profile: DerivationProfile = DerivationProfile.EVM_STANDARD,
    ) : SigningRequest

    data class EvmTypedData(
        val domainChainId: Long?,
        override val isUserAddedChain: Boolean = false,
        val messageHash32: ByteArray,
        override val accountIndex: Int = 0,
        override val profile: DerivationProfile = DerivationProfile.EVM_STANDARD,
    ) : SigningRequest

    data class EvmPersonalSign(
        val chainId: Long?,
        override val isUserAddedChain: Boolean = false,
        val message: ByteArray,
        override val accountIndex: Int = 0,
        override val profile: DerivationProfile = DerivationProfile.EVM_STANDARD,
    ) : SigningRequest

    data class SolanaTransaction(
        val genesisHash: String,
        val clusterVerified: Boolean,
        override val isUserAddedChain: Boolean = false,
        val messageBytes: ByteArray,
        override val accountIndex: Int = 0,
        override val profile: DerivationProfile = DerivationProfile.SOLANA_STANDARD,
    ) : SigningRequest

    data class SolanaOffChainMessage(
        val genesisHash: String,
        val clusterVerified: Boolean,
        override val isUserAddedChain: Boolean = false,
        val messageBytes: ByteArray,
        override val accountIndex: Int = 0,
        override val profile: DerivationProfile = DerivationProfile.SOLANA_STANDARD,
    ) : SigningRequest
}

class SignedPayload(
    val signature: ByteArray,
    val publicAddress: String,
)

/**
 * Port for transaction and message signing (`ROADMAP.md` §7.2, §10.6).
 */
interface SigningEngine {
    fun engineName(): String
    fun sign(request: SigningRequest, seed: ByteArray): AppResult<SignedPayload>
}
