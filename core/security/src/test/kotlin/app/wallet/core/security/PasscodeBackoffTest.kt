package app.wallet.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PasscodeBackoffTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun wallClockRollback_cannotBypassMonotonicLockout() {
        var monoNow = 10_000L
        var wallNow = 1_000_000L
        val backoff = PasscodeBackoff(
            stateFile = File(tempFolder.root, "backoff.bin"),
            monotonicClock = { monoNow },
            wallClock = { wallNow },
        )

        repeat(4) { backoff.recordFailure() }
        assertEquals(5_000L, backoff.checkLockout())

        // Roll wall clock backward by 1 hour; monotonic clock still enforces lockout.
        wallNow -= 3_600_000L
        assertTrue(backoff.checkLockout() >= 5_000L)
    }
}
