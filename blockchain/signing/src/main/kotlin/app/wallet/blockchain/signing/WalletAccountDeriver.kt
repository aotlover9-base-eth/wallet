package app.wallet.blockchain.signing

import app.wallet.blockchain.core.AccountBalanceChecker
import app.wallet.blockchain.core.ChainFamily
import app.wallet.blockchain.core.DerivationProfile
import app.wallet.blockchain.core.DerivedAccount
import app.wallet.core.common.AppResult

/**
 * Derives paired EVM + Solana accounts, allocates indices, detects duplicate wallets,
 * and performs gap-limit import discovery (`P4-T6`).
 */
object WalletAccountDeriver {

    fun deriveAccount(
        seed: ByteArray,
        accountIndex: Int,
        evmProfile: DerivationProfile = DerivationProfile.EVM_STANDARD,
        solanaProfile: DerivationProfile = DerivationProfile.SOLANA_STANDARD,
    ): DerivedAccount {
        require(evmProfile.family == ChainFamily.EVM) { "Expected EVM profile, got $evmProfile" }
        require(solanaProfile.family == ChainFamily.SOLANA) { "Expected Solana profile, got $solanaProfile" }

        val evmPath = evmProfile.pathFor(accountIndex)
        val solPath = solanaProfile.pathFor(accountIndex)

        val evmPub = HdKeyDerivation.deriveEvmPublicKeyUncompressed(seed, evmPath)
        val solPub = HdKeyDerivation.deriveSolanaPublicKey(seed, solPath)

        return DerivedAccount(
            accountIndex = accountIndex,
            evmAddress = AddressEncoder.eip55Address(evmPub),
            evmPath = evmPath,
            solanaAddress = AddressEncoder.base58Encode(solPub),
            solanaPath = solPath,
        )
    }

    fun nextAccountIndex(existingIndices: Set<Int>): Int =
        if (existingIndices.isEmpty()) 0 else (existingIndices.max() + 1)

    fun isDuplicateWallet(
        firstEvmAddress: String,
        existingFirstEvmAddresses: Set<String>,
    ): Boolean {
        val target = firstEvmAddress.trim().lowercase()
        return existingFirstEvmAddresses.any { it.trim().lowercase() == target }
    }

    /**
     * Discovers active accounts on import using a BIP-44 style gap limit (`gapLimit = 5`).
     * When offline, always returns account index `0` only.
     */
    fun discoverAccounts(
        seed: ByteArray,
        evmProfile: DerivationProfile = DerivationProfile.EVM_STANDARD,
        solanaProfile: DerivationProfile = DerivationProfile.SOLANA_STANDARD,
        balanceChecker: AccountBalanceChecker,
        gapLimit: Int = 5,
        isOffline: Boolean = false,
    ): List<DerivedAccount> {
        require(gapLimit > 0) { "gapLimit must be positive, got $gapLimit" }

        val indexZero = deriveAccount(seed, 0, evmProfile, solanaProfile)
        if (isOffline) return listOf(indexZero)

        val discovered = mutableListOf(indexZero)
        var consecutiveEmpty = 0
        var index = 1

        while (consecutiveEmpty < gapLimit) {
            val candidate = deriveAccount(seed, index, evmProfile, solanaProfile)
            when (val res = balanceChecker.hasActivity(candidate.evmAddress, candidate.solanaAddress)) {
                is AppResult.Success -> {
                    if (res.value) {
                        discovered += candidate
                        consecutiveEmpty = 0
                    } else {
                        consecutiveEmpty++
                    }
                }
                is AppResult.Failure -> {
                    // Stop scanning on network/RPC error while preserving index 0 + discovered accounts.
                    break
                }
            }
            index++
        }

        return discovered
    }
}
