package app.wallet.feature.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.wallet.core.designsystem.theme.WalletTheme
import app.wallet.core.ui.component.BannerSeverity
import app.wallet.core.ui.component.PrimaryButton
import app.wallet.core.ui.component.WarningBanner
import app.wallet.core.ui.security.SecureScreen
import app.wallet.core.ui.state.AppErrorMessageMapper
import app.wallet.domain.onboarding.Bip39Wordlist
import kotlinx.coroutines.launch

@Composable
fun OnboardingFlowHost(
    stateMachine: OnboardingStateMachine,
    isOnboardingAvailable: Boolean,
    isDevFlavor: Boolean,
    onCompleted: (backupPendingWarning: Boolean) -> Unit,
    onExitToShell: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by stateMachine.state.collectAsState()
    val scope = rememberCoroutineScope()
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    DisposableEffect(stateMachine) {
        onDispose { stateMachine.clearSecrets() }
    }

    if (state.step == OnboardingStep.DONE) {
        onCompleted(state.backupPendingWarning)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        if (isDevFlavor) {
            WarningBanner(
                severity = BannerSeverity.INFO,
                title = "DEV / MOCK",
                message = "Using FakeOnboardingServices with the public BIP-39 test phrase only.",
            )
        }

        state.error?.let { err ->
            val mapped = AppErrorMessageMapper.map(err)
            WarningBanner(
                severity = BannerSeverity.DANGER,
                title = mapped.title,
                message = mapped.detail,
            )
        }

        when (state.step) {
            OnboardingStep.WELCOME -> WelcomeStep(
                isOnboardingAvailable = isOnboardingAvailable,
                onCreate = { stateMachine.selectCreate() },
                onImport = { stateMachine.selectImport() },
                onExit = onExitToShell,
            )

            OnboardingStep.CREATE -> CreateStep(
                wordCount = state.wordCount,
                isBusy = state.isBusy,
                onSelectWordCount = { stateMachine.setWordCount(it) },
                onContinue = { scope.launch { stateMachine.confirmCreateAndContinue() } },
                onBack = { stateMachine.onBack() },
            )

            OnboardingStep.IMPORT -> {
                SecureScreen(enabled = true)
                ImportStep(
                    isBusy = state.isBusy,
                    onSubmit = { words -> scope.launch { stateMachine.submitImport(words) } },
                    onBack = { stateMachine.onBack() },
                )
            }

            OnboardingStep.PASSCODE -> {
                SecureScreen(enabled = true)
                PasscodeStep(
                    isBusy = state.isBusy,
                    onSubmit = { pin, confirm ->
                        scope.launch { stateMachine.submitPasscode(pin, confirm) }
                    },
                    onBack = { stateMachine.onBack() },
                )
            }

            OnboardingStep.BIOMETRIC -> BiometricStep(
                isBusy = state.isBusy,
                onEnable = { scope.launch { stateMachine.enrollBiometrics() } },
                onSkip = { scope.launch { stateMachine.skipBiometrics() } },
                onBack = { stateMachine.onBack() },
            )

            OnboardingStep.BACKUP -> {
                SecureScreen(enabled = true)
                BackupStep(
                    wordCount = state.wordCount,
                    revealedIndices = state.revealedIndices,
                    wordProvider = { idx -> stateMachine.revealedWordOrNull(idx) },
                    onToggleReveal = { idx -> stateMachine.toggleRevealWord(idx) },
                    onContinueToVerify = { stateMachine.proceedToVerify() },
                    onSkipBackup = { scope.launch { stateMachine.skipBackup() } },
                    onBack = { stateMachine.onBack() },
                )
            }

            OnboardingStep.VERIFY -> {
                SecureScreen(enabled = true)
                VerifyStep(
                    positions = state.verifyPositions,
                    isBusy = state.isBusy,
                    onSubmit = { answers -> scope.launch { stateMachine.submitVerify(answers) } },
                    onBack = { stateMachine.onBack() },
                )
            }

            OnboardingStep.DONE -> Unit
        }
    }
}

