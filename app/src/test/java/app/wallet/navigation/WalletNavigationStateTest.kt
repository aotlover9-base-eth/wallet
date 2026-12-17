package app.wallet.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WalletNavigationStateTest {

    @Test
    fun sanitizeRestoredBackStack_removesSecretAndConfirmationRoutes() {
        val raw = listOf(
            WalletRoute.MainTabRoot(MainTab.HOME),
            WalletRoute.DetailPlaceholder(MainTab.HOME, "Asset", "Phase 8"),
            WalletRoute.SecretPlaceholder,
        )

        val restored = NavigationSanitizer.sanitizeRestoredBackStack(raw, MainTab.HOME)

        assertFalse(restored.any { it.isSecretOrConfirmation })
        assertEquals(2, restored.size)
        assertEquals(WalletRoute.DetailPlaceholder(MainTab.HOME, "Asset", "Phase 8"), restored.last())
    }

    @Test
    fun sanitizeRestoredBackStack_fallsBackToTabRootWhenEmpty() {
        val restored = NavigationSanitizer.sanitizeRestoredBackStack(
            stack = listOf(WalletRoute.SecretPlaceholder),
            fallbackTab = MainTab.SETTINGS,
        )

        assertEquals(listOf(WalletRoute.MainTabRoot(MainTab.SETTINGS)), restored)
    }

    @Test
    fun routeEncodeDecode_roundTripsTabAndDetailRoutes() {
        val detail = WalletRoute.DetailPlaceholder(MainTab.ACTIVITY, "Tx Details", "Phase 10")
        val decoded = WalletRoute.decode(detail.encode())
        assertEquals(detail, decoded)
    }
}
