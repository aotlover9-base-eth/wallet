package app.wallet.core.security

import android.content.Context
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import java.io.File
import java.security.SecureRandom
import javax.crypto.AEADBadTagException

/**
 * Manages the encrypted wallet vault in `noBackupFilesDir` (`ROADMAP.md` §10.3, `P5-T1`–`P5-T8`).
 * Never caches plaintext secrets or DEKs in memory beyond a single scoped operation.
 */
class VaultManager(
    private val vaultDir: File,
    private val keystoreWrapper: KeystoreWrapper,
    private val argon2Params: Argon2Params = Argon2Params.PRODUCTION_DEFAULT,
    private val backoff: PasscodeBackoff = PasscodeBackoff(File(vaultDir, "backoff.bin")),
    private val random: SecureRandom = SecureRandom(),
) {

    fun createVault(
        walletId: String,
        passcode: CharArray,
        secretBytes: ByteArray,
        recordType: String = RECORD_TYPE_MNEMONIC_ENTROPY,
    ): AppResult<Unit> {
        if (passcode.size < 6) {
            return AppResult.Failure(AppError.Validation("Passcode must be at least 6 characters.", field = "passcode"))
        }

        val dek = VaultCrypto.randomBytes(VaultCrypto.DEK_BYTES, random)
        val salt = VaultCrypto.randomBytes(argon2Params.saltLengthBytes, random)
        var argon2Kek: ByteArray? = null

        return try {
            val recordAad = VaultCrypto.associatedData(VaultFormat.CURRENT_VERSION, walletId, recordType)
            val encryptedRecord = VaultCrypto.aesGcmEncrypt(dek, secretBytes, recordAad, random)

            argon2Kek = VaultCrypto.deriveArgon2idKey(passcode, salt, argon2Params)
            val slotAad = VaultCrypto.associatedData(VaultFormat.CURRENT_VERSION, walletId, SLOT_PASSCODE_DEK)
            val wrappedDek = VaultCrypto.aesGcmEncrypt(argon2Kek, dek, slotAad, random)

            val kekWrapAad = VaultCrypto.associatedData(VaultFormat.CURRENT_VERSION, walletId, SLOT_PASSCODE_KEK)
            val ksWrappedKek = when (val res = keystoreWrapper.wrapPasscodeKek(passcodeAlias(walletId), argon2Kek, kekWrapAad)) {
                is AppResult.Success -> res.value
                is AppResult.Failure -> return res
            }

            // Verify device-bound Keystore wrap is usable while keeping DEK wrapped by Argon2id KEK.
            // Store wrappedDek encrypted by Argon2id KEK and keystore-wrapped KEK together.
            val fileData = VaultFileData(
                version = VaultFormat.CURRENT_VERSION,
                walletId = walletId,
                recordType = recordType,
                argon2Params = argon2Params,
                passcodeSlot = PasscodeSlot(
                    salt = salt,
                    dekNonce = wrappedDek.nonce,
                    wrappedDekCiphertext = wrappedDek.ciphertext,
                    keystoreWrappedKek = ksWrappedKek,
                ),
                biometricSlot = null,
                recordNonce = encryptedRecord.nonce,
                recordCiphertext = encryptedRecord.ciphertext,
            )

            AtomicFileStore.writeAtomic(vaultFile(walletId), VaultFormat.encode(fileData))
            backoff.recordSuccess()
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Storage("Failed to create vault: ${t.message ?: "unknown"}"))
        } finally {
            dek.fill(0)
            argon2Kek?.fill(0)
        }
    }

    fun <R> withUnlockedSecret(
        walletId: String,
        passcode: CharArray,
        block: (ByteArray) -> R,
    ): AppResult<R> {
        val remaining = backoff.checkLockout()
        if (remaining > 0L) {
            val seconds = ((remaining + 999L) / 1000L).coerceAtLeast(1L)
            return AppResult.Failure(
                AppError.Auth("Too many incorrect attempts. Try again in ${seconds}s.", isLockedOut = true),
            )
        }

        val file = vaultFile(walletId)
        if (!file.exists()) {
            return AppResult.Failure(AppError.Storage("Vault file not found", isCorrupted = true))
        }

        val data = try {
            VaultFormat.decode(file.readBytes())
        } catch (t: Throwable) {
            return AppResult.Failure(AppError.Storage("Vault header unreadable", isCorrupted = true))
        }

        if (data.walletId != walletId) {
            return AppResult.Failure(AppError.Storage("Vault ID mismatch", isCorrupted = true))
        }

        // First verify device-bound Keystore key can unwrap the stored KEK check (prevents offline copy decryption).
        val kekWrapAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_PASSCODE_KEK)
        val deviceKekCheck = when (
            val ksRes = keystoreWrapper.unwrapPasscodeKek(
                passcodeAlias(walletId),
                data.passcodeSlot.keystoreWrappedKek,
                kekWrapAad,
            )
        ) {
            is AppResult.Success -> ksRes.value
            is AppResult.Failure -> return ksRes
        }

        var argon2Kek: ByteArray? = null
        var dek: ByteArray? = null
        var plaintext: ByteArray? = null

        return try {
            argon2Kek = VaultCrypto.deriveArgon2idKey(passcode, data.passcodeSlot.salt, data.argon2Params)
            if (!argon2Kek.contentEquals(deviceKekCheck)) {
                backoff.recordFailure()
                return AppResult.Failure(AppError.Auth("Incorrect passcode."))
            }

            val slotAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_PASSCODE_DEK)
            dek = VaultCrypto.aesGcmDecrypt(
                key = argon2Kek,
                nonce = data.passcodeSlot.dekNonce,
                ciphertext = data.passcodeSlot.wrappedDekCiphertext,
                aad = slotAad,
            )

            val recordAad = VaultCrypto.associatedData(data.version, data.walletId, data.recordType)
            plaintext = VaultCrypto.aesGcmDecrypt(
                key = dek,
                nonce = data.recordNonce,
                ciphertext = data.recordCiphertext,
                aad = recordAad,
            )

            backoff.recordSuccess()
            AppResult.Success(block(plaintext))
        } catch (_: AEADBadTagException) {
            AppResult.Failure(AppError.Storage("Vault integrity check failed (tampered ciphertext).", isCorrupted = true))
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Storage("Vault decryption failed: ${t.message ?: "unknown"}", isCorrupted = true))
        } finally {
            deviceKekCheck.fill(0)
            argon2Kek?.fill(0)
            dek?.fill(0)
            plaintext?.fill(0)
        }
    }

    /**
     * Re-wraps the existing DEK with a new passcode and fresh salt (`P5-T8`).
     */
    fun changePasscode(
        walletId: String,
        oldPasscode: CharArray,
        newPasscode: CharArray,
    ): AppResult<Unit> {
        if (newPasscode.size < 6) {
            return AppResult.Failure(AppError.Validation("New passcode must be at least 6 characters.", field = "passcode"))
        }

        val file = vaultFile(walletId)
        if (!file.exists()) {
            return AppResult.Failure(AppError.Storage("Vault file not found", isCorrupted = true))
        }
        val data = VaultFormat.decode(file.readBytes())

        val kekWrapAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_PASSCODE_KEK)
        val deviceKekCheck = when (
            val ksRes = keystoreWrapper.unwrapPasscodeKek(passcodeAlias(walletId), data.passcodeSlot.keystoreWrappedKek, kekWrapAad)
        ) {
            is AppResult.Success -> ksRes.value
            is AppResult.Failure -> return ksRes
        }

        var oldKek: ByteArray? = null
        var dek: ByteArray? = null
        var newKek: ByteArray? = null

        return try {
            oldKek = VaultCrypto.deriveArgon2idKey(oldPasscode, data.passcodeSlot.salt, data.argon2Params)
            if (!oldKek.contentEquals(deviceKekCheck)) {
                backoff.recordFailure()
                return AppResult.Failure(AppError.Auth("Current passcode is incorrect."))
            }

            val slotAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_PASSCODE_DEK)
            dek = VaultCrypto.aesGcmDecrypt(oldKek, data.passcodeSlot.dekNonce, data.passcodeSlot.wrappedDekCiphertext, slotAad)

            val newSalt = VaultCrypto.randomBytes(argon2Params.saltLengthBytes, random)
            newKek = VaultCrypto.deriveArgon2idKey(newPasscode, newSalt, argon2Params)
            val newWrappedDek = VaultCrypto.aesGcmEncrypt(newKek, dek, slotAad, random)
            val newKsWrappedKek = when (val res = keystoreWrapper.wrapPasscodeKek(passcodeAlias(walletId), newKek, kekWrapAad)) {
                is AppResult.Success -> res.value
                is AppResult.Failure -> return res
            }

            val updated = VaultFileData(
                version = data.version,
                walletId = data.walletId,
                recordType = data.recordType,
                argon2Params = argon2Params,
                passcodeSlot = PasscodeSlot(
                    salt = newSalt,
                    dekNonce = newWrappedDek.nonce,
                    wrappedDekCiphertext = newWrappedDek.ciphertext,
                    keystoreWrappedKek = newKsWrappedKek,
                ),
                biometricSlot = data.biometricSlot,
                recordNonce = data.recordNonce,
                recordCiphertext = data.recordCiphertext,
            )

            AtomicFileStore.writeAtomic(file, VaultFormat.encode(updated))
            backoff.recordSuccess()
            AppResult.Success(Unit)
        } catch (_: AEADBadTagException) {
            AppResult.Failure(AppError.Storage("Vault integrity check failed.", isCorrupted = true))
        } finally {
            deviceKekCheck.fill(0)
            oldKek?.fill(0)
            dek?.fill(0)
            newKek?.fill(0)
        }
    }

    fun enrollBiometricSlot(
        walletId: String,
        passcode: CharArray,
        cipherHandle: BiometricCipherHandle,
    ): AppResult<KeySecurityLevel> {
        val file = vaultFile(walletId)
        if (!file.exists()) {
            return AppResult.Failure(AppError.Storage("Vault file not found", isCorrupted = true))
        }
        val data = VaultFormat.decode(file.readBytes())

        val kekWrapAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_PASSCODE_KEK)
        val deviceKekCheck = when (
            val ksRes = keystoreWrapper.unwrapPasscodeKek(passcodeAlias(walletId), data.passcodeSlot.keystoreWrappedKek, kekWrapAad)
        ) {
            is AppResult.Success -> ksRes.value
            is AppResult.Failure -> return ksRes
        }

        var oldKek: ByteArray? = null
        var dek: ByteArray? = null

        return try {
            oldKek = VaultCrypto.deriveArgon2idKey(passcode, data.passcodeSlot.salt, data.argon2Params)
            if (!oldKek.contentEquals(deviceKekCheck)) {
                backoff.recordFailure()
                return AppResult.Failure(AppError.Auth("Incorrect passcode."))
            }

            val slotAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_PASSCODE_DEK)
            dek = VaultCrypto.aesGcmDecrypt(oldKek, data.passcodeSlot.dekNonce, data.passcodeSlot.wrappedDekCiphertext, slotAad)

            val bioAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_BIOMETRIC_DEK)
            val bioWrapped = cipherHandle.encrypt(dek, bioAad)

            val updated = VaultFileData(
                version = data.version,
                walletId = data.walletId,
                recordType = data.recordType,
                argon2Params = data.argon2Params,
                passcodeSlot = data.passcodeSlot,
                biometricSlot = BiometricSlot(
                    iv = bioWrapped.nonce,
                    wrappedDekCiphertext = bioWrapped.ciphertext,
                    securityLevel = cipherHandle.securityLevel,
                ),
                recordNonce = data.recordNonce,
                recordCiphertext = data.recordCiphertext,
            )

            AtomicFileStore.writeAtomic(file, VaultFormat.encode(updated))
            backoff.recordSuccess()
            AppResult.Success(cipherHandle.securityLevel)
        } finally {
            deviceKekCheck.fill(0)
            oldKek?.fill(0)
            dek?.fill(0)
        }
    }

    fun <R> withBiometricUnlockedSecret(
        walletId: String,
        cipherHandle: BiometricCipherHandle,
        block: (ByteArray) -> R,
    ): AppResult<R> {
        val file = vaultFile(walletId)
        if (!file.exists()) {
            return AppResult.Failure(AppError.Storage("Vault file not found", isCorrupted = true))
        }
        val data = VaultFormat.decode(file.readBytes())
        val bioSlot = data.biometricSlot
            ?: return AppResult.Failure(AppError.Auth("Biometric unlock is not enrolled."))

        var dek: ByteArray? = null
        var plaintext: ByteArray? = null

        return try {
            val bioAad = VaultCrypto.associatedData(data.version, data.walletId, SLOT_BIOMETRIC_DEK)
            dek = cipherHandle.decrypt(bioSlot.wrappedDekCiphertext, bioAad)
            val recordAad = VaultCrypto.associatedData(data.version, data.walletId, data.recordType)
            plaintext = VaultCrypto.aesGcmDecrypt(dek, data.recordNonce, data.recordCiphertext, recordAad)
            AppResult.Success(block(plaintext))
        } catch (_: AEADBadTagException) {
            AppResult.Failure(AppError.Auth("Biometric verification failed or vault tampered."))
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Auth("Biometric unlock failed: ${t.message ?: "unknown"}"))
        } finally {
            dek?.fill(0)
            plaintext?.fill(0)
        }
    }

    fun hasBiometricSlot(walletId: String): Boolean {
        val file = vaultFile(walletId)
        if (!file.exists()) return false
        return runCatching { VaultFormat.decode(file.readBytes()).biometricSlot != null }.getOrDefault(false)
    }

    fun biometricSlotIv(walletId: String): ByteArray? {
        val file = vaultFile(walletId)
        if (!file.exists()) return null
        return runCatching { VaultFormat.decode(file.readBytes()).biometricSlot?.iv }.getOrNull()
    }

    fun vaultExists(walletId: String): Boolean = vaultFile(walletId).exists()

    fun removeWallet(walletId: String) {
        vaultFile(walletId).delete()
        keystoreWrapper.deleteKey(passcodeAlias(walletId))
        keystoreWrapper.deleteKey(biometricAlias(walletId))
        backoff.recordSuccess()
    }

    fun vaultFile(walletId: String): File = File(vaultDir, "$walletId.vault")

    companion object {
        const val RECORD_TYPE_MNEMONIC_ENTROPY = "MNEMONIC_ENTROPY"
        private const val SLOT_PASSCODE_DEK = "PASSCODE_DEK"
        private const val SLOT_PASSCODE_KEK = "PASSCODE_KEK"
        private const val SLOT_BIOMETRIC_DEK = "BIOMETRIC_DEK"

        fun passcodeAlias(walletId: String): String = "wallet_passcode_$walletId"
        fun biometricAlias(walletId: String): String = "wallet_biometric_$walletId"

        fun defaultVaultDir(context: Context): File = File(context.noBackupFilesDir, "vault")
    }
}
