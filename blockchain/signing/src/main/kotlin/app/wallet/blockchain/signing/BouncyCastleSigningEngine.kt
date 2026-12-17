package app.wallet.blockchain.signing

import app.wallet.blockchain.core.ChainFamily
import app.wallet.blockchain.core.SigningEngine
import app.wallet.blockchain.core.SigningRequest
import app.wallet.blockchain.core.SignedPayload
import app.wallet.core.common.AppResult
import org.bouncycastle.asn1.sec.SECNamedCurves
import org.bouncycastle.crypto.digests.KeccakDigest
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.params.ECDomainParameters
import org.bouncycastle.crypto.params.ECPrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.signers.ECDSASigner
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.bouncycastle.crypto.signers.HMacDSAKCalculator
import java.math.BigInteger
import java.nio.ByteBuffer

/**
 * Bouncy Castle [SigningEngine] enforcing [SigningPolicy] inside [sign] (`P5-T6`).
 */
class BouncyCastleSigningEngine(
    private val policy: SigningPolicy,
) : SigningEngine {

    private val secp256k1Params: ECDomainParameters by lazy {
        val curve = SECNamedCurves.getByName("secp256k1")
        ECDomainParameters(curve.curve, curve.g, curve.n, curve.h)
    }

    override fun engineName(): String = "BouncyCastle-1.87"

    override fun sign(request: SigningRequest, seed: ByteArray): AppResult<SignedPayload> {
        val policyResult = policy.evaluate(request)
        if (policyResult is AppResult.Failure) {
            return policyResult
        }

        return when (request) {
            is SigningRequest.EvmTransaction -> signEvmDigest(
                digest32 = keccak256(request.unsignedPayload),
                request = request,
                seed = seed,
            )
            is SigningRequest.EvmTypedData -> signEvmDigest(
                digest32 = request.messageHash32,
                request = request,
                seed = seed,
            )
            is SigningRequest.EvmPersonalSign -> signEvmDigest(
                digest32 = keccak256(request.message),
                request = request,
                seed = seed,
            )
            is SigningRequest.SolanaTransaction -> signSolanaBytes(
                bytes = request.messageBytes,
                request = request,
                seed = seed,
            )
            is SigningRequest.SolanaOffChainMessage -> signSolanaBytes(
                bytes = request.messageBytes,
                request = request,
                seed = seed,
            )
        }
    }

    private fun signEvmDigest(
        digest32: ByteArray,
        request: SigningRequest,
        seed: ByteArray,
    ): AppResult<SignedPayload> {
        require(request.profile.family == ChainFamily.EVM)
        val path = request.profile.pathFor(request.accountIndex)
        val privKey = HdKeyDerivation.deriveEvmPrivateKeyBytes(seed, path)
        return try {
            val privInt = BigInteger(1, privKey)
            val signer = ECDSASigner(HMacDSAKCalculator(SHA256Digest()))
            signer.init(true, ECPrivateKeyParameters(privInt, secp256k1Params))
            val sig = signer.generateSignature(digest32)
            val r = toFixed32(sig[0])
            val halfN = secp256k1Params.n.shiftRight(1)
            val sVal = if (sig[1] > halfN) secp256k1Params.n.subtract(sig[1]) else sig[1]
            val s = toFixed32(sVal)

            val pubUncompressed = secp256k1Params.g.multiply(privInt).normalize().getEncoded(false)
            val address = AddressEncoder.eip55Address(pubUncompressed)
            AppResult.Success(SignedPayload(signature = r + s, publicAddress = address))
        } finally {
            privKey.fill(0)
        }
    }

    private fun signSolanaBytes(
        bytes: ByteArray,
        request: SigningRequest,
        seed: ByteArray,
    ): AppResult<SignedPayload> {
        require(request.profile.family == ChainFamily.SOLANA)
        val path = request.profile.pathFor(request.accountIndex)
        val privKey = HdKeyDerivation.deriveSolanaPrivateKeyBytes(seed, path)
        return try {
            val params = Ed25519PrivateKeyParameters(privKey, 0)
            val signer = Ed25519Signer()
            signer.init(true, params)
            signer.update(bytes, 0, bytes.size)
            val signature = signer.generateSignature()
            val address = AddressEncoder.base58Encode(params.generatePublicKey().encoded)
            AppResult.Success(SignedPayload(signature = signature, publicAddress = address))
        } finally {
            privKey.fill(0)
        }
    }

    private fun keccak256(data: ByteArray): ByteArray {
        val d = KeccakDigest(256)
        d.update(data, 0, data.size)
        return ByteArray(d.digestSize).also { d.doFinal(it, 0) }
    }

    private fun toFixed32(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        val out = ByteArray(32)
        if (raw.size <= 32) {
            raw.copyInto(out, destinationOffset = 32 - raw.size)
        } else {
            raw.copyInto(out, destinationOffset = 0, startIndex = raw.size - 32, endIndex = raw.size)
        }
        return out
    }
}
