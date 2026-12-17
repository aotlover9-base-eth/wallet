package app.wallet.core.ui.state

import app.wallet.core.common.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiContentStateTest {

    @Test
    fun errorState_carriesTypedErrorWithoutZeroData() {
        val state: UiContentState<String> = UiContentState.Error(AppError.Provider("503"))
        assertTrue(state is UiContentState.Error)
        assertEquals("503", (state as UiContentState.Error).error.message)
    }

    @Test
    fun contentState_preservesFreshnessMetadata() {
        val state = UiContentState.Content(
            data = listOf("item"),
            freshness = DataFreshness.OFFLINE,
            lastUpdatedLabel = "2m ago",
        )
        assertEquals(DataFreshness.OFFLINE, state.freshness)
        assertEquals("2m ago", state.lastUpdatedLabel)
    }
}
