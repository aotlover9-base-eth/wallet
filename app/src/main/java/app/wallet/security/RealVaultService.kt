package app.wallet.security

import android.content.Context
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.core.security.AndroidKeystoreWrapper
import app.wallet.core.security.VaultManager
import app.wallet.domain.onboarding.SecretPhrase
import app.wallet.domain.onboarding.VaultService

/**
 * Bridges `:domain` [VaultService] to `:core:security` [VaultManager] (`P5-T1`–`P5-T8`).
 */
class RealVaultService(
    private val vaultManager: VaultManager,
) : VaultService {

    override suspend fun createPasscodeVault(
        passcode: CharArray,
        phrase: SecretPhrase,
    ): AppResult<String> {
        val words = (0 until phrase.wordCount).map { phrase.wordAt(it) }
        val joinedBytes = words.joinToString(separator = " ").toByteArray(Charsets.UTF_8)
        return try {
            when (val res = vaultManager.createVault(PRIMARY_WALLET_ID, passcode, joinedBytes)) {
                is AppResult.Success -> AppResult.Success(PRIMARY_WALLET_ID)
                is AppResult.Failure -> res
            }
        } finally {
            joinedBytes.fill(0)
        }
    }

    override fun isBiometricAvailable(): Boolean = false

    override suspend fun enrollBiometrics(): AppResult<Boolean> = AppResult.Success(false)

    fun verifyPasscode(passcode: CharArray): AppResult<Unit> =
        vaultManager.withUnlockedSecret(PRIMARY_WALLET_ID, passcode) { Unit }

    fun revealPhrase(passcode: CharArray): AppResult<SecretPhrase> =
        vaultManager.withUnlockedSecret(PRIMARY_WALLET_ID, passcode) { bytes ->
            val words = String(bytes, Charsets.UTF_8).split(" ").filter { it.isNotEmpty() }
            SecretPhrase(words)
        }

    fun changePasscode(oldPasscode: CharArray, newPasscode: CharArray): AppResult<Unit> =
        vaultManager.changePasscode(PRIMARY_WALLET_ID, oldPasscode, newPasscode)

    fun removePrimaryWallet() {
        vaultManager.removeWallet(PRIMARY_WALLET_ID)
    }

    fun hasVault(): Boolean = vaultManager.vaultExists(PRIMARY_WALLET_ID)

    companion object {
        const val PRIMARY_WALLET_ID = "wallet-primary"

        fun create(context: Context): RealVaultService {
            val manager = VaultManager(
                vaultDir = VaultManager.defaultVaultDir(context),
                keystoreWrapper = AndroidKeystoreWrapper(),
            )
            return RealVaultService(manager)
        }
    }
}
