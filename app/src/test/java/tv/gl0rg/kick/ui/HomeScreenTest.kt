package tv.gl0rg.kick.ui

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tv.gl0rg.kick.ui.components.HomeCategory
import tv.gl0rg.kick.ui.home.HomeSectionState
import tv.gl0rg.kick.ui.navigation.HomeFocusState
import tv.gl0rg.kick.ui.navigation.HomeRowKey
import tv.gl0rg.kick.ui.preview.PreviewCoordinator
import tv.gl0rg.kick.ui.preview.PreviewEngine
import tv.gl0rg.kick.ui.preview.PreviewRequest
import tv.gl0rg.kick.ui.preview.PreviewSourceResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalTestApi::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun closedHomeHasNoRailAndLeftFromSearchOpensIt() {
        compose.setContent {
            val scope = rememberCoroutineScope()
            val coordinator = PreviewCoordinator(
                scope,
                object : PreviewSourceResolver {
                    override suspend fun resolve(request: PreviewRequest) = request.hlsUrl
                },
                object : PreviewEngine {
                    override fun play(url: String) = Unit
                    override fun stop() = Unit
                    override fun release() = Unit
                }
            )
            Gl0rgTheme(ThemeOption.Kick) {
                HomeScreen(
                    onSearch = {},
                    onOpenSettings = {},
                    onOpenLogin = {},
                    onOpenChannel = {},
                    onOpenStream = {},
                    onBrowseCategory = { _, _ -> },
                    followed = HomeSectionState(emptyList()),
                    topStreams = HomeSectionState(emptyList()),
                    categoryStreams = HomeSectionState(emptyList()),
                    categories = listOf(HomeCategory("Minecraft", "minecraft", null)),
                    selectedCategorySlug = "minecraft",
                    settingsActions = emptyList(),
                    previewCoordinator = coordinator,
                    previewPlayer = null,
                    focusState = HomeFocusState()
                )
            }
        }

        compose.onNodeWithTag("nav-rail").assertDoesNotExist()
        compose.onNodeWithContentDescription("Search channels").performKeyInput {
            pressKey(Key.DirectionLeft)
        }
        compose.onNodeWithTag("nav-rail").assertExists()
    }

    @Test
    fun savedHomeTargetIsRestoredAfterScreenRecreation() {
        val focusState = HomeFocusState().apply { record(HomeRowKey.TOP_STREAMERS, "alice") }
        setHomeContent(focusState)

        compose.onNodeWithText("alice").assertIsFocused()
    }

    @Test
    fun selectingRailSectionMovesFocusIntoThatSection() {
        setHomeContent(HomeFocusState())
        compose.onNodeWithContentDescription("Search channels").performKeyInput {
            pressKey(Key.DirectionLeft)
        }

        compose.onNodeWithTag("nav-categories").performClick()

        compose.onNodeWithText("Minecraft").assertIsFocused()
    }

    private fun setHomeContent(focusState: HomeFocusState) {
        compose.setContent {
            val scope = rememberCoroutineScope()
            val coordinator = PreviewCoordinator(
                scope,
                object : PreviewSourceResolver {
                    override suspend fun resolve(request: PreviewRequest) = request.hlsUrl
                },
                object : PreviewEngine {
                    override fun play(url: String) = Unit
                    override fun stop() = Unit
                    override fun release() = Unit
                }
            )
            Gl0rgTheme(ThemeOption.Kick) {
                HomeScreen(
                    onSearch = {}, onOpenSettings = {}, onOpenLogin = {},
                    onOpenChannel = {}, onOpenStream = {}, onBrowseCategory = { _, _ -> },
                    followed = HomeSectionState(emptyList()),
                    topStreams = HomeSectionState(
                        listOf(tv.gl0rg.kick.kick.KickStream("alice", "Live", "Chat", null, 10, false, null))
                    ),
                    categoryStreams = HomeSectionState(emptyList()),
                    categories = listOf(HomeCategory("Minecraft", "minecraft", null)),
                    selectedCategorySlug = "minecraft",
                    settingsActions = emptyList(),
                    previewCoordinator = coordinator,
                    previewPlayer = null,
                    focusState = focusState
                )
            }
        }
    }
}
