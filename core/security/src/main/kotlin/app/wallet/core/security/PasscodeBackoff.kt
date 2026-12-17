package app.wallet.core.security

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

data class BackoffStatus(
    val failedAttempts: Int,
    val lockedUntilMonotonicMs: Long,
    val lockedUntilWallMs: Long,
) {
    fun remainingLockoutMs(nowMonotonicMs: Long, nowWallMs: Long): Long {
        val monoRemaining = (lockedUntilMonotonicMs - nowMonotonicMs).coerceAtLeast(0L)
        val wallRemaining = (lockedUntilWallMs - nowWallMs).coerceAtLeast(0L)
        return maxOf(monoRemaining, wallRemaining)
    }
}

/**
 * Persisted exponential backoff for passcode attempts (`ROADMAP.md` §10.3).
 * Uses both monotonic and wall clocks so wall-clock rollback cannot bypass lockout.
 */
class PasscodeBackoff(
    private val stateFile: File,
    private val monotonicClock: () -> Long = { System.nanoTime() / 1_000_000L },
    private val wallClock: () -> Long = { System.currentTimeMillis() },
) {

    fun checkLockout(): Long {
        val status = load()
        return status.remainingLockoutMs(monotonicClock(), wallClock())
    }

    fun recordFailure(): BackoffStatus {
        val prev = load()
        val attempts = prev.failedAttempts + 1
        val delayMs = delayForAttempt(attempts)
        val nowMono = monotonicClock()
        val nowWall = wallClock()
        val updated = BackoffStatus(
            failedAttempts = attempts,
            lockedUntilMonotonicMs = if (delayMs > 0L) nowMono + delayMs else 0L,
            lockedUntilWallMs = if (delayMs > 0L) nowWall + delayMs else 0L,
        )
        save(updated)
        return updated
    }

    fun recordSuccess() {
        save(BackoffStatus(failedAttempts = 0, lockedUntilMonotonicMs = 0L, lockedUntilWallMs = 0L))
    }

    fun load(): BackoffStatus {
        if (!stateFile.exists()) {
            return BackoffStatus(0, 0L, 0L)
        }
        return runCatching {
            DataInputStream(ByteArrayInputStream(stateFile.readBytes())).use { input ->
                BackoffStatus(
                    failedAttempts = input.readInt(),
                    lockedUntilMonotonicMs = input.readLong(),
                    lockedUntilWallMs = input.readLong(),
                )
            }
        }.getOrElse {
            BackoffStatus(0, 0L, 0L)
        }
    }

    private fun save(status: BackoffStatus) {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeInt(status.failedAttempts)
            out.writeLong(status.lockedUntilMonotonicMs)
            out.writeLong(status.lockedUntilWallMs)
        }
        AtomicFileStore.writeAtomic(stateFile, baos.toByteArray())
    }

    companion object {
        fun delayForAttempt(attempt: Int): Long = when {
            attempt <= 3 -> 0L
            attempt == 4 -> 5_000L
            attempt == 5 -> 15_000L
            attempt == 6 -> 30_000L
            attempt == 7 -> 60_000L
            attempt == 8 -> 300_000L
            else -> 900_000L
        }
    }
}
