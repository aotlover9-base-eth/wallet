package app.wallet.core.security

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import java.security.SecureRandom

class FakeKeystoreWrapper(
    private val random: SecureRandom = SecureRandom(),
) : KeystoreWrapper {

    private val deviceKeys = mutableMapOf<String, ByteArray>()
    private val invalidatedAliases = mutableSetOf<String>()
    private val bioKeyBytes = mutableMapOf<String, ByteArray>()

    fun invalidateBiometricAlias(alias: String) {
        invalidatedAliases += alias
        deviceKeys.remove(alias)
        bioKeyBytes.remove(alias)
    }

    override fun wrapPasscodeKek(alias: String, kek: ByteArray, aad: ByteArray): AppResult<WrappedKey> {
        val deviceKey = deviceKeys.getOrPut(alias) { VaultCrypto.randomBytes(32, random) }
        val encrypted = VaultCrypto.aesGcmEncrypt(deviceKey, kek, aad, random)
        return AppResult.Success(
            WrappedKey(
                iv = encrypted.nonce,
                ciphertext = encrypted.ciphertext,
                securityLevel = KeySecurityLevel.TEST_FAKE,
            ),
        )
    }

    override fun unwrapPasscodeKek(alias: String, wrapped: WrappedKey, aad: ByteArray): AppResult<ByteArray> {
        val deviceKey = deviceKeys[alias]
            ?: return AppResult.Failure(AppError.Storage("Device key missing", isCorrupted = true))
        return try {
            AppResult.Success(VaultCrypto.aesGcmDecrypt(deviceKey, wrapped.iv, wrapped.ciphertext, aad))
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Storage("Device unwrap failed", isCorrupted = true))
        }
    }

    override fun getBiometricCipherForEncrypt(alias: String): AppResult<BiometricCipherHandle> {
        if (alias in invalidatedAliases) {
            return AppResult.Failure(AppError.Auth("Biometric key invalidated", keyInvalidated = true))
        }
        val key = bioKeyBytes.getOrPut(alias) { VaultCrypto.randomBytes(32, random) }
        return AppResult.Success(FakeBiometricCipherHandle(key, random))
    }

    override fun getBiometricCipherForDecrypt(alias: String, iv: ByteArray): AppResult<BiometricCipherHandle> {
        if (alias in invalidatedAliases) {
            return AppResult.Failure(AppError.Auth("Biometric key invalidated", keyInvalidated = true))
        }
        val key = bioKeyBytes[alias]
            ?: return AppResult.Failure(AppError.Auth("Biometric key missing", keyInvalidated = true))
        return AppResult.Success(FakeBiometricCipherHandle(key, random, fixedNonce = iv))
    }

    override fun deleteKey(alias: String) {
        deviceKeys.remove(alias)?.fill(0)
        bioKeyBytes.remove(alias)?.fill(0)
        invalidatedAliases.remove(alias)
    }

    private class FakeBiometricCipherHandle(
        private val key: ByteArray,
        private val random: SecureRandom,
        private val fixedNonce: ByteArray? = null,
    ) : BiometricCipherHandle {
        override val securityLevel: KeySecurityLevel = KeySecurityLevel.TEST_FAKE

        override fun encrypt(plaintext: ByteArray, aad: ByteArray): EncryptedBlob =
            VaultCrypto.aesGcmEncrypt(key, plaintext, aad, random)

        override fun decrypt(ciphertext: ByteArray, aad: ByteArray): ByteArray {
            val nonce = fixedNonce ?: error("Missing IV for decrypt")
            return VaultCrypto.aesGcmDecrypt(key, nonce, ciphertext, aad)
        }
    }
}
