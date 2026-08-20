package tv.gl0rg.kick.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.ui.Gl0rgTheme
import tv.gl0rg.kick.ui.ThemeOption
import tv.gl0rg.kick.ui.preview.PreviewState

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreamCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun focusedLiveCardShowsMetadataAndActivePreviewSlot() {
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                StreamCard(
                    stream = stream(),
                    focused = true,
                    previewState = PreviewState.Playing("alice"),
                    previewPlayer = null,
                    onFocusChanged = {},
                    onClick = {}
                )
            }
        }

        compose.onNodeWithText("alice").assertIsDisplayed()
        compose.onNodeWithText("Night stream").assertIsDisplayed()
        compose.onNodeWithText("4.2K viewers").assertIsDisplayed()
        compose.onNodeWithText("LIVE").assertIsDisplayed()
        compose.onNodeWithTag("live-badge-alice", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("preview-alice", useUnmergedTree = true).assertExists()
    }

    @Test
    fun unfocusedCardKeepsIdentityButHasNoPreviewSurface() {
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                StreamCard(
                    stream = stream(),
                    focused = false,
                    previewState = PreviewState.Idle,
                    previewPlayer = null,
                    onFocusChanged = {},
                    onClick = {}
                )
            }
        }

        compose.onNodeWithText("alice").assertIsDisplayed()
        compose.onNodeWithText("Night stream").assertIsDisplayed()
        compose.onNodeWithTag("preview-alice", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun followedChannelShowsLiveStateAndOpensChannel() {
        var opens = 0
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                ChannelAvatarCard(
                    name = "Alice",
                    avatarUrl = null,
                    live = true,
                    onClick = { opens++ }
                )
            }
        }

        compose.onNodeWithText("Alice").assertIsDisplayed().performClick()
        compose.onNodeWithText("LIVE").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, opens) }
    }

    @Test
    fun categoryAndSettingsCardsInvokeTheirCommands() {
        var categoryClicks = 0
        var settingsClicks = 0
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                CategoryCard(
                    category = HomeCategory("Minecraft", "minecraft", null),
                    selected = true,
                    onClick = { categoryClicks++ }
                )
                SettingsActionCard(
                    action = SettingsAction(
                        key = "settings",
                        label = "Settings",
                        icon = Icons.Default.Settings,
                        onClick = { settingsClicks++ }
                    )
                )
            }
        }

        compose.onNodeWithText("Minecraft").performClick()
        compose.onNodeWithText("Settings").performClick()
        compose.runOnIdle {
            assertEquals(1, categoryClicks)
            assertEquals(1, settingsClicks)
        }
    }

    private fun stream() = KickStream(
        slug = "alice",
        title = "Night stream",
        category = "Just Chatting",
        thumbnailUrl = null,
        viewerCount = 4200,
        isMature = false,
        hlsUrl = null
    )
}
