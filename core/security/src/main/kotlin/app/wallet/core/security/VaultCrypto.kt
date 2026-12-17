package app.wallet.core.security

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class Argon2Params(
    val memoryKiB: Int,
    val iterations: Int,
    val parallelism: Int,
    val saltLengthBytes: Int = 16,
) {
    companion object {
        /**
         * RFC 9106 memory-constrained starting parameters (64 MiB, 3 iterations, 4 lanes).
         * Calibrate on the slowest target device during P0-T6 before Phase 14.
         */
        val PRODUCTION_DEFAULT = Argon2Params(
            memoryKiB = 65_536,
            iterations = 3,
            parallelism = 4,
            saltLengthBytes = 16,
        )

        /**
         * Reduced KDF cost for JVM unit tests ONLY. Never use in production code.
         */
        val TEST_FAST = Argon2Params(
            memoryKiB = 1_024,
            iterations = 1,
            parallelism = 1,
            saltLengthBytes = 16,
        )
    }
}

class EncryptedBlob(
    val nonce: ByteArray,
    val ciphertext: ByteArray,
)

object VaultCrypto {

    const val DEK_BYTES = 32
    const val KEK_BYTES = 32
    const val GCM_NONCE_BYTES = 12
    private const val GCM_TAG_BITS = 128

    fun randomBytes(length: Int, random: SecureRandom = SecureRandom()): ByteArray =
        ByteArray(length).also { random.nextBytes(it) }

    fun deriveArgon2idKey(
        passcode: CharArray,
        salt: ByteArray,
        params: Argon2Params,
    ): ByteArray {
        val passcodeBytes = charsToUtf8(passcode)
        val out = ByteArray(KEK_BYTES)
        return try {
            val argon2Params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withSalt(salt)
                .withMemoryAsKB(params.memoryKiB)
                .withIterations(params.iterations)
                .withParallelism(params.parallelism)
                .build()
            val generator = Argon2BytesGenerator()
            generator.init(argon2Params)
            generator.generateBytes(passcodeBytes, out)
            out
        } finally {
            passcodeBytes.fill(0)
        }
    }

    fun aesGcmEncrypt(
        key: ByteArray,
        plaintext: ByteArray,
        aad: ByteArray,
        random: SecureRandom = SecureRandom(),
    ): EncryptedBlob {
        require(key.size == DEK_BYTES) { "AES-256-GCM requires a 32-byte key" }
        val nonce = randomBytes(GCM_NONCE_BYTES, random)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(aad)
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedBlob(nonce = nonce, ciphertext = ciphertext)
    }

    fun aesGcmDecrypt(
        key: ByteArray,
        nonce: ByteArray,
        ciphertext: ByteArray,
        aad: ByteArray,
    ): ByteArray {
        require(key.size == DEK_BYTES) { "AES-256-GCM requires a 32-byte key" }
        require(nonce.size == GCM_NONCE_BYTES) { "AES-GCM requires a 12-byte nonce" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }

    fun associatedData(version: Int, walletId: String, recordType: String): ByteArray =
        "v$version:$walletId:$recordType".toByteArray(Charsets.UTF_8)

    private fun charsToUtf8(chars: CharArray): ByteArray {
        val byteBuf: ByteBuffer = Charsets.UTF_8.encode(CharBuffer.wrap(chars))
        val out = ByteArray(byteBuf.remaining())
        byteBuf.get(out)
        if (byteBuf.hasArray()) {
            byteBuf.array().fill(0)
        }
        return out
    }
}
