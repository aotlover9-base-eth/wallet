package app.wallet

import org.junit.Assert.assertFalse
import org.junit.Test

class MainnetSigningLockTest {

    @Test
    fun mainnetSigning_isDisabledInAllVariants() {
        assertFalse(
            "MAINNET_SIGNING must remain false until Phase 15 release gates pass.",
            BuildConfig.MAINNET_SIGNING,
        )
    }
}
