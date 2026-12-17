package app.wallet.blockchain.signing

import org.bouncycastle.crypto.digests.KeccakDigest
import java.math.BigInteger

object AddressEncoder {

    private const val BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private val BIG_58 = BigInteger.valueOf(58)

    /**
     * Converts a 65-byte uncompressed secp256k1 public key (`0x04 || X || Y`) into an
     * EIP-55 checksummed Ethereum address.
     */
    fun eip55Address(uncompressedPubKey65: ByteArray): String {
        require(uncompressedPubKey65.size == 65 && uncompressedPubKey65[0] == 0x04.toByte()) {
            "Expected 65-byte uncompressed public key"
        }
        val pubHash = keccak256(uncompressedPubKey65, offset = 1, length = 64)
        val addrBytes = pubHash.copyOfRange(12, 32)
        val lowercaseHex = addrBytes.joinToString(separator = "") { "%02x".format(it) }
        val checksumHash = keccak256(lowercaseHex.toByteArray(Charsets.US_ASCII))

        val result = StringBuilder("0x")
        for (i in lowercaseHex.indices) {
            val c = lowercaseHex[i]
            if (c in 'a'..'f') {
                val nibble = if (i % 2 == 0) {
                    (checksumHash[i / 2].toInt() ushr 4) and 0x0F
                } else {
                    checksumHash[i / 2].toInt() and 0x0F
                }
                result.append(if (nibble >= 8) c.uppercaseChar() else c)
            } else {
                result.append(c)
            }
        }
        return result.toString()
    }

    /**
     * Base58-encodes a 32-byte Ed25519 public key for Solana addresses.
     */
    fun base58Encode(input: ByteArray): String {
        if (input.isEmpty()) return ""
        var leadingZeros = 0
        while (leadingZeros < input.size && input[leadingZeros] == 0.toByte()) {
            leadingZeros++
        }

        var value = BigInteger(1, input)
        val sb = StringBuilder()
        while (value > BigInteger.ZERO) {
            val (quotient, remainder) = value.divideAndRemainder(BIG_58)
            sb.append(BASE58_ALPHABET[remainder.toInt()])
            value = quotient
        }
        repeat(leadingZeros) { sb.append('1') }
        return sb.reverse().toString()
    }

    private fun keccak256(
        data: ByteArray,
        offset: Int = 0,
        length: Int = data.size,
    ): ByteArray {
        val digest = KeccakDigest(256)
        digest.update(data, offset, length)
        val out = ByteArray(digest.digestSize)
        digest.doFinal(out, 0)
        return out
    }
}
