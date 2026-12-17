package app.wallet

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.wallet.core.designsystem.theme.ThemePreference
import app.wallet.core.designsystem.theme.WalletTheme
import app.wallet.core.designsystem.token.DarkWalletColors
import app.wallet.core.security.AppLockController
import app.wallet.core.security.AutoLockTimeout
import app.wallet.core.ui.component.BannerSeverity
import app.wallet.core.ui.component.PrimaryButton
import app.wallet.core.ui.component.StateContainer
import app.wallet.core.ui.component.WarningBanner
import app.wallet.core.ui.state.UiContentState
import app.wallet.dev.DevPanelProvider
import app.wallet.dev.DevPreviewMode
import app.wallet.feature.onboarding.OnboardingFlowHost
import app.wallet.navigation.MainTab
import app.wallet.navigation.NavigationSanitizer
import app.wallet.navigation.RootFlow
import app.wallet.navigation.WalletRoute
import app.wallet.onboarding.OnboardingEnvironment
import app.wallet.security.ChangePasscodeScreen
import app.wallet.security.LockGateScreen
import app.wallet.security.RealVaultService
import app.wallet.security.ViewPhraseScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val lockController = AppLockController(initialLocked = false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkScrim = DarkWalletColors.bgCanvas.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim),
        )
        setContent {
            var themePreference by rememberSaveable { mutableStateOf(ThemePreference.DARK) }
            WalletTheme(themePreference = themePreference) {
                WalletAppShell(
                    lockController = lockController,
                    themePreference = themePreference,
                    onThemeChange = { themePreference = it },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lockController.onForeground()
    }

    override fun onStop() {
        super.onStop()
        lockController.onBackground()
    }
}

@Composable
private fun WalletAppShell(
    lockController: AppLockController,
    themePreference: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit,
) {
    val context = LocalContext.current
    val vaultService = remember(context) { RealVaultService.create(context) }
    val metadataStore = remember(context) { OnboardingEnvironment.createMetadataStore(context) }

    val controllerLocked by lockController.isLocked.collectAsState()
    val lockTimeout by lockController.timeout.collectAsState()

    var rootFlow by rememberSaveable {
        mutableStateOf(
            if (vaultService.hasVault()) RootFlow.LOCKED else RootFlow.MAIN,
        )
    }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var devPreviewMode by rememberSaveable { mutableStateOf(DevPreviewMode.NONE) }
    var backupPendingWarning by rememberSaveable {
        mutableStateOf(metadataStore.load()?.backupPendingWarning ?: false)
    }

    val effectiveFlow = if (controllerLocked && vaultService.hasVault()) RootFlow.LOCKED else rootFlow

    var homeStack by rememberSaveable(stateSaver = routeListSaver(MainTab.HOME)) {
        mutableStateOf(listOf(WalletRoute.MainTabRoot(MainTab.HOME)))
    }
    var activityStack by rememberSaveable(stateSaver = routeListSaver(MainTab.ACTIVITY)) {
        mutableStateOf(listOf(WalletRoute.MainTabRoot(MainTab.ACTIVITY)))
    }
    var nftsStack by rememberSaveable(stateSaver = routeListSaver(MainTab.NFTS)) {
        mutableStateOf(listOf(WalletRoute.MainTabRoot(MainTab.NFTS)))
    }
    var settingsStack by rememberSaveable(stateSaver = routeListSaver(MainTab.SETTINGS)) {
        mutableStateOf(listOf(WalletRoute.MainTabRoot(MainTab.SETTINGS)))
    }

    fun stackFor(tab: MainTab): List<WalletRoute> = when (tab) {
        MainTab.HOME -> homeStack
        MainTab.ACTIVITY -> activityStack
        MainTab.NFTS -> nftsStack
        MainTab.SETTINGS -> settingsStack
    }

    fun setStackFor(tab: MainTab, stack: List<WalletRoute>) {
        when (tab) {
            MainTab.HOME -> homeStack = stack
            MainTab.ACTIVITY -> activityStack = stack
            MainTab.NFTS -> nftsStack = stack
            MainTab.SETTINGS -> settingsStack = stack
        }
    }

    fun pushOnCurrentTab(route: WalletRoute) {
        setStackFor(currentTab, stackFor(currentTab) + route)
    }

    fun popCurrentTab() {
        val current = stackFor(currentTab)
        if (current.size > 1) {
            setStackFor(currentTab, current.dropLast(1))
        }
    }

    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = colors.bgCanvas,
        bottomBar = {
            if (effectiveFlow == RootFlow.MAIN) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = colors.borderHairline)
                    NavigationBar(
                        containerColor = colors.bgSurface,
                        tonalElevation = 0.dp,
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Text(
                                        text = tab.label.take(1),
                                        style = WalletTheme.typography.monoTabular,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = WalletTheme.typography.caption,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.accent,
                                    selectedTextColor = colors.accent,
                                    unselectedIconColor = colors.textSecondary,
                                    unselectedTextColor = colors.textSecondary,
                                    indicatorColor = colors.accentSubtle,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                WarningBanner(
                    severity = BannerSeverity.CAUTION,
                    message = stringResource(R.string.banner_testnet),
                )
                if (backupPendingWarning) {
                    WarningBanner(
                        severity = BannerSeverity.DANGER,
                        title = "Backup pending",
                        message = "Recovery phrase backup was skipped. Complete backup before holding funds.",
                    )
                }
                Text(
                    text = stringResource(R.string.status_mainnet_signing, BuildConfig.MAINNET_SIGNING.toString()) +
                        " | ${BuildConfig.FLAVOR}/${BuildConfig.BUILD_TYPE}",
                    style = WalletTheme.typography.monoTabular,
                    color = colors.textSecondary,
                )
            }

            when (effectiveFlow) {
                RootFlow.SPLASH -> PlaceholderGateScreen(
                    title = "Splash",
                    description = "System splash entry. Routes to Onboarding, Lock, or Main.",
                    primaryLabel = "Continue to Onboarding",
                    onPrimary = { rootFlow = RootFlow.ONBOARDING },
                    secondaryLabel = "Open Main Shell",
                    onSecondary = { rootFlow = RootFlow.MAIN },
                )

                RootFlow.ONBOARDING -> {
                    val onboardingMachine = remember(vaultService, metadataStore) {
                        OnboardingEnvironment.createStateMachine(vaultService, metadataStore)
                    }
                    OnboardingFlowHost(
                        stateMachine = onboardingMachine,
                        isOnboardingAvailable = OnboardingEnvironment.isAvailable,
                        isDevFlavor = OnboardingEnvironment.isDevFlavor,
                        onCompleted = { pendingWarning ->
                            backupPendingWarning = pendingWarning
                            lockController.unlock()
                            rootFlow = RootFlow.MAIN
                        },
                        onExitToShell = { rootFlow = RootFlow.MAIN },
                    )
                }

                RootFlow.LOCKED -> LockGateScreen(
                    hasVault = vaultService.hasVault(),
                    vaultService = vaultService,
                    onUnlocked = {
                        MainTab.entries.forEach { tab ->
                            setStackFor(tab, NavigationSanitizer.sanitizeRestoredBackStack(stackFor(tab), tab))
                        }
                        lockController.unlock()
                        rootFlow = RootFlow.MAIN
                    },
                )

                RootFlow.MAIN -> {
                    val activeStack = stackFor(currentTab)
                    NavDisplay(
                        backStack = activeStack,
                        onBack = { popCurrentTab() },
                        entryProvider = { route ->
                            NavEntry(route) {
                                when (route) {
                                    is WalletRoute.MainTabRoot -> MainTabScreen(
                                        tab = route.tab,
                                        hasVault = vaultService.hasVault(),
                                        lockTimeout = lockTimeout,
                                        onLockTimeoutChange = { lockController.setTimeout(it) },
                                        onOpenDetail = { title, phase ->
                                            pushOnCurrentTab(WalletRoute.DetailPlaceholder(route.tab, title, phase))
                                        },
                                        onOpenReceive = { pushOnCurrentTab(WalletRoute.ReceivePlaceholder) },
                                        onOpenViewPhrase = { pushOnCurrentTab(WalletRoute.ViewPhrase) },
                                        onOpenChangePasscode = { pushOnCurrentTab(WalletRoute.ChangePasscode) },
                                        onRemoveWallet = {
                                            vaultService.removePrimaryWallet()
                                            metadataStore.clearAll()
                                            backupPendingWarning = false
                                            lockController.unlock()
                                            MainTab.entries.forEach { tab ->
                                                setStackFor(tab, listOf(WalletRoute.MainTabRoot(tab)))
                                            }
                                            rootFlow = RootFlow.ONBOARDING
                                        },
                                        onLockApp = {
                                            lockController.lockNow()
                                            rootFlow = RootFlow.LOCKED
                                        },
                                        onOpenOnboarding = { rootFlow = RootFlow.ONBOARDING },
                                        onOpenDevPanel = {
                                            if (DevPanelProvider.isAvailable) {
                                                pushOnCurrentTab(WalletRoute.DevPanel)
                                            }
                                        },
                                    )

                                    is WalletRoute.DetailPlaceholder -> DetailPlaceholderScreen(
                                        title = route.title,
                                        targetPhase = route.targetPhase,
                                        onBack = { popCurrentTab() },
                                    )

                                    WalletRoute.ReceivePlaceholder -> DetailPlaceholderScreen(
                                        title = "Receive (Testnet Only)",
                                        targetPhase = "Phase 9 (TESTNET BUILD - do not send real funds, MAINNET_SIGNING=false)",
                                        onBack = { popCurrentTab() },
                                    )

                                    WalletRoute.ViewPhrase -> ViewPhraseScreen(
                                        vaultService = vaultService,
                                        onBack = { popCurrentTab() },
                                    )

                                    WalletRoute.ChangePasscode -> ChangePasscodeScreen(
                                        vaultService = vaultService,
                                        onSuccess = { popCurrentTab() },
                                        onBack = { popCurrentTab() },
                                    )

                                    WalletRoute.DevPanel -> Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                    ) {
                                        DevPanelProvider.DevPanelScreen(
                                            themePreference = themePreference,
                                            onThemeChange = onThemeChange,
                                            previewMode = devPreviewMode,
                                            onPreviewModeChange = { devPreviewMode = it },
                                            onReset = {
                                                onThemeChange(ThemePreference.DARK)
                                                devPreviewMode = DevPreviewMode.NONE
                                            },
                                        )
                                        OutlinedButton(
                                            onClick = { popCurrentTab() },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = spacing.md)
                                                .defaultMinSize(minHeight = spacing.minTouchTarget),
                                            shape = WalletTheme.shapes.medium,
                                        ) {
                                            Text("Back", color = colors.textPrimary)
                                        }
                                    }

                                    WalletRoute.SecretPlaceholder,
                                    WalletRoute.Splash,
                                    WalletRoute.OnboardingWelcome,
                                    WalletRoute.LockGate -> Unit
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabScreen(
    tab: MainTab,
    hasVault: Boolean,
    lockTimeout: AutoLockTimeout,
    onLockTimeoutChange: (AutoLockTimeout) -> Unit,
    onOpenDetail: (title: String, targetPhase: String) -> Unit,
    onOpenReceive: () -> Unit,
    onOpenViewPhrase: () -> Unit,
    onOpenChangePasscode: () -> Unit,
    onRemoveWallet: () -> Unit,
    onLockApp: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenDevPanel: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing
    var confirmRemove by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = tab.label,
            style = WalletTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )

        when (tab) {
            MainTab.HOME -> {
                StateContainer(
                    state = UiContentState.Empty(
                        title = if (hasVault) "Testnet vault active" else "No wallet configured",
                        description = if (hasVault) {
                            "Portfolio balances arrive in Phase 8. Signing is restricted to testnets (MAINNET_SIGNING=false)."
                        } else {
                            "Create or import a testnet wallet in Onboarding."
                        },
                    ),
                ) {}
                PrimaryButton(
                    text = "Receive (Testnet Placeholder)",
                    onClick = onOpenReceive,
                )
                OutlinedButton(
                    onClick = { onOpenDetail("Send", "Phase 9") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = spacing.minTouchTarget),
                    shape = WalletTheme.shapes.medium,
                ) {
                    Text("Preview Send Flow (Phase 9)", color = colors.textPrimary)
                }
                OutlinedButton(
                    onClick = onOpenOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = spacing.minTouchTarget),
                    shape = WalletTheme.shapes.medium,
                ) {
                    Text("Open Onboarding", color = colors.textPrimary)
                }
            }

            MainTab.ACTIVITY -> {
                StateContainer(
                    state = UiContentState.Empty(
                        title = "Transaction history arrives in Phase 10",
                        description = "Pending tracking, confirmations, and explorer links will appear here.",
                    ),
                ) {}
                PrimaryButton(
                    text = "Preview Tx Details (Phase 10)",
                    onClick = { onOpenDetail("Transaction Details", "Phase 10") },
                )
            }

            MainTab.NFTS -> {
                StateContainer(
                    state = UiContentState.Empty(
                        title = "NFT gallery arrives in Phase 11",
                        description = "Hardened media loading and view-only/transfer flows arrive in Phase 11.",
                    ),
                ) {}
            }

            MainTab.SETTINGS -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = WalletTheme.shapes.medium,
                    color = colors.bgSurface,
                    border = BorderStroke(1.dp, colors.borderHairline),
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Text(
                            text = "Security",
                            style = WalletTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Auto-lock timeout",
                            style = WalletTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            AutoLockTimeout.entries.forEach { option ->
                                val selected = option == lockTimeout
                                OutlinedButton(
                                    onClick = { onLockTimeoutChange(option) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = spacing.minTouchTarget),
                                    shape = WalletTheme.shapes.small,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) colors.accent else colors.borderHairline,
                                    ),
                                ) {
                                    Text(
                                        text = option.label.take(4),
                                        style = WalletTheme.typography.caption,
                                        color = if (selected) colors.accent else colors.textSecondary,
                                    )
                                }
                            }
                        }

                        if (hasVault) {
                            PrimaryButton(text = "Lock App", onClick = onLockApp)
                            OutlinedButton(
                                onClick = onOpenViewPhrase,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = spacing.minTouchTarget),
                                shape = WalletTheme.shapes.medium,
                            ) {
                                Text("View Recovery Phrase", color = colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = onOpenChangePasscode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = spacing.minTouchTarget),
                                shape = WalletTheme.shapes.medium,
                            ) {
                                Text("Change Passcode", color = colors.textPrimary)
                            }
                            if (!confirmRemove) {
                                OutlinedButton(
                                    onClick = { confirmRemove = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = spacing.minTouchTarget),
                                    shape = WalletTheme.shapes.medium,
                                    border = BorderStroke(1.dp, colors.danger),
                                ) {
                                    Text("Remove Wallet", color = colors.danger)
                                }
                            } else {
                                WarningBanner(
                                    severity = BannerSeverity.DANGER,
                                    title = "Confirm wallet removal",
                                    message = "This deletes the encrypted vault and Keystore keys from this device.",
                                )
                                PrimaryButton(
                                    text = "Confirm Delete Vault",
                                    onClick = {
                                        confirmRemove = false
                                        onRemoveWallet()
                                    },
                                )
                            }
                        }

                        if (DevPanelProvider.isAvailable) {
                            OutlinedButton(
                                onClick = onOpenDevPanel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = spacing.minTouchTarget),
                                shape = WalletTheme.shapes.medium,
                            ) {
                                Text("Developer Panel (dev only)", color = colors.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailPlaceholderScreen(
    title: String,
    targetPhase: String,
    onBack: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = title,
            style = WalletTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "Implementation arrives in $targetPhase.",
            style = WalletTheme.typography.body,
            color = colors.textSecondary,
        )
        Spacer(modifier = Modifier.weight(1f))
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = spacing.minTouchTarget),
            shape = WalletTheme.shapes.medium,
        ) {
            Text("Back", color = colors.textPrimary)
        }
    }
}

@Composable
private fun PlaceholderGateScreen(
    title: String,
    description: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = title,
            style = WalletTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = description,
            style = WalletTheme.typography.body,
            color = colors.textSecondary,
        )
        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(text = primaryLabel, onClick = onPrimary)
        if (secondaryLabel != null && onSecondary != null) {
            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = spacing.minTouchTarget),
                    shape = WalletTheme.shapes.medium,
                ) {
                    Text(secondaryLabel, color = colors.textPrimary)
                }
            }
        }
    }
}

private fun routeListSaver(tab: MainTab) = listSaver<List<WalletRoute>, String>(
    save = { list ->
        NavigationSanitizer.sanitizeRestoredBackStack(list, tab).map { it.encode() }
    },
    restore = { saved ->
        val decoded = saved.map { WalletRoute.decode(it) }
        NavigationSanitizer.sanitizeRestoredBackStack(decoded, tab)
    },
)
