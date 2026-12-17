package app.wallet.core.designsystem.token

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Semantic color tokens for the wallet design system (ROADMAP.md §12.1).
 *
 * Dark-first near-black neutral surfaces, single teal/mint accent, and fixed
 * semantic success/warning/danger colors that are never recolored by dynamic color.
 */
@Immutable
data class WalletColors(
    val isDark: Boolean,
    val bgCanvas: Color,
    val bgSurface: Color,
    val bgSurfaceSubtle: Color,
    val borderHairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSubtle: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
)

val DarkWalletColors = WalletColors(
    isDark = true,
    bgCanvas = Color(0xFF090B0D),
    bgSurface = Color(0xFF101317),
    bgSurfaceSubtle = Color(0xFF171B21),
    borderHairline = Color(0xFF232832),
    textPrimary = Color(0xFFF2F5F7),
    textSecondary = Color(0xFF9BA4B0),
    textMuted = Color(0xFF7B8492),
    accent = Color(0xFF2DD4BF),
    onAccent = Color(0xFF041411),
    accentSubtle = Color(0xFF0E2926),
    success = Color(0xFF34D399),
    successContainer = Color(0xFF0C241B),
    warning = Color(0xFFF59E0B),
    warningContainer = Color(0xFF241A08),
    danger = Color(0xFFF87171),
    dangerContainer = Color(0xFF291214),
    info = Color(0xFF38BDF8),
    infoContainer = Color(0xFF0D212B),
)

val LightWalletColors = WalletColors(
    isDark = false,
    bgCanvas = Color(0xFFF7F9FA),
    bgSurface = Color(0xFFFFFFFF),
    bgSurfaceSubtle = Color(0xFFEEF2F5),
    borderHairline = Color(0xFFD9E0E6),
    textPrimary = Color(0xFF0F1419),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF5B6778),
    accent = Color(0xFF0D9488),
    onAccent = Color(0xFFFFFFFF),
    accentSubtle = Color(0xFFE6F6F4),
    success = Color(0xFF059669),
    successContainer = Color(0xFFECFDF5),
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFFFBEB),
    danger = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFEF2F2),
    info = Color(0xFF0284C7),
    infoContainer = Color(0xFFF0F9FF),
)
