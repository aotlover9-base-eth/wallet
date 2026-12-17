package app.wallet.blockchain.signing

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.MnemonicService
import app.wallet.domain.onboarding.SecretPhrase

/**
 * Real BIP-39 implementation of [MnemonicService] backed by [Bip39Codec].
 */
class RealMnemonicService : MnemonicService {

    override suspend fun generateMnemonic(wordCount: Int): AppResult<SecretPhrase> {
        val bits = when (wordCount) {
            12 -> 128
            24 -> 256
            else -> return AppResult.Failure(
                AppError.Validation("Unsupported word count: $wordCount. Use 12 or 24."),
            )
        }
        val entropy = Bip39Codec.generateEntropy(bits = bits)
        return try {
            Bip39Codec.entropyToMnemonic(entropy)
        } finally {
            entropy.fill(0)
        }
    }

    override suspend fun validateMnemonic(words: List<String>): AppResult<SecretPhrase> {
        val entropyResult = Bip39Codec.mnemonicToEntropy(words)
        return when (entropyResult) {
            is AppResult.Success -> {
                entropyResult.value.fill(0)
                AppResult.Success(SecretPhrase(words.map { it.trim().lowercase() }))
            }
            is AppResult.Failure -> entropyResult
        }
    }
}
