package tv.gl0rg.kick.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun exposesSessionAppearancePlaybackUpdatesAndAboutGroups() {
        compose.setContent {
            Gl0rgTheme(ThemeOption.Kick) {
                SettingsScreen(
                    onBack = {},
                    themeOption = ThemeOption.Kick,
                    onThemeChange = {},
                    onSignOut = {},
                    isLoggedIn = true,
                    onRefreshLogin = {},
                    updateStatus = null,
                    updateAvailable = false,
                    onCheckUpdate = {},
                    onInstallUpdate = {}
                )
            }
        }

        listOf("Kick Session", "Appearance", "Playback", "Updates", "About").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }
}
