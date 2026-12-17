package app.wallet.onboarding

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.Bip39Wordlist
import app.wallet.domain.onboarding.MnemonicService
import app.wallet.domain.onboarding.SecretPhrase
import app.wallet.domain.onboarding.VaultService
import app.wallet.domain.onboarding.WalletRepository
import app.wallet.feature.onboarding.OnboardingStateMachine

private val PUBLIC_TEST_WORDS_12 = listOf(
    "abandon", "abandon", "abandon", "abandon", "abandon", "abandon",
    "abandon", "abandon", "abandon", "abandon", "abandon", "about",
)

/**
 * Dev-only fake services (`P3-T4`). Uses only the public BIP-39 test phrase.
 * Never compiled into the `user` flavor.
 */
class FakeMnemonicService : MnemonicService {
    override suspend fun generateMnemonic(wordCount: Int): AppResult<SecretPhrase> {
        val words = if (wordCount == 24) {
            PUBLIC_TEST_WORDS_12 + PUBLIC_TEST_WORDS_12
        } else {
            PUBLIC_TEST_WORDS_12
        }
        return AppResult.Success(SecretPhrase(words))
    }

    override suspend fun validateMnemonic(words: List<String>): AppResult<SecretPhrase> {
        if (words.size !in setOf(12, 15, 18, 21, 24)) {
            return AppResult.Failure(AppError.Validation("Recovery phrase must be 12, 15, 18, 21, or 24 words."))
        }
        val unknown = words.firstOrNull { !Bip39Wordlist.isValidWord(it) }
        if (unknown != null) {
            return AppResult.Failure(AppError.Validation("Unknown BIP-39 word: $unknown"))
        }
        if (words.all { it == "abandon" }) {
            return AppResult.Failure(AppError.Validation("Invalid BIP-39 checksum (MOCK check)."))
        }
        return AppResult.Success(SecretPhrase(words))
    }
}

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
        mnemonicService = FakeMnemonicService(),
        vaultService = FakeVaultService(),
        walletRepository = FakeWalletRepository(),
    )
}
