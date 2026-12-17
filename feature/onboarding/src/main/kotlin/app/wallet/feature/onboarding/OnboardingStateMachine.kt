package app.wallet.feature.onboarding

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.MnemonicService
import app.wallet.domain.onboarding.SecretPhrase
import app.wallet.domain.onboarding.VaultService
import app.wallet.domain.onboarding.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class OnboardingStep {
    WELCOME,
    CREATE,
    IMPORT,
    PASSCODE,
    BIOMETRIC,
    BACKUP,
    VERIFY,
    DONE,
}

enum class OnboardingOrigin {
    CREATE,
    IMPORT,
}

/**
 * Immutable UI state for onboarding.
 * Never holds recovery words or passcode material (ROADMAP.md §10.5).
 */
data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.WELCOME,
    val origin: OnboardingOrigin? = null,
    val wordCount: Int = 12,
    val revealedIndices: Set<Int> = emptySet(),
    val verifyPositions: List<Int> = emptyList(),
    val biometricAvailable: Boolean = false,
    val biometricEnabled: Boolean = false,
    val backupPendingWarning: Boolean = false,
    val isBusy: Boolean = false,
    val error: AppError? = null,
)

class OnboardingStateMachine(
    private val mnemonicService: MnemonicService,
    private val vaultService: VaultService,
    private val walletRepository: WalletRepository,
    private val selectVerifyPositions: (wordCount: Int, count: Int) -> List<Int> = ::defaultVerifyPositionSelector,
) {
    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    // Ephemeral in-memory secret buffer; never persisted or placed in StateFlow.
    private var secretPhrase: SecretPhrase? = null
    private var walletId: String? = null

    fun selectCreate() {
        clearSecrets()
        _state.update {
            it.copy(
                step = OnboardingStep.CREATE,
                origin = OnboardingOrigin.CREATE,
                revealedIndices = emptySet(),
                error = null,
            )
        }
    }

    fun selectImport() {
        clearSecrets()
        _state.update {
            it.copy(
                step = OnboardingStep.IMPORT,
                origin = OnboardingOrigin.IMPORT,
                revealedIndices = emptySet(),
                error = null,
            )
        }
    }

    fun setWordCount(count: Int) {
        if (count != 12 && count != 24) return
        _state.update { it.copy(wordCount = count, error = null) }
    }

    suspend fun confirmCreateAndContinue() {
        val count = _state.value.wordCount
        _state.update { it.copy(isBusy = true, error = null) }
        when (val res = mnemonicService.generateMnemonic(count)) {
            is AppResult.Success -> {
                secretPhrase?.wipe()
                secretPhrase = res.value
                _state.update {
                    it.copy(
                        step = OnboardingStep.PASSCODE,
                        origin = OnboardingOrigin.CREATE,
                        isBusy = false,
                        error = null,
                    )
                }
            }
            is AppResult.Failure -> {
                _state.update { it.copy(isBusy = false, error = res.error) }
            }
        }
    }

    suspend fun submitImport(words: List<String>) {
        _state.update { it.copy(isBusy = true, error = null) }
        when (val res = mnemonicService.validateMnemonic(words)) {
            is AppResult.Success -> {
                secretPhrase?.wipe()
                secretPhrase = res.value
                _state.update {
                    it.copy(
                        step = OnboardingStep.PASSCODE,
                        origin = OnboardingOrigin.IMPORT,
                        wordCount = res.value.wordCount,
                        isBusy = false,
                        error = null,
                    )
                }
            }
            is AppResult.Failure -> {
                _state.update { it.copy(isBusy = false, error = res.error) }
            }
        }
    }

    suspend fun submitPasscode(passcode: CharArray, confirm: CharArray) {
        val phrase = secretPhrase
        if (phrase == null) {
            passcode.fill('\u0000')
            confirm.fill('\u0000')
            _state.update {
                it.copy(error = AppError.Validation("Session expired. Start onboarding again."))
            }
            return
        }

        if (passcode.size < 6) {
            passcode.fill('\u0000')
            confirm.fill('\u0000')
            _state.update {
                it.copy(error = AppError.Validation("Passcode must be at least 6 characters.", field = "passcode"))
            }
            return
        }

        if (!passcode.contentEquals(confirm)) {
            passcode.fill('\u0000')
            confirm.fill('\u0000')
            _state.update {
                it.copy(error = AppError.Validation("Passcodes do not match.", field = "confirm"))
            }
            return
        }

        confirm.fill('\u0000')
        _state.update { it.copy(isBusy = true, error = null) }

        val vaultResult = try {
            vaultService.createPasscodeVault(passcode, phrase)
        } finally {
            passcode.fill('\u0000')
        }

        when (vaultResult) {
            is AppResult.Success -> {
                walletId = vaultResult.value
                val bioAvailable = vaultService.isBiometricAvailable()
                _state.update {
                    it.copy(
                        step = if (bioAvailable) OnboardingStep.BIOMETRIC else postBiometricStep(it.origin),
                        biometricAvailable = bioAvailable,
                        isBusy = false,
                        error = null,
                    )
                }
                if (!bioAvailable && _state.value.step == OnboardingStep.DONE) {
                    finalizeImportDone()
                }
            }
            is AppResult.Failure -> {
                _state.update { it.copy(isBusy = false, error = vaultResult.error) }
            }
        }
    }

    suspend fun enrollBiometrics() {
        _state.update { it.copy(isBusy = true, error = null) }
        when (val res = vaultService.enrollBiometrics()) {
            is AppResult.Success -> {
                val next = postBiometricStep(_state.value.origin)
                _state.update {
                    it.copy(
                        step = next,
                        biometricEnabled = res.value,
                        isBusy = false,
                        error = null,
                    )
                }
                if (next == OnboardingStep.DONE) {
                    finalizeImportDone()
                }
            }
            is AppResult.Failure -> {
                _state.update { it.copy(isBusy = false, error = res.error) }
            }
        }
    }

    suspend fun skipBiometrics() {
        val next = postBiometricStep(_state.value.origin)
        _state.update {
            it.copy(
                step = next,
                biometricEnabled = false,
                error = null,
            )
        }
        if (next == OnboardingStep.DONE) {
            finalizeImportDone()
        }
    }

    fun toggleRevealWord(index: Int) {
        if (_state.value.step != OnboardingStep.BACKUP) return
        _state.update { current ->
            val updated = if (index in current.revealedIndices) {
                current.revealedIndices - index
            } else {
                current.revealedIndices + index
            }
            current.copy(revealedIndices = updated)
        }
    }

    fun revealedWordOrNull(index: Int): String? {
        val current = _state.value
        if (current.step != OnboardingStep.BACKUP || index !in current.revealedIndices) return null
        val phrase = secretPhrase ?: return null
        return if (index in 0 until phrase.wordCount) phrase.wordAt(index) else null
    }

    fun proceedToVerify() {
        val phrase = secretPhrase ?: return
        val count = if (phrase.wordCount >= 24) 4 else 3
        val positions = selectVerifyPositions(phrase.wordCount, count)
        _state.update {
            it.copy(
                step = OnboardingStep.VERIFY,
                revealedIndices = emptySet(),
                verifyPositions = positions,
                error = null,
            )
        }
    }

    suspend fun submitVerify(answers: Map<Int, String>) {
        val phrase = secretPhrase ?: return
        val positions = _state.value.verifyPositions
        val allMatch = positions.isNotEmpty() && positions.all { pos ->
            phrase.matchesWord(pos, answers[pos].orEmpty())
        }

        if (!allMatch) {
            _state.update {
                it.copy(
                    error = AppError.Validation(
                        message = "One or more words do not match your recovery phrase. Try again.",
                        field = "verify",
                    ),
                )
            }
            return
        }

        _state.update { it.copy(isBusy = true, error = null) }
        val id = walletId ?: "wallet-local"
        walletRepository.setBackupVerified(id, true)
        walletRepository.setBackupPendingWarning(false)
        clearSecrets()
        _state.update {
            it.copy(
                step = OnboardingStep.DONE,
                backupPendingWarning = false,
                verifyPositions = emptyList(),
                isBusy = false,
                error = null,
            )
        }
    }

    suspend fun skipBackup() {
        val id = walletId ?: "wallet-local"
        walletRepository.setBackupVerified(id, false)
        walletRepository.setBackupPendingWarning(true)
        clearSecrets()
        _state.update {
            it.copy(
                step = OnboardingStep.DONE,
                backupPendingWarning = true,
                revealedIndices = emptySet(),
                verifyPositions = emptyList(),
                error = null,
            )
        }
    }

    fun onBack(): Boolean {
        val current = _state.value
        val previous = when (current.step) {
            OnboardingStep.WELCOME, OnboardingStep.DONE -> return false
            OnboardingStep.CREATE, OnboardingStep.IMPORT -> {
                clearSecrets()
                OnboardingStep.WELCOME
            }
            OnboardingStep.PASSCODE -> {
                if (current.origin == OnboardingOrigin.IMPORT) OnboardingStep.IMPORT else OnboardingStep.CREATE
            }
            OnboardingStep.BIOMETRIC -> OnboardingStep.PASSCODE
            OnboardingStep.BACKUP -> if (current.biometricAvailable) OnboardingStep.BIOMETRIC else OnboardingStep.PASSCODE
            OnboardingStep.VERIFY -> OnboardingStep.BACKUP
        }
        _state.update {
            it.copy(
                step = previous,
                revealedIndices = emptySet(),
                error = null,
            )
        }
        return true
    }

    fun clearSecrets() {
        secretPhrase?.wipe()
        secretPhrase = null
    }

    private suspend fun finalizeImportDone() {
        val id = walletId ?: "wallet-local"
        walletRepository.setBackupVerified(id, true)
        walletRepository.setBackupPendingWarning(false)
        clearSecrets()
    }

    private fun postBiometricStep(origin: OnboardingOrigin?): OnboardingStep =
        if (origin == OnboardingOrigin.IMPORT) OnboardingStep.DONE else OnboardingStep.BACKUP
}

fun defaultVerifyPositionSelector(wordCount: Int, count: Int): List<Int> {
    if (wordCount <= 0 || count <= 0) return emptyList()
    return (0 until wordCount).shuffled().take(count).sorted()
}
