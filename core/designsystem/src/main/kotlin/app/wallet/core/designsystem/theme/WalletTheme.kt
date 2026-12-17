package app.wallet.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import app.wallet.core.designsystem.token.DarkWalletColors
import app.wallet.core.designsystem.token.DefaultWalletTypography
import app.wallet.core.designsystem.token.LightWalletColors
import app.wallet.core.designsystem.token.WalletColors
import app.wallet.core.designsystem.token.WalletMotion
import app.wallet.core.designsystem.token.WalletShapes
import app.wallet.core.designsystem.token.WalletSpacing
import app.wallet.core.designsystem.token.WalletTypography
import app.wallet.core.designsystem.token.toMaterialTypography

val LocalWalletColors = staticCompositionLocalOf { DarkWalletColors }
val LocalWalletTypography = staticCompositionLocalOf { DefaultWalletTypography }
val LocalWalletSpacing = staticCompositionLocalOf { WalletSpacing() }
val LocalWalletShapes = staticCompositionLocalOf { WalletShapes() }
val LocalWalletMotion = staticCompositionLocalOf { WalletMotion() }

object WalletTheme {
    val colors: WalletColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletColors.current

    val typography: WalletTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletTypography.current

    val spacing: WalletSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletSpacing.current

    val shapes: WalletShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletShapes.current

    val motion: WalletMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalWalletMotion.current
}

enum class ThemePreference {
    SYSTEM,
    DARK,
    LIGHT,
}

@Composable
fun WalletTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }

    val colors = if (darkTheme) DarkWalletColors else LightWalletColors
    val typography = DefaultWalletTypography
    val spacing = WalletSpacing()
    val shapes = WalletShapes()
    val motion = WalletMotion()

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.bgCanvas,
            onBackground = colors.textPrimary,
            surface = colors.bgSurface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.bgSurfaceSubtle,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.borderHairline,
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.bgCanvas,
            onBackground = colors.textPrimary,
            surface = colors.bgSurface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.bgSurfaceSubtle,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.borderHairline,
            error = colors.danger,
        )
    }

    CompositionLocalProvider(
        LocalWalletColors provides colors,
        LocalWalletTypography provides typography,
        LocalWalletSpacing provides spacing,
        LocalWalletShapes provides shapes,
        LocalWalletMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = typography.toMaterialTypography(),
            content = content,
        )
    }
}
