package app.wallet.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.wallet.core.common.AppError
import app.wallet.core.common.AppResult
import app.wallet.core.designsystem.theme.WalletTheme
import app.wallet.core.ui.component.BannerSeverity
import app.wallet.core.ui.component.PrimaryButton
import app.wallet.core.ui.component.WarningBanner
import app.wallet.core.ui.security.SecureScreen
import app.wallet.core.ui.state.AppErrorMessageMapper
import app.wallet.domain.onboarding.SecretPhrase
import kotlinx.coroutines.delay

@Composable
fun LockGateScreen(
    hasVault: Boolean,
    vaultService: RealVaultService,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureScreen(enabled = true)
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing
    var passcode by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<AppError?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = "Wallet locked",
            style = WalletTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )

        error?.let { err ->
            val mapped = AppErrorMessageMapper.map(err)
            WarningBanner(
                severity = BannerSeverity.DANGER,
                title = mapped.title,
                message = mapped.detail,
            )
        }

        if (!hasVault) {
            Text(
                text = "No encrypted vault found on this device.",
                style = WalletTheme.typography.body,
                color = colors.textSecondary,
            )
            PrimaryButton(text = "Continue", onClick = onUnlocked)
        } else {
            OutlinedTextField(
                value = passcode,
                onValueChange = { passcode = it },
                label = { Text("Enter passcode") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.weight(1f))
            PrimaryButton(
                text = "Unlock",
                onClick = {
                    val chars = passcode.toCharArray()
                    passcode = ""
                    val res = try {
                        vaultService.verifyPasscode(chars)
                    } finally {
                        chars.fill('\u0000')
                    }
                    when (res) {
                        is AppResult.Success -> {
                            error = null
                            onUnlocked()
                        }
                        is AppResult.Failure -> error = res.error
                    }
                },
            )
        }
    }
}

/**
 * View Recovery Phrase screen (`P5-T8`, §12.3 #20):
 * - Requires fresh passcode re-auth
 * - Enforces `FLAG_SECURE` via [SecureScreen]
 * - Auto-hides and wipes the phrase after 60 seconds
 * - Never provides a Copy button
 */
@Composable
fun ViewPhraseScreen(
    vaultService: RealVaultService,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureScreen(enabled = true)
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    var passcode by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf<SecretPhrase?>(null) }
    var secondsRemaining by remember { mutableIntStateOf(60) }
    var error by remember { mutableStateOf<AppError?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            phrase?.wipe()
            phrase = null
        }
    }

    LaunchedEffect(phrase) {
        if (phrase != null) {
            secondsRemaining = 60
            while (secondsRemaining > 0) {
                delay(1_000L)
                secondsRemaining--
            }
            phrase?.wipe()
            phrase = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = "View recovery phrase",
            style = WalletTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )

        error?.let { err ->
            val mapped = AppErrorMessageMapper.map(err)
            WarningBanner(severity = BannerSeverity.DANGER, title = mapped.title, message = mapped.detail)
        }

        val currentPhrase = phrase
        if (currentPhrase == null) {
            Text(
                text = "Re-enter your passcode to decrypt your recovery phrase. It will auto-hide after 60 seconds.",
                style = WalletTheme.typography.body,
                color = colors.textSecondary,
            )
            OutlinedTextField(
                value = passcode,
                onValueChange = { passcode = it },
                label = { Text("Passcode") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false,
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton(
                text = "Reveal Phrase",
                onClick = {
                    val chars = passcode.toCharArray()
                    passcode = ""
                    val res = try {
                        vaultService.revealPhrase(chars)
                    } finally {
                        chars.fill('\u0000')
                    }
                    when (res) {
                        is AppResult.Success -> {
                            error = null
                            phrase = res.value
                        }
                        is AppResult.Failure -> error = res.error
                    }
                },
            )
        } else {
            WarningBanner(
                severity = BannerSeverity.CAUTION,
                title = "Auto-hiding in ${secondsRemaining}s",
                message = "Never copy or screenshot your recovery phrase.",
            )
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                for (rowStart in 0 until currentPhrase.wordCount step 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        for (col in 0..1) {
                            val idx = rowStart + col
                            if (idx < currentPhrase.wordCount) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = WalletTheme.shapes.small,
                                    color = colors.bgSurface,
                                    border = BorderStroke(1.dp, colors.borderHairline),
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${currentPhrase.wordAt(idx)}",
                                        style = WalletTheme.typography.monoTabular,
                                        color = colors.textPrimary,
                                        modifier = Modifier.padding(spacing.sm),
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            PrimaryButton(
                text = "Hide Now",
                onClick = {
                    phrase?.wipe()
                    phrase = null
                },
            )
        }

        OutlinedButton(
            onClick = {
                phrase?.wipe()
                phrase = null
                onBack()
            },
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
fun ChangePasscodeScreen(
    vaultService: RealVaultService,
    onSuccess: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecureScreen(enabled = true)
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    var oldPasscode by remember { mutableStateOf("") }
    var newPasscode by remember { mutableStateOf("") }
    var confirmPasscode by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<AppError?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Text(
            text = "Change passcode",
            style = WalletTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "Re-wraps your vault data key with a new Argon2id passcode key without changing your recovery phrase.",
            style = WalletTheme.typography.body,
            color = colors.textSecondary,
        )

        error?.let { err ->
            val mapped = AppErrorMessageMapper.map(err)
            WarningBanner(severity = BannerSeverity.DANGER, title = mapped.title, message = mapped.detail)
        }

        OutlinedTextField(
            value = oldPasscode,
            onValueChange = { oldPasscode = it },
            label = { Text("Current passcode") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = newPasscode,
            onValueChange = { newPasscode = it },
            label = { Text("New passcode (min 6 chars)") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = confirmPasscode,
            onValueChange = { confirmPasscode = it },
            label = { Text("Confirm new passcode") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        PrimaryButton(
            text = "Update Passcode",
            onClick = {
                if (newPasscode != confirmPasscode) {
                    error = AppError.Validation("New passcodes do not match.", field = "confirm")
                    return@PrimaryButton
                }
                val oldChars = oldPasscode.toCharArray()
                val newChars = newPasscode.toCharArray()
                oldPasscode = ""
                newPasscode = ""
                confirmPasscode = ""
                val res = try {
                    vaultService.changePasscode(oldChars, newChars)
                } finally {
                    oldChars.fill('\u0000')
                    newChars.fill('\u0000')
                }
                when (res) {
                    is AppResult.Success -> onSuccess()
                    is AppResult.Failure -> error = res.error
                }
            },
        )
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
