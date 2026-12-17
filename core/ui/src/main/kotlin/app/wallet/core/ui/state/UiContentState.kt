package app.wallet.core.ui.state

import app.wallet.core.common.AppError

/**
 * Freshness metadata for loaded data (ROADMAP.md §1, §12.4).
 */
enum class DataFreshness {
    FRESH,
    STALE,
    OFFLINE,
}

/**
 * Standard screen content wrapper (ROADMAP.md §12.4).
 * Never represents a failed load as a zero balance.
 */
sealed interface UiContentState<out T> {
    data object Loading : UiContentState<Nothing>

    data class Content<T>(
        val data: T,
        val freshness: DataFreshness = DataFreshness.FRESH,
        val lastUpdatedLabel: String? = null,
    ) : UiContentState<T>

    data class Empty(
        val title: String,
        val description: String,
    ) : UiContentState<Nothing>

    data class Error(
        val error: AppError,
    ) : UiContentState<Nothing>
}
