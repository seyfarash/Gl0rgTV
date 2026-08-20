package tv.gl0rg.kick.ui.navigation

import androidx.compose.ui.input.key.Key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFocusStateTest {
    @Test
    fun leftOnFirstItemOpensRail() {
        assertTrue(HomeNavigationPolicy.opensRail(0, Key.DirectionLeft))
        assertFalse(HomeNavigationPolicy.opensRail(1, Key.DirectionLeft))
        assertFalse(HomeNavigationPolicy.opensRail(0, Key.DirectionRight))
    }

    @Test
    fun remembersLastItemPerRowAndOverallTarget() {
        val state = HomeFocusState()

        state.record(HomeRowKey.FOLLOWED_LIVE, "alice")
        state.record(HomeRowKey.CATEGORIES, "minecraft")

        assertEquals("alice", state.lastItem(HomeRowKey.FOLLOWED_LIVE))
        assertEquals(
            HomeFocusTarget(HomeRowKey.CATEGORIES, "minecraft"),
            state.lastTarget()
        )
    }

    @Test
    fun clearForgetsEveryFocusTarget() {
        val state = HomeFocusState()
        state.record(HomeRowKey.TOP_STREAMERS, "bob")

        state.clear()

        assertNull(state.lastItem(HomeRowKey.TOP_STREAMERS))
        assertNull(state.lastTarget())
    }
}
