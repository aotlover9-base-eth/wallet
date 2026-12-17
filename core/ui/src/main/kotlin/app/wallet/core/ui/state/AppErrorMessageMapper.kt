package app.wallet.core.ui.state

import app.wallet.core.common.AppError

data class UiErrorMessage(
    val title: String,
    val detail: String,
    val actionLabel: String?,
    val retryable: Boolean,
)

/**
 * Maps typed [AppError] values into user-facing, actionable messages without exposing secrets.
 */
object AppErrorMessageMapper {

    fun map(error: AppError): UiErrorMessage = when (error) {
        is AppError.Network -> if (error.isOffline) {
            UiErrorMessage(
                title = "You are offline",
                detail = "Showing cached data where available. Connect to a network to refresh or send.",
                actionLabel = "Retry",
                retryable = error.retryable,
            )
        } else {
            UiErrorMessage(
                title = "Network error",
                detail = error.message.ifBlank { "Unable to reach the network. Check your connection and try again." },
                actionLabel = if (error.retryable) "Retry" else null,
                retryable = error.retryable,
            )
        }

        is AppError.Rpc -> UiErrorMessage(
            title = "Node request failed",
            detail = error.message.ifBlank { "The RPC node could not complete the request." },
            actionLabel = if (error.retryable) "Retry" else null,
            retryable = error.retryable,
        )

        is AppError.Validation -> UiErrorMessage(
            title = "Check input",
            detail = error.message.ifBlank { "One or more entered values are invalid." },
            actionLabel = null,
            retryable = false,
        )

        is AppError.Auth -> when {
            error.keyInvalidated -> UiErrorMessage(
                title = "Biometrics changed",
                detail = "Unlock with your passcode and re-enable biometrics in Security settings.",
                actionLabel = "Use passcode",
                retryable = false,
            )
            error.isLockedOut -> UiErrorMessage(
                title = "Too many attempts",
                detail = error.message.ifBlank { "Authentication is temporarily locked. Wait before trying again." },
                actionLabel = null,
                retryable = false,
            )
            else -> UiErrorMessage(
                title = "Authentication failed",
                detail = error.message.ifBlank { "Verify your passcode or biometrics to continue." },
                actionLabel = if (error.retryable) "Try again" else null,
                retryable = error.retryable,
            )
        }

        is AppError.Policy -> UiErrorMessage(
            title = "Blocked by signing policy",
            detail = error.message.ifBlank { "This action is blocked by the active safety policy (${error.rule})." },
            actionLabel = null,
            retryable = false,
        )

        is AppError.Storage -> if (error.isCorrupted) {
            UiErrorMessage(
                title = "Storage unreadable",
                detail = "Local storage could not be verified. Restore from your recovery phrase if needed.",
                actionLabel = null,
                retryable = false,
            )
        } else {
            UiErrorMessage(
                title = "Storage error",
                detail = error.message.ifBlank { "Could not read or write local data." },
                actionLabel = null,
                retryable = false,
            )
        }

        is AppError.Provider -> UiErrorMessage(
            title = if (error.isRateLimited) "Provider rate-limited" else "Data provider unavailable",
            detail = error.message.ifBlank { "External balance or history data is temporarily unavailable." },
            actionLabel = if (error.retryable) "Retry" else null,
            retryable = error.retryable,
        )

        is AppError.Unknown -> UiErrorMessage(
            title = "Unexpected error",
            detail = error.message.ifBlank { "Something went wrong. Please try again." },
            actionLabel = if (error.retryable) "Retry" else null,
            retryable = error.retryable,
        )
    }
}
