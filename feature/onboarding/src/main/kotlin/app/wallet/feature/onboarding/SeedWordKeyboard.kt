package app.wallet.feature.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.wallet.core.designsystem.theme.WalletTheme
import app.wallet.domain.onboarding.Bip39Wordlist

private val KEYBOARD_ROWS = listOf(
    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
    listOf("z", "x", "c", "v", "b", "n", "m"),
)

/**
 * In-app BIP-39 word keyboard (ROADMAP.md §10.1, §12.4).
 * Prevents system IME autocorrect or dictionary learning from observing seed words.
 */
@Composable
fun SeedWordKeyboard(
    currentPrefix: String,
    onAppendChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onSelectWord: (String) -> Unit,
    onNextWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing
    val suggestions = Bip39Wordlist.suggestPrefix(currentPrefix, limit = 6)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = WalletTheme.shapes.medium,
        color = colors.bgSurface,
        border = BorderStroke(1.dp, colors.borderHairline),
    ) {
        Column(
            modifier = Modifier.padding(spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (suggestions.isEmpty()) {
                    Text(
                        text = if (currentPrefix.isEmpty()) "Type letters to see BIP-39 words" else "No matching BIP-39 word",
                        style = WalletTheme.typography.caption,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = spacing.xs, vertical = spacing.sm),
                    )
                } else {
                    suggestions.forEach { word ->
                        OutlinedButton(
                            onClick = { onSelectWord(word) },
                            modifier = Modifier.defaultMinSize(minHeight = spacing.minTouchTarget),
                            shape = WalletTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.accent),
                            contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.xs),
                        ) {
                            Text(
                                text = word,
                                style = WalletTheme.typography.monoTabular,
                                color = colors.accent,
                            )
                        }
                    }
                }
            }

            KEYBOARD_ROWS.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    row.forEach { key ->
                        OutlinedButton(
                            onClick = { onAppendChar(key) },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = spacing.minTouchTarget),
                            shape = WalletTheme.shapes.small,
                            border = BorderStroke(1.dp, colors.borderHairline),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(
                                text = key,
                                style = WalletTheme.typography.monoTabular,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                OutlinedButton(
                    onClick = onBackspace,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = spacing.minTouchTarget)
                        .semantics { contentDescription = "Delete letter" },
                    shape = WalletTheme.shapes.small,
                    border = BorderStroke(1.dp, colors.borderHairline),
                ) {
                    Text("Del", style = WalletTheme.typography.bodyMedium, color = colors.textSecondary)
                }
                OutlinedButton(
                    onClick = onNextWord,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = spacing.minTouchTarget),
                    shape = WalletTheme.shapes.small,
                    border = BorderStroke(1.dp, colors.accent),
                ) {
                    Text("Next", style = WalletTheme.typography.bodyMedium, color = colors.accent)
                }
            }
        }
    }
}
