package app.wallet.blockchain.signing

import app.wallet.blockchain.core.AccountBalanceChecker
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.domain.onboarding.SecretPhrase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletAccountDeriverTest {

    private val abandonWords12 = listOf(
        "abandon", "abandon", "abandon", "abandon", "abandon", "abandon",
        "abandon", "abandon", "abandon", "abandon", "abandon", "about",
    )

    @Test
    fun discoverAccounts_offlineReturnsIndexZeroOnly() {
        val phrase = SecretPhrase(abandonWords12)
        val discovered = Bip39Codec.withSeed(phrase) { seed ->
            WalletAccountDeriver.discoverAccounts(
                seed = seed,
                balanceChecker = AccountBalanceChecker { _, _ -> AppResult.Success(true) },
                gapLimit = 5,
                isOffline = true,
            )
        }

        assertEquals(listOf(0), discovered.map { it.accountIndex })
    }

    @Test
    fun discoverAccounts_onlineRespectsGapLimit5() {
        val phrase = SecretPhrase(abandonWords12)
        val activeAddresses = mutableSetOf<String>()

        Bip39Codec.withSeed(phrase) { seed ->
            activeAddresses += WalletAccountDeriver.deriveAccount(seed, 2).evmAddress
            activeAddresses += WalletAccountDeriver.deriveAccount(seed, 4).evmAddress

            val discovered = WalletAccountDeriver.discoverAccounts(
                seed = seed,
                balanceChecker = AccountBalanceChecker { evm, _ ->
                    AppResult.Success(evm in activeAddresses)
                },
                gapLimit = 5,
                isOffline = false,
            )

            assertEquals(listOf(0, 2, 4), discovered.map { it.accountIndex })
        }
    }

    @Test
    fun discoverAccounts_stopsGracefullyOnRpcFailure() {
        val phrase = SecretPhrase(abandonWords12)
        val discovered = Bip39Codec.withSeed(phrase) { seed ->
            WalletAccountDeriver.discoverAccounts(
                seed = seed,
                balanceChecker = AccountBalanceChecker { _, _ ->
                    AppResult.Failure(AppError.Network("offline"))
                },
                gapLimit = 5,
                isOffline = false,
            )
        }

        assertEquals(listOf(0), discovered.map { it.accountIndex })
    }

    @Test
    fun duplicateDetectionAndIndexAllocation_workCaseInsensitively() {
        assertEquals(0, WalletAccountDeriver.nextAccountIndex(emptySet()))
        assertEquals(3, WalletAccountDeriver.nextAccountIndex(setOf(0, 1, 2)))

        assertTrue(
            WalletAccountDeriver.isDuplicateWallet(
                firstEvmAddress = "0x9858effd232b4033e47d90003d41ec34ecaeda94",
                existingFirstEvmAddresses = setOf("0x9858EfFD232B4033E47d90003D41EC34EcaEda94"),
            ),
        )
        assertFalse(
            WalletAccountDeriver.isDuplicateWallet(
                firstEvmAddress = "0x0000000000000000000000000000000000000001",
                existingFirstEvmAddresses = setOf("0x9858EfFD232B4033E47d90003D41EC34EcaEda94"),
            ),
        )
    }
}
