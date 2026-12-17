package app.wallet.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockControllerTest {

    @Test
    fun immediateTimeout_locksImmediatelyOnBackground() {
        val controller = AppLockController(initialLocked = false, monotonicClock = { 1_000L })
        controller.setTimeout(AutoLockTimeout.IMMEDIATE)

        controller.onBackground()
        assertTrue(controller.isLocked.value)
    }

    @Test
    fun oneMinuteDefault_locksOnlyAfterElapsedThreshold() {
        var monoNow = 1_000L
        val controller = AppLockController(initialLocked = false, monotonicClock = { monoNow })

        controller.onBackground()
        monoNow += 30_000L
        controller.onForeground()
        assertFalse(controller.isLocked.value)

        controller.onBackground()
        monoNow += 60_000L
        controller.onForeground()
        assertTrue(controller.isLocked.value)

        controller.unlock()
        assertFalse(controller.isLocked.value)
    }
}
