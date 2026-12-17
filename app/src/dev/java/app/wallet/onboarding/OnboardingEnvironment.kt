package app.wallet.onboarding

import app.wallet.blockchain.signing.RealMnemonicService
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.SecretPhrase
import app.wallet.domain.onboarding.VaultService
import app.wallet.domain.onboarding.WalletRepository
import app.wallet.feature.onboarding.OnboardingStateMachine

/**
 * Dev-only vault & repository fakes (`P3-T4`, `P4-T6`).
 * Mnemonic generation and validation use the real [RealMnemonicService] in `:blockchain:signing`
 * without persisting any secret to disk until Phase 5.
 */
class FakeVaultService : VaultService {
    override suspend fun createPasscodeVault(passcode: CharArray, phrase: SecretPhrase): AppResult<String> =
        AppResult.Success("fake-dev-wallet")

    override fun isBiometricAvailable(): Boolean = true

    override suspend fun enrollBiometrics(): AppResult<Boolean> = AppResult.Success(true)
}

class FakeWalletRepository : WalletRepository {
    private var verified: Boolean = false
    private var pendingWarning: Boolean = false

    override suspend fun hasWallet(): AppResult<Boolean> = AppResult.Success(true)

    override suspend fun setBackupVerified(walletId: String, verified: Boolean): AppResult<Unit> {
        this.verified = verified
        return AppResult.Success(Unit)
    }

    override suspend fun isBackupPendingWarning(): AppResult<Boolean> = AppResult.Success(pendingWarning)

    override suspend fun setBackupPendingWarning(pending: Boolean): AppResult<Unit> {
        pendingWarning = pending
        return AppResult.Success(Unit)
    }
}

object OnboardingEnvironment {
    const val isAvailable: Boolean = true
    const val isDevFlavor: Boolean = true

    fun createStateMachine(): OnboardingStateMachine = OnboardingStateMachine(
        mnemonicService = RealMnemonicService(),
        vaultService = FakeVaultService(),
        walletRepository = FakeWalletRepository(),
    )
}
