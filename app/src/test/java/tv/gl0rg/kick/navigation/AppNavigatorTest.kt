package tv.gl0rg.kick.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.gl0rg.kick.AppRoute
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.player.PlaybackRoute

class AppNavigatorTest {
    @Test
    fun playerBackReturnsToExactChannelRoute() {
        val navigator = AppNavigator()
        val channel = AppRoute.Channel(
            KickChannel("alice", "Alice", null, null, null),
            emptyList()
        )
        navigator.navigate(channel)
        navigator.navigate(AppRoute.Player(PlaybackRoute.Native("https://cdn/live.m3u8")))

        assertTrue(navigator.back())
        assertEquals(channel, navigator.current)
    }

    @Test
    fun searchBackReturnsHomeAndHomeCannotPop() {
        val navigator = AppNavigator()
        navigator.navigate(AppRoute.Search)

        assertTrue(navigator.back())
        assertEquals(AppRoute.Home, navigator.current)
        assertFalse(navigator.back())
    }

    @Test
    fun resetClearsHistory() {
        val navigator = AppNavigator()
        navigator.navigate(AppRoute.Settings)

        navigator.reset(AppRoute.Home)

        assertFalse(navigator.back())
        assertEquals(AppRoute.Home, navigator.current)
    }
}
