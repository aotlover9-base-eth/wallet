package app.wallet.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.wallet.core.common.AppError
import app.wallet.core.designsystem.theme.ThemePreference
import app.wallet.core.designsystem.theme.WalletTheme
import app.wallet.core.ui.format.WalletFormatters
import app.wallet.core.ui.state.AppErrorMessageMapper
import app.wallet.core.ui.state.DataFreshness
import app.wallet.core.ui.state.UiContentState

enum class BannerSeverity {
    INFO,
    CAUTION,
    DANGER,
}

@Composable
fun WarningBanner(
    severity: BannerSeverity,
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    val (containerColor, accentColor, labelPrefix) = when (severity) {
        BannerSeverity.INFO -> Triple(colors.infoContainer, colors.info, "INFO")
        BannerSeverity.CAUTION -> Triple(colors.warningContainer, colors.warning, "CAUTION")
        BannerSeverity.DANGER -> Triple(colors.dangerContainer, colors.danger, "DANGER")
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (severity == BannerSeverity.DANGER) {
                    liveRegion = LiveRegionMode.Polite
                }
            },
        shape = WalletTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, accentColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = if (title != null) "$labelPrefix: $title" else labelPrefix,
                style = WalletTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = accentColor,
            )
            Text(
                text = message,
                style = WalletTheme.typography.body,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
fun AmountText(
    formattedAmount: String,
    symbol: String,
    modifier: Modifier = Modifier,
    style: TextStyle = WalletTheme.typography.monoTabular,
    color: androidx.compose.ui.graphics.Color = WalletTheme.colors.textPrimary,
) {
    Text(
        text = WalletFormatters.formatAmountWithSymbol(formattedAmount, symbol),
        style = style.copy(fontFeatureSettings = "tnum"),
        color = color,
        modifier = modifier,
    )
}

@Composable
fun AddressText(
    address: String,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
) {
    val display = WalletFormatters.formatAddress(address, compact = compact)
    Text(
        text = display,
        style = WalletTheme.typography.mono,
        color = WalletTheme.colors.textSecondary,
        modifier = modifier.semantics {
            contentDescription = "Address $address"
        },
    )
}

@Composable
fun ChainBadge(
    chainName: String,
    modifier: Modifier = Modifier,
    isTestnet: Boolean = false,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing
    val borderColor = if (isTestnet) colors.warning else colors.borderHairline
    val textColor = if (isTestnet) colors.warning else colors.textSecondary

    Surface(
        modifier = modifier,
        shape = WalletTheme.shapes.small,
        color = colors.bgSurfaceSubtle,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Text(
            text = if (isTestnet) "$chainName (Testnet)" else chainName,
            style = WalletTheme.typography.caption,
            color = textColor,
            modifier = Modifier.padding(horizontal = spacing.xs, vertical = spacing.xxs),
        )
    }
}

@Composable
fun AssetRow(
    symbol: String,
    name: String,
    chainName: String,
    formattedAmount: String,
    modifier: Modifier = Modifier,
    fiatValue: String? = null,
    isTestnet: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    val rowModifier = modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = spacing.minTouchTarget)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = spacing.md, vertical = spacing.sm)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Text(
                        text = symbol,
                        style = WalletTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    ChainBadge(chainName = chainName, isTestnet = isTestnet)
                }
                Text(
                    text = name,
                    style = WalletTheme.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    formattedAmount = formattedAmount,
                    symbol = symbol,
                )
                Text(
                    text = fiatValue ?: "Price unavailable",
                    style = WalletTheme.typography.caption,
                    color = colors.textMuted,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.borderHairline)
    }
}

