package app.wallet.domain.onboarding

import app.wallet.core.common.AppResult

/**
 * Domain port for encrypted vault creation and biometric slot enrollment (implemented in Phase 5).
 */
interface VaultService {
    suspend fun createPasscodeVault(passcode: CharArray, phrase: SecretPhrase): AppResult<String>
    fun isBiometricAvailable(): Boolean
    suspend fun enrollBiometrics(): AppResult<Boolean>
}
