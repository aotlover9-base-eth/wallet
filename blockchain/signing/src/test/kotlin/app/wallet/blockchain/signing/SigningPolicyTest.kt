package app.wallet.blockchain.signing

import app.wallet.blockchain.core.SigningRequest
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.SecretPhrase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SigningPolicyTest {

    private val policy = SigningPolicy(mainnetSigningEnabled = false)
    private val engine = BouncyCastleSigningEngine(policy)

    private val abandonWords12 = listOf(
        "abandon", "abandon", "abandon", "abandon", "abandon", "abandon",
        "abandon", "abandon", "abandon", "abandon", "abandon", "about",
    )

    @Test
    fun evmMainnetChain_isRefused() {
        val req = SigningRequest.EvmTransaction(chainId = 1L, unsignedPayload = byteArrayOf(1, 2, 3))
        val res = policy.evaluate(req)
        assertTrue(res is AppResult.Failure)
        assertEquals("MAINNET_SIGNING_DISABLED", ((res as AppResult.Failure).error as AppError.Policy).rule)
    }

    @Test
    fun evmPreEip155_nullChainId_isRefused() {
        val req = SigningRequest.EvmTransaction(chainId = null, unsignedPayload = byteArrayOf(1, 2, 3))
        val res = policy.evaluate(req)
        assertTrue(res is AppResult.Failure)
        assertEquals("EVM_CHAIN_ID_REQUIRED", ((res as AppResult.Failure).error as AppError.Policy).rule)
    }

    @Test
    fun evmUserAddedChain_isTreatedAsRealValueAndRefused() {
        val req = SigningRequest.EvmTransaction(
            chainId = 11155111L,
            isUserAddedChain = true,
            unsignedPayload = byteArrayOf(1, 2, 3),
        )
        val res = policy.evaluate(req)
        assertTrue(res is AppResult.Failure)
        assertEquals("USER_ADDED_CHAIN_BLOCKED", ((res as AppResult.Failure).error as AppError.Policy).rule)
    }

    @Test
    fun evmTypedData_missingOrMainnetChainId_isRefused() {
        val missing = SigningRequest.EvmTypedData(domainChainId = null, messageHash32 = ByteArray(32))
        assertTrue(policy.evaluate(missing) is AppResult.Failure)

        val mainnet = SigningRequest.EvmTypedData(domainChainId = 1L, messageHash32 = ByteArray(32))
        assertTrue(policy.evaluate(mainnet) is AppResult.Failure)
    }

    @Test
    fun solanaMainnetOrUnverifiedOrUserAdded_isRefused() {
        val mainnet = SigningRequest.SolanaTransaction(
            genesisHash = "5eykt4UsFv8P8NJdTREpY1vzqKqZKvdpKuc147dw2N9d",
            clusterVerified = true,
            messageBytes = byteArrayOf(1, 2, 3),
        )
        assertTrue(policy.evaluate(mainnet) is AppResult.Failure)

        val unverified = SigningRequest.SolanaTransaction(
            genesisHash = TestnetAllowlist.SOLANA_DEVNET_GENESIS,
            clusterVerified = false,
            messageBytes = byteArrayOf(1, 2, 3),
        )
        assertEquals(
            "SOLANA_CLUSTER_UNVERIFIED",
            ((policy.evaluate(unverified) as AppResult.Failure).error as AppError.Policy).rule,
        )

        val userAdded = SigningRequest.SolanaTransaction(
            genesisHash = TestnetAllowlist.SOLANA_DEVNET_GENESIS,
            clusterVerified = true,
            isUserAddedChain = true,
            messageBytes = byteArrayOf(1, 2, 3),
        )
        assertEquals(
            "USER_ADDED_CHAIN_BLOCKED",
            ((policy.evaluate(userAdded) as AppResult.Failure).error as AppError.Policy).rule,
        )
    }

    @Test
    fun solanaOffChainMessage_refusesV0V1AndLegacyTransactionBytes() {
        val v0 = SigningRequest.SolanaOffChainMessage(
            genesisHash = TestnetAllowlist.SOLANA_DEVNET_GENESIS,
            clusterVerified = true,
            messageBytes = byteArrayOf(0x80.toByte(), 1, 0, 1),
        )
        assertEquals(
            "SOLANA_OFFCHAIN_TX_PAYLOAD",
            ((policy.evaluate(v0) as AppResult.Failure).error as AppError.Policy).rule,
        )

        val v1 = v0.copy(messageBytes = byteArrayOf(0x81.toByte(), 1, 0, 1))
        assertTrue(policy.evaluate(v1) is AppResult.Failure)

        val legacyTx = ByteArray(4 + 32 + 32).apply {
            this[0] = 1 // numRequiredSignatures
            this[1] = 0 // numReadonlySigned
            this[2] = 0 // numReadonlyUnsigned
            this[3] = 1 // accountCount
        }
        val legacy = v0.copy(messageBytes = legacyTx)
        assertTrue(policy.evaluate(legacy) is AppResult.Failure)

        val validOffChain = v0.copy(
            messageBytes = byteArrayOf(0xFF.toByte()) + "solana offchain hello".toByteArray(Charsets.US_ASCII),
        )
        assertTrue(policy.evaluate(validOffChain).isSuccess)
    }

    @Test
    fun signingEngine_enforcesPolicyInsideSign_andSignsAllowlistedTestPayloads() {
        val phrase = SecretPhrase(abandonWords12)
        Bip39Codec.withSeed(phrase) { seed ->
            val blocked = engine.sign(
                SigningRequest.EvmTransaction(chainId = 1L, unsignedPayload = "tx".toByteArray()),
                seed,
            )
            assertTrue(blocked is AppResult.Failure)

            val sepoliaOk = engine.sign(
                SigningRequest.EvmTransaction(chainId = 11155111L, unsignedPayload = "test-tx".toByteArray()),
                seed,
            )
            assertTrue(sepoliaOk is AppResult.Success)
            val evmSigned = (sepoliaOk as AppResult.Success).value
            assertEquals("0x9858EfFD232B4033E47d90003D41EC34EcaEda94", evmSigned.publicAddress)
            assertEquals(64, evmSigned.signature.size)

            val devnetOk = engine.sign(
                SigningRequest.SolanaTransaction(
                    genesisHash = TestnetAllowlist.SOLANA_DEVNET_GENESIS,
                    clusterVerified = true,
                    messageBytes = "test-sol-msg".toByteArray(),
                ),
                seed,
            )
            assertTrue(devnetOk is AppResult.Success)
            val solSigned = (devnetOk as AppResult.Success).value
            assertEquals("HAgk14JpMQLgt6rVgv7cBQFJWFto5Dqxi472uT3DKpqk", solSigned.publicAddress)
            assertEquals(64, solSigned.signature.size)
        }
    }
}
