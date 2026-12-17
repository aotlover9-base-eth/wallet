package app.wallet.feature.onboarding

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.Bip39Wordlist
import app.wallet.domain.onboarding.MnemonicService
import app.wallet.domain.onboarding.SecretPhrase
import app.wallet.domain.onboarding.VaultService
import app.wallet.domain.onboarding.WalletRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingStateMachineTest {

    private val testWords12 = listOf(
        "abandon", "abandon", "abandon", "abandon", "abandon", "abandon",
        "abandon", "abandon", "abandon", "abandon", "abandon", "about",
    )

    private inner class TestMnemonicService : MnemonicService {
        override suspend fun generateMnemonic(wordCount: Int): AppResult<SecretPhrase> {
            return if (wordCount == 12) {
                AppResult.Success(SecretPhrase(testWords12))
            } else {
                AppResult.Success(SecretPhrase(testWords12 + testWords12))
            }
        }

        override suspend fun validateMnemonic(words: List<String>): AppResult<SecretPhrase> {
            if (words.size !in setOf(12, 15, 18, 21, 24)) {
                return AppResult.Failure(AppError.Validation("Invalid phrase length: ${words.size}"))
            }
            val unknown = words.firstOrNull { !Bip39Wordlist.isValidWord(it) }
            if (unknown != null) {
                return AppResult.Failure(AppError.Validation("Unknown BIP-39 word: $unknown"))
            }
            if (words == testWords12.dropLast(1) + "abandon") {
                return AppResult.Failure(AppError.Validation("Invalid BIP-39 checksum"))
            }
            return AppResult.Success(SecretPhrase(words))
        }
    }

    private class TestVaultService(private val bioAvailable: Boolean = true) : VaultService {
        override suspend fun createPasscodeVault(passcode: CharArray, phrase: SecretPhrase): AppResult<String> =
            AppResult.Success("wallet-test-1")

        override fun isBiometricAvailable(): Boolean = bioAvailable

        override suspend fun enrollBiometrics(): AppResult<Boolean> = AppResult.Success(true)
    }

    private class TestWalletRepository : WalletRepository {
        var verified: Boolean = false
        var pendingWarning: Boolean = false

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

    private fun newMachine(
        bioAvailable: Boolean = true,
        repo: TestWalletRepository = TestWalletRepository(),
    ) = OnboardingStateMachine(
        mnemonicService = TestMnemonicService(),
        vaultService = TestVaultService(bioAvailable),
        walletRepository = repo,
        selectVerifyPositions = { _, count -> (0 until count).toList() },
    )

    @Test
    fun createFlow_completesHappyPathWithTapToRevealAndVerify() = runBlocking {
        val repo = TestWalletRepository()
        val machine = newMachine(bioAvailable = true, repo = repo)

        assertEquals(OnboardingStep.WELCOME, machine.state.value.step)
        machine.selectCreate()
        assertEquals(OnboardingStep.CREATE, machine.state.value.step)

        machine.confirmCreateAndContinue()
        assertEquals(OnboardingStep.PASSCODE, machine.state.value.step)

        machine.submitPasscode("123456".toCharArray(), "123456".toCharArray())
        assertEquals(OnboardingStep.BIOMETRIC, machine.state.value.step)

        machine.enrollBiometrics()
        assertEquals(OnboardingStep.BACKUP, machine.state.value.step)
        assertNull(machine.revealedWordOrNull(0))

        machine.toggleRevealWord(0)
        assertEquals("abandon", machine.revealedWordOrNull(0))

        machine.proceedToVerify()
        assertEquals(OnboardingStep.VERIFY, machine.state.value.step)
        assertEquals(listOf(0, 1, 2), machine.state.value.verifyPositions)
        assertNull(machine.revealedWordOrNull(0))

        machine.submitVerify(mapOf(0 to "abandon", 1 to "abandon", 2 to "abandon"))
        assertEquals(OnboardingStep.DONE, machine.state.value.step)
        assertTrue(repo.verified)
        assertFalse(repo.pendingWarning)
    }

    @Test
    fun verify_wrongWordStaysOnVerifyWithoutRevealing() = runBlocking {
        val machine = newMachine(bioAvailable = false)
        machine.selectCreate()
        machine.confirmCreateAndContinue()
        machine.submitPasscode("123456".toCharArray(), "123456".toCharArray())
        assertEquals(OnboardingStep.BACKUP, machine.state.value.step)

        machine.proceedToVerify()
        machine.submitVerify(mapOf(0 to "zoo", 1 to "abandon", 2 to "abandon"))

        assertEquals(OnboardingStep.VERIFY, machine.state.value.step)
        assertTrue(machine.state.value.error is AppError.Validation)
        assertNull(machine.revealedWordOrNull(0))
    }

    @Test
    fun skipBackup_setsPersistentWarningFlagAndCompletes() = runBlocking {
        val repo = TestWalletRepository()
        val machine = newMachine(bioAvailable = false, repo = repo)
        machine.selectCreate()
        machine.confirmCreateAndContinue()
        machine.submitPasscode("123456".toCharArray(), "123456".toCharArray())

        machine.skipBackup()

        assertEquals(OnboardingStep.DONE, machine.state.value.step)
        assertTrue(machine.state.value.backupPendingWarning)
        assertTrue(repo.pendingWarning)
        assertFalse(repo.verified)
    }

    @Test
    fun import_rejectsInvalidLengthUnknownWordAndBadChecksum() = runBlocking {
        val machine = newMachine()
        machine.selectImport()

        machine.submitImport(listOf("abandon", "about"))
        assertEquals(OnboardingStep.IMPORT, machine.state.value.step)
        assertNotNull(machine.state.value.error)

        machine.submitImport(List(12) { "notaword" })
        assertEquals(OnboardingStep.IMPORT, machine.state.value.step)
        assertTrue(machine.state.value.error?.message?.contains("Unknown") == true)

        machine.submitImport(testWords12.dropLast(1) + "abandon")
        assertEquals(OnboardingStep.IMPORT, machine.state.value.step)
        assertTrue(machine.state.value.error?.message?.contains("checksum") == true)

        machine.submitImport(testWords12)
        assertEquals(OnboardingStep.PASSCODE, machine.state.value.step)
    }

    @Test
    fun backNavigation_stepsBackwardCleanly() = runBlocking {
        val machine = newMachine(bioAvailable = true)
        machine.selectCreate()
        machine.confirmCreateAndContinue()
        machine.submitPasscode("123456".toCharArray(), "123456".toCharArray())
        machine.enrollBiometrics()
        machine.proceedToVerify()

        assertTrue(machine.onBack())
        assertEquals(OnboardingStep.BACKUP, machine.state.value.step)
        assertTrue(machine.onBack())
        assertEquals(OnboardingStep.BIOMETRIC, machine.state.value.step)
        assertTrue(machine.onBack())
        assertEquals(OnboardingStep.PASSCODE, machine.state.value.step)
        assertTrue(machine.onBack())
        assertEquals(OnboardingStep.CREATE, machine.state.value.step)
        assertTrue(machine.onBack())
        assertEquals(OnboardingStep.WELCOME, machine.state.value.step)
        assertFalse(machine.onBack())
    }
}
