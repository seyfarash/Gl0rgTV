package tv.gl0rg.kick.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tv.gl0rg.kick.kick.KickChannel

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun resultShowsChannelIdentityAndHistoryCanBeCleared() {
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                SearchScreen(
                    onBack = {},
                    onSearch = {},
                    onClearHistory = {},
                    onOpenChannel = {},
                    results = listOf(KickChannel("alice", "Alice Streams", null, null, null)),
                    history = listOf("alice"),
                    statusMessage = null
                )
            }
        }

        compose.onNodeWithText("Alice Streams").assertIsDisplayed()
        compose.onNodeWithText("/alice").assertIsDisplayed()
        compose.onNodeWithContentDescription("Clear search history").assertIsDisplayed()
    }
}
