package tv.gl0rg.kick.ui.home

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tv.gl0rg.kick.kick.KickChannel
import tv.gl0rg.kick.kick.KickStream
import tv.gl0rg.kick.ui.Gl0rgTheme
import tv.gl0rg.kick.ui.ThemeOption
import tv.gl0rg.kick.ui.components.HomeCategory
import tv.gl0rg.kick.ui.navigation.HomeFocusState
import tv.gl0rg.kick.ui.preview.PreviewCoordinator
import tv.gl0rg.kick.ui.preview.PreviewEngine
import tv.gl0rg.kick.ui.preview.PreviewRequest
import tv.gl0rg.kick.ui.preview.PreviewSourceResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeRowsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun selectingFollowedLiveCardOpensStreamDirectly() {
        var opened: KickStream? = null
        val stream = stream()
        compose.setContent {
            val coordinator = coordinator()
            Gl0rgTheme(ThemeOption.Kick) {
                FollowedLiveRow(
                    channels = listOf(KickChannel("alice", "Alice", null, null, stream)),
                    coordinator = coordinator,
                    previewPlayer = null,
                    focusState = HomeFocusState(),
                    onOpenStream = { opened = it },
                    onOpenRail = {}
                )
            }
        }

        compose.onNodeWithText("alice").performClick()
        compose.runOnIdle { assertEquals(stream, opened) }
    }

    @Test
    fun selectingCategoryReportsNameAndSlug() {
        var selected: Pair<String, String>? = null
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                CategoriesRow(
                    categories = listOf(HomeCategory("Minecraft", "minecraft", null)),
                    selectedSlug = "just-chatting",
                    focusState = HomeFocusState(),
                    onSelect = { name, slug -> selected = name to slug },
                    onOpenRail = {}
                )
            }
        }

        compose.onNodeWithText("Minecraft").performClick()
        compose.runOnIdle { assertEquals("Minecraft" to "minecraft", selected) }
    }

    private fun stream() = KickStream(
        slug = "alice",
        title = "Night stream",
        category = "Chat",
        thumbnailUrl = null,
        viewerCount = 100,
        isMature = false,
        hlsUrl = null
    )

    @androidx.compose.runtime.Composable
    private fun coordinator(): PreviewCoordinator {
        val scope = rememberCoroutineScope()
        return PreviewCoordinator(
            scope = scope,
            resolver = object : PreviewSourceResolver {
                override suspend fun resolve(request: PreviewRequest): String? = request.hlsUrl
            },
            engine = object : PreviewEngine {
                override fun play(url: String) = Unit
                override fun stop() = Unit
                override fun release() = Unit
            }
        )
    }
}
