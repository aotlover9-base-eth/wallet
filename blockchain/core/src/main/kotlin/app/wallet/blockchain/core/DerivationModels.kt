package app.wallet.blockchain.core

import app.wallet.core.common.AppResult

enum class ChainFamily {
    EVM,
    SOLANA,
}

/**
 * Explicit derivation profiles from ROADMAP.md §10.4.
 * Paths are always passed explicitly; library defaults are never relied upon.
 */
enum class DerivationProfile(
    val family: ChainFamily,
    val template: String,
) {
    EVM_STANDARD(ChainFamily.EVM, "m/44'/60'/0'/0/{index}"),
    EVM_LEDGER_LIVE(ChainFamily.EVM, "m/44'/60'/{index}'/0/0"),
    SOLANA_STANDARD(ChainFamily.SOLANA, "m/44'/501'/{index}'/0'"),
    SOLANA_CHANGE_LESS(ChainFamily.SOLANA, "m/44'/501'/{index}'"),
    SOLANA_LEGACY(ChainFamily.SOLANA, "m/44'/501'"),
    ;

    fun pathFor(accountIndex: Int): String {
        require(accountIndex >= 0) { "Account index must be non-negative, got $accountIndex" }
        return template.replace("{index}", accountIndex.toString())
    }
}

/**
 * Public account derivation result (contains zero secret key material).
 */
data class DerivedAccount(
    val accountIndex: Int,
    val evmAddress: String,
    val evmPath: String,
    val solanaAddress: String,
    val solanaPath: String,
)

/**
 * Port used by account discovery (`P4-T6`) to check whether an account has prior activity/balance.
 */
fun interface AccountBalanceChecker {
    fun hasActivity(evmAddress: String, solanaAddress: String): AppResult<Boolean>
}

/**
 * Port for transaction signing (implemented in Phase 5/6/7; no signing in Phase 4).
 */
interface SigningEngine {
    fun engineName(): String
}
