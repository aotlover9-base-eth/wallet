package app.wallet.blockchain.signing

import app.wallet.blockchain.core.DerivationProfile
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.SecretPhrase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Bip39AndDerivationVectorTest {

    private val abandonWords12 = listOf(
        "abandon", "abandon", "abandon", "abandon", "abandon", "abandon",
        "abandon", "abandon", "abandon", "abandon", "abandon", "about",
    )

    private val abandonWords24 = List(23) { "abandon" } + "art"

    @Test
    fun bip39_allZeroEntropy128And256_matchOfficialVectors() {
        val phrase12 = (Bip39Codec.entropyToMnemonic(ByteArray(16)) as AppResult.Success).value
        val actual12 = (0 until phrase12.wordCount).map { phrase12.wordAt(it) }
        assertEquals(abandonWords12, actual12)

        val phrase24 = (Bip39Codec.entropyToMnemonic(ByteArray(32)) as AppResult.Success).value
        val actual24 = (0 until phrase24.wordCount).map { phrase24.wordAt(it) }
        assertEquals(abandonWords24, actual24)

        val decoded16 = (Bip39Codec.mnemonicToEntropy(abandonWords12) as AppResult.Success).value
        assertArrayEquals(ByteArray(16), decoded16)
    }

    @Test
    fun abandonPhrase_derivesPublishedEvmAndSolanaIndex0Addresses() {
        val phrase = SecretPhrase(abandonWords12)
        val account0 = Bip39Codec.withSeed(phrase) { seed ->
            WalletAccountDeriver.deriveAccount(
                seed = seed,
                accountIndex = 0,
                evmProfile = DerivationProfile.EVM_STANDARD,
                solanaProfile = DerivationProfile.SOLANA_STANDARD,
            )
        }

        assertEquals("0x9858EfFD232B4033E47d90003D41EC34EcaEda94", account0.evmAddress)
        assertEquals("m/44'/60'/0'/0/0", account0.evmPath)
        assertEquals("HAgk14JpMQLgt6rVgv7cBQFJWFto5Dqxi472uT3DKpqk", account0.solanaAddress)
        assertEquals("m/44'/501'/0'/0'", account0.solanaPath)
    }

    @Test
    fun withSeed_wipesSeedBufferAfterScope() {
        val phrase = SecretPhrase(abandonWords12)
        lateinit var capturedSeedRef: ByteArray

        Bip39Codec.withSeed(phrase) { seed ->
            capturedSeedRef = seed
            assertTrue(seed.any { it != 0.toByte() })
        }

        assertTrue(capturedSeedRef.all { it == 0.toByte() })
    }

    @Test
    fun passphrase_producesDifferentEvmAndSolanaAddresses() {
        val phrase = SecretPhrase(abandonWords12)
        val noPass = Bip39Codec.withSeed(phrase) { seed ->
            WalletAccountDeriver.deriveAccount(seed, 0)
        }
        val withPass = Bip39Codec.withSeed(phrase, "TREZOR".toCharArray()) { seed ->
            WalletAccountDeriver.deriveAccount(seed, 0)
        }

        assertNotEquals(noPass.evmAddress, withPass.evmAddress)
        assertNotEquals(noPass.solanaAddress, withPass.solanaAddress)
    }

    @Test
    fun derivation_isDeterministicAndDistinctAcrossIndexesAndProfiles() {
        val phrase = SecretPhrase(abandonWords12)
        Bip39Codec.withSeed(phrase) { seed ->
            val std = (0..4).map { WalletAccountDeriver.deriveAccount(seed, it) }
            val stdAgain = (0..4).map { WalletAccountDeriver.deriveAccount(seed, it) }
            assertEquals(std, stdAgain)
            assertEquals(5, std.map { it.evmAddress }.toSet().size)
            assertEquals(5, std.map { it.solanaAddress }.toSet().size)

            val ledgerLive1 = WalletAccountDeriver.deriveAccount(
                seed = seed,
                accountIndex = 1,
                evmProfile = DerivationProfile.EVM_LEDGER_LIVE,
                solanaProfile = DerivationProfile.SOLANA_CHANGE_LESS,
            )
            assertNotEquals(std[1].evmAddress, ledgerLive1.evmAddress)
            assertNotEquals(std[1].solanaAddress, ledgerLive1.solanaAddress)
        }
    }

    @Test
    fun validation_rejectsInvalidChecksumUnknownWordWithIndexAndBadLength() = runBlocking {
        val service = RealMnemonicService()

        val badChecksum = service.validateMnemonic(List(12) { "abandon" })
        assertTrue(badChecksum is AppResult.Failure)
        assertEquals("checksum", ((badChecksum as AppResult.Failure).error as AppError.Validation).field)

        val unknownWord = service.validateMnemonic(abandonWords12.dropLast(1) + "notaword")
        assertTrue(unknownWord is AppResult.Failure)
        val unknownErr = (unknownWord as AppResult.Failure).error as AppError.Validation
        assertEquals("word_12", unknownErr.field)
        assertTrue(unknownErr.message.contains("12"))

        val badLength = service.validateMnemonic(listOf("abandon", "about"))
        assertTrue(badLength is AppResult.Failure)
    }

    @Test
    fun generateMnemonic_producesValid12And24WordPhrases() = runBlocking {
        val service = RealMnemonicService()
        val p12 = (service.generateMnemonic(12) as AppResult.Success).value
        assertEquals(12, p12.wordCount)
        val p24 = (service.generateMnemonic(24) as AppResult.Success).value
        assertEquals(24, p24.wordCount)
        p12.wipe()
        p24.wipe()
    }
}
