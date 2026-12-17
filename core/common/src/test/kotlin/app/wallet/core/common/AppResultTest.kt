package app.wallet.core.common

import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppResultTest {

    @Test
    fun success_mapsAndFoldsValue() {
        val result: AppResult<Int> = AppResult.Success(21)
        val mapped = result.map { it * 2 }.flatMap { AppResult.Success(it.toString()) }

        assertTrue(mapped.isSuccess)
        assertEquals("42", mapped.getOrNull())
        assertNull(mapped.errorOrNull())
        assertEquals("ok:42", mapped.fold(onSuccess = { "ok:$it" }, onFailure = { "err" }))
    }

    @Test
    fun failure_preservesTypedAppError() {
        val error = AppError.Policy(message = "Mainnet signing disabled", rule = "MAINNET_LOCK")
        val result: AppResult<Int> = AppResult.Failure(error)
        val mapped = result.map { it * 2 }

        assertTrue(mapped.isFailure)
        assertNull(mapped.getOrNull())
        assertEquals(error, mapped.errorOrNull())
        assertEquals("policy:MAINNET_LOCK", mapped.fold(onSuccess = { "" }, onFailure = { "policy:${(it as AppError.Policy).rule}" }))
    }

    @Test
    fun runCatchingApp_mapsExceptionsToAppError() {
        val result = runCatchingApp(
            onError = { AppError.Network(message = it.message ?: "Network error", isOffline = true) },
        ) {
            throw IllegalStateException("offline")
        }

        assertTrue(result.isFailure)
        val err = result.errorOrNull() as AppError.Network
        assertTrue(err.isOffline)
        assertEquals("offline", err.message)
    }

    @Test(expected = CancellationException::class)
    fun runCatchingApp_rethrowsCancellationException() {
        runCatchingApp {
            throw CancellationException("cancelled")
        }
    }
}
