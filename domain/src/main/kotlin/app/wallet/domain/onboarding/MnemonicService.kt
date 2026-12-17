package app.wallet.domain.onboarding

import app.wallet.core.common.AppResult

/**
 * Domain port for mnemonic generation and validation (implemented in Phase 4 / dev fakes in Phase 3).
 */
interface MnemonicService {
    suspend fun generateMnemonic(wordCount: Int = 12): AppResult<SecretPhrase>
    suspend fun validateMnemonic(words: List<String>): AppResult<SecretPhrase>
    fun isValidWord(word: String): Boolean = Bip39Wordlist.isValidWord(word)
    fun suggestPrefix(prefix: String, limit: Int = 6): List<String> =
        Bip39Wordlist.suggestPrefix(prefix, limit)
}
