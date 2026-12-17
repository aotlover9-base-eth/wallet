package app.wallet.core.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class WalletFormattersTest {

    @Test
    fun formatAddress_compactsLongAddressWithMiddleEllipsis() {
        val addr = "0x9858EfFD232B4033E47d90003D41EC34EcaEda94"
        assertEquals("0x9858\u2026aEda94", WalletFormatters.formatAddress(addr, compact = true))
        assertEquals(addr, WalletFormatters.formatAddress(addr, compact = false))
    }

    @Test
    fun formatAddress_keepsShortAddressIntact() {
        assertEquals("0x1234", WalletFormatters.formatAddress("0x1234", compact = true))
    }

    @Test
    fun formatAmountWithSymbol_appendsSymbolCleanly() {
        assertEquals("1.2500 ETH", WalletFormatters.formatAmountWithSymbol("1.2500", "ETH"))
        assertEquals("0.0000", WalletFormatters.formatAmountWithSymbol("0.0000", ""))
    }
}
