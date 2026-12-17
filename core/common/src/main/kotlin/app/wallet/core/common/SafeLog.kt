package app.wallet.core.common

/**
 * Log severity levels for [SafeLog].
 */
enum class LogLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR,
}

/**
 * Destination for redacted log messages.
 */
fun interface LogSink {
    fun log(level: LogLevel, tag: String, message: String)
}

/**
 * Redacting logging facade (ROADMAP.md §10.7, §13 P1-T4).
 * Direct `android.util.Log` calls are forbidden elsewhere in the codebase.
 */
object SafeLog {

    @Volatile
    private var sink: LogSink = LogSink { _, _, _ -> }

    @Volatile
    private var debugEnabled: Boolean = false

    private val bearerRegex = Regex(
        """(?i)(bearer\s+)[A-Za-z0-9\-._~+/]+=*""",
    )

    private val labeledSecretRegex = Regex(
        """(?i)\b(mnemonic|seed|passphrase|private[_-]?key|priv[_-]?key|secret|password|passcode|pin|api[_-]?key|token|entropy)\s*([:=])\s*("[^"]*"|'[^']*'|\S+)""",
    )

    // Matches 64-hex private keys or 32-byte hex entropy (with optional 0x prefix).
    // Standard 20-byte EVM addresses (40 hex chars) are not matched.
    private val hexSecretRegex = Regex(
        """\b(?:0x)?[0-9a-fA-F]{64,128}\b""",
    )

    // Matches 12, 15, 18, 21, or 24 lowercase alphabetic words (typical BIP-39 phrase shape).
    private val mnemonicPhraseRegex = Regex(
        """\b(?:[a-z]{3,8}\s+){11,23}[a-z]{3,8}\b""",
    )

    fun configure(sink: LogSink, debugEnabled: Boolean) {
        this.sink = sink
        this.debugEnabled = debugEnabled
    }

    fun d(tag: String, message: String) {
        if (debugEnabled) {
            sink.log(LogLevel.DEBUG, tag, redact(message))
        }
    }

    fun i(tag: String, message: String) {
        sink.log(LogLevel.INFO, tag, redact(message))
    }

    fun w(tag: String, message: String, error: AppError? = null) {
        sink.log(LogLevel.WARN, tag, formatWithError(message, error))
    }

    fun e(tag: String, message: String, error: AppError? = null) {
        sink.log(LogLevel.ERROR, tag, formatWithError(message, error))
    }

    fun redact(input: String): String {
        var out = input
        out = bearerRegex.replace(out) { "${it.groupValues[1]}[REDACTED_TOKEN]" }
        out = labeledSecretRegex.replace(out) { "${it.groupValues[1]}${it.groupValues[2]}[REDACTED]" }
        out = hexSecretRegex.replace(out, "[REDACTED_HEX_KEY]")
        out = mnemonicPhraseRegex.replace(out) { match ->
            val wordCount = match.value.trim().split(Regex("""\s+""")).size
            if (wordCount in setOf(12, 15, 18, 21, 24)) {
                "[REDACTED_MNEMONIC]"
            } else {
                match.value
            }
        }
        return out
    }

    private fun formatWithError(message: String, error: AppError?): String {
        val redacted = redact(message)
        return if (error == null) {
            redacted
        } else {
            "$redacted [${error::class.simpleName}: ${redact(error.message)}]"
        }
    }
}
