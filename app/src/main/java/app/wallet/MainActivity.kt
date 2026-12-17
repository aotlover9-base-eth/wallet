package app.wallet

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.wallet.core.designsystem.theme.ThemePreference
import app.wallet.core.designsystem.theme.WalletTheme
import app.wallet.core.designsystem.token.DarkWalletColors
import app.wallet.core.ui.component.BannerSeverity
import app.wallet.core.ui.component.PrimaryButton
import app.wallet.core.ui.component.StateContainer
import app.wallet.core.ui.component.WarningBanner
import app.wallet.core.ui.security.SecureScreen
import app.wallet.core.ui.state.UiContentState
import app.wallet.dev.DevPanelProvider
import app.wallet.dev.DevPreviewMode
import app.wallet.feature.onboarding.OnboardingFlowHost
import app.wallet.navigation.MainTab
import app.wallet.navigation.NavigationSanitizer
import app.wallet.navigation.RootFlow
import app.wallet.navigation.WalletRoute
import app.wallet.onboarding.OnboardingEnvironment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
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
                    themePreference = themePreference,
                    onThemeChange = { themePreference = it },
                )
            }
        }
    }
}

@Composable
private fun WalletAppShell(
    themePreference: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit,
) {
    var rootFlow by rememberSaveable { mutableStateOf(RootFlow.MAIN) }
    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var devPreviewMode by rememberSaveable { mutableStateOf(DevPreviewMode.NONE) }
    var backupPendingWarning by rememberSaveable { mutableStateOf(false) }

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
            if (rootFlow == RootFlow.MAIN) {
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

            when (rootFlow) {
                RootFlow.SPLASH -> PlaceholderGateScreen(
                    title = "Splash",
                    description = "System splash entry. Routes to Onboarding, Lock, or Main.",
                    primaryLabel = "Continue to Onboarding",
                    onPrimary = { rootFlow = RootFlow.ONBOARDING },
                    secondaryLabel = "Open Main Shell",
                    onSecondary = { rootFlow = RootFlow.MAIN },
                )

                RootFlow.ONBOARDING -> {
                    val onboardingMachine = remember { OnboardingEnvironment.createStateMachine() }
                    OnboardingFlowHost(
                        stateMachine = onboardingMachine,
                        isOnboardingAvailable = OnboardingEnvironment.isAvailable,
                        isDevFlavor = OnboardingEnvironment.isDevFlavor,
                        onCompleted = { pendingWarning ->
                            backupPendingWarning = pendingWarning
                            rootFlow = RootFlow.MAIN
                        },
                        onExitToShell = { rootFlow = RootFlow.MAIN },
                    )
                }

                RootFlow.LOCKED -> {
                    SecureScreen(enabled = true)
                    PlaceholderGateScreen(
                        title = "App Locked (Phase 5)",
                        description = "Passcode and biometric unlock arrive in Phase 5. Unlocking restores non-secret tabs only.",
                        primaryLabel = "Unlock to Main",
                        onPrimary = {
                            MainTab.entries.forEach { tab ->
                                setStackFor(tab, NavigationSanitizer.sanitizeRestoredBackStack(stackFor(tab), tab))
                            }
                            rootFlow = RootFlow.MAIN
                        },
                    )
                }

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
                                        onOpenDetail = { title, phase ->
                                            pushOnCurrentTab(WalletRoute.DetailPlaceholder(route.tab, title, phase))
                                        },
                                        onLockApp = { rootFlow = RootFlow.LOCKED },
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
    onOpenDetail: (title: String, targetPhase: String) -> Unit,
    onLockApp: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenDevPanel: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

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
                        title = "Portfolio arrives in Phase 8",
                        description = "No wallet is configured in this Phase 2 navigation shell. Balances are never faked as zero.",
                    ),
                ) {}
                PrimaryButton(
                    text = "Preview Send Flow (Phase 9)",
                    onClick = { onOpenDetail("Send", "Phase 9") },
                )
                OutlinedButton(
                    onClick = onOpenOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = spacing.minTouchTarget),
                    shape = WalletTheme.shapes.medium,
                ) {
                    Text("Preview Onboarding (Phase 3)", color = colors.textPrimary)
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
                            text = "Settings & Security",
                            style = WalletTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        PrimaryButton(
                            text = "Lock App (Preview Lock Gate)",
                            onClick = onLockApp,
                        )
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
            text = "$title ($targetPhase)",
            style = WalletTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "Per-tab Navigation 3 back stack placeholder. Implementation arrives in $targetPhase.",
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
