package tv.gl0rg.kick.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tv.gl0rg.kick.ui.Gl0rgTheme
import tv.gl0rg.kick.ui.ThemeOption

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalTestApi::class)
class TvNavigationShellTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun closedRailIsAbsentFromLayout() {
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                TvNavigationShell(
                    railOpen = false,
                    destinations = destinations(),
                    restoreTarget = null,
                    onRailOpenChange = {},
                    onRestoreFocus = {}
                ) {
                    Text("Feed", Modifier.testTag("feed"))
                }
            }
        }

        compose.onNodeWithTag("feed").assertExists()
        compose.onNodeWithTag("nav-rail").assertDoesNotExist()
    }

    @Test
    fun rightFromRailClosesItAndRestoresExactTarget() {
        var open by mutableStateOf(true)
        var restored: HomeFocusTarget? = null
        val target = HomeFocusTarget(HomeRowKey.TOP_STREAMERS, "alice")
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                TvNavigationShell(
                    railOpen = open,
                    destinations = destinations(),
                    restoreTarget = target,
                    onRailOpenChange = { open = it },
                    onRestoreFocus = { restored = it }
                ) {
                    Text("Feed")
                }
            }
        }

        compose.onNodeWithText("Home").assertIsFocused()
        compose.onNodeWithTag("nav-rail").assertExists().performKeyInput {
            pressKey(Key.DirectionRight)
        }

        compose.runOnIdle { assertEquals(target, restored) }
        compose.onNodeWithTag("nav-rail").assertDoesNotExist()
    }

    private fun destinations() = listOf(
        TvNavDestination(
            key = "home",
            label = "Home",
            icon = Icons.Default.Home,
            selected = true,
            onClick = {}
        )
    )
}
