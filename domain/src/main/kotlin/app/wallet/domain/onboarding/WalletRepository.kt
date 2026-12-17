package app.wallet.domain.onboarding

import app.wallet.core.common.AppResult

/**
 * Domain port for wallet metadata and backup warning state.
 */
interface WalletRepository {
    suspend fun hasWallet(): AppResult<Boolean>
    suspend fun setBackupVerified(walletId: String, verified: Boolean): AppResult<Unit>
    suspend fun isBackupPendingWarning(): AppResult<Boolean>
    suspend fun setBackupPendingWarning(pending: Boolean): AppResult<Unit>
}
