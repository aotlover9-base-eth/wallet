package app.wallet.blockchain.core

import org.junit.Assert.assertEquals
import org.junit.Test

class DerivationProfileTest {

    @Test
    fun derivationProfiles_formatExpectedPaths() {
        assertEquals("m/44'/60'/0'/0/0", DerivationProfile.EVM_STANDARD.pathFor(0))
        assertEquals("m/44'/60'/0'/0/4", DerivationProfile.EVM_STANDARD.pathFor(4))
        assertEquals("m/44'/60'/2'/0/0", DerivationProfile.EVM_LEDGER_LIVE.pathFor(2))
        assertEquals("m/44'/501'/0'/0'", DerivationProfile.SOLANA_STANDARD.pathFor(0))
        assertEquals("m/44'/501'/3'/0'", DerivationProfile.SOLANA_STANDARD.pathFor(3))
        assertEquals("m/44'/501'/1'", DerivationProfile.SOLANA_CHANGE_LESS.pathFor(1))
        assertEquals("m/44'/501'", DerivationProfile.SOLANA_LEGACY.pathFor(0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun derivationProfile_rejectsNegativeIndex() {
        DerivationProfile.EVM_STANDARD.pathFor(-1)
    }
}
