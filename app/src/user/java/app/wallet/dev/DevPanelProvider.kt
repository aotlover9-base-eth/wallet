package app.wallet.dev

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.wallet.core.designsystem.theme.ThemePreference

enum class DevPreviewMode(val label: String) {
    NONE("Live"),
}

/**
 * Release/user stub: Developer Panel is absent from the `user` flavor (`P2-T6`).
 */
object DevPanelProvider {
    const val isAvailable: Boolean = false

    @Composable
    fun DevPanelScreen(
        themePreference: ThemePreference,
        onThemeChange: (ThemePreference) -> Unit,
        previewMode: DevPreviewMode,
        onPreviewModeChange: (DevPreviewMode) -> Unit,
        onReset: () -> Unit,
        modifier: Modifier = Modifier,
    ) = Unit
}
