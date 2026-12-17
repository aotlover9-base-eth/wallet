package app.wallet.dev

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.wallet.core.common.AppError
import app.wallet.core.designsystem.theme.ThemePreference
import app.wallet.core.designsystem.theme.WalletTheme
import app.wallet.core.ui.component.AssetRow
import app.wallet.core.ui.component.BannerSeverity
import app.wallet.core.ui.component.PrimaryButton
import app.wallet.core.ui.component.StateContainer
import app.wallet.core.ui.component.WarningBanner
import app.wallet.core.ui.state.DataFreshness
import app.wallet.core.ui.state.UiContentState

enum class DevPreviewMode(val label: String) {
    NONE("Live placeholder"),
    LOADING("Loading"),
    MOCK_CONTENT("Content (MOCK)"),
    EMPTY("Empty"),
    ERROR("Error"),
}

/**
 * Developer-only panel (`P2-T6`). Compiled only in the `dev` flavor; absent from `user` flavor.
 * Never exposes security settings, signing policy overrides, or secrets.
 */
object DevPanelProvider {
    const val isAvailable: Boolean = true

    @Composable
    fun DevPanelScreen(
        themePreference: ThemePreference,
        onThemeChange: (ThemePreference) -> Unit,
        previewMode: DevPreviewMode,
        onPreviewModeChange: (DevPreviewMode) -> Unit,
        onReset: () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val colors = WalletTheme.colors
        val spacing = WalletTheme.spacing

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            WarningBanner(
                severity = BannerSeverity.INFO,
                title = "DEV FLAVOR ONLY",
                message = "UI token and state previewer. Security settings and signing policy are not editable here.",
            )

            Text(
                text = "Theme",
                style = WalletTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                ThemePreference.entries.forEach { pref ->
                    OutlinedButton(
                        onClick = { onThemeChange(pref) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = spacing.minTouchTarget),
                        shape = WalletTheme.shapes.medium,
                    ) {
                        Text(
                            text = if (pref == themePreference) "[${pref.name}]" else pref.name,
                            style = WalletTheme.typography.caption,
                            color = if (pref == themePreference) colors.accent else colors.textSecondary,
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.borderHairline)

            Text(
                text = "StateContainer Preview",
                style = WalletTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                DevPreviewMode.entries.forEach { mode ->
                    OutlinedButton(
                        onClick = { onPreviewModeChange(mode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = spacing.minTouchTarget),
                        shape = WalletTheme.shapes.medium,
                    ) {
                        Text(
                            text = if (mode == previewMode) "Selected: ${mode.label}" else mode.label,
                            style = WalletTheme.typography.body,
                            color = if (mode == previewMode) colors.accent else colors.textPrimary,
                        )
                    }
                }
            }

            if (previewMode != DevPreviewMode.NONE) {
                val previewState: UiContentState<String> = when (previewMode) {
                    DevPreviewMode.NONE -> UiContentState.Loading
                    DevPreviewMode.LOADING -> UiContentState.Loading
                    DevPreviewMode.MOCK_CONTENT -> UiContentState.Content(
                        data = "MOCK",
                        freshness = DataFreshness.STALE,
                        lastUpdatedLabel = "MOCK preview",
                    )
                    DevPreviewMode.EMPTY -> UiContentState.Empty(
                        title = "No assets yet (MOCK)",
                        description = "Empty state preview for Phase 2.",
                    )
                    DevPreviewMode.ERROR -> UiContentState.Error(
                        AppError.Network("Simulated offline error (MOCK)", isOffline = true),
                    )
                }

                StateContainer(state = previewState, onRetry = {}) {
                    AssetRow(
                        symbol = "ETH",
                        name = "Ethereum (MOCK)",
                        chainName = "Sepolia",
                        formattedAmount = "0.0000",
                        fiatValue = "MOCK - no real value",
                        isTestnet = true,
                    )
                }
            }

            PrimaryButton(
                text = "Reset Preview State",
                onClick = onReset,
            )
        }
    }
}
