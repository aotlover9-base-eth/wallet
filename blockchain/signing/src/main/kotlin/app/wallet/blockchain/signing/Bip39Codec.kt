package app.wallet.blockchain.signing

import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.Bip39Wordlist
import app.wallet.domain.onboarding.SecretPhrase
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.digests.SHA512Digest
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator
import org.bouncycastle.crypto.params.KeyParameter
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.security.SecureRandom
import java.text.Normalizer

/**
 * BIP-39 entropy, mnemonic encoding/decoding, checksum verification, and PBKDF2-HMAC-SHA512
 * seed derivation using Bouncy Castle (ROADMAP.md §10.4, §10.5).
 */
object Bip39Codec {

    private val VALID_ENTROPY_BITS = setOf(128, 160, 192, 224, 256)
    private val VALID_WORD_COUNTS = setOf(12, 15, 18, 21, 24)
    private const val PBKDF2_ITERATIONS = 2048
    private const val SEED_LENGTH_BITS = 512

    fun generateEntropy(
        bits: Int = 128,
        random: SecureRandom = SecureRandom(),
    ): ByteArray {
        require(bits == 128 || bits == 256) { "Supported entropy sizes are 128 or 256 bits, got $bits" }
        return ByteArray(bits / 8).also { random.nextBytes(it) }
    }

    fun entropyToMnemonic(entropy: ByteArray): AppResult<SecretPhrase> {
        val entBits = entropy.size * 8
        if (entBits !in VALID_ENTROPY_BITS) {
            return AppResult.Failure(AppError.Validation("Invalid BIP-39 entropy length: $entBits bits"))
        }

        val hash = sha256(entropy)
        val csBits = entBits / 32
        val totalBits = entBits + csBits
        val wordCount = totalBits / 11
        val wordlist = Bip39Wordlist.words

        val words = ArrayList<String>(wordCount)
        for (i in 0 until wordCount) {
            var index = 0
            for (bitOffset in 0 until 11) {
                val globalBit = i * 11 + bitOffset
                val bit = if (globalBit < entBits) {
                    (entropy[globalBit / 8].toInt() ushr (7 - (globalBit % 8))) and 1
                } else {
                    val csIndex = globalBit - entBits
                    (hash[csIndex / 8].toInt() ushr (7 - (csIndex % 8))) and 1
                }
                index = (index shl 1) or bit
            }
            words += wordlist[index]
        }

        return AppResult.Success(SecretPhrase(words))
    }

    fun mnemonicToEntropy(words: List<String>): AppResult<ByteArray> {
        if (words.size !in VALID_WORD_COUNTS) {
            return AppResult.Failure(
                AppError.Validation("Invalid recovery phrase length: ${words.size}. Expected 12, 15, 18, 21, or 24 words."),
            )
        }

        val normalized = words.map { Normalizer.normalize(it.trim().lowercase(), Normalizer.Form.NFKD) }
        val indices = IntArray(normalized.size)
        for (i in normalized.indices) {
            val idx = Bip39Wordlist.indexOf(normalized[i])
            if (idx < 0) {
                return AppResult.Failure(
                    AppError.Validation(
                        message = "Unknown BIP-39 word at position ${i + 1}: '${normalized[i]}'",
                        field = "word_${i + 1}",
                    ),
                )
            }
            indices[i] = idx
        }

        val totalBits = indices.size * 11
        val csBits = totalBits / 33
        val entBits = totalBits - csBits
        val entropy = ByteArray(entBits / 8)
        var extractedCs = 0

        for (i in indices.indices) {
            val wordIndex = indices[i]
            for (bitOffset in 0 until 11) {
                val globalBit = i * 11 + bitOffset
                val bit = (wordIndex ushr (10 - bitOffset)) and 1
                if (globalBit < entBits) {
                    if (bit == 1) {
                        entropy[globalBit / 8] = (entropy[globalBit / 8].toInt() or (1 shl (7 - (globalBit % 8)))).toByte()
                    }
                } else {
                    extractedCs = (extractedCs shl 1) or bit
                }
            }
        }

        val hash = sha256(entropy)
        var expectedCs = 0
        for (bit in 0 until csBits) {
            val hBit = (hash[bit / 8].toInt() ushr (7 - (bit % 8))) and 1
            expectedCs = (expectedCs shl 1) or hBit
        }

        if (extractedCs != expectedCs) {
            entropy.fill(0)
            return AppResult.Failure(
                AppError.Validation("Invalid BIP-39 checksum.", field = "checksum"),
            )
        }

        return AppResult.Success(entropy)
    }

    /**
     * Derives the 64-byte BIP-39 seed inside a short-lived scope and wipes the seed in `finally`.
     */
    fun <R> withSeed(
        phrase: SecretPhrase,
        passphrase: CharArray = CharArray(0),
        block: (seed: ByteArray) -> R,
    ): R {
        val wordChars = joinNormalizedWords(phrase)
        val saltBytes = buildNormalizedSalt(passphrase)
        val passwordBytes = charsToUtf8(wordChars)
        val seed = ByteArray(SEED_LENGTH_BITS / 8)

        return try {
            val gen = PKCS5S2ParametersGenerator(SHA512Digest())
            gen.init(passwordBytes, saltBytes, PBKDF2_ITERATIONS)
            val derived = (gen.generateDerivedParameters(SEED_LENGTH_BITS) as KeyParameter).key
            derived.copyInto(seed)
            derived.fill(0)
            block(seed)
        } finally {
            seed.fill(0)
            passwordBytes.fill(0)
            saltBytes.fill(0)
            wordChars.fill('\u0000')
        }
    }

    private fun joinNormalizedWords(phrase: SecretPhrase): CharArray {
        val normalizedWords = (0 until phrase.wordCount).map { idx ->
            Normalizer.normalize(phrase.wordAt(idx).trim().lowercase(), Normalizer.Form.NFKD)
        }
        val joined = normalizedWords.joinToString(separator = " ")
        return joined.toCharArray()
    }

    private fun buildNormalizedSalt(passphrase: CharArray): ByteArray {
        val prefix = "mnemonic".toCharArray()
        val combined = CharArray(prefix.size + passphrase.size)
        prefix.copyInto(combined, 0)
        passphrase.copyInto(combined, prefix.size)
        val normalized = Normalizer.normalize(CharBuffer.wrap(combined), Normalizer.Form.NFKD)
        combined.fill('\u0000')
        val normChars = normalized.toCharArray()
        val bytes = charsToUtf8(normChars)
        normChars.fill('\u0000')
        return bytes
    }

    private fun charsToUtf8(chars: CharArray): ByteArray {
        val byteBuf: ByteBuffer = Charsets.UTF_8.encode(CharBuffer.wrap(chars))
        val out = ByteArray(byteBuf.remaining())
        byteBuf.get(out)
        if (byteBuf.hasArray()) {
            byteBuf.array().fill(0)
        }
        return out
    }

    private fun sha256(data: ByteArray): ByteArray {
        val digest = SHA256Digest()
        digest.update(data, 0, data.size)
        val out = ByteArray(digest.digestSize)
        digest.doFinal(out, 0)
        return out
    }
}
