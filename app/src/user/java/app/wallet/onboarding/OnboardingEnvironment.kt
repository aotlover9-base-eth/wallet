package app.wallet.onboarding

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.MnemonicService
import app.wallet.domain.onboarding.SecretPhrase
import app.wallet.domain.onboarding.VaultService
import app.wallet.domain.onboarding.WalletRepository
import app.wallet.feature.onboarding.OnboardingStateMachine

private val NOT_IMPLEMENTED_ERROR = AppError.Policy(
    message = "Wallet creation and vault storage arrive in Phase 4/5.",
    rule = "PHASE_4_5_PENDING",
)

private class UnwiredMnemonicService : MnemonicService {
    override suspend fun generateMnemonic(wordCount: Int): AppResult<SecretPhrase> =
        AppResult.Failure(NOT_IMPLEMENTED_ERROR)

    override suspend fun validateMnemonic(words: List<String>): AppResult<SecretPhrase> =
        AppResult.Failure(NOT_IMPLEMENTED_ERROR)
}

private class UnwiredVaultService : VaultService {
    override suspend fun createPasscodeVault(passcode: CharArray, phrase: SecretPhrase): AppResult<String> =
        AppResult.Failure(NOT_IMPLEMENTED_ERROR)

    override fun isBiometricAvailable(): Boolean = false

    override suspend fun enrollBiometrics(): AppResult<Boolean> =
        AppResult.Failure(NOT_IMPLEMENTED_ERROR)
}

private class UnwiredWalletRepository : WalletRepository {
    override suspend fun hasWallet(): AppResult<Boolean> = AppResult.Success(false)
    override suspend fun setBackupVerified(walletId: String, verified: Boolean): AppResult<Unit> =
        AppResult.Failure(NOT_IMPLEMENTED_ERROR)
    override suspend fun isBackupPendingWarning(): AppResult<Boolean> = AppResult.Success(false)
    override suspend fun setBackupPendingWarning(pending: Boolean): AppResult<Unit> =
        AppResult.Failure(NOT_IMPLEMENTED_ERROR)
}

/**
 * User-flavor environment: never generates fake seeds or fake wallets.
 */
object OnboardingEnvironment {
    const val isAvailable: Boolean = false
    const val isDevFlavor: Boolean = false

    fun createStateMachine(): OnboardingStateMachine = OnboardingStateMachine(
        mnemonicService = UnwiredMnemonicService(),
        vaultService = UnwiredVaultService(),
        walletRepository = UnwiredWalletRepository(),
    )
}
