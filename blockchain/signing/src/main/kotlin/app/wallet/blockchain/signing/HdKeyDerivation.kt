package app.wallet.blockchain.signing

import org.bouncycastle.asn1.sec.SECNamedCurves
import org.bouncycastle.crypto.digests.SHA512Digest
import org.bouncycastle.crypto.macs.HMac
import org.bouncycastle.crypto.params.ECDomainParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.KeyParameter
import java.math.BigInteger
import java.nio.ByteBuffer

/**
 * BIP-32 (secp256k1) and SLIP-0010 (Ed25519 hardened-only) key derivation using Bouncy Castle.
 * All intermediate private keys and chain codes are wiped in `finally`.
 */
object HdKeyDerivation {

    private val secp256k1Params: ECDomainParameters by lazy {
        val curve = SECNamedCurves.getByName("secp256k1")
        ECDomainParameters(curve.curve, curve.g, curve.n, curve.h)
    }

    private data class PathSegment(val index: Int, val hardened: Boolean)

    fun deriveEvmPublicKeyUncompressed(seed: ByteArray, path: String): ByteArray {
        val key = deriveEvmPrivateKeyBytes(seed, path)
        return try {
            val kInt = BigInteger(1, key)
            secp256k1Params.g.multiply(kInt).normalize().getEncoded(false)
        } finally {
            key.fill(0)
        }
    }

    internal fun deriveEvmPrivateKeyBytes(seed: ByteArray, path: String): ByteArray {
        val segments = parsePath(path)
        val master = hmacSha512("Bitcoin seed".toByteArray(Charsets.US_ASCII), seed)
        var key = master.copyOfRange(0, 32)
        var chainCode = master.copyOfRange(32, 64)
        master.fill(0)

        return try {
            var kInt = BigInteger(1, key)
            require(kInt > BigInteger.ZERO && kInt < secp256k1Params.n) { "Invalid secp256k1 master key" }

            for (seg in segments) {
                val data = ByteArray(37)
                try {
                    val childIndex = if (seg.hardened) seg.index or 0x80000000.toInt() else seg.index
                    if (seg.hardened) {
                        data[0] = 0x00
                        key.copyInto(data, destinationOffset = 1)
                    } else {
                        val compressedPub = secp256k1Params.g.multiply(kInt).normalize().getEncoded(true)
                        compressedPub.copyInto(data, destinationOffset = 0)
                    }
                    ByteBuffer.wrap(data, 33, 4).putInt(childIndex)

                    val child = hmacSha512(chainCode, data)
                    val il = child.copyOfRange(0, 32)
                    val ir = child.copyOfRange(32, 64)
                    child.fill(0)

                    val ilInt = BigInteger(1, il)
                    il.fill(0)
                    require(ilInt < secp256k1Params.n) { "Derived key out of curve order" }

                    val nextK = ilInt.add(kInt).mod(secp256k1Params.n)
                    require(nextK > BigInteger.ZERO) { "Derived key is zero" }

                    key.fill(0)
                    chainCode.fill(0)
                    key = toFixed32Bytes(nextK)
                    chainCode = ir
                    kInt = nextK
                } finally {
                    data.fill(0)
                }
            }

            key.copyOf()
        } finally {
            key.fill(0)
            chainCode.fill(0)
        }
    }

    fun deriveSolanaPublicKey(seed: ByteArray, path: String): ByteArray {
        val key = deriveSolanaPrivateKeyBytes(seed, path)
        return try {
            Ed25519PrivateKeyParameters(key, 0).generatePublicKey().encoded
        } finally {
            key.fill(0)
        }
    }

    internal fun deriveSolanaPrivateKeyBytes(seed: ByteArray, path: String): ByteArray {
        val segments = parsePath(path)
        require(segments.all { it.hardened }) {
            "SLIP-0010 Ed25519 requires hardened-only derivation segments: $path"
        }

        val master = hmacSha512("ed25519 seed".toByteArray(Charsets.US_ASCII), seed)
        var key = master.copyOfRange(0, 32)
        var chainCode = master.copyOfRange(32, 64)
        master.fill(0)

        return try {
            for (seg in segments) {
                val data = ByteArray(37)
                try {
                    data[0] = 0x00
                    key.copyInto(data, destinationOffset = 1)
                    val hardenedIndex = seg.index or 0x80000000.toInt()
                    ByteBuffer.wrap(data, 33, 4).putInt(hardenedIndex)

                    val child = hmacSha512(chainCode, data)
                    key.fill(0)
                    chainCode.fill(0)
                    key = child.copyOfRange(0, 32)
                    chainCode = child.copyOfRange(32, 64)
                    child.fill(0)
                } finally {
                    data.fill(0)
                }
            }

            key.copyOf()
        } finally {
            key.fill(0)
            chainCode.fill(0)
        }
    }

    private fun parsePath(path: String): List<PathSegment> {
        val trimmed = path.trim()
        require(trimmed.startsWith("m/")) { "Derivation path must start with 'm/': $path" }
        return trimmed.removePrefix("m/").split("/").map { raw ->
            val hardened = raw.endsWith("'")
            val numStr = if (hardened) raw.dropLast(1) else raw
            val index = numStr.toIntOrNull() ?: error("Invalid derivation segment '$raw' in $path")
            require(index >= 0) { "Negative derivation index in $path" }
            PathSegment(index = index, hardened = hardened)
        }
    }

    private fun hmacSha512(key: ByteArray, data: ByteArray): ByteArray {
        val hmac = HMac(SHA512Digest())
        hmac.init(KeyParameter(key))
        hmac.update(data, 0, data.size)
        val out = ByteArray(hmac.macSize)
        hmac.doFinal(out, 0)
        return out
    }

    private fun toFixed32Bytes(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        val out = ByteArray(32)
        if (raw.size <= 32) {
            raw.copyInto(out, destinationOffset = 32 - raw.size)
        } else {
            raw.copyInto(out, destinationOffset = 0, startIndex = raw.size - 32, endIndex = raw.size)
        }
        raw.fill(0)
        return out
    }
}
