package app.wallet.core.common

/**
 * Typed error taxonomy for the wallet (ROADMAP.md §13 P1-T4).
 * Every failure maps to one of these categories; secrets must never be placed in [message].
 */
sealed interface AppError {
    val message: String
    val retryable: Boolean

    data class Network(
        override val message: String,
        val httpStatus: Int? = null,
        val isOffline: Boolean = false,
        override val retryable: Boolean = true,
    ) : AppError

    data class Rpc(
        override val message: String,
        val code: Int? = null,
        val chainId: String? = null,
        override val retryable: Boolean = true,
    ) : AppError

    data class Validation(
        override val message: String,
        val field: String? = null,
        override val retryable: Boolean = false,
    ) : AppError

    data class Auth(
        override val message: String,
        val isLockedOut: Boolean = false,
        val keyInvalidated: Boolean = false,
        override val retryable: Boolean = !keyInvalidated,
    ) : AppError

    data class Policy(
        override val message: String,
        val rule: String,
        override val retryable: Boolean = false,
    ) : AppError

    data class Storage(
        override val message: String,
        val isCorrupted: Boolean = false,
        override val retryable: Boolean = false,
    ) : AppError

    data class Provider(
        override val message: String,
        val providerName: String? = null,
        val isRateLimited: Boolean = false,
        override val retryable: Boolean = true,
    ) : AppError

    data class Unknown(
        override val message: String = "An unexpected error occurred.",
        override val retryable: Boolean = false,
    ) : AppError
}