@Composable
private fun WelcomeStep(
    isOnboardingAvailable: Boolean,
    onCreate: () -> Unit,
    onImport: () -> Unit,
    onExit: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Text(
        text = "Non-custodial wallet",
        style = WalletTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = "Your recovery phrase never leaves this device. If you lose your phrase and your passcode, no one can recover your funds.",
        style = WalletTheme.typography.body,
        color = colors.textSecondary,
    )

    if (!isOnboardingAvailable) {
        WarningBanner(
            severity = BannerSeverity.CAUTION,
            title = "Testnet build — Phase 4/5 pending",
            message = "Real wallet key generation and encrypted vault storage arrive in Phase 4 and Phase 5. User builds do not generate fake seeds.",
        )
        OutlinedButton(
            onClick = onExit,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = spacing.minTouchTarget),
            shape = WalletTheme.shapes.medium,
        ) {
            Text("Return to Shell", color = colors.textPrimary)
        }
    } else {
        PrimaryButton(text = "Create Wallet", onClick = onCreate)
        OutlinedButton(
            onClick = onImport,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = spacing.minTouchTarget),
            shape = WalletTheme.shapes.medium,
        ) {
            Text("Import Recovery Phrase", color = colors.textPrimary)
        }
    }
}

@Composable
private fun CreateStep(
    wordCount: Int,
    isBusy: Boolean,
    onSelectWordCount: (Int) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Text(
        text = "Create wallet",
        style = WalletTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = "Write down your recovery phrase on paper and store it offline. Screenshots are blocked during backup.",
        style = WalletTheme.typography.body,
        color = colors.textSecondary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        listOf(12, 24).forEach { count ->
            val selected = wordCount == count
            OutlinedButton(
                onClick = { onSelectWordCount(count) },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = spacing.minTouchTarget),
                shape = WalletTheme.shapes.medium,
                border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderHairline),
            ) {
                Text(
                    text = "$count words",
                    color = if (selected) colors.accent else colors.textPrimary,
                    style = WalletTheme.typography.bodyMedium,
                )
            }
        }
    }

    PrimaryButton(
        text = "Continue to Passcode",
        onClick = onContinue,
        isLoading = isBusy,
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

@Composable
private fun ImportStep(
    isBusy: Boolean,
    onSubmit: (List<String>) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    var targetCount by remember { mutableIntStateOf(12) }
    val words = remember(targetCount) {
        mutableStateListOf<String>().apply { repeat(targetCount) { add("") } }
    }
    var activeIndex by remember { mutableIntStateOf(0) }
    var clipboardClearedNotice by remember { mutableStateOf(false) }

    Text(
        text = "Import recovery phrase",
        style = WalletTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        listOf(12, 24).forEach { count ->
            val selected = targetCount == count
            OutlinedButton(
                onClick = {
                    targetCount = count
                    activeIndex = 0
                },
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = spacing.minTouchTarget),
                shape = WalletTheme.shapes.medium,
                border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderHairline),
            ) {
                Text("$count words", color = if (selected) colors.accent else colors.textPrimary)
            }
        }
    }

    OutlinedButton(
        onClick = {
            val parsed = readAndClearClipboardWords(context)
            if (parsed.isNotEmpty()) {
                if (parsed.size in setOf(12, 15, 18, 21, 24) && parsed.size != targetCount) {
                    targetCount = parsed.size
                }
                words.clear()
                repeat(targetCount) { idx ->
                    words.add(parsed.getOrNull(idx).orEmpty())
                }
                activeIndex = (parsed.size - 1).coerceIn(0, targetCount - 1)
                clipboardClearedNotice = true
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget),
        shape = WalletTheme.shapes.medium,
    ) {
        Text("Paste Phrase (Clears Clipboard)", color = colors.accent)
    }

    if (clipboardClearedNotice) {
        Text(
            text = "Clipboard cleared after paste.",
            style = WalletTheme.typography.caption,
            color = colors.success,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        for (rowStart in 0 until targetCount step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                for (col in 0..1) {
                    val idx = rowStart + col
                    if (idx < targetCount) {
                        val word = words[idx]
                        val isActive = idx == activeIndex
                        val valid = word.isNotEmpty() && Bip39Wordlist.isValidWord(word)
                        val borderColor = when {
                            isActive -> colors.accent
                            word.isEmpty() -> colors.borderHairline
                            valid -> colors.success
                            else -> colors.danger
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = spacing.minTouchTarget)
                                .clickable { activeIndex = idx },
                            shape = WalletTheme.shapes.small,
                            color = colors.bgSurface,
                            border = BorderStroke(1.dp, borderColor),
                        ) {
                            Text(
                                text = "${idx + 1}. $word",
                                style = WalletTheme.typography.monoTabular,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm),
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    SeedWordKeyboard(
        currentPrefix = words.getOrNull(activeIndex).orEmpty(),
        onAppendChar = { ch ->
            val current = words[activeIndex]
            if (current.length < 10) {
                words[activeIndex] = current + ch
            }
        },
        onBackspace = {
            val current = words[activeIndex]
            if (current.isNotEmpty()) {
                words[activeIndex] = current.dropLast(1)
            }
        },
        onSelectWord = { selected ->
            words[activeIndex] = selected
            if (activeIndex < targetCount - 1) {
                activeIndex++
            }
        },
        onNextWord = {
            if (activeIndex < targetCount - 1) {
                activeIndex++
            }
        },
    )

    PrimaryButton(
        text = "Validate & Continue",
        onClick = { onSubmit(words.toList()) },
        isLoading = isBusy,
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

@Composable
private fun PasscodeStep(
    isBusy: Boolean,
    onSubmit: (CharArray, CharArray) -> Unit,
    onBack: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing
    var passcode by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    Text(
        text = "Set passcode",
        style = WalletTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = "Minimum 6 characters. Your passcode protects the local vault on this device.",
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

    OutlinedTextField(
        value = confirm,
        onValueChange = { confirm = it },
        label = { Text("Confirm passcode") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            autoCorrectEnabled = false,
        ),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    PrimaryButton(
        text = "Save Passcode",
        onClick = {
            val pinChars = passcode.toCharArray()
            val confirmChars = confirm.toCharArray()
            passcode = ""
            confirm = ""
            onSubmit(pinChars, confirmChars)
        },
        isLoading = isBusy,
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

@Composable
private fun BiometricStep(
    isBusy: Boolean,
    onEnable: () -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Text(
        text = "Enable biometrics",
        style = WalletTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = "Require strong biometrics before signing. Your passcode remains required if biometrics change.",
        style = WalletTheme.typography.body,
        color = colors.textSecondary,
    )

    PrimaryButton(
        text = "Enable Biometrics",
        onClick = onEnable,
        isLoading = isBusy,
    )
    OutlinedButton(
        onClick = onSkip,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget),
        shape = WalletTheme.shapes.medium,
    ) {
        Text("Skip for Now", color = colors.textPrimary)
    }
    OutlinedButton(
        onClick = onBack,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget),
        shape = WalletTheme.shapes.medium,
    ) {
        Text("Back", color = colors.textSecondary)
    }
}

@Composable
private fun BackupStep(
    wordCount: Int,
    revealedIndices: Set<Int>,
    wordProvider: (Int) -> String?,
    onToggleReveal: (Int) -> Unit,
    onContinueToVerify: () -> Unit,
    onSkipBackup: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    Text(
        text = "Back up recovery phrase",
        style = WalletTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = "Tap any word to reveal it. Never copy or screenshot your recovery phrase.",
        style = WalletTheme.typography.body,
        color = colors.textSecondary,
    )

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        for (rowStart in 0 until wordCount step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                for (col in 0..1) {
                    val idx = rowStart + col
                    if (idx < wordCount) {
                        val revealed = idx in revealedIndices
                        val word = if (revealed) wordProvider(idx).orEmpty() else "Tap to reveal"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = spacing.minTouchTarget)
                                .clickable { onToggleReveal(idx) },
                            shape = WalletTheme.shapes.small,
                            color = colors.bgSurface,
                            border = BorderStroke(1.dp, if (revealed) colors.accent else colors.borderHairline),
                        ) {
                            Text(
                                text = "${idx + 1}. $word",
                                style = WalletTheme.typography.monoTabular,
                                color = if (revealed) colors.textPrimary else colors.textMuted,
                                modifier = Modifier.padding(horizontal = spacing.sm, vertical = spacing.sm),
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
        text = "Continue to Verification",
        onClick = onContinueToVerify,
    )
    OutlinedButton(
        onClick = onSkipBackup,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget),
        shape = WalletTheme.shapes.medium,
    ) {
        Text("Skip Backup (Shows Persistent Warning)", color = colors.warning)
    }
    OutlinedButton(
        onClick = onBack,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget),
        shape = WalletTheme.shapes.medium,
    ) {
        Text("Back", color = colors.textSecondary)
    }
}

@Composable
private fun VerifyStep(
    positions: List<Int>,
    isBusy: Boolean,
    onSubmit: (Map<Int, String>) -> Unit,
    onBack: () -> Unit,
) {
    val colors = WalletTheme.colors
    val spacing = WalletTheme.spacing

    val answers = remember(positions) { mutableStateMapOf<Int, String>() }
    var activePosition by remember(positions) { mutableIntStateOf(positions.firstOrNull() ?: 0) }

    Text(
        text = "Verify backup",
        style = WalletTheme.typography.titleLarge,
        color = colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        text = "Enter the requested words using the in-app keyboard.",
        style = WalletTheme.typography.body,
        color = colors.textSecondary,
    )

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        positions.forEach { pos ->
            val current = answers[pos].orEmpty()
            val selected = pos == activePosition
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = spacing.minTouchTarget)
                    .clickable { activePosition = pos },
                shape = WalletTheme.shapes.small,
                color = colors.bgSurface,
                border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderHairline),
            ) {
                Text(
                    text = "Word #${pos + 1}: $current",
                    style = WalletTheme.typography.monoTabular,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.sm),
                )
            }
        }
    }

    SeedWordKeyboard(
        currentPrefix = answers[activePosition].orEmpty(),
        onAppendChar = { ch ->
            val current = answers[activePosition].orEmpty()
            if (current.length < 10) {
                answers[activePosition] = current + ch
            }
        },
        onBackspace = {
            val current = answers[activePosition].orEmpty()
            if (current.isNotEmpty()) {
                answers[activePosition] = current.dropLast(1)
            }
        },
        onSelectWord = { word ->
            answers[activePosition] = word
            val nextIdx = positions.indexOf(activePosition) + 1
            if (nextIdx in positions.indices) {
                activePosition = positions[nextIdx]
            }
        },
        onNextWord = {
            val nextIdx = positions.indexOf(activePosition) + 1
            if (nextIdx in positions.indices) {
                activePosition = positions[nextIdx]
            }
        },
    )

    PrimaryButton(
        text = "Verify & Finish",
        onClick = { onSubmit(answers.toMap()) },
        isLoading = isBusy,
    )
    OutlinedButton(
        onClick = onBack,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget),
        shape = WalletTheme.shapes.medium,
    ) {
        Text("Back", color = colors.textSecondary)
    }
}

private fun readAndClearClipboardWords(context: Context): List<String> {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return emptyList()
    val clip = clipboard.primaryClip ?: return emptyList()
    val text = if (clip.itemCount > 0) clip.getItemAt(0).coerceToText(context)?.toString().orEmpty() else ""

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        clipboard.clearPrimaryClip()
    } else {
        clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
    }

    return text.trim().lowercase().split(Regex("""\s+""")).filter { it.isNotEmpty() }
}