@Composable
fun TxRow(
    title: String,
    statusLabel: String,
    chainName: String,
    formattedAmount: String,
    symbol: String,
    timestampLabel: String,
    modifier: Modifier = Modifier,
    isTestnet: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    val rowModifier = modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = spacing.minTouchTarget)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = spacing.md, vertical = spacing.sm)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = title,
                    style = WalletTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    ChainBadge(chainName = chainName, isTestnet = isTestnet)
                    Text(
                        text = "$statusLabel - $timestampLabel",
                        style = WalletTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }

            AmountText(
                formattedAmount = formattedAmount,
                symbol = symbol,
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.borderHairline)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingText: String = "Working\u2026",
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing
    val effectiveEnabled = enabled && !isLoading

    Button(
        onClick = onClick,
        enabled = effectiveEnabled,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget),
        shape = WalletTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.bgSurfaceSubtle,
            disabledContentColor = colors.textMuted,
        ),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.textMuted,
            )
            Spacer(modifier = Modifier.size(spacing.xs))
            Text(
                text = loadingText,
                style = WalletTheme.typography.bodyMedium,
            )
        } else {
            Text(
                text = text,
                style = WalletTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun SkeletonList(
    rowCount: Int = 4,
    modifier: Modifier = Modifier,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading\u2026" },
    ) {
        repeat(rowCount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Box(
                        modifier = Modifier
                            .size(width = 88.dp, height = 14.dp)
                            .background(colors.bgSurfaceSubtle, WalletTheme.shapes.small),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 140.dp, height = 12.dp)
                            .background(colors.bgSurfaceSubtle, WalletTheme.shapes.small),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 16.dp)
                        .background(colors.bgSurfaceSubtle, WalletTheme.shapes.small),
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.borderHairline)
        }
    }
}

@Composable
fun <T> StateContainer(
    state: UiContentState<T>,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    loadingContent: @Composable () -> Unit = { SkeletonList() },
    content: @Composable (T) -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Column(modifier = modifier.fillMaxWidth()) {
        when (state) {
            is UiContentState.Loading -> {
                loadingContent()
            }

            is UiContentState.Content -> {
                if (state.freshness != DataFreshness.FRESH) {
                    val label = if (state.freshness == DataFreshness.OFFLINE) {
                        "Offline: showing cached data"
                    } else {
                        "Stale data"
                    }
                    val suffix = state.lastUpdatedLabel?.let { " ($it)" } ?: ""
                    WarningBanner(
                        severity = BannerSeverity.CAUTION,
                        message = "$label$suffix. Signing and sending are disabled while offline.",
                        modifier = Modifier.padding(bottom = spacing.sm),
                    )
                }
                content(state.data)
            }

            is UiContentState.Empty -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = WalletTheme.shapes.medium,
                    color = colors.bgSurface,
                    border = BorderStroke(1.dp, colors.borderHairline),
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Text(
                            text = state.title,
                            style = WalletTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = state.description,
                            style = WalletTheme.typography.body,
                            color = colors.textSecondary,
                        )
                    }
                }
            }

            is UiContentState.Error -> {
                val mapped = AppErrorMessageMapper.map(state.error)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = WalletTheme.shapes.medium,
                    color = colors.dangerContainer,
                    border = BorderStroke(1.dp, colors.danger),
                ) {
                    Column(
                        modifier = Modifier.padding(spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        Text(
                            text = mapped.title,
                            style = WalletTheme.typography.titleMedium,
                            color = colors.danger,
                        )
                        Text(
                            text = mapped.detail,
                            style = WalletTheme.typography.body,
                            color = colors.textPrimary,
                        )
                        if (mapped.retryable && onRetry != null && mapped.actionLabel != null) {
                            Spacer(modifier = Modifier.height(spacing.xs))
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier.defaultMinSize(minHeight = spacing.minTouchTarget),
                                shape = WalletTheme.shapes.medium,
                                border = BorderStroke(1.dp, colors.danger),
                            ) {
                                Text(
                                    text = mapped.actionLabel,
                                    color = colors.textPrimary,
                                    style = WalletTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WalletComponentsDarkPreview() {
    WalletTheme(themePreference = ThemePreference.DARK) {
        Surface(color = WalletTheme.colors.bgCanvas) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WarningBanner(
                    severity = BannerSeverity.CAUTION,
                    message = "TESTNET BUILD - do not send real funds",
                )
                AssetRow(
                    symbol = "ETH",
                    name = "Ethereum (MOCK)",
                    chainName = "Sepolia",
                    formattedAmount = "0.2500",
                    fiatValue = "Testnet (no fiat value)",
                    isTestnet = true,
                )
                PrimaryButton(text = "Continue", onClick = {})
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StateContainerErrorLightPreview() {
    WalletTheme(themePreference = ThemePreference.LIGHT) {
        Surface(color = WalletTheme.colors.bgCanvas) {
            StateContainer(
                state = UiContentState.Error(AppError.Network("Connection timed out", isOffline = true)),
                modifier = Modifier.padding(16.dp),
                onRetry = {},
            ) {}
        }
    }
}
