package app.wallet.core.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class KeySecurityLevel {
    STRONGBOX,
    TEE,
    TEST_FAKE,
}

class WrappedKey(
    val iv: ByteArray,
    val ciphertext: ByteArray,
    val securityLevel: KeySecurityLevel,
)

/**
 * Opaque handle for an authenticated cipher (backed by `Cipher` on Android or a test double).
 */
interface BiometricCipherHandle {
    val securityLevel: KeySecurityLevel
    fun encrypt(plaintext: ByteArray, aad: ByteArray): EncryptedBlob
    fun decrypt(ciphertext: ByteArray, aad: ByteArray): ByteArray
}

interface KeystoreWrapper {
    fun wrapPasscodeKek(alias: String, kek: ByteArray, aad: ByteArray): AppResult<WrappedKey>
    fun unwrapPasscodeKek(alias: String, wrapped: WrappedKey, aad: ByteArray): AppResult<ByteArray>
    fun getBiometricCipherForEncrypt(alias: String): AppResult<BiometricCipherHandle>
    fun getBiometricCipherForDecrypt(alias: String, iv: ByteArray): AppResult<BiometricCipherHandle>
    fun deleteKey(alias: String)
}

/**
 * Android Keystore implementation (`P5-T4`):
 * - Non-exportable AES-256-GCM keys
 * - Requests StrongBox when available, falling back to TEE and recording [KeySecurityLevel]
 * - Biometric keys require per-use strong biometric authentication and invalidate on new enrollment
 */
class AndroidKeystoreWrapper : KeystoreWrapper {

    override fun wrapPasscodeKek(alias: String, kek: ByteArray, aad: ByteArray): AppResult<WrappedKey> =
        try {
            val (key, level) = getOrCreateDeviceKey(alias, requireBiometric = false)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.updateAAD(aad)
            val encrypted = cipher.doFinal(kek)
            AppResult.Success(WrappedKey(iv = cipher.iv, ciphertext = encrypted, securityLevel = level))
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Storage("Keystore wrap failed: ${t.message ?: "unknown"}"))
        }

    override fun unwrapPasscodeKek(alias: String, wrapped: WrappedKey, aad: ByteArray): AppResult<ByteArray> =
        try {
            val key = loadExistingKey(alias)
                ?: return AppResult.Failure(AppError.Storage("Device wrapping key missing", isCorrupted = true))
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, wrapped.iv))
            cipher.updateAAD(aad)
            AppResult.Success(cipher.doFinal(wrapped.ciphertext))
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Storage("Keystore unwrap failed: ${t.message ?: "unknown"}", isCorrupted = true))
        }

    override fun getBiometricCipherForEncrypt(alias: String): AppResult<BiometricCipherHandle> =
        try {
            val (key, level) = getOrCreateDeviceKey(alias, requireBiometric = true)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            AppResult.Success(AndroidBiometricCipherHandle(cipher, level))
        } catch (e: KeyPermanentlyInvalidatedException) {
            deleteKey(alias)
            AppResult.Failure(
                AppError.Auth(
                    message = "Biometric enrollment changed. Unlock with passcode and re-enroll.",
                    keyInvalidated = true,
                ),
            )
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Auth("Biometric key unavailable: ${t.message ?: "unknown"}"))
        }

    override fun getBiometricCipherForDecrypt(alias: String, iv: ByteArray): AppResult<BiometricCipherHandle> =
        try {
            val key = loadExistingKey(alias)
                ?: return AppResult.Failure(
                    AppError.Auth("Biometric key missing. Unlock with passcode.", keyInvalidated = true),
                )
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            AppResult.Success(AndroidBiometricCipherHandle(cipher, KeySecurityLevel.TEE))
        } catch (e: KeyPermanentlyInvalidatedException) {
            deleteKey(alias)
            AppResult.Failure(
                AppError.Auth(
                    message = "Biometric enrollment changed. Unlock with passcode and re-enroll.",
                    keyInvalidated = true,
                ),
            )
        } catch (t: Throwable) {
            AppResult.Failure(AppError.Auth("Biometric decrypt init failed: ${t.message ?: "unknown"}"))
        }

    override fun deleteKey(alias: String) {
        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(alias)) {
                ks.deleteEntry(alias)
            }
        }
    }

    private fun loadExistingKey(alias: String): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return ks.getKey(alias, null) as? SecretKey
    }

    private fun getOrCreateDeviceKey(
        alias: String,
        requireBiometric: Boolean,
    ): Pair<SecretKey, KeySecurityLevel> {
        loadExistingKey(alias)?.let { existing ->
            return existing to KeySecurityLevel.TEE
        }

        return try {
            val key = generateKey(alias, requireBiometric, useStrongBox = true)
            key to KeySecurityLevel.STRONGBOX
        } catch (_: StrongBoxUnavailableException) {
            val key = generateKey(alias, requireBiometric, useStrongBox = false)
            key to KeySecurityLevel.TEE
        }
    }

    private fun generateKey(
        alias: String,
        requireBiometric: Boolean,
        useStrongBox: Boolean,
    ): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)

        if (requireBiometric) {
            builder.setUserAuthenticationRequired(true)
            builder.setInvalidatedByBiometricEnrollment(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
            } else {
                @Suppress("DEPRECATION")
                builder.setUserAuthenticationValidityDurationSeconds(-1)
            }
        }

        if (useStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setIsStrongBoxBacked(true)
        }

        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }

    private class AndroidBiometricCipherHandle(
        private val cipher: Cipher,
        override val securityLevel: KeySecurityLevel,
    ) : BiometricCipherHandle {
        override fun encrypt(plaintext: ByteArray, aad: ByteArray): EncryptedBlob {
            cipher.updateAAD(aad)
            val encrypted = cipher.doFinal(plaintext)
            return EncryptedBlob(nonce = cipher.iv, ciphertext = encrypted)
        }

        override fun decrypt(ciphertext: ByteArray, aad: ByteArray): ByteArray {
            cipher.updateAAD(aad)
            return cipher.doFinal(ciphertext)
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }
}
