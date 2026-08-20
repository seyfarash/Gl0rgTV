package tv.gl0rg.kick.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
class TvComponentsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun disabledActionCannotInvokeCommand() {
        var clicks = 0
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                TvActionButton(
                    label = "Watch",
                    icon = Icons.Default.PlayArrow,
                    enabled = false,
                    onClick = { clicks++ }
                )
            }
        }

        compose.onNodeWithText("Watch")
            .assertIsDisplayed()
            .assertIsNotEnabled()
            .performClick()
        compose.runOnIdle { assertEquals(0, clicks) }
    }

    @Test
    fun destinationScaffoldBackButtonInvokesBack() {
        var backs = 0
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                DestinationScaffold(title = "Settings", onBack = { backs++ }) {
                    Text("Body")
                }
            }
        }

        compose.onNodeWithContentDescription("Back").performClick()
        compose.runOnIdle { assertEquals(1, backs) }
    }
}
