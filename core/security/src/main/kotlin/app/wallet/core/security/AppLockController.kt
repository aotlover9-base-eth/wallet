package app.wallet.core.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AutoLockTimeout(val durationMs: Long, val label: String) {
    IMMEDIATE(0L, "Immediately"),
    ONE_MINUTE(60_000L, "1 minute"),
    FIVE_MINUTES(300_000L, "5 minutes"),
    FIFTEEN_MINUTES(900_000L, "15 minutes"),
}

/**
 * Process lifecycle lock controller (`ROADMAP.md` §12.2, `P5-T5`).
 * Never holds or caches unlocked key material.
 */
class AppLockController(
    initialLocked: Boolean = false,
    private val monotonicClock: () -> Long = { System.nanoTime() / 1_000_000L },
) {
    private val _isLocked = MutableStateFlow(initialLocked)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _timeout = MutableStateFlow(AutoLockTimeout.ONE_MINUTE)
    val timeout: StateFlow<AutoLockTimeout> = _timeout.asStateFlow()

    private var backgroundedAtMonotonicMs: Long? = null

    fun setTimeout(newTimeout: AutoLockTimeout) {
        _timeout.value = newTimeout
    }

    fun lockNow() {
        backgroundedAtMonotonicMs = null
        _isLocked.value = true
    }

    fun unlock() {
        backgroundedAtMonotonicMs = null
        _isLocked.value = false
    }

    fun onBackground() {
        if (_timeout.value == AutoLockTimeout.IMMEDIATE) {
            _isLocked.value = true
            backgroundedAtMonotonicMs = null
        } else {
            backgroundedAtMonotonicMs = monotonicClock()
        }
    }

    fun onForeground() {
        val bgAt = backgroundedAtMonotonicMs ?: return
        backgroundedAtMonotonicMs = null
        val elapsed = (monotonicClock() - bgAt).coerceAtLeast(0L)
        if (elapsed >= _timeout.value.durationMs) {
            _isLocked.value = true
        }
    }
}
