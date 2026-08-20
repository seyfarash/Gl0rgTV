package tv.gl0rg.kick.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.kick.KickVideo

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChannelScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun liveChannelShowsHeroActionsAndPastBroadcasts() {
        val stream = KickStream("alice", "Night stream", "Chat", null, 4200, false, null)
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                ChannelScreen(
                    channel = KickChannel("alice", "Alice", null, null, stream),
                    videos = listOf(
                        KickVideo(1, "Yesterday", null, 100, 60_000, "https://cdn/vod.m3u8")
                    ),
                    isFavorite = true,
                    onBack = {},
                    onWatch = {},
                    onWatchVideo = {},
                    onFavorite = {},
                    statusMessage = null
                )
            }
        }

        compose.onAllNodesWithText("Alice").assertCountEquals(2)
        compose.onNodeWithText("Watch Live").assertIsDisplayed()
        compose.onNodeWithText("Favorited").assertIsDisplayed()
        compose.onNodeWithText("Past Broadcasts").assertIsDisplayed()
    }
}
