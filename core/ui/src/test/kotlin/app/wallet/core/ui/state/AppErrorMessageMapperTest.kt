package app.wallet.core.ui.state

import app.wallet.core.common.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppErrorMessageMapperTest {

    @Test
    fun offlineNetworkError_isRetryableWithOfflineTitle() {
        val mapped = AppErrorMessageMapper.map(AppError.Network(message = "timeout", isOffline = true))
        assertEquals("You are offline", mapped.title)
        assertTrue(mapped.retryable)
        assertEquals("Retry", mapped.actionLabel)
    }

    @Test
    fun policyError_isNeverRetryable() {
        val mapped = AppErrorMessageMapper.map(AppError.Policy(message = "Mainnet blocked", rule = "MAINNET_LOCK"))
        assertEquals("Blocked by signing policy", mapped.title)
        assertFalse(mapped.retryable)
        assertNull(mapped.actionLabel)
    }

    @Test
    fun authKeyInvalidated_promptsPasscodeReEnrollment() {
        val mapped = AppErrorMessageMapper.map(AppError.Auth(message = "Key invalidated", keyInvalidated = true))
        assertEquals("Biometrics changed", mapped.title)
        assertEquals("Use passcode", mapped.actionLabel)
        assertFalse(mapped.retryable)
    }

    @Test
    fun allAppErrorSubtypes_mapToNonBlankTitleAndDetail() {
        val errors = listOf(
            AppError.Network("net"),
            AppError.Rpc("rpc", code = -32000),
            AppError.Validation("bad address"),
            AppError.Auth("wrong pin"),
            AppError.Policy("blocked", rule = "TEST"),
            AppError.Storage("io error", isCorrupted = true),
            AppError.Provider("rate limited", isRateLimited = true),
            AppError.Unknown(),
        )
        errors.forEach { err ->
            val mapped = AppErrorMessageMapper.map(err)
            assertTrue(mapped.title.isNotBlank())
            assertTrue(mapped.detail.isNotBlank())
        }
    }
}
