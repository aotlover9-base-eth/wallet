package app.wallet.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeLogTest {

    @Test
    fun redact_masks64HexPrivateKey_butKeeps20ByteAddress() {
        val fakePrivKey = "0x0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        val publicAddress = "0x9858EfFD232B4033E47d90003D41EC34EcaEda94"

        val output = SafeLog.redact("key=$fakePrivKey addr=$publicAddress")

        assertFalse(output.contains(fakePrivKey))
        assertTrue(output.contains("[REDACTED_HEX_KEY]"))
        assertTrue(output.contains(publicAddress))
    }

    @Test
    fun redact_masksRaw64HexKeyAndBearerAndLabeledSecrets() {
        val rawHex = "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789"
        val input = "Authorization: Bearer secretToken123 apiKey=my_key_99 raw=$rawHex"

        val output = SafeLog.redact(input)

        assertFalse(output.contains("secretToken123"))
        assertFalse(output.contains("my_key_99"))
        assertFalse(output.contains(rawHex))
        assertTrue(output.contains("Bearer [REDACTED_TOKEN]"))
        assertTrue(output.contains("apiKey=[REDACTED]"))
        assertTrue(output.contains("[REDACTED_HEX_KEY]"))
    }

    @Test
    fun redact_masks12WordMnemonicPhrase() {
        val phrase = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"
        val output = SafeLog.redact("imported phrase: $phrase")

        assertFalse(output.contains("abandon"))
        assertTrue(output.contains("[REDACTED_MNEMONIC]"))
    }

    @Test
    fun debugLogs_areSuppressedWhenDebugDisabled_andErrorsAreRedacted() {
        val entries = mutableListOf<Triple<LogLevel, String, String>>()
        SafeLog.configure(
            sink = { level, tag, msg -> entries += Triple(level, tag, msg) },
            debugEnabled = false,
        )

        SafeLog.d("Vault", "token=abc123")
        assertEquals(0, entries.size)

        SafeLog.e(
            tag = "Rpc",
            message = "request failed with apiKey=xyz",
            error = AppError.Rpc(message = "bearer tok999 failed", code = -32000),
        )
        assertEquals(1, entries.size)
        val logged = entries.first().third
        assertFalse(logged.contains("xyz"))
        assertFalse(logged.contains("tok999"))
        assertTrue(logged.contains("[Rpc:"))
    }
}
