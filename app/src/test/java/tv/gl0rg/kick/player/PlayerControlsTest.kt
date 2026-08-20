package tv.gl0rg.kick.player

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
class PlayerControlsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun liveControlsExposeCatchUpAndQuality() {
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                BottomTransportControls(
                    isLive = true,
                    isPlaying = true,
                    positionMillis = 0,
                    durationMillis = 0,
                    quality = PlayerQuality.AUTO,
                    onPlayPause = {},
                    onCatchUp = {},
                    onSeekBack = {},
                    onSeekForward = {},
                    onOpenQuality = {}
                )
            }
        }

        compose.onNodeWithText("Catch Up").assertIsDisplayed()
        compose.onNodeWithText("Quality: Auto").assertIsDisplayed()
    }

    @Test
    fun qualityPanelSelectsRequestedTrackLimit() {
        var selected: PlayerQuality? = null
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                QualityPanel(
                    selected = PlayerQuality.AUTO,
                    onSelect = { selected = it }
                )
            }
        }

        compose.onNodeWithText("720p").performClick()
        compose.runOnIdle { assertEquals(PlayerQuality.MEDIUM, selected) }
    }
}
