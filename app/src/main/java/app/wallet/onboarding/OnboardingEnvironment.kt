package app.wallet.onboarding

import android.content.Context
import app.wallet.BuildConfig
import app.wallet.blockchain.signing.RealMnemonicService
import app.wallet.data.LocalWalletMetadataStore
import app.wallet.feature.onboarding.OnboardingStateMachine
import app.wallet.security.RealVaultService
import java.io.File

/**
 * Shared onboarding environment (`P5-T9`): both `dev` and `user` flavors now use the real
 * [RealMnemonicService], [RealVaultService] (`VaultManager`), and [LocalWalletMetadataStore].
 * `MAINNET_SIGNING` remains `false` in all variants.
 */
object OnboardingEnvironment {
    const val isAvailable: Boolean = true
    val isDevFlavor: Boolean = BuildConfig.FLAVOR == "dev"

    fun createMetadataStore(context: Context): LocalWalletMetadataStore =
        LocalWalletMetadataStore(File(context.filesDir, "wallet_metadata.bin"))

    fun createStateMachine(
        vaultService: RealVaultService,
        metadataStore: LocalWalletMetadataStore,
    ): OnboardingStateMachine = OnboardingStateMachine(
        mnemonicService = RealMnemonicService(),
        vaultService = vaultService,
        walletRepository = metadataStore,
    )
}
