package app.wallet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private object WalletTokens {
    val SurfaceCanvas = Color(0xFF090A0D)
    val SurfaceElevated = Color(0xFF12141A)
    val BorderHairline = Color(0xFF232732)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFFA0A8B8)
    val AccentCobalt = Color(0xFF4C8BF5)
    val WarningAmber = Color(0xFFE5A93C)
    val WarningSurface = Color(0xFF1A150B)
    val CornerRadius = 8.dp
}

private val WalletDarkColorScheme = darkColorScheme(
    primary = WalletTokens.AccentCobalt,
    onPrimary = WalletTokens.SurfaceCanvas,
    background = WalletTokens.SurfaceCanvas,
    onBackground = WalletTokens.TextPrimary,
    surface = WalletTokens.SurfaceElevated,
    onSurface = WalletTokens.TextPrimary,
    onSurfaceVariant = WalletTokens.TextSecondary,
    outline = WalletTokens.BorderHairline,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkScrim = WalletTokens.SurfaceCanvas.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(darkScrim),
            navigationBarStyle = SystemBarStyle.dark(darkScrim),
        )
        setContent {
            WalletTheme {
                SkeletonStatusScreen(
                    mainnetSigning = BuildConfig.MAINNET_SIGNING,
                    variantName = "${BuildConfig.FLAVOR}/${BuildConfig.BUILD_TYPE}",
                )
            }
        }
    }
}

@Composable
private fun WalletTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WalletDarkColorScheme,
        content = content,
    )
}

@Composable
private fun SkeletonStatusScreen(
    mainnetSigning: Boolean,
    variantName: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WalletTokens.CornerRadius),
                color = WalletTokens.WarningSurface,
                border = BorderStroke(1.dp, WalletTokens.WarningAmber),
            ) {
                Text(
                    text = stringResource(R.string.banner_testnet),
                    color = WalletTokens.WarningAmber,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape,
                            ),
                    )
                    Text(
                        text = stringResource(R.string.title_wallet),
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.semantics { heading() },
                    )
                }

                Text(
                    text = stringResource(R.string.description_ci_skeleton),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WalletTokens.CornerRadius),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.status_mainnet_signing, mainnetSigning.toString()),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        text = stringResource(R.string.status_build_variant, variantName),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF090A0D)
@Composable
private fun SkeletonStatusScreenPreview() {
    WalletTheme {
        SkeletonStatusScreen(
            mainnetSigning = false,
            variantName = "dev/debug",
        )
    }
}
