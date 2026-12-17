package app.wallet.core.security

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class VaultManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val markerSecret = "MARKER_ENTROPY_ABANDON_ABOUT_0123456789".toByteArray(Charsets.UTF_8)

    @Test
    fun createAndUnlock_succeedsAndContainsNoPlaintextSecretInFileBytes() {
        val dir = tempFolder.newFolder("vault1")
        val manager = VaultManager(dir, FakeKeystoreWrapper(), Argon2Params.TEST_FAST)

        val createRes = manager.createVault("w1", "123456".toCharArray(), markerSecret.copyOf())
        assertTrue(createRes.isSuccess)

        val rawFileBytes = manager.vaultFile("w1").readBytes()
        val asText = String(rawFileBytes, Charsets.UTF_8)
        assertFalse(asText.contains("MARKER_ENTROPY"))

        var decryptedCopy: ByteArray? = null
        val unlockRes = manager.withUnlockedSecret("w1", "123456".toCharArray()) { secret ->
            decryptedCopy = secret.copyOf()
        }
        assertTrue(unlockRes.isSuccess)
        assertArrayEquals(markerSecret, decryptedCopy)
    }

    @Test
    fun tamperedCiphertext_isRejected() {
        val dir = tempFolder.newFolder("vault2")
        val manager = VaultManager(dir, FakeKeystoreWrapper(), Argon2Params.TEST_FAST)
        manager.createVault("w1", "123456".toCharArray(), markerSecret.copyOf())

        val file = manager.vaultFile("w1")
        val bytes = file.readBytes()
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0xFF).toByte()
        file.writeBytes(bytes)

        val unlockRes = manager.withUnlockedSecret("w1", "123456".toCharArray()) { }
        assertTrue(unlockRes is AppResult.Failure)
        assertTrue((unlockRes as AppResult.Failure).error is AppError.Storage)
    }

    @Test
    fun copiedVaultToDifferentDeviceKeystore_cannotDecrypt() {
        val dir1 = tempFolder.newFolder("dev1")
        val dir2 = tempFolder.newFolder("dev2")
        val manager1 = VaultManager(dir1, FakeKeystoreWrapper(), Argon2Params.TEST_FAST)
        val manager2 = VaultManager(dir2, FakeKeystoreWrapper(), Argon2Params.TEST_FAST)

        manager1.createVault("w1", "123456".toCharArray(), markerSecret.copyOf())
        File(dir2, "w1.vault").writeBytes(manager1.vaultFile("w1").readBytes())

        val unlockOnDevice2 = manager2.withUnlockedSecret("w1", "123456".toCharArray()) { }
        assertTrue(unlockOnDevice2 is AppResult.Failure)
        assertTrue((unlockOnDevice2 as AppResult.Failure).error is AppError.Storage)
    }

    @Test
    fun wrongPasscode_failsAndTriggersBackoffAfter3Attempts() {
        val dir = tempFolder.newFolder("vault3")
        var monoNow = 1_000L
        var wallNow = 10_000L
        val backoff = PasscodeBackoff(File(dir, "backoff.bin"), { monoNow }, { wallNow })
        val manager = VaultManager(dir, FakeKeystoreWrapper(), Argon2Params.TEST_FAST, backoff)

        manager.createVault("w1", "123456".toCharArray(), markerSecret.copyOf())

        repeat(4) {
            val res = manager.withUnlockedSecret("w1", "000000".toCharArray()) { }
            assertTrue(res is AppResult.Failure)
        }

        val lockedOut = manager.withUnlockedSecret("w1", "123456".toCharArray()) { }
        assertTrue(lockedOut is AppResult.Failure)
        val err = (lockedOut as AppResult.Failure).error as AppError.Auth
        assertTrue(err.isLockedOut)

        monoNow += 6_000L
        wallNow += 6_000L
        val afterWait = manager.withUnlockedSecret("w1", "123456".toCharArray()) { it.copyOf() }
        assertTrue(afterWait is AppResult.Success)
    }

    @Test
    fun changePasscode_rewrapsDekOnlyAndInvalidatesOldPasscode() {
        val dir = tempFolder.newFolder("vault4")
        val manager = VaultManager(dir, FakeKeystoreWrapper(), Argon2Params.TEST_FAST)
        manager.createVault("w1", "123456".toCharArray(), markerSecret.copyOf())

        val changeRes = manager.changePasscode("w1", "123456".toCharArray(), "abcdef99".toCharArray())
        assertTrue(changeRes.isSuccess)

        val oldAttempt = manager.withUnlockedSecret("w1", "123456".toCharArray()) { }
        assertTrue(oldAttempt is AppResult.Failure)

        val newAttempt = manager.withUnlockedSecret("w1", "abcdef99".toCharArray()) { it.copyOf() }
        assertTrue(newAttempt is AppResult.Success)
        assertArrayEquals(markerSecret, (newAttempt as AppResult.Success).value)
    }

    @Test
    fun biometricSlot_unlocksAndFallsBackWhenKeyInvalidated() {
        val dir = tempFolder.newFolder("vault5")
        val keystore = FakeKeystoreWrapper()
        val manager = VaultManager(dir, keystore, Argon2Params.TEST_FAST)
        manager.createVault("w1", "123456".toCharArray(), markerSecret.copyOf())

        val encHandle = (keystore.getBiometricCipherForEncrypt(VaultManager.biometricAlias("w1")) as AppResult.Success).value
        val enrollRes = manager.enrollBiometricSlot("w1", "123456".toCharArray(), encHandle)
        assertTrue(enrollRes.isSuccess)

        val iv = manager.biometricSlotIv("w1")!!
        val decHandle = (keystore.getBiometricCipherForDecrypt(VaultManager.biometricAlias("w1"), iv) as AppResult.Success).value
        val bioUnlock = manager.withBiometricUnlockedSecret("w1", decHandle) { it.copyOf() }
        assertTrue(bioUnlock is AppResult.Success)
        assertArrayEquals(markerSecret, (bioUnlock as AppResult.Success).value)

        keystore.invalidateBiometricAlias(VaultManager.biometricAlias("w1"))
        val afterEnroll = keystore.getBiometricCipherForDecrypt(VaultManager.biometricAlias("w1"), iv)
        assertTrue(afterEnroll is AppResult.Failure)
        assertTrue(((afterEnroll as AppResult.Failure).error as AppError.Auth).keyInvalidated)

        val passcodeFallback = manager.withUnlockedSecret("w1", "123456".toCharArray()) { it.copyOf() }
        assertTrue(passcodeFallback is AppResult.Success)
    }

    @Test
    fun removeWallet_deletesVaultFileAndKeys() {
        val dir = tempFolder.newFolder("vault6")
        val manager = VaultManager(dir, FakeKeystoreWrapper(), Argon2Params.TEST_FAST)
        manager.createVault("w1", "123456".toCharArray(), markerSecret.copyOf())
        assertTrue(manager.vaultExists("w1"))

        manager.removeWallet("w1")
        assertFalse(manager.vaultExists("w1"))
    }
}
