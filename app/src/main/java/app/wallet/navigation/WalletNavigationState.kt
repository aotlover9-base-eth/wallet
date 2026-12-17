package app.wallet.navigation

enum class MainTab(val label: String) {
    HOME("Home"),
    ACTIVITY("Activity"),
    NFTS("NFTs"),
    SETTINGS("Settings"),
}

enum class RootFlow {
    SPLASH,
    ONBOARDING,
    LOCKED,
    MAIN,
}

sealed interface WalletRoute {
    val isSecretOrConfirmation: Boolean get() = false

    data object Splash : WalletRoute
    data object OnboardingWelcome : WalletRoute
    data object LockGate : WalletRoute
    data class MainTabRoot(val tab: MainTab) : WalletRoute
    data class DetailPlaceholder(
        val tab: MainTab,
        val title: String,
        val targetPhase: String,
    ) : WalletRoute
    data object DevPanel : WalletRoute
    data object ReceivePlaceholder : WalletRoute
    data object ViewPhrase : WalletRoute {
        override val isSecretOrConfirmation: Boolean = true
    }
    data object ChangePasscode : WalletRoute {
        override val isSecretOrConfirmation: Boolean = true
    }
    data object SecretPlaceholder : WalletRoute {
        override val isSecretOrConfirmation: Boolean = true
    }

    fun encode(): String = when (this) {
        Splash -> "splash"
        OnboardingWelcome -> "onboarding"
        LockGate -> "lock"
        is MainTabRoot -> "tab:${tab.name}"
        is DetailPlaceholder -> "detail:${tab.name}|$title|$targetPhase"
        DevPanel -> "dev_panel"
        ReceivePlaceholder -> "receive_placeholder"
        ViewPhrase -> "view_phrase"
        ChangePasscode -> "change_passcode"
        SecretPlaceholder -> "secret_placeholder"
    }

    companion object {
        fun decode(raw: String): WalletRoute = when {
            raw == "splash" -> Splash
            raw == "onboarding" -> OnboardingWelcome
            raw == "lock" -> LockGate
            raw == "dev_panel" -> DevPanel
            raw == "receive_placeholder" -> ReceivePlaceholder
            raw == "view_phrase" -> ViewPhrase
            raw == "change_passcode" -> ChangePasscode
            raw == "secret_placeholder" -> SecretPlaceholder
            raw.startsWith("tab:") -> {
                val tab = MainTab.entries.firstOrNull { it.name == raw.removePrefix("tab:") } ?: MainTab.HOME
                MainTabRoot(tab)
            }
            raw.startsWith("detail:") -> {
                val parts = raw.removePrefix("detail:").split("|", limit = 3)
                val tab = MainTab.entries.firstOrNull { it.name == parts.getOrNull(0) } ?: MainTab.HOME
                val title = parts.getOrNull(1) ?: "Details"
                val phase = parts.getOrNull(2) ?: "Later phase"
                DetailPlaceholder(tab, title, phase)
            }
            else -> MainTabRoot(MainTab.HOME)
        }
    }
}

object NavigationSanitizer {

    /**
     * Restores a saved back stack while guaranteeing that secret or confirmation screens
     * are never restored across process death or lock/unlock (ROADMAP.md §12.2).
     */
    fun sanitizeRestoredBackStack(
        stack: List<WalletRoute>,
        fallbackTab: MainTab,
    ): List<WalletRoute> {
        val filtered = stack.filterNot { it.isSecretOrConfirmation }
        return filtered.ifEmpty { listOf(WalletRoute.MainTabRoot(fallbackTab)) }
    }
}
